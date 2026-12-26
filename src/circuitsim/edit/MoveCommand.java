/*
    File: MoveCommand.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.edit;

import java.awt.Point;

import circuitsim.model.Circuit;
import circuitsim.model.Component;

/**
 * Moves a component. A whole drag with the mouse is one command.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class MoveCommand implements Command {

    /** The circuit that is changed. **/
    private final Circuit circuit;

    /** The component that moves. **/
    private final Component component;

    /** Where it was. **/
    private final Point oldPosition;

    /** Where it goes. **/
    private final Point newPosition;

    /**
     * Prepares the command.
     *
     * @param circuit     the circuit to change
     * @param component   the component that moves
     * @param oldPosition where it was before the drag
     * @param newPosition where it goes
     **/
    public MoveCommand(Circuit circuit, Component component, Point oldPosition, Point newPosition) {
        this.circuit = circuit;
        this.component = component;
        this.oldPosition = oldPosition;
        this.newPosition = newPosition;
    }

    /**
     * Moves the component to its new place.
     **/
    @Override
    public void execute() {
        circuit.moveComponent(component, newPosition.x, newPosition.y);
    }

    /**
     * Moves the component back.
     **/
    @Override
    public void undo() {
        circuit.moveComponent(component, oldPosition.x, oldPosition.y);
    }

    /**
     * Returns the name for the Edit menu.
     *
     * @return the name of this command
     **/
    @Override
    public String getName() {
        return "move " + component.getLabel();
    }
}
