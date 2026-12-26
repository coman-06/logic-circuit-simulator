/*
    File: ToolResult.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

/**
 * The answer of the program to a {@link ToolCall}.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ToolResult {

    /** The number of the request. **/
    private final String callId;

    /** The answer, or the explanation of the error. **/
    private final String text;

    /** Whether the tool could not do its work. **/
    private final boolean error;

    /**
     * Creates an answer.
     *
     * @param callId the number of the request
     * @param text   the answer, or the explanation of the error
     * @param error  true if the tool could not do its work
     **/
    public ToolResult(String callId, String text, boolean error) {
        this.callId = callId;
        this.text = text;
        this.error = error;
    }

    /**
     * Returns the number of the request.
     *
     * @return the number
     **/
    public String getCallId() {
        return callId;
    }

    /**
     * Returns the answer for Claude.
     *
     * @return the text
     **/
    public String getText() {
        return text;
    }

    /**
     * Tells whether the tool could not do its work.
     *
     * @return true for an error
     **/
    public boolean isError() {
        return error;
    }
}
