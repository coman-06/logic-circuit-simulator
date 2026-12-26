/*
    File: DisconnectCommand.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.edit;

import circuitsim.exceptions.InvalidConnectionException;
import circuitsim.model.Circuit;
import circuitsim.model.Wire;

/**
 * Deletes a wire.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class DisconnectCommand implements Command {

    /** The circuit that is changed. **/
    private final Circuit circuit;

    /** The ends of the wire. **/
    private final Connection connection;

    /**
     * Prepares the command.
     *
     * @param circuit the circuit to change
     * @param wire    the wire to delete
     **/
    public DisconnectCommand(Circuit circuit, Wire wire) {
        this.circuit = circuit;
        this.connection = new Connection(wire);
    }

    /**
     * Removes the wire.
     **/
    @Override
    public void execute() {
        connection.disconnect(circuit);
    }

    /**
     * Draws the wire again.
     *
     * @throws InvalidConnectionException never, because the circuit is as the command left it
     **/
    @Override
    public void undo() throws InvalidConnectionException {
        connection.connect(circuit);
    }

    /**
     * Returns the name for the Edit menu.
     *
     * @return the name of this command
     **/
    @Override
    public String getName() {
        return "delete wire " + connection;
    }
}
