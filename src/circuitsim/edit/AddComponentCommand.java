/*
    File: AddComponentCommand.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.edit;

import circuitsim.exceptions.InvalidValueException;
import circuitsim.model.Circuit;
import circuitsim.model.Component;

/**
 * Adds a component to the circuit.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class AddComponentCommand implements Command {

    /** The circuit that is changed. **/
    private final Circuit circuit;

    /** The new component. **/
    private final Component component;

    /**
     * Prepares the command.
     *
     * @param circuit   the circuit to change
     * @param component the new component
     **/
    public AddComponentCommand(Circuit circuit, Component component) {
        this.circuit = circuit;
        this.component = component;
    }

    /**
     * Adds the component.
     *
     * @throws InvalidValueException if the label is not allowed
     **/
    @Override
    public void execute() throws InvalidValueException {
        circuit.addComponent(component);
    }

    /**
     * Removes the component again.
     **/
    @Override
    public void undo() {
        circuit.removeComponent(component);
    }

    /**
     * Returns the name for the Edit menu.
     *
     * @return the name of this command
     **/
    @Override
    public String getName() {
        return "add " + component.getLabel();
    }
}
