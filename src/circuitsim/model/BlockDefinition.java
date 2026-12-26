/*
    File: BlockDefinition.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Every kind of output becomes a pin
*/

package circuitsim.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import circuitsim.exceptions.InvalidValueException;

/**
 * A circuit saved under a name, from which blocks are made. The switches and push buttons of the circuit are the
 * inputs of the block and its LEDs are the outputs, both from top to bottom as they are on the board. A definition
 * never changes: it has its own copy of the circuit.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class BlockDefinition implements Serializable {

    private static final long serialVersionUID = 1L;

    /** The largest number of inputs and of outputs. **/
    public static final int MAX_PINS = 8;

    /** The largest number of components, counting also those inside other blocks. **/
    public static final int MAX_PARTS = 2000;

    /** The name, with the same rules as a label. **/
    private final String name;

    /** The circuit, with all the switches off. **/
    private final Circuit circuit;

    /**
     * Saves a copy of a circuit under a name.
     *
     * @param name    the name of the block
     * @param circuit the circuit; it is not changed
     * @throws InvalidValueException if the name or the circuit cannot be used for a block; its message says why
     **/
    public BlockDefinition(String name, Circuit circuit) throws InvalidValueException {
        if (!Circuit.isValidLabel(name)) {
            throw new InvalidValueException("The name of a block can have only letters, digits and _.");
        }
        int inputCount = findInputs(circuit).size();
        int outputCount = findOutputs(circuit).size();
        if (outputCount == 0) {
            throw new InvalidValueException("A block needs at least one LED or number display, which becomes its "
                    + "output.");
        }
        if (inputCount > MAX_PINS || outputCount > MAX_PINS) {
            throw new InvalidValueException("A block can have at most " + MAX_PINS + " inputs and " + MAX_PINS
                    + " outputs.");
        }
        int parts = 0;
        for (Component component : circuit.getComponents()) {
            parts += component.getPartCount();
        }
        if (parts > MAX_PARTS) {
            throw new InvalidValueException("This circuit is too large for a block.");
        }
        this.name = name;
        this.circuit = circuit.copy();
        for (InputComponent input : findInputs(this.circuit)) {
            input.setNumber(0);
        }
        this.circuit.reset();
    }

    /**
     * Finds the components of a circuit that become the input pins of a block.
     *
     * @param circuit the circuit
     * @return the switches and push buttons, from top to bottom
     **/
    static List<InputComponent> findInputs(Circuit circuit) {
        List<InputComponent> inputs = new ArrayList<InputComponent>();
        for (Component component : circuit.getComponents()) {
            if (component instanceof InputComponent) {
                inputs.add((InputComponent) component);
            }
        }
        Collections.sort(inputs, (a, b) -> compare(a, b));
        return inputs;
    }

    /**
     * Finds the components of a circuit that become the output pins of a block.
     *
     * @param circuit the circuit
     * @return the LEDs and number displays, from top to bottom
     **/
    static List<OutputComponent> findOutputs(Circuit circuit) {
        List<OutputComponent> outputs = new ArrayList<OutputComponent>();
        for (Component component : circuit.getComponents()) {
            if (component instanceof OutputComponent) {
                outputs.add((OutputComponent) component);
            }
        }
        Collections.sort(outputs, (a, b) -> compare(a, b));
        return outputs;
    }

    /**
     * Compares two components by their places on the board.
     *
     * @param a the first component
     * @param b the second component
     * @return a negative number if the first one is higher, or further to the left at the same height
     **/
    private static int compare(Component a, Component b) {
        return a.getY() != b.getY() ? a.getY() - b.getY() : a.getX() - b.getX();
    }

    /**
     * Returns the name of the block.
     *
     * @return the name
     **/
    public String getName() {
        return name;
    }

    /**
     * Returns the saved circuit, which must not be changed. Use {@link #createCircuit()} to get a circuit that can.
     *
     * @return the circuit
     **/
    public Circuit getCircuit() {
        return circuit;
    }

    /**
     * Makes a new copy of the saved circuit.
     *
     * @return the copy
     **/
    public Circuit createCircuit() {
        return circuit.copy();
    }
}
