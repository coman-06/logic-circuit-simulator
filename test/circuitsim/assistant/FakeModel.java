/*
    File: FakeModel.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import circuitsim.exceptions.AssistantException;

/**
 * A model with prepared replies, for the tests. It also remembers everything it was sent.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class FakeModel implements AssistantModel {

    /** The instructions of the last conversation. **/
    private String instructions;

    /** The names of the tools of the last conversation. **/
    private final List<String> toolNames = new ArrayList<String>();

    /** What was sent; a message of the user is a String, the answers of the tools are a List. **/
    private final List<Object> sent = new ArrayList<Object>();

    /** The prepared replies: a ModelReply, an AssistantException, or a Runnable that is run before the next reply. **/
    private final LinkedList<Object> prepared = new LinkedList<Object>();

    /** The conversation, one entry for each message and each reply. **/
    private final List<Object> conversation = new ArrayList<Object>();

    /** How many times the waiting was cancelled. **/
    private int cancelled;

    /**
     * Prepares the next replies.
     *
     * @param replies ModelReply, AssistantException or Runnable objects
     * @return this model
     **/
    public FakeModel prepare(Object... replies) {
        prepared.addAll(Arrays.asList(replies));
        return this;
    }

    /**
     * Makes a final answer.
     *
     * @param text the answer
     * @return the reply
     **/
    public static ModelReply says(String text) {
        return stops(text, ModelReply.Reason.FINISHED);
    }

    /**
     * Makes a reply that ends for a certain reason.
     *
     * @param text   the text
     * @param reason the reason
     * @param calls  the requests for tools
     * @return the reply
     **/
    public static ModelReply stops(String text, ModelReply.Reason reason, ToolCall... calls) {
        return new ModelReply(text, Arrays.asList(calls), reason, 100, 0.01);
    }

    /**
     * Makes a reply that asks for tools.
     *
     * @param calls the requests
     * @return the reply
     **/
    public static ModelReply uses(ToolCall... calls) {
        return stops("", ModelReply.Reason.TOOLS, calls);
    }

    /**
     * Makes a request for a tool.
     *
     * @param id    the number of the request
     * @param name  the name of the tool
     * @param input names followed by values; a list of texts is written as String[]
     * @return the request
     **/
    public static ToolCall call(String id, String name, Object... input) {
        Map<String, Object> values = new HashMap<String, Object>();
        for (int i = 0; i < input.length; i += 2) {
            Object value = input[i + 1];
            values.put((String) input[i], value instanceof String[] ? Arrays.asList((String[]) value) : value);
        }
        return new ToolCall(id, name, values);
    }

    @Override
    public void start(String text, List<Tool> tools) {
        instructions = text;
        toolNames.clear();
        for (Tool tool : tools) {
            toolNames.add(tool.getName());
        }
        conversation.clear();
    }

    @Override
    public ModelReply ask(String message, AssistantListener listener) throws AssistantException {
        return reply(message, listener);
    }

    @Override
    public ModelReply answer(List<ToolResult> results, AssistantListener listener) throws AssistantException {
        return reply(results, listener);
    }

    /** Remembers what was sent and gives the next prepared reply. **/
    private ModelReply reply(Object message, AssistantListener listener) throws AssistantException {
        sent.add(message);
        conversation.add(message);
        while (prepared.peek() instanceof Runnable) {
            ((Runnable) prepared.remove()).run();
        }
        Object next = prepared.remove();
        if (next instanceof AssistantException) {
            throw (AssistantException) next;
        }
        ModelReply reply = (ModelReply) next;
        conversation.add(reply);
        if (!reply.getText().isEmpty()) {
            listener.textReceived(reply.getText());
        }
        return reply;
    }

    @Override
    public int getLength() {
        return conversation.size();
    }

    @Override
    public void shorten(int length) {
        conversation.subList(length, conversation.size()).clear();
    }

    @Override
    public void cancel() {
        cancelled++;
    }

    /**
     * Returns the instructions of the conversation.
     *
     * @return the text
     **/
    public String getInstructions() {
        return instructions;
    }

    /**
     * Returns the names of the tools.
     *
     * @return the names
     **/
    public List<String> getToolNames() {
        return toolNames;
    }

    /**
     * Returns everything that was sent.
     *
     * @return String and List objects
     **/
    public List<Object> getSent() {
        return sent;
    }

    /**
     * Returns the answers of the tools in one of the messages.
     *
     * @param index the number of the message
     * @return the answers
     **/
    @SuppressWarnings("unchecked")
    public List<ToolResult> getResults(int index) {
        return (List<ToolResult>) sent.get(index);
    }

    /**
     * Returns how many times the waiting was cancelled.
     *
     * @return the number
     **/
    public int getCancelled() {
        return cancelled;
    }
}
