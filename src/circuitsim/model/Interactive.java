/*
    File: Interactive.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
    2026-12-24    Darian Coman  The clicked bit
*/

package circuitsim.model;

/**
 * A component the user can operate with the mouse on the board (a switch or a push button).
 * <p>
 * The board calls {@link #press(int)} when the mouse button goes down on the component and
 * {@link #release()} when it goes up, without needing to know what kind of component it is.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public interface Interactive {

    /**
     * Called when the user presses the mouse button on the component.
     *
     * @param bit the bit that was clicked; always 0 for a component with one bit
     **/
    void press(int bit);

    /**
     * Called when the user releases the mouse button.
     **/
    void release();
}
