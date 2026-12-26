/*
    File: Tool.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

import java.util.List;

import circuitsim.exceptions.CircuitException;

/**
 * Something the assistant can ask the program to do, for example to calculate the truth table. The name, the
 * description and the parameters are sent to Claude; the work is done here.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public interface Tool {

    /**
     * Returns the name by which Claude asks for the tool.
     *
     * @return the name, in small letters
     **/
    String getName();

    /**
     * Returns the explanation for Claude: what the tool does and when to use it.
     *
     * @return the description
     **/
    String getDescription();

    /**
     * Returns what the tool needs to know.
     *
     * @return the parameters, possibly none
     **/
    List<ToolParameter> getParameters();

    /**
     * Returns what the user sees while the tool works.
     *
     * @return a few words, for example "Calculating the truth table"
     **/
    String getProgressText();

    /**
     * Does the work.
     *
     * @param workspace the circuit the assistant works on
     * @param input     the values of the parameters
     * @return the answer for Claude
     * @throws CircuitException if it is not possible; the message is sent to Claude, which can correct its request
     **/
    String run(Workspace workspace, ToolInput input) throws CircuitException;
}
