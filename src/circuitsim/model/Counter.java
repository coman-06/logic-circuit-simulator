/*
    File: Counter.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Counts the rising edges of its clock while EN (enable) is 1, or becomes 0 if CLR (clear) is 1. After the largest
 * value it starts again from 0. MAX is 1 while it counts and has the largest value, so it can be the EN of a second
 * counter. EN counts as 1 while it has no wire.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Counter extends ClockedComponent {

    private static final long serialVersionUID = 1L;

    /** The positions of the inputs; the clock comes after them. **/
    private static final int EN = 0;
    private static final int CLR = 1;

    /** The names of the inputs, in order. **/
    private static final String[] INPUT_NAMES = {"EN", "CLR", "CLK"};

    /** The names of the outputs, in order. **/
    private static final String[] OUTPUT_NAMES = {"Q", "MAX"};

    /** The value reached so far. **/
    private int count;

    /**
     * Creates the component with its usual size.
     *
     * @param label unique name of the component
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public Counter(String label, int x, int y) {
        super(label, x, y);
        setBits(4);
    }

    /**
     * Gives the pins their number of bits. The value starts again from 0.
     *
     * @param bits the number of bits of Q
     **/
    private void setBits(int bits) {
        setPins(new int[] {1, 1, 1}, new int[] {bits, 1});
        inputs.get(EN).setIdleNumber(1);
        count = 0;
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.COUNTER
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.COUNTER;
    }

    /**
     * Returns the text at the top of the box.
     *
     * @return the title
     **/
    @Override
    public String getTitle() {
        return "COUNTER";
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
     * Returns the largest value.
     *
     * @return the value with all the bits 1
     **/
    private int getLargest() {
        return (1 << outputs.get(0).getBits()) - 1;
    }

    /**
     * Clears the value or counts one step.
     **/
    @Override
    protected void onRisingEdge() {
        if (inputs.get(CLR).getValue()) {
            count = 0;
        } else if (inputs.get(EN).getValue()) {
            count = (count + 1) & getLargest();
        }
    }

    /**
     * Shows the value at Q and prepares MAX.
     **/
    @Override
    protected void showOutputs() {
        setNextOutput(0, count);
        setNextOutput(1, count == getLargest() && inputs.get(EN).getValue());
    }

    /**
     * Starts again from 0.
     **/
    @Override
    protected void clear() {
        count = 0;
    }
}
