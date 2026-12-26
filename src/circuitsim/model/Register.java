/*
    File: Register.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Remembers a value with several bits. When the clock goes from 0 to 1, it copies the input D if EN (enable) is 1, or
 * becomes 0 if CLR (clear) is 1. EN counts as 1 while it has no wire.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Register extends ClockedComponent {

    private static final long serialVersionUID = 1L;

    /** The positions of the inputs; the clock comes after them. **/
    private static final int D = 0;
    private static final int EN = 1;
    private static final int CLR = 2;

    /** The names of the inputs, in order. **/
    private static final String[] INPUT_NAMES = {"D", "EN", "CLR", "CLK"};

    /** The names of the outputs, in order. **/
    private static final String[] OUTPUT_NAMES = {"Q"};

    /** The remembered value. **/
    private int stored;

    /**
     * Creates the component with its usual size.
     *
     * @param label unique name of the component
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public Register(String label, int x, int y) {
        super(label, x, y);
        setBits(4);
    }

    /**
     * Gives the pins their number of bits. The value is forgotten.
     *
     * @param bits the number of bits of D and Q
     **/
    private void setBits(int bits) {
        setPins(new int[] {bits, 1, 1, 1}, new int[] {bits});
        inputs.get(EN).setIdleNumber(1);
        stored = 0;
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.REGISTER
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.REGISTER;
    }

    /**
     * Returns the text at the top of the box.
     *
     * @return the title
     **/
    @Override
    public String getTitle() {
        return "REGISTER";
    }

    /**
     * Returns the name of a pin.
     *
     * @param pin a pin of this component
     * @return the name written inside the box
     **/
    @Override
    public String getPinLabel(Pin pin) {
        return (pin.getType() == PinType.INPUT ? INPUT_NAMES : OUTPUT_NAMES)[pin.getIndex()];
    }

    /**
     * Returns the number that can be changed.
     *
     * @return the number of bits
     **/
    @Override
    public List<Setting> getSettings() {
        return Collections.singletonList(Setting.bits(outputs.get(0).getBits()));
    }

    /**
     * Changes the number of bits.
     *
     * @param values the new number of bits
     **/
    @Override
    protected void applySettings(Map<String, Integer> values) {
        setBits(values.get(Setting.BITS));
    }

    /**
     * Clears the value or copies D.
     **/
    @Override
    protected void onRisingEdge() {
        if (inputs.get(CLR).getValue()) {
            stored = 0;
        } else if (inputs.get(EN).getValue()) {
            stored = inputs.get(D).getNumber();
        }
    }

    /**
     * Shows the value at Q.
     **/
    @Override
    protected void showOutputs() {
        setNextOutput(0, stored);
    }

    /**
     * Forgets the value.
     **/
    @Override
    protected void clear() {
        stored = 0;
    }
}
