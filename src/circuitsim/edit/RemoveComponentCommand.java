/*
    File: RemoveComponentCommand.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.edit;

import java.util.ArrayList;
import java.util.List;

import circuitsim.exceptions.CircuitException;
import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.Wire;

/**
 * Deletes a component, together with its wires.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class RemoveComponentCommand implements Command {

    /** The circuit that is changed. **/
    private final Circuit circuit;

    /** The component to delete. **/
    private final Component component;

    /** The wires that disappeared with it. **/
    private final List<Connection> connections = new ArrayList<Connection>();

    /**
     * Prepares the command.
     *
     * @param circuit   the circuit to change
     * @param component the component to delete
     **/
    public RemoveComponentCommand(Circuit circuit, Component component) {
        this.circuit = circuit;
        this.component = component;
    }

    /**
     * Remembers the wires of the component, then removes it.
     **/
    @Override
    public void execute() {
        connections.clear();
        for (Wire wire : circuit.getWires()) {
            if (wire.isAttachedTo(component)) {
                connections.add(new Connection(wire));
            }
        }
        circuit.removeComponent(component);
    }

    /**
     * Puts back the component, then its wires.
     *
     * @throws CircuitException never, because the circuit is as the command left it
     **/
    @Override
    public void undo() throws CircuitException {
        circuit.addComponent(component);
        for (Connection connection : connections) {
            connection.connect(circuit);
        }
    }

    /**
     * Returns the name for the Edit menu.
     *
     * @return the name of this command
     **/
    @Override
    public String getName() {
        return "delete " + component.getLabel();
    }
}
