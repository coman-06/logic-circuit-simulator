/*
    File: BuildFormulasTool.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import circuitsim.exceptions.CircuitException;
import circuitsim.logic.CircuitBuilder;
import circuitsim.logic.Expression;
import circuitsim.logic.FormulaParser;
import circuitsim.logic.Minimizer;

/**
 * Replaces the circuit with one built from formulas.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class BuildFormulasTool implements Tool {

    /**
     * Returns the name by which Claude asks for the tool.
     *
     * @return the name
     **/
    @Override
    public String getName() {
        return "build_from_formulas";
    }

    /**
     * Returns the explanation for Claude.
     *
     * @return the description
     **/
    @Override
    public String getDescription() {
        return "Replaces the whole circuit with one built from formulas: a switch for every variable, an LED for every "
                + "formula and the gates between them. The easiest way to build a circuit without memory. The kinds "
                + "of gates cannot be chosen, so for a circuit with only NAND gates use write_circuit.";
    }

    /**
     * Returns what the tool needs to know.
     *
     * @return the parameters
     **/
    @Override
    public List<ToolParameter> getParameters() {
        return Arrays.asList(
                new ToolParameter("formulas", ToolParameter.Kind.TEXT, true,
                        "One or more formulas separated by ; for example SUM = A ^ B; CARRY = A & B. The operators "
                        + "are ! (NOT), & (AND), ^ (XOR) and | (OR), in this order of priority, and brackets. A name "
                        + "defined by an earlier formula can be used in the next ones."),
                new ToolParameter("simplify", ToolParameter.Kind.FLAG, false,
                        "true to look for shorter formulas first (default), false to build them exactly as written"));
    }

    /**
     * Returns what the user sees while the tool works.
     *
     * @return a few words
     **/
    @Override
    public String getProgressText() {
        return "Building a circuit from formulas";
    }

    /**
     * Builds the circuit of the formulas.
     *
     * @param workspace the circuit the assistant works on
     * @param input     the values of the parameters
     * @return the description of the new circuit
     * @throws CircuitException if it is not possible; the message explains why
     **/
    @Override
    public String run(Workspace workspace, ToolInput input) throws CircuitException {
        Map<String, Expression> formulas = new FormulaParser().parse(input.getText("formulas"));
        if (input.getFlag("simplify", true)) {
            Map<String, Expression> simple = new LinkedHashMap<String, Expression>();
            for (String name : formulas.keySet()) {
                simple.put(name, new Minimizer().simplify(formulas.get(name)));
            }
            formulas = simple;
        }
        workspace.replace(new CircuitBuilder().build(formulas));
        return new CircuitReport(workspace.getCircuit()).describe();
    }
}
