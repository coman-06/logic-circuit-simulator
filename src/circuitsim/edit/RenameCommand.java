/*
    File: RenameCommand.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.edit;

import circuitsim.exceptions.InvalidValueException;
import circuitsim.model.Circuit;
import circuitsim.model.Component;

/**
 * Changes the label of a component.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class RenameCommand implements Command {

    /** The circuit that is changed. **/
    private final Circuit circuit;

    /** The component that is renamed. **/
    private final Component component;

    /** Its label before. **/
    private final String oldLabel;

    /** Its label after. **/
    private final String newLabel;

    /**
     * Prepares the command.
     *
     * @param circuit   the circuit to change
     * @param component the component to rename
     * @param newLabel  its new label
     **/
    public RenameCommand(Circuit circuit, Component component, String newLabel) {
        this.circuit = circuit;
        this.component = component;
        this.oldLabel = component.getLabel();
        this.newLabel = newLabel;
    }

    /**
     * Gives the component its new label.
     *
     * @throws InvalidValueException if the label is not allowed
     **/
    @Override
    public void execute() throws InvalidValueException {
        circuit.renameComponent(component, newLabel);
    }

    /**
     * Gives the component its old label.
     *
     * @throws InvalidValueException never, because the circuit is as the command left it
     **/
    @Override
    public void undo() throws InvalidValueException {
        circuit.renameComponent(component, oldLabel);
    }

    /**
     * Returns the name for the Edit menu.
     *
     * @return the name of this command
     **/
    @Override
    public String getName() {
        return "rename " + oldLabel + " to " + newLabel;
    }
}
