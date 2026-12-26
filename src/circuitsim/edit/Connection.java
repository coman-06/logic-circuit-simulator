/*
    File: Connection.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.edit;

import circuitsim.exceptions.InvalidConnectionException;
import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.Pin;
import circuitsim.model.PinType;
import circuitsim.model.Wire;

/**
 * Where a wire is: the two components and the positions of the two pins. The commands remember this and not the
 * wire or the pins, because a wire that comes back after an undo is a new object, and so are the pins of a gate whose
 * number of inputs was changed.
 *
 * @author Darian Coman
 * @version 3.0
 **/
class Connection {

    /** The component where the wire starts. **/
    private final Component from;

    /** The position of the output pin. **/
    private final int outputIndex;

    /** The component where the wire ends. **/
    private final Component to;

    /** The position of the input pin. **/
    private final int inputIndex;

    /**
     * Remembers a connection between two pins, given in any order.
     *
     * @param a one pin
     * @param b the other pin
     * @throws InvalidConnectionException if both pins are inputs or both are outputs
     **/
    Connection(Pin a, Pin b) throws InvalidConnectionException {
        if (a.getType() == b.getType()) {
            throw new InvalidConnectionException("A wire must go from an output to an input.");
        }
        Pin output = (a.getType() == PinType.OUTPUT) ? a : b;
        Pin input = (output == a) ? b : a;
        from = output.getOwner();
        outputIndex = output.getIndex();
        to = input.getOwner();
        inputIndex = input.getIndex();
    }

    /**
     * Remembers where an existing wire is.
     *
     * @param wire the wire
     **/
    Connection(Wire wire) {
        from = wire.getFrom().getOwner();
        outputIndex = wire.getFrom().getIndex();
        to = wire.getTo().getOwner();
        inputIndex = wire.getTo().getIndex();
    }

    /**
     * Draws the wire.
     *
     * @param circuit the circuit of the two components
     * @throws InvalidConnectionException if the circuit refuses the wire
     **/
    void connect(Circuit circuit) throws InvalidConnectionException {
        circuit.connect(from.getOutputs().get(outputIndex), to.getInputs().get(inputIndex));
    }

    /**
     * Removes the wire.
     *
     * @param circuit the circuit of the two components
     **/
    void disconnect(Circuit circuit) {
        circuit.disconnect(to.getInputs().get(inputIndex).getWire());
    }

    /**
     * Shows the connection like a wire, for example "S1.out0 -> g1.in0".
     *
     * @return the names of the two pins
     **/
    @Override
    public String toString() {
        return from.getOutputs().get(outputIndex).getName() + " -> " + to.getLabel() + ".in" + inputIndex;
    }
}
