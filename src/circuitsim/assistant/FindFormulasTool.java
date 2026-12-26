/*
    File: FindFormulasTool.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import circuitsim.exceptions.CircuitException;
import circuitsim.logic.Expression;
import circuitsim.logic.FormulaFinder;

/**
 * Finds the simplified formulas of the circuit.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class FindFormulasTool implements Tool {

    /**
     * Returns the name by which Claude asks for the tool.
     *
     * @return the name
     **/
    @Override
    public String getName() {
        return "get_formulas";
    }

    /**
     * Returns the explanation for Claude.
     *
     * @return the description
     **/
    @Override
    public String getDescription() {
        return "Returns a short formula for every LED, found from the truth table with the Quine-McCluskey method. "
                + "Useful to explain a circuit or to make it smaller. It does not work with loops, flip-flops or "
                + "clocks.";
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
        return "Finding the formulas";
    }

    /**
     * Finds the formulas.
     *
     * @param workspace the circuit the assistant works on
     * @param input     the values of the parameters
     * @return one formula on each line
     * @throws CircuitException if it is not possible; the message explains why
     **/
    @Override
    public String run(Workspace workspace, ToolInput input) throws CircuitException {
        Map<String, Expression> formulas = new FormulaFinder().find(workspace.getCircuit());
        StringBuilder text = new StringBuilder();
        for (String name : formulas.keySet()) {
            text.append(name).append(" = ").append(formulas.get(name)).append("\n");
        }
        return text.toString().trim();
    }
}
