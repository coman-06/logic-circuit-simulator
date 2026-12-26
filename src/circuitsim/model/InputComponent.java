/*
    File: InputComponent.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
    2026-12-24    Darian Coman  The value can have several bits
*/

package circuitsim.model;

import java.io.IOException;
import java.io.ObjectInputStream;

/**
 * Base class of the inputs the user controls: switches, push buttons and number inputs.
 * <p>
 * An input component has no input pins and one output pin. It keeps a value set by the user and
 * puts it on its output at every tick. The truth table generator also sets this value directly to
 * try every combination of inputs. How the value reacts to the mouse is decided by each subclass
 * in {@link #press(int)} and {@link #release()}.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public abstract class InputComponent extends Component implements Interactive {

    private static final long serialVersionUID = 1L;

    /** The value chosen by the user: 0 or 1, or a larger number if the output has several bits. **/
    private int number;

    /** The value in a session saved before version 3.0. Not used for anything else. **/
    private boolean value;

    /**
     * Creates an input component with no inputs, one output and the value 0.
     *
     * @param label unique name of the component
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    protected InputComponent(String label, int x, int y) {
        super(label, x, y, 0, 1);
    }

    /**
     * Returns the number of bits of the value.
     *
     * @return 1 for a switch or a push button
     **/
    public int getBits() {
        return outputs.get(0).getBits();
    }

    /**
     * Returns the value chosen by the user, for an input with one bit.
     *
     * @return true for 1, false for 0
     **/
    public boolean getValue() {
        return this.number != 0;
    }

    /**
     * Sets the value of an input with one bit. The output pin follows at the next tick.
     *
     * @param value true for 1, false for 0
     **/
    public void setValue(boolean value) {
        setNumber(value ? 1 : 0);
    }

    /**
     * Returns the value chosen by the user as a whole number.
     *
     * @return the number
     **/
    public int getNumber() {
        return this.number;
    }

    /**
     * Sets the value as a whole number. Only the bits that the output has are kept.
     *
     * @param number the new value
     **/
    public void setNumber(int number) {
        this.number = number & ((1 << getBits()) - 1);
    }

    /**
     * Prepares the current value as the next value of the output pin.
     **/
    @Override
    public void computeNext() {
        setNextOutput(0, number);
    }

    /**
     * Reads the input from a session file. In the files from before version 3.0 the value is true or false.
     *
     * @param in the stream to read from
     * @throws IOException            if reading fails
     * @throws ClassNotFoundException if the file contains an unknown class
     **/
    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        if (value) {
            number = 1;
            value = false;
        }
    }
}
