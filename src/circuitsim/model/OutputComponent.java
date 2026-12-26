/*
    File: OutputComponent.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

/**
 * Base class of the outputs of a circuit: LEDs and number displays. An output has one input pin and no output pins,
 * and shows the value of its pin. The truth table has a column for each of them, and they become the outputs of a
 * block.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public abstract class OutputComponent extends Component {

    private static final long serialVersionUID = 1L;

    /**
     * Creates an output with one input pin of one bit.
     *
     * @param label unique name of the component
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    protected OutputComponent(String label, int x, int y) {
        super(label, x, y, 1, 0);
    }

    /**
     * Returns the value that is shown.
     *
     * @return the value of the input pin
     **/
    public int getNumber() {
        return inputs.get(0).getNumber();
    }

    /**
     * Returns the number of bits of the value.
     *
     * @return 1 for an LED
     **/
    public int getBits() {
        return inputs.get(0).getBits();
    }

    /**
     * Does nothing: an output of the circuit has no output pins to compute; {@link #getNumber()} reads the input pin
     * directly.
     **/
    @Override
    public void computeNext() {
        // there are no output pins: getNumber() reads the input pin directly
    }
}
