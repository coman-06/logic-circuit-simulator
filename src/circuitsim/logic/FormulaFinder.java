/*
    File: FormulaFinder.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Refuses numbers with several bits
*/

package circuitsim.logic;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import circuitsim.exceptions.TruthTableException;
import circuitsim.model.Circuit;
import circuitsim.sim.TruthTable;
import circuitsim.sim.TruthTableGenerator;

/**
 * Finds the formulas of a circuit: one for each LED, with the switches and buttons as variables.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class FormulaFinder {

    /**
     * Finds the simplified formulas of a circuit.
     *
     * @param circuit the circuit; it is not changed
     * @return the formula of each LED, by its label
     * @throws TruthTableException if the circuit has no truth table, a memory, or a label that cannot be in a formula
     **/
    public Map<String, Expression> find(Circuit circuit) throws TruthTableException {
        TruthTable table = new TruthTableGenerator().generate(circuit);
        if (table.dependsOnState()) {
            throw new TruthTableException("A circuit with a loop or a flip-flop has no formula, "
                    + "because its outputs also depend on the past.");
        }
        if (table.hasNumbers()) {
            throw new TruthTableException("A formula works only with single bits. Use switches and LEDs instead of "
                    + "number inputs and displays.");
        }
        List<String> columns = table.getColumnNames();
        for (String name : columns) {
            if (FormulaParser.isReserved(name)) {
                throw new TruthTableException("The label " + name + " has another meaning in a formula. "
                        + "Rename the component first.");
            }
        }
        List<String> inputs = columns.subList(0, table.getInputCount());
        Map<String, Expression> formulas = new LinkedHashMap<String, Expression>();
        for (int column = inputs.size(); column < columns.size(); column++) {
            boolean[] results = new boolean[table.getRowCount()];
            for (int row = 0; row < results.length; row++) {
                results[row] = table.getValue(row, column).equals("1");
            }
            formulas.put(columns.get(column), new Minimizer().minimize(inputs, results));
        }
        return formulas;
    }
}
