/*
    File: CircuitReport.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Pins with several bits; EN reads 1 without a wire
*/

package circuitsim.assistant;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import circuitsim.exceptions.TruthTableException;
import circuitsim.model.BlockDefinition;
import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.Pin;
import circuitsim.model.SubCircuit;
import circuitsim.sim.TruthTable;
import circuitsim.sim.TruthTableGenerator;

/**
 * Describes a circuit in words, for Claude and for the preview. Everything in it is calculated by the program, so it
 * does not depend on what Claude believes.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class CircuitReport {

    /** The largest table that is shown without being asked for. **/
    private static final int SMALL_TABLE = 16;

    /** The circuit that is described. **/
    private final Circuit circuit;

    /**
     * Prepares the description.
     *
     * @param circuit the circuit; it is not changed
     **/
    public CircuitReport(Circuit circuit) {
        this.circuit = circuit;
    }

    /**
     * Describes the circuit after a change: its parts, the problems and a small truth table.
     *
     * @return the text
     **/
    public String describe() {
        StringBuilder text = new StringBuilder("The circuit has " + countParts() + ".");
        List<String> free = findFreeInputs();
        if (!free.isEmpty()) {
            text.append("\nThese inputs have no wire and read 0: ").append(String.join(", ", free)).append(".");
        }
        try {
            TruthTable table = new TruthTableGenerator().generate(circuit);
            if (table.getRowCount() <= SMALL_TABLE) {
                text.append("\n").append(writeTable(table));
            }
        } catch (TruthTableException e) {
            text.append("\nNo truth table: ").append(e.getMessage());
        }
        return text.toString();
    }

    /**
     * Counts the components of each kind.
     *
     * @return for example "2 Switch, 1 AND, 1 LED"
     **/
    public String countParts() {
        Map<String, Integer> counts = new LinkedHashMap<String, Integer>();
        for (Component component : circuit.getComponents()) {
            String kind = component instanceof SubCircuit ? ((SubCircuit) component).getDefinition().getName()
                    : component.getType().getDisplayName();
            counts.merge(kind, 1, Integer::sum);
        }
        List<String> parts = new ArrayList<String>();
        for (String kind : counts.keySet()) {
            parts.add(counts.get(kind) + " " + kind);
        }
        return parts.isEmpty() ? "no components" : String.join(", ", parts);
    }

    /**
     * Finds the inputs that read 0 because they have no wire. EN is not one of them: it reads 1.
     *
     * @return the names of the pins
     **/
    public List<String> findFreeInputs() {
        List<String> names = new ArrayList<String>();
        for (Component component : circuit.getComponents()) {
            for (Pin input : component.getInputs()) {
                if (!input.isConnected() && input.getIdleNumber() == 0) {
                    names.add(input.getName());
                }
            }
        }
        return names;
    }

    /**
     * Calculates and writes the truth table.
     *
     * @return the table, one row on each line
     * @throws TruthTableException if the circuit has no truth table
     **/
    public String writeTable() throws TruthTableException {
        return writeTable(new TruthTableGenerator().generate(circuit));
    }

    /**
     * Writes a truth table.
     *
     * @param table the table
     * @return the names, then one row on each line, with a bar between the inputs and the outputs
     **/
    private String writeTable(TruthTable table) {
        List<String> names = table.getColumnNames();
        int inputs = table.getInputCount();
        StringBuilder text = new StringBuilder("Truth table (inputs | outputs)")
                .append(table.hasNumbers() ? ", with the numbers in hexadecimal" : "").append(":\n");
        text.append(String.join(" ", names.subList(0, inputs))).append(" | ")
                .append(String.join(" ", names.subList(inputs, names.size())));
        for (int row = 0; row < table.getRowCount(); row++) {
            text.append("\n");
            for (int column = 0; column < names.size(); column++) {
                text.append(column == inputs ? "| " : "").append(table.getValue(row, column))
                        .append(column < names.size() - 1 ? " " : "");
            }
        }
        if (table.hasUnstableRow()) {
            text.append("\n").append(TruthTable.UNSTABLE).append(" means that the output never stops changing.");
        }
        if (table.dependsOnState()) {
            text.append("\nThe circuit has a memory: each row also depends on the rows above it. Use simulate to test "
                    + "a sequence.");
        }
        return text.toString();
    }

    /**
     * Describes how a block is used.
     *
     * @param block the block
     * @return its name and the meaning of its pins
     **/
    public static String describeBlock(BlockDefinition block) {
        SubCircuit example = new SubCircuit(block, "x", 0, 0);
        return block.getName() + ": " + listPins(example, example.getInputs()) + "; "
                + listPins(example, example.getOutputs());
    }

    /**
     * Lists all the pins of a component, with their names if they have one.
     *
     * @param component the component
     * @return for example "in0 = D, in1 = CLK, out0 = Q, out1 = NQ" or "in0, in1, out0"
     **/
    public static String listPins(Component component) {
        List<Pin> pins = new ArrayList<Pin>(component.getInputs());
        pins.addAll(component.getOutputs());
        return listPins(component, pins);
    }

    /**
     * Lists some pins of a component.
     *
     * @param component the component
     * @param pins      its inputs or its outputs
     * @return for example "in0 = A, in1 = B"
     **/
    private static String listPins(Component component, List<Pin> pins) {
        List<String> names = new ArrayList<String>();
        for (Pin pin : pins) {
            String name = pin.getName().substring(component.getLabel().length() + 1);
            String meaning = component.getPinLabel(pin);
            String bits = pin.getBits() == 1 ? "" : " (" + pin.getBits() + " bits)";
            names.add((name.equals(meaning) ? name : name + " = " + meaning) + bits);
        }
        return String.join(", ", names);
    }
}
