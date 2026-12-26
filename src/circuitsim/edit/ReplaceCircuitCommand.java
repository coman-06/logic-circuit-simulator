/*
    File: ReplaceCircuitCommand.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.edit;

import circuitsim.model.Circuit;

/**
 * Replaces everything on the board with another circuit, in one step. The old components and wires are kept as they
 * are, so the commands before this one can still be undone.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ReplaceCircuitCommand implements Command {

    /** The circuit that is changed. **/
    private final Circuit circuit;

    /** The content that is not on the board now: first the new one, after the command the old one. **/
    private final Circuit other;

    /** The name for the Edit menu. **/
    private final String name;

    /**
     * Prepares the command.
     *
     * @param circuit     the circuit to change
     * @param replacement the new content; this object must not be used anywhere else
     * @param name        the name for the Edit menu
     **/
    public ReplaceCircuitCommand(Circuit circuit, Circuit replacement, String name) {
        this.circuit = circuit;
        this.other = replacement;
        this.name = name;
    }

    /**
     * Puts the new components and wires on the board.
     **/
    @Override
    public void execute() {
        circuit.swapContent(other);
    }

    /**
     * Brings back the old components and wires.
     **/
    @Override
    public void undo() {
        circuit.swapContent(other);
    }

    /**
     * Returns the name for the Edit menu.
     *
     * @return the name of this command
     **/
    @Override
    public String getName() {
        return name;
    }
}
