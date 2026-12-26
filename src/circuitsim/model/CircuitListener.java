/*
    File: CircuitListener.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
*/

package circuitsim.model;

/**
 * An object that wants to know when a circuit changes (the observer pattern).
 * <p>
 * The main window implements it to redraw the board after every change. Thanks to this interface
 * the {@link Circuit} can notify the window without depending on any GUI class.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public interface CircuitListener {

    /**
     * Called after a component or a wire was added, removed or renamed.
     *
     * @param circuit the circuit that changed
     **/
    void circuitChanged(Circuit circuit);
}
