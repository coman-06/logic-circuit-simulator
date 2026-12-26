/*
    File: PushButton.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
    2026-12-24    Darian Coman  press has a parameter
*/

package circuitsim.model;

/**
 * A push button: its value is 1 only while the mouse button is held down on it, otherwise 0.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class PushButton extends InputComponent {

    private static final long serialVersionUID = 1L;

    /**
     * Creates a push button that is not pressed (value 0).
     *
     * @param label unique name of the button
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public PushButton(String label, int x, int y) {
        super(label, x, y);
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.PUSH_BUTTON
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.PUSH_BUTTON;
    }

    /**
     * The button is held down: its value becomes 1.
     *
     * @param bit always 0
     **/
    @Override
    public void press(int bit) {
        this.setValue(true);
    }

    /**
     * The button is let go: its value becomes 0.
     **/
    @Override
    public void release() {
        this.setValue(false);
    }

    /**
     * Resets the pins and also releases the button, so that it does not stay pressed after a reset.
     **/
    @Override
    public void reset() {
        super.reset();
        this.setValue(false);
    }
}
