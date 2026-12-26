/*
    File: ModelReply.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One reply of the model: some text, some requests for tools, and the reason why it stopped there.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ModelReply {

    /**
     * Why the model stopped.
     *
     * @author Darian Coman
     * @version 3.0
     **/
    public enum Reason {
        /** The answer is complete. **/
        FINISHED,
        /** It waits for the answers of the tools. **/
        TOOLS,
        /** It made a pause and can continue by itself. **/
        PAUSED,
        /** The answer is longer than allowed, so its end is missing. **/
        TOO_LONG,
        /** The whole conversation is longer than allowed. **/
        CONVERSATION_FULL,
        /** It does not want to answer. **/
        REFUSED,
        /** A reason that this program does not know. **/
        OTHER
    }

    /** The text of the reply; it can be empty. **/
    private final String text;

    /** The requests for tools. **/
    private final List<ToolCall> calls;

    /** Why the model stopped. **/
    private final Reason reason;

    /** The number of tokens (pieces of words) that were read and written. **/
    private final long tokens;

    /** The approximate price, in dollars. **/
    private final double cost;

    /**
     * Creates a reply.
     *
     * @param text   the text; it can be empty
     * @param calls  the requests for tools
     * @param reason why the model stopped
     * @param tokens the number of tokens that were read and written
     * @param cost   the approximate price, in dollars
     **/
    public ModelReply(String text, List<ToolCall> calls, Reason reason, long tokens, double cost) {
        this.text = text;
        this.calls = Collections.unmodifiableList(new ArrayList<ToolCall>(calls));
        this.reason = reason;
        this.tokens = tokens;
        this.cost = cost;
    }

    /**
     * Returns the text.
     *
     * @return the text, or an empty one
     **/
    public String getText() {
        return text;
    }

    /**
     * Returns the requests for tools, in the order in which they were made.
     *
     * @return the requests
     **/
    public List<ToolCall> getCalls() {
        return calls;
    }

    /**
     * Returns why the model stopped.
     *
     * @return the reason
     **/
    public Reason getReason() {
        return reason;
    }

    /**
     * Returns how much was read and written.
     *
     * @return the number of tokens
     **/
    public long getTokens() {
        return tokens;
    }

    /**
     * Returns the approximate price.
     *
     * @return the price in dollars
     **/
    public double getCost() {
        return cost;
    }
}
