/*
    File: ConnectCommand.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.edit;

import circuitsim.exceptions.InvalidConnectionException;
import circuitsim.model.Circuit;
import circuitsim.model.Pin;

/**
 * Draws a wire between two pins.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ConnectCommand implements Command {

    /** The circuit that is changed. **/
    private final Circuit circuit;

    /** The ends of the wire. **/
    private final Connection connection;

    /**
     * Prepares the command.
     *
     * @param circuit the circuit to change
     * @param a       one end of the wire
     * @param b       the other end; the order does not matter
     * @throws InvalidConnectionException if both pins are inputs or both are outputs
     **/
    public ConnectCommand(Circuit circuit, Pin a, Pin b) throws InvalidConnectionException {
        this.circuit = circuit;
        this.connection = new Connection(a, b);
    }

    /**
     * Draws the wire.
     *
     * @throws InvalidConnectionException if the circuit refuses the wire
     **/
    @Override
    public void execute() throws InvalidConnectionException {
        connection.connect(circuit);
    }

    /**
     * Removes the wire.
     **/
    @Override
    public void undo() {
        connection.disconnect(circuit);
    }

    /**
     * Returns the name for the Edit menu.
     *
     * @return the name of this command
     **/
    @Override
    public String getName() {
        return "wire " + connection;
    }
}
