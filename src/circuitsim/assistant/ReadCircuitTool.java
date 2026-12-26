/*
    File: ReadCircuitTool.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

import java.util.Collections;
import java.util.List;

/**
 * Gives the circuit as text.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ReadCircuitTool implements Tool {

    /**
     * Returns the name by which Claude asks for the tool.
     *
     * @return the name
     **/
    @Override
    public String getName() {
        return "read_circuit";
    }

    /**
     * Returns the explanation for Claude.
     *
     * @return the description
     **/
    @Override
    public String getDescription() {
        return "Returns the circuit as it is now, in the circuit format, with the inputs that have no wire. The "
                + "circuit at the start of a question is already in the message of the user, so this is needed only "
                + "after changes, when you are not sure what the circuit looks like.";
    }

    /**
     * Returns what the tool needs to know.
     *
     * @return the parameters
     **/
    @Override
    public List<ToolParameter> getParameters() {
        return Collections.emptyList();
    }

    /**
     * Returns what the user sees while the tool works.
     *
     * @return a few words
     **/
    @Override
    public String getProgressText() {
        return "Reading the circuit";
    }

    /**
     * Writes the circuit as text.
     *
     * @param workspace the circuit the assistant works on
     * @param input     the values of the parameters
     * @return the lines of the circuit and its problems
     **/
    @Override
    public String run(Workspace workspace, ToolInput input) {
        CircuitReport report = new CircuitReport(workspace.getCircuit());
        List<String> free = report.findFreeInputs();
        return workspace.getText() + "The circuit has " + report.countParts() + "."
                + (free.isEmpty() ? "" : "\nThese inputs have no wire and read 0: " + String.join(", ", free) + ".");
    }
}
