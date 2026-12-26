/*
    File: SevenSegmentDisplay.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

/**
 * A display that shows one digit. Its four inputs are the bits of a binary number, worth 8, 4, 2 and 1 from top to
 * bottom; 10 to 15 are shown as the letters A to F.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class SevenSegmentDisplay extends Component {

    private static final long serialVersionUID = 1L;

    /**
     * Creates a display with four inputs and no outputs.
     *
     * @param label unique name of the display
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public SevenSegmentDisplay(String label, int x, int y) {
        super(label, x, y, 4, 0);
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.DISPLAY
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.DISPLAY;
    }

    /**
     * Returns the number at the inputs.
     *
     * @return the number, from 0 to 15
     **/
    public int getDigit() {
        int digit = 0;
        for (Pin input : inputs) {
            digit = 2 * digit + (input.getValue() ? 1 : 0);
        }
        return digit;
    }

    /**
     * Does nothing.
     **/
    @Override
    public void computeNext() {
        // a display has no outputs: getDigit() reads the input pins directly
    }
}
