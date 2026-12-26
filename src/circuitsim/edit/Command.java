/*
    File: Command.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.edit;

import circuitsim.exceptions.CircuitException;

/**
 * One change of a circuit that can be undone (the "command" pattern). An object remembers everything it needs to
 * do the change, to take it back and to do it again.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public interface Command {

    /**
     * Does the change, for the first time or again after an undo.
     *
     * @throws CircuitException if the change is not allowed; the circuit is then as it was before
     **/
    void execute() throws CircuitException;

    /**
     * Takes the change back. It is called only when the circuit is exactly as {@link #execute()} left it.
     *
     * @throws CircuitException never in that situation
     **/
    void undo() throws CircuitException;

    /**
     * Returns a short name for the Edit menu.
     *
     * @return the name, for example "add g1"
     **/
    String getName();
}
