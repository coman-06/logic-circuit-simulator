/*
    File: DataCommand.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.edit;

import circuitsim.exceptions.InvalidValueException;
import circuitsim.model.Circuit;
import circuitsim.model.Component;

/**
 * Changes the contents of a ROM.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class DataCommand implements Command {

    /** The circuit that is changed. **/
    private final Circuit circuit;

    /** The ROM. **/
    private final Component component;

    /** The words before the change. **/
    private final String oldData;

    /** The words after the change. **/
    private final String newData;

    /**
     * Creates the command.
     *
     * @param circuit   the circuit to change
     * @param component a ROM of the circuit
     * @param newData   the new words, in hexadecimal, separated by commas or spaces
     **/
    public DataCommand(Circuit circuit, Component component, String newData) {
        this.circuit = circuit;
        this.component = component;
        this.oldData = component.getData();
        this.newData = newData;
    }

    /**
     * Writes the new words.
     *
     * @throws InvalidValueException if a word is wrong; then nothing is changed
     **/
    @Override
    public void execute() throws InvalidValueException {
        circuit.changeData(component, newData);
    }

    /**
     * Writes the old words again.
     *
     * @throws InvalidValueException if the size was changed in the meantime without a command
     **/
    @Override
    public void undo() throws InvalidValueException {
        circuit.changeData(component, oldData);
    }

    /**
     * Returns the text for the Edit menu.
     *
     * @return for example "contents of ROM1"
     **/
    @Override
    public String getName() {
        return "contents of " + component.getLabel();
    }
}
