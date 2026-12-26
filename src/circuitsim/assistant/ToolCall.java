/*
    File: ToolCall.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

import java.util.Map;

/**
 * A request of Claude to use a tool.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ToolCall {

    /** The number of the request, given by Claude; the answer must have the same one. **/
    private final String id;

    /** The name of the tool. **/
    private final String name;

    /** The values of the parameters, or null if they were damaged. **/
    private final Map<String, Object> input;

    /**
     * Creates a request.
     *
     * @param id    the number of the request
     * @param name  the name of the tool
     * @param input the values of the parameters, or null if they could not be read
     **/
    public ToolCall(String id, String name, Map<String, Object> input) {
        this.id = id;
        this.name = name;
        this.input = input;
    }

    /**
     * Returns the number of the request.
     *
     * @return the number
     **/
    public String getId() {
        return id;
    }

    /**
     * Returns the name of the tool.
     *
     * @return the name
     **/
    public String getName() {
        return name;
    }

    /**
     * Returns the values of the parameters.
     *
     * @return the values by name, or null if they could not be read
     **/
    public Map<String, Object> getInput() {
        return input;
    }
}
