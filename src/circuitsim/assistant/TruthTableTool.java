/*
    File: TruthTableTool.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Number inputs
*/

package circuitsim.assistant;

import java.util.Collections;
import java.util.List;

import circuitsim.exceptions.CircuitException;

/**
 * Calculates the truth table of the circuit.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class TruthTableTool implements Tool {

    /**
     * Returns the name by which Claude asks for the tool.
     *
     * @return the name
     **/
    @Override
    public String getName() {
        return "get_truth_table";
    }

    /**
     * Returns the explanation for Claude.
     *
     * @return the description
     **/
    @Override
    public String getDescription() {
        return "Simulates the circuit for every combination of its switches, buttons and number inputs and returns "
                + "the values of the LEDs and number displays. It works for up to 8 input bits and without a clock. "
                + "The columns are in alphabetical order. The tools that change the circuit already return this "
                + "table when it has at most 16 rows.";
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
        return "Calculating the truth table";
    }

    /**
     * Calculates the table.
     *
     * @param workspace the circuit the assistant works on
     * @param input     the values of the parameters
     * @return the table as text
     * @throws CircuitException if it is not possible; the message explains why
     **/
    @Override
    public String run(Workspace workspace, ToolInput input) throws CircuitException {
        return new CircuitReport(workspace.getCircuit()).writeTable();
    }
}
