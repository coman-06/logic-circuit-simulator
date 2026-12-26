/*
    File: TruthTableGenerator.java

    Date          Author        Changes
    2026-12-23    Darian Coman  Created
    2026-12-24    Darian Coman  Works on a copy of the circuit
    2026-12-24    Darian Coman  Inputs and outputs with several bits
*/

package circuitsim.sim;

import java.util.ArrayList;
import java.util.List;

import circuitsim.exceptions.OscillationException;
import circuitsim.exceptions.TruthTableException;
import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.InputComponent;
import circuitsim.model.OutputComponent;

/**
 * Calculates the truth table of a circuit.
 * <p>
 * The switches, push buttons and number inputs are the inputs, the LEDs and number displays are the outputs, both
 * sorted by label. Every combination
 * of the inputs is tried on a copy of the circuit, so nothing changes on the board.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class TruthTableGenerator {

    /** The largest number of input bits: 8 bits already give 256 rows. **/
    public static final int MAX_INPUTS = 8;

    /**
     * Calculates the truth table of a circuit.
     *
     * @param original the circuit; it is not changed
     * @return the finished table
     * @throws TruthTableException if the circuit has a clock, no inputs, no outputs or too many inputs
     **/
    public TruthTable generate(Circuit original) throws TruthTableException {
        Circuit circuit = original.copy();
        List<InputComponent> inputs = new ArrayList<InputComponent>();
        List<OutputComponent> outputs = new ArrayList<OutputComponent>();
        for (Component component : circuit.getComponents()) {
            if (component instanceof InputComponent) {
                inputs.add((InputComponent) component);
            } else if (component instanceof OutputComponent) {
                outputs.add((OutputComponent) component);
            }
        }
        inputs.sort((a, b) -> a.getLabel().compareTo(b.getLabel()));
        outputs.sort((a, b) -> a.getLabel().compareTo(b.getLabel()));
        checkLimits(inputs, outputs, circuit);

        List<Integer> bits = new ArrayList<Integer>();
        List<String> inputNames = new ArrayList<String>();
        for (InputComponent input : inputs) {
            inputNames.add(input.getLabel());
            bits.add(input.getBits());
        }
        List<String> outputNames = new ArrayList<String>();
        for (OutputComponent output : outputs) {
            outputNames.add(output.getLabel());
            bits.add(output.getBits());
        }
        TruthTable table = new TruthTable(inputNames, outputNames, bits, circuit.hasMemory());
        fillRows(table, inputs, outputs, new Simulator(circuit));
        return table;
    }

    /**
     * Refuses the circuits that have no truth table or one that is too big.
     *
     * @param inputs  the inputs of the circuit
     * @param outputs the outputs of the circuit
     * @param circuit the circuit
     * @throws TruthTableException if a limit is broken; its message says which one
     **/
    private void checkLimits(List<InputComponent> inputs, List<OutputComponent> outputs, Circuit circuit)
            throws TruthTableException {
        if (circuit.hasClock()) {
            throw new TruthTableException("A circuit with a clock has no truth table. Remove the clock first.");
        }
        if (inputs.isEmpty()) {
            throw new TruthTableException("The circuit has no inputs. Add a switch, a push button or a number input.");
        } else if (outputs.isEmpty()) {
            throw new TruthTableException("The circuit has no outputs. Add an LED or a number display.");
        } else if (countBits(inputs) > MAX_INPUTS) {
            throw new TruthTableException("A truth table can have at most " + MAX_INPUTS
                    + " inputs. An input with several bits counts once for each bit.");
        }
    }

    /**
     * Adds one row for every combination of the inputs. The row number, written in binary, is the combination:
     * the first input is its most significant bit. If the circuit oscillates for a combination, only that row is
     * marked as unstable.
     *
     * @param table     the table to fill
     * @param inputs    the inputs of the circuit
     * @param outputs   the outputs of the circuit
     * @param simulator the simulator that runs the circuit
     **/
    private void fillRows(TruthTable table, List<InputComponent> inputs, List<OutputComponent> outputs,
            Simulator simulator) {
        int n = countBits(inputs);
        int rowCount = 1 << n;                          // 2 to the power n
        for (int i = 0; i < rowCount; i++) {
            int[] values = new int[inputs.size()];
            int remaining = n;                          // the bits of the row number that are not used yet
            for (int k = 0; k < values.length; k++) {
                remaining -= inputs.get(k).getBits();
                inputs.get(k).setNumber(i >> remaining);        // the input keeps only as many bits as it has
                values[k] = inputs.get(k).getNumber();
            }
            int[] results = new int[outputs.size()];
            try {
                simulator.settle();
                for (int j = 0; j < results.length; j++) {
                    results[j] = outputs.get(j).getNumber();
                }
                table.addRow(values, results);
            } catch (OscillationException e) {
                table.addUnstableRow(values);
            }
        }
    }

    /**
     * Adds the bits of all the inputs.
     *
     * @param inputs the inputs of the circuit
     * @return the number of bits
     **/
    private int countBits(List<InputComponent> inputs) {
        int count = 0;
        for (InputComponent input : inputs) {
            count += input.getBits();
        }
        return count;
    }
}
