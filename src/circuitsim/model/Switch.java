/*
    File: Switch.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
    2026-12-24    Darian Coman  press has a parameter
*/

package circuitsim.model;

/**
 * A switch: each click changes its value from 0 to 1 or from 1 to 0, and it keeps that value
 * until the next click.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Switch extends InputComponent {

    private static final long serialVersionUID = 1L;

    /**
     * Creates a switch with the value 0.
     *
     * @param label unique name of the switch
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public Switch(String label, int x, int y) {
        super(label, x, y);
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.SWITCH
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.SWITCH;
    }

    /**
     * Changes the value of the switch: 0 becomes 1 and 1 becomes 0.
     *
     * @param bit always 0
     **/
    @Override
    public void press(int bit) {
        this.setValue(!this.getValue());
    }

    /**
     * Does nothing: a switch keeps its value when the mouse button is released.
     **/
    @Override
    public void release() {
        // a switch keeps its value when the mouse button is released
    }
}
