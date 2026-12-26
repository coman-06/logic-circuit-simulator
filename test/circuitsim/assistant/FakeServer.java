/*
    File: FakeServer.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * A small server on this computer that answers like the service of Claude, with prepared replies. It lets the real
 * connection be tested without internet, without a key and without paying. It also checks that every request follows
 * the rules of the real service.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class FakeServer {

    /** Something the server does when a request comes. **/
    private interface Action {

        /**
         * Answers a request.
         *
         * @param exchange the request and the way to answer
         * @throws Exception if the connection is lost
         **/
        void answer(HttpExchange exchange) throws Exception;
    }

    /** Reads and writes JSON. **/
    private static final ObjectMapper JSON = new ObjectMapper();

    /** The server. **/
    private final HttpServer server;

    /** The threads that answer. **/
    private final ExecutorService threads = Executors.newCachedThreadPool();

    /** What happens at the next requests. **/
    private final LinkedList<Action> actions = new LinkedList<Action>();

    /** The requests, as they were received. **/
    private final List<JsonNode> requests = Collections.synchronizedList(new ArrayList<JsonNode>());

    /** The keys that came with the requests. **/
    private final List<String> keys = Collections.synchronizedList(new ArrayList<String>());

    /** The rules that were broken. **/
    private final List<String> problems = Collections.synchronizedList(new ArrayList<String>());

    /** The content of every reply that was sent completely; it must come back unchanged. **/
    private final List<JsonNode> replies = Collections.synchronizedList(new ArrayList<JsonNode>());

    /** Gives every reply another number. **/
    private int counter;

    /** The pause between two pieces of a reply, in milliseconds. **/
    private volatile int delay;

    /**
     * Starts the server on a free port that can only be reached from this computer.
     *
     * @throws IOException if there is no free port
     **/
    public FakeServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        server.setExecutor(threads);
        server.createContext("/", exchange -> handle(exchange));
        server.start();
    }

    /**
     * Returns where the server is.
     *
     * @return the address
     **/
    public String getAddress() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    /** Stops the server. **/
    public void stop() {
        server.stop(0);
        threads.shutdownNow();
    }

    /**
     * Makes the replies slower, to look at them while they come.
     *
     * @param milliseconds the pause between two pieces
     **/
    public void setDelay(int milliseconds) {
        delay = milliseconds;
    }

    /**
     * Prepares a normal reply.
     *
     * @param reply the reply; its tokens and cost are not used
     * @return this server
     **/
    public FakeServer reply(ModelReply reply) {
        return add(exchange -> send(exchange, reply, null));
    }

    /**
     * Prepares a request for a tool whose parameters are not valid JSON.
     *
     * @param name the tool
     * @param json the damaged parameters
     * @return this server
     **/
    public FakeServer damaged(String name, String json) {
        return add(exchange -> send(exchange, FakeModel.uses(FakeModel.call("damaged", name)), json));
    }

    /**
     * Prepares an error.
     *
     * @param status  the number of the error
     * @param type    its type
     * @param message its explanation
     * @param code    a more exact code, or null
     * @param retry   whether the library should try again by itself
     * @return this server
     **/
    public FakeServer error(int status, String type, String message, String code, boolean retry) {
        return add(exchange -> {
            ObjectNode body = JSON.createObjectNode().put("type", "error").put("request_id", "req_test");
            ObjectNode error = body.putObject("error").put("type", type).put("message", message);
            if (code != null) {
                error.putObject("details").put("error_code", code);
            }
            byte[] bytes = JSON.writeValueAsBytes(body);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.getResponseHeaders().set("x-should-retry", "" + retry);
            exchange.getResponseHeaders().set("retry-after-ms", "1");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
        });
    }

    /**
     * Prepares a reply that is interrupted in the middle.
     *
     * @param error the type of the error that is sent, or null if the connection is simply lost
     * @return this server
     **/
    public FakeServer broken(String error) {
        return add(exchange -> {
            OutputStream output = begin(exchange, error == null ? 100000 : 0);
            event(output, startOfMessage());
            event(output, json("content_block_start", 0).set("content_block",
                    JSON.createObjectNode().put("type", "text").put("text", "")));
            event(output, delta(0, "text_delta", "text", "Half of an ans"));
            if (error != null) {
                ObjectNode body = JSON.createObjectNode().put("type", "error");
                body.putObject("error").put("type", error).put("message", "Something happened");
                event(output, body);
            }
        });
    }

    /**
     * Prepares a reply that begins and then does not continue.
     *
     * @param started false if not even the beginning comes
     * @return this server
     **/
    public FakeServer silent(boolean started) {
        return add(exchange -> {
            if (started) {
                event(begin(exchange, 0), startOfMessage());
            }
            Thread.sleep(30000);
        });
    }

    /**
     * Returns the requests.
     *
     * @return the bodies of the requests
     **/
    public List<JsonNode> getRequests() {
        return requests;
    }

    /**
     * Returns the keys that came with the requests.
     *
     * @return the keys
     **/
    public List<String> getKeys() {
        return keys;
    }

    /**
     * Returns the rules that were broken.
     *
     * @return the explanations; none if everything was correct
     **/
    public List<String> getProblems() {
        return problems;
    }

    /** Adds something to do. **/
    private FakeServer add(Action action) {
        synchronized (actions) {
            actions.add(action);
        }
        return this;
    }

    /** Receives a request, checks it, and does the next prepared thing. **/
    private void handle(HttpExchange exchange) {
        try {
            JsonNode request = JSON.readTree(exchange.getRequestBody());
            keys.add(String.valueOf(exchange.getRequestHeaders().getFirst("Authorization")).replace("Bearer ", ""));
            check(exchange, request);
            requests.add(request);
            Action action;
            synchronized (actions) {
                action = actions.poll();
            }
            if (action == null) {
                problems.add("There was no reply prepared for request " + requests.size());
            } else {
                action.answer(exchange);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            // the other side closed the connection, for example after Stop
        } finally {
            exchange.close();
        }
    }

    /** Sends a reply like the real service: a thinking block, the text in pieces, the requests for tools. **/
    private void send(HttpExchange exchange, ModelReply reply, String damaged) throws Exception {
        OutputStream output = begin(exchange, 0);
        ArrayNode content = JSON.createArrayNode();
        int index = 0;
        event(output, startOfMessage());
        ObjectNode thinking = JSON.createObjectNode().put("type", "thinking").put("thinking", "").put("signature", "");
        event(output, json("content_block_start", index).set("content_block", thinking.deepCopy()));
        String signature = "signature-" + counter;
        event(output, delta(index, "signature_delta", "signature", signature));
        event(output, json("content_block_stop", index++));
        content.add(thinking.put("signature", signature));
        if (!reply.getText().isEmpty()) {
            event(output, json("content_block_start", index).set("content_block",
                    JSON.createObjectNode().put("type", "text").put("text", "")));
            for (String piece : reply.getText().split("(?<= )")) {
                event(output, delta(index, "text_delta", "text", piece));
            }
            event(output, json("content_block_stop", index++));
            content.addObject().put("type", "text").put("text", reply.getText());
        }
        for (ToolCall call : reply.getCalls()) {
            ObjectNode block = JSON.createObjectNode().put("type", "tool_use").put("id", call.getId())
                    .put("name", call.getName());
            block.putObject("input");
            event(output, json("content_block_start", index).set("content_block", block.deepCopy()));
            String input = damaged == null ? JSON.writeValueAsString(call.getInput()) : damaged;
            for (int i = 0; i < input.length(); i += 25) {
                String piece = input.substring(i, Math.min(input.length(), i + 25));
                event(output, delta(index, "input_json_delta", "partial_json", piece));
            }
            event(output, json("content_block_stop", index++));
            if (damaged == null) {
                block.set("input", JSON.valueToTree(call.getInput()));
            }
            content.add(block);
        }
        ObjectNode end = JSON.createObjectNode().put("type", "message_delta");
        end.putObject("delta").put("stop_reason", word(reply.getReason())).putNull("stop_sequence");
        end.putObject("usage").put("output_tokens", 200);
        event(output, end);
        event(output, JSON.createObjectNode().put("type", "message_stop"));
        replies.add(content);
    }

    /** Translates a reason to the word of the service. **/
    private static String word(ModelReply.Reason reason) {
        switch (reason) {
            case FINISHED:
                return "end_turn";
            case TOOLS:
                return "tool_use";
            case PAUSED:
                return "pause_turn";
            case TOO_LONG:
                return "max_tokens";
            case CONVERSATION_FULL:
                return "model_context_window_exceeded";
            case REFUSED:
                return "refusal";
            default:
                return "something_new";
        }
    }

    /** Begins a reply in pieces. **/
    private static OutputStream begin(HttpExchange exchange, long length) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "text/event-stream");
        exchange.sendResponseHeaders(200, length);
        return exchange.getResponseBody();
    }

    /** Makes the first event of a reply. **/
    private ObjectNode startOfMessage() {
        ObjectNode event = JSON.createObjectNode().put("type", "message_start");
        ObjectNode message = event.putObject("message").put("id", "msg_" + ++counter).put("type", "message")
                .put("role", "assistant").put("model", "claude-opus-5-6").putNull("stop_reason")
                .putNull("stop_sequence");
        message.putArray("content");
        message.putObject("usage").put("input_tokens", 100).put("cache_creation_input_tokens", 1000)
                .put("cache_read_input_tokens", 10000).put("output_tokens", 1);
        return event;
    }

    /** Makes an event about a part of the content. **/
    private static ObjectNode json(String type, int index) {
        return JSON.createObjectNode().put("type", type).put("index", index);
    }

    /** Makes an event with a new piece of a part. **/
    private static ObjectNode delta(int index, String type, String name, String value) {
        ObjectNode event = json("content_block_delta", index);
        event.putObject("delta").put("type", type).put(name, value);
        return event;
    }

    /** Sends an event. **/
    private void event(OutputStream output, JsonNode event) throws IOException, InterruptedException {
        String text = "event: " + event.get("type").asText() + "\ndata: " + JSON.writeValueAsString(event) + "\n\n";
        output.write(text.getBytes(StandardCharsets.UTF_8));
        output.flush();
        Thread.sleep(delay);
    }

    /** Checks the rules of the service. **/
    private void check(HttpExchange exchange, JsonNode request) {
        String name = "Request " + (requests.size() + 1) + ": ";
        String beta = String.valueOf(exchange.getRequestHeaders().get("anthropic-beta"));
        expect(exchange.getRequestURI().getPath().equals("/v1/messages"), name + "wrong address");
        expect(beta.contains("server-side-fallback-2026-07-01"), name + "the fallback has no header");
        expect(request.path("fallbacks").asText().equals("default"), name + "no fallback");
        expect(request.path("model").asText().equals("claude-opus-5-6"), name + "wrong model");
        expect(request.path("stream").asBoolean(), name + "no streaming");
        expect(request.path("max_tokens").asInt() >= 16000, name + "too few tokens");
        expect(request.path("output_config").path("effort").asText().equals("medium"), name + "no effort");
        for (String wrong : new String[] {"temperature", "top_p", "top_k", "thinking", "tool_choice"}) {
            expect(!request.has(wrong), name + "has " + wrong);
        }
        for (JsonNode tool : request.path("tools")) {
            expect(tool.path("eager_input_streaming").asBoolean(), name + "a tool is not streamed");
            expect(tool.path("description").asText().length() > 50, name + "a tool has no description");
            expect(tool.path("input_schema").path("type").asText().equals("object"), name + "a schema is wrong");
            for (JsonNode property : tool.path("input_schema").path("properties")) {
                expect(property.has("type") && property.has("description"), name + "a parameter is not described");
            }
        }
        JsonNode messages = request.path("messages");
        expect(messages.path(0).path("role").asText().equals("user"), name + "wrong first message");
        for (int i = 0; i < messages.size(); i++) {
            if (messages.get(i).path("role").asText().equals("assistant")) {
                checkReply(name, messages, i);
            }
        }
        if (messages.size() > 1 && !requests.isEmpty()) {
            JsonNode before = requests.get(requests.size() - 1);
            expect(before.path("system").equals(request.path("system")), name + "the instructions changed");
            expect(before.path("tools").equals(request.path("tools")), name + "the tools changed");
        }
    }

    /** Checks that a reply came back unchanged and that all its requests for tools have an answer. **/
    private void checkReply(String name, JsonNode messages, int index) {
        JsonNode content = messages.get(index).path("content");
        expect(replies.contains(content), name + "a reply was changed: " + content);
        List<String> asked = new ArrayList<String>();
        for (JsonNode block : content) {
            if (block.path("type").asText().equals("tool_use")) {
                asked.add(block.path("id").asText());
            }
        }
        List<String> answered = new ArrayList<String>();
        JsonNode next = messages.path(index + 1).path("content");
        if (!asked.isEmpty() && next.isArray()) {
            for (JsonNode block : next) {
                expect(block.path("type").asText().equals("tool_result"), name + "text between the answers");
                answered.add(block.path("tool_use_id").asText());
            }
        }
        expect(asked.equals(answered), name + "asked " + asked + ", answered " + answered);
    }

    /** Writes down a problem if a rule is broken. **/
    private void expect(boolean rule, String problem) {
        if (!rule) {
            problems.add(problem);
        }
    }
}
