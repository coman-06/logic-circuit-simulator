/*
    File: Led.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
    2026-12-24    Darian Coman  Has the parent OutputComponent
*/

package circuitsim.model;

/**
 * An LED: an output of the circuit with one input pin and no output pins. It is lit when its
 * input is 1.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Led extends OutputComponent {

    private static final long serialVersionUID = 1L;

    /**
     * Creates an LED with one input and no outputs.
     *
     * @param label unique name of the LED
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public Led(String label, int x, int y) {
        super(label, x, y);
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.LED
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.LED;
    }

    /**
     * Tells whether the LED is lit.
     *
     * @return true if the input pin is 1
     **/
    public boolean isLit() {
        return inputs.get(0).getValue();
    }
}
