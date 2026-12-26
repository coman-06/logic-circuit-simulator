/*
    File: ClaudeModel.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.core.JsonValue;
import com.anthropic.core.http.StreamResponse;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.errors.CredentialResolutionException;
import com.anthropic.errors.NoCredentialsException;
import com.anthropic.helpers.BetaMessageAccumulator;
import com.anthropic.models.beta.messages.BetaCacheControlEphemeral;
import com.anthropic.models.beta.messages.BetaContentBlock;
import com.anthropic.models.beta.messages.BetaContentBlockParam;
import com.anthropic.models.beta.messages.BetaMessage;
import com.anthropic.models.beta.messages.BetaMessageParam;
import com.anthropic.models.beta.messages.BetaOutputConfig;
import com.anthropic.models.beta.messages.BetaRawMessageStreamEvent;
import com.anthropic.models.beta.messages.BetaTextBlockParam;
import com.anthropic.models.beta.messages.BetaTool;
import com.anthropic.models.beta.messages.BetaToolResultBlockParam;
import com.anthropic.models.beta.messages.BetaToolUseBlock;
import com.anthropic.models.beta.messages.BetaUsage;
import com.anthropic.models.beta.messages.MessageCreateParams;

import circuitsim.exceptions.AssistantException;

/**
 * Claude, over the internet. This is the only class that uses the library of Anthropic.
 * <p>
 * Claude does not remember anything between two requests: the whole conversation is sent every time. The parts that
 * were sent before are never changed, because Claude checks that, and because then they are read from a cache at a
 * much lower price. The replies are received piece by piece.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ClaudeModel implements AssistantModel {

    /** The version of Claude that answers. **/
    public static final String MODEL = "claude-opus-5-6";

    /** The longest reply, in tokens, with the thinking. **/
    private static final long MAX_TOKENS = 32000;

    /** Lets the service choose another version of Claude when this one refuses a question by mistake. **/
    private static final String FALLBACK = "server-side-fallback-2026-07-01";

    /** The price of a million tokens that are read, in dollars. **/
    private static final double READ_PRICE = 4;

    /** The price of a million tokens that are read and also kept in the cache. **/
    private static final double CACHE_WRITE_PRICE = 5;

    /** The price of a million tokens that are read from the cache. **/
    private static final double CACHE_READ_PRICE = 0.2;

    /** The price of a million tokens that are written. **/
    private static final double WRITE_PRICE = 20;

    /** The connection. **/
    private final AnthropicClient client;

    /** The conversation, exactly as it was sent and received. **/
    private final List<BetaMessageParam> messages = new ArrayList<BetaMessageParam>();

    /** What Claude must know from the beginning. **/
    private List<BetaTextBlockParam> instructions = Collections.emptyList();

    /** The tools, described for Claude. **/
    private List<BetaTool> tools = Collections.emptyList();

    /** The request that is running, or null; it is read from another thread to stop it. **/
    private volatile FutureTask<BetaMessage> request;

    /**
     * Prepares the connection. Nothing is sent yet.
     *
     * @param key the key, or null to use the one from the environment of this computer
     * @throws AssistantException if the key has letters that a key cannot have
     **/
    public ClaudeModel(String key) throws AssistantException {
        AnthropicOkHttpClient.Builder builder = AnthropicOkHttpClient.builder();
        try {
            builder.fromEnv();
            if (key != null) {
                if (!key.matches("[!-~]+")) {
                    throw new AssistantException("This is not a key: it has spaces or other letters that a key cannot "
                            + "have.", null, true);
                }
                builder.apiKey(key).authToken(Optional.<String>empty());
            }
            client = builder.build();
        } catch (RuntimeException e) {
            throw explain(e);
        }
    }

    /**
     * Starts a new conversation. The instructions and the tools are marked for the cache.
     *
     * @param text      what Claude must know from the beginning
     * @param available what it can ask the program to do
     **/
    @Override
    public void start(String text, List<Tool> available) {
        messages.clear();
        instructions = Collections.singletonList(BetaTextBlockParam.builder().text(text)
                .cacheControl(BetaCacheControlEphemeral.builder().build()).build());
        tools = new ArrayList<BetaTool>();
        for (Tool tool : available) {
            tools.add(describe(tool));
        }
    }

    /**
     * Sends a message of the user.
     *
     * @param message  the message
     * @param listener receives the text while it is written
     * @return the reply
     * @throws AssistantException if there is no reply; the message explains why
     **/
    @Override
    public ModelReply ask(String message, AssistantListener listener) throws AssistantException {
        messages.add(BetaMessageParam.ofUser(message));
        return send(listener);
    }

    /**
     * Sends the answers of the tools, all in one message.
     *
     * @param results  one answer for every request in the last reply
     * @param listener receives the text while it is written
     * @return the reply
     * @throws AssistantException if there is no reply; the message explains why
     **/
    @Override
    public ModelReply answer(List<ToolResult> results, AssistantListener listener) throws AssistantException {
        List<BetaContentBlockParam> blocks = new ArrayList<BetaContentBlockParam>();
        for (ToolResult result : results) {
            blocks.add(BetaContentBlockParam.ofToolResult(BetaToolResultBlockParam.builder()
                    .toolUseId(result.getCallId()).content(result.getText()).isError(result.isError()).build()));
        }
        if (!blocks.isEmpty()) {
            messages.add(BetaMessageParam.ofUserOfContentBlockParams(blocks));
        }
        return send(listener);
    }

    /**
     * Returns the length of the conversation.
     *
     * @return the number of messages
     **/
    @Override
    public int getLength() {
        return messages.size();
    }

    /**
     * Forgets the end of the conversation.
     *
     * @param length the number of messages that are kept
     **/
    @Override
    public void shorten(int length) {
        messages.subList(length, messages.size()).clear();
    }

    /**
     * Stops waiting for a reply.
     **/
    @Override
    public void cancel() {
        FutureTask<BetaMessage> running = request;
        if (running != null) {
            running.cancel(true);
        }
    }

    /**
     * Sends the conversation and waits for the reply. The connection works on its own thread, so that Stop has an
     * effect at once, even when nothing comes from the internet.
     *
     * @param listener receives the text while it is written
     * @return the reply
     * @throws AssistantException if there is no reply; the message explains why
     **/
    private ModelReply send(AssistantListener listener) throws AssistantException {
        MessageCreateParams.Builder params = MessageCreateParams.builder().model(MODEL).maxTokens(MAX_TOKENS)
                .systemOfBetaTextBlockParams(instructions)
                .messages(new ArrayList<BetaMessageParam>(messages))
                .cacheControl(BetaCacheControlEphemeral.builder().build())
                .outputConfig(BetaOutputConfig.builder().effort(BetaOutputConfig.Effort.MEDIUM).build())
                .fallbacksDefault().addBeta(FALLBACK);
        for (BetaTool tool : tools) {
            params.addTool(tool);
        }
        MessageCreateParams finished = params.build();
        FutureTask<BetaMessage> task = new FutureTask<BetaMessage>(() -> receive(finished, listener));
        request = task;
        Thread thread = new Thread(task, "Claude");
        thread.setDaemon(true);                             // does not keep the program open
        thread.start();
        try {
            BetaMessage message = task.get();
            if (!message.content().isEmpty()) {
                messages.add(message.toParam());
            }
            return translate(message);
        } catch (CancellationException e) {
            throw new AssistantException("Stopped.", e, false);
        } catch (InterruptedException e) {
            task.cancel(true);
            throw new AssistantException("Stopped.", e, false);
        } catch (ExecutionException e) {
            throw explain(e.getCause());
        } finally {
            request = null;
        }
    }

    /**
     * Receives a reply piece by piece.
     *
     * @param params   the request
     * @param listener receives the text while it is written
     * @return the whole reply
     **/
    private BetaMessage receive(MessageCreateParams params, AssistantListener listener) {
        BetaMessageAccumulator parts = BetaMessageAccumulator.create();
        try (StreamResponse<BetaRawMessageStreamEvent> response = client.beta().messages().createStreaming(params)) {
            Iterator<BetaRawMessageStreamEvent> events = response.stream().iterator();
            while (events.hasNext()) {
                BetaRawMessageStreamEvent event = events.next();
                if (Thread.currentThread().isInterrupted()) {
                    throw new CancellationException();
                }
                parts.accumulate(event);
                if (event.isContentBlockDelta() && event.asContentBlockDelta().delta().isText()) {
                    listener.textReceived(event.asContentBlockDelta().delta().asText().text());
                }
            }
        }
        return parts.message();
    }

    /**
     * Turns a reply into the form that the assistant knows.
     *
     * @param message the reply from the library
     * @return the reply for the assistant
     **/
    private static ModelReply translate(BetaMessage message) {
        StringBuilder text = new StringBuilder();
        List<ToolCall> calls = new ArrayList<ToolCall>();
        for (BetaContentBlock block : message.content()) {
            if (block.isText()) {
                text.append(block.asText().text());
            } else if (block.isToolUse()) {
                BetaToolUseBlock call = block.asToolUse();
                calls.add(new ToolCall(call.id(), call.name(), readInput(call)));
            }
        }
        BetaUsage usage = message.usage();
        long cacheWrite = usage.cacheCreationInputTokens().orElse(0L);
        long cacheRead = usage.cacheReadInputTokens().orElse(0L);
        double cost = (usage.inputTokens() * READ_PRICE + cacheWrite * CACHE_WRITE_PRICE
                + cacheRead * CACHE_READ_PRICE + usage.outputTokens() * WRITE_PRICE) / 1e6;
        long tokens = usage.inputTokens() + cacheWrite + cacheRead + usage.outputTokens();
        String reason = message.stopReason().isPresent() ? message.stopReason().get().asString() : "";
        return new ModelReply(text.toString(), calls, translate(reason), tokens, cost);
    }

    /**
     * Translates the reason why Claude stopped.
     *
     * @param reason the word used by the service
     * @return the reason
     **/
    private static ModelReply.Reason translate(String reason) {
        switch (reason) {
            case "end_turn":
            case "stop_sequence":
                return ModelReply.Reason.FINISHED;
            case "tool_use":
                return ModelReply.Reason.TOOLS;
            case "pause_turn":
                return ModelReply.Reason.PAUSED;
            case "max_tokens":
                return ModelReply.Reason.TOO_LONG;
            case "model_context_window_exceeded":
                return ModelReply.Reason.CONVERSATION_FULL;
            case "refusal":
                return ModelReply.Reason.REFUSED;
            default:
                return ModelReply.Reason.OTHER;
        }
    }

    /**
     * Reads the parameters of a request for a tool.
     *
     * @param call the request
     * @return the values by name, or null if they are damaged
     **/
    private static Map<String, Object> readInput(BetaToolUseBlock call) {
        try {
            Map<?, ?> values = call._input().convert(Map.class);
            if (values == null) {
                return null;
            }
            Map<String, Object> input = new HashMap<String, Object>();
            for (Map.Entry<?, ?> entry : values.entrySet()) {
                input.put(String.valueOf(entry.getKey()), entry.getValue());
            }
            return input;
        } catch (RuntimeException e) {                      // not an object with names and values
            return null;
        }
    }

    /**
     * Describes a tool for Claude, with the parameters in the form of a JSON schema.
     *
     * @param tool the tool
     * @return the description
     **/
    private static BetaTool describe(Tool tool) {
        BetaTool.InputSchema.Properties.Builder properties = BetaTool.InputSchema.Properties.builder();
        List<String> required = new ArrayList<String>();
        for (ToolParameter parameter : tool.getParameters()) {
            Map<String, Object> schema = new HashMap<String, Object>();
            schema.put("description", parameter.getDescription());
            switch (parameter.getKind()) {
                case TEXT:
                    schema.put("type", "string");
                    break;
                case FLAG:
                    schema.put("type", "boolean");
                    break;
                default:
                    schema.put("type", "array");
                    schema.put("items", Collections.singletonMap("type", "string"));
                    break;
            }
            properties.putAdditionalProperty(parameter.getName(), JsonValue.from(schema));
            if (parameter.isRequired()) {
                required.add(parameter.getName());
            }
        }
        return BetaTool.builder().name(tool.getName()).description(tool.getDescription()).eagerInputStreaming(true)
                .inputSchema(BetaTool.InputSchema.builder().properties(properties.build()).required(required).build())
                .build();
    }

    /**
     * Explains a problem with the connection in simple words.
     *
     * @param problem the exception from the library
     * @return the error for the user
     **/
    private static AssistantException explain(Throwable problem) {
        if (problem instanceof NoCredentialsException) {
            return new AssistantException("The assistant needs a key.", problem, true);
        }
        if (problem instanceof CredentialResolutionException) {
            return new AssistantException("The sign-in of this computer does not work any more. Sign in again or write "
                    + "a key.", problem, true);
        }
        if (problem instanceof AnthropicIoException) {
            return new AssistantException("There is no connection to Claude. Check the internet connection and try "
                    + "again.", problem, false);
        }
        if (problem instanceof AnthropicServiceException) {
            return explain((AnthropicServiceException) problem);
        }
        return new AssistantException("The connection to Claude failed (" + problem.getClass().getSimpleName()
                + "). Please try again.", problem, false);
    }

    /**
     * Explains an error sent by the service. The number of the error is 200 when it comes in the middle of a reply, so
     * the type is looked at too.
     *
     * @param problem the exception from the library
     * @return the error for the user
     **/
    private static AssistantException explain(AnthropicServiceException problem) {
        String type = problem.type().isPresent() ? problem.type().get().asString() : "";
        String details = problem.apiMessage().orElse("");
        int status = problem.statusCode();
        if (status == 401 || type.equals("authentication_error")) {
            return new AssistantException("Claude does not accept this key. Check that it was copied completely, or "
                    + "make a new one at platform.claude.com.", problem, true);
        }
        String text;
        if (status == 402 || type.equals("billing_error") || details.contains("credit balance")) {
            text = "There is no credit left for this key. Credit can be bought at platform.claude.com, at Billing.";
        } else if (problem.errorCode().orElse("").equals("enforced_spend_limit_reached")
                || details.contains("usage limits")) {
            text = "The spending limit of this key is reached. It can be changed at platform.claude.com.";
        } else if (status == 403 || type.equals("permission_error")) {
            text = "This key is not allowed to use the assistant's version of Claude (" + MODEL + ").";
        } else if (status == 404 || type.equals("not_found_error")) {
            text = "The assistant's version of Claude (" + MODEL + ") is not available for this key.";
        } else if (status == 429 || type.equals("rate_limit_error")) {
            text = "Too many questions in a short time. Wait a minute and try again.";
        } else if (status >= 500 || type.equals("overloaded_error") || type.equals("api_error")
                || type.equals("timeout_error")) {
            text = "Claude is too busy or has a problem right now. Try again in a few minutes.";
        } else {
            text = "Claude could not read the request" + (details.isEmpty() ? "." : ": " + details);
        }
        return new AssistantException(text, problem, false);
    }
}
