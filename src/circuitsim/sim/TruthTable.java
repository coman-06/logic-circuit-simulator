/*
    File: TruthTable.java

    Date          Author        Changes
    2026-12-23    Darian Coman  Created
    2026-12-24    Darian Coman  Columns with several bits
*/

package circuitsim.sim;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import circuitsim.model.Pin;

/**
 * The finished truth table of a circuit: the names of the columns and the value of every cell.
 * <p>
 * The inputs come first, then the outputs. A cell is a text, because an output has a value (0, 1 or a number in
 * hexadecimal) or {@link #UNSTABLE}. The table is filled by {@link TruthTableGenerator}.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class TruthTable {

    /** Shown for the outputs of a row for which the circuit oscillates. **/
    public static final String UNSTABLE = "~";

    /** The labels of the inputs, in the order of the columns. **/
    private final List<String> inputNames;

    /** The labels of the outputs, in the order of the columns. **/
    private final List<String> outputNames;

    /** The number of bits of every column. **/
    private final List<Integer> bits;

    /** The rows: one array for each row, with one text for each column. **/
    private final List<String[]> rows = new ArrayList<String[]>();

    /** True if the circuit has a memory, so the results may depend on its previous state. **/
    private final boolean dependsOnState;

    /**
     * Creates a table without rows.
     *
     * @param inputNames     the labels of the inputs
     * @param outputNames    the labels of the outputs; there must be at least one
     * @param bits           the number of bits of every column
     * @param dependsOnState true if the circuit has a feedback loop or a flip-flop
     **/
    public TruthTable(List<String> inputNames, List<String> outputNames, List<Integer> bits,
            boolean dependsOnState) {
        this.inputNames = inputNames;
        this.outputNames = outputNames;
        this.bits = bits;
        this.dependsOnState = dependsOnState;
    }

    /**
     * Returns the titles of the columns.
     *
     * @return a new list with the names of the inputs, followed by the names of the outputs
     **/
    public List<String> getColumnNames() {
        List<String> names = new ArrayList<String>();
        names.addAll(inputNames);
        names.addAll(outputNames);
        return names;
    }

    /**
     * Adds a row to the table.
     *
     * @param inputs  the values of the inputs
     * @param outputs the values of the outputs for these inputs
     **/
    public void addRow(int[] inputs, int[] outputs) {
        String[] row = startRow(inputs);
        for (int i = 0; i < outputs.length; i++) {
            row[inputs.length + i] = Pin.toText(outputs[i], bits.get(inputs.length + i));
        }
        rows.add(row);
    }

    /**
     * Adds a row for which the circuit oscillates. All its outputs are {@link #UNSTABLE}.
     *
     * @param inputs the values of the inputs
     **/
    public void addUnstableRow(int[] inputs) {
        String[] row = startRow(inputs);
        Arrays.fill(row, inputs.length, row.length, UNSTABLE);
        rows.add(row);
    }

    /**
     * Creates a row and writes the values of the inputs in it.
     *
     * @param inputs the values of the inputs
     * @return the row, with empty places for the outputs
     **/
    private String[] startRow(int[] inputs) {
        String[] row = new String[inputNames.size() + outputNames.size()];
        for (int i = 0; i < inputs.length; i++) {
            row[i] = Pin.toText(inputs[i], bits.get(i));
        }
        return row;
    }

    /**
     * Tells whether a column has numbers with several bits.
     *
     * @return true if some values are written in hexadecimal
     **/
    public boolean hasNumbers() {
        return Collections.max(bits) > 1;
    }

    /**
     * Returns the number of inputs, which is also the number of the first output column.
     *
     * @return the number of inputs
     **/
    public int getInputCount() {
        return inputNames.size();
    }

    /**
     * Returns the number of rows.
     *
     * @return the number of rows
     **/
    public int getRowCount() {
        return rows.size();
    }

    /**
     * Returns the text of a cell.
     *
     * @param row    the row, starting from 0
     * @param column the column, starting from 0
     * @return "1", "0" or {@link #UNSTABLE}
     **/
    public String getValue(int row, int column) {
        return rows.get(row)[column];
    }

    /**
     * Tells whether the results may depend on the previous state of the circuit.
     *
     * @return true if the circuit has a feedback loop or a flip-flop
     **/
    public boolean dependsOnState() {
        return dependsOnState;
    }

    /**
     * Tells whether the circuit oscillates for at least one combination of the inputs.
     *
     * @return true if a row is unstable
     **/
    public boolean hasUnstableRow() {
        for (String[] row : rows) {
            if (row[row.length - 1].equals(UNSTABLE)) {
                return true;
            }
        }
        return false;
    }
}
