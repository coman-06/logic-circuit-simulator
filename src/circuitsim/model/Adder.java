/*
    File: Adder.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Adds two numbers and the carry input CI. S is the sum and CO is 1 if the sum does not fit in S.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Adder extends BoxComponent {

    private static final long serialVersionUID = 1L;

    /** The names of the inputs, in order. **/
    private static final String[] INPUT_NAMES = {"A", "B", "CI"};

    /** The names of the outputs, in order. **/
    private static final String[] OUTPUT_NAMES = {"S", "CO"};

    /**
     * Creates the component with its usual size.
     *
     * @param label unique name of the component
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public Adder(String label, int x, int y) {
        super(label, x, y, 0, 0);
        setBits(4);
    }

    /**
     * Gives the pins their number of bits.
     *
     * @param bits the number of bits of A, B and S
     **/
    private void setBits(int bits) {
        setPins(new int[] {bits, bits, 1}, new int[] {bits, 1});
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.ADDER
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.ADDER;
    }

    /**
     * Returns the text at the top of the box.
     *
     * @return the title
     **/
    @Override
    public String getTitle() {
        return "ADDER";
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
     * Adds the three inputs. The bits that fit go to S, the next one to CO.
     **/
    @Override
    public void computeNext() {
        int bits = outputs.get(0).getBits();
        int sum = inputs.get(0).getNumber() + inputs.get(1).getNumber() + inputs.get(2).getNumber();
        setNextOutput(0, sum & ((1 << bits) - 1));
        setNextOutput(1, sum >> bits);
    }
}
