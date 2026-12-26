/*
    File: WriteCircuitTool.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

import java.util.Collections;
import java.util.List;

import circuitsim.exceptions.CircuitException;

/**
 * Replaces the circuit with one written as text.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class WriteCircuitTool implements Tool {

    /**
     * Returns the name by which Claude asks for the tool.
     *
     * @return the name
     **/
    @Override
    public String getName() {
        return "write_circuit";
    }

    /**
     * Returns the explanation for Claude.
     *
     * @return the description
     **/
    @Override
    public String getDescription() {
        return "Replaces the whole circuit with a new one, written in the circuit format. The program arranges it on "
                + "the board, so write 0 0 for every position. If a line has a mistake, nothing changes and the "
                + "answer names the line. Use it for new circuits; for formulas build_from_formulas is easier, and "
                + "for small corrections change_circuit.";
    }

    /**
     * Returns what the tool needs to know.
     *
     * @return the parameters
     **/
    @Override
    public List<ToolParameter> getParameters() {
        return Collections.singletonList(new ToolParameter("circuit", ToolParameter.Kind.TEXT, true,
                "All the lines of the new circuit, separated by new lines"));
    }

    /**
     * Returns what the user sees while the tool works.
     *
     * @return a few words
     **/
    @Override
    public String getProgressText() {
        return "Building a circuit";
    }

    /**
     * Reads the new circuit.
     *
     * @param workspace the circuit the assistant works on
     * @param input     the values of the parameters
     * @return the description of the new circuit
     * @throws CircuitException if it is not possible; the message explains why
     **/
    @Override
    public String run(Workspace workspace, ToolInput input) throws CircuitException {
        workspace.write(input.getText("circuit"));
        return new CircuitReport(workspace.getCircuit()).describe();
    }
}
