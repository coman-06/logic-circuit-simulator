/*
    File: Multiplexer.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Chooses one of its inputs: Q is D0 when SEL is 0, D1 when SEL is 1 and so on.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Multiplexer extends BoxComponent {

    private static final long serialVersionUID = 1L;

    /** The largest number of bits of SEL: 8 inputs. **/
    private static final int MAX_SELECT = 3;

    /**
     * Creates the component with its usual size.
     *
     * @param label unique name of the component
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public Multiplexer(String label, int x, int y) {
        super(label, x, y, 0, 0);
        setSize(4, 1);
    }

    /**
     * Gives the component its pins.
     *
     * @param bits   the number of bits of each input and of Q
     * @param select the number of bits of SEL
     **/
    private void setSize(int bits, int select) {
        int[] inputBits = new int[(1 << select) + 1];
        Arrays.fill(inputBits, bits);
        inputBits[1 << select] = select;                // SEL is the last input
        setPins(inputBits, new int[] {bits});
    }

    /**
     * Returns the input that chooses.
     *
     * @return the pin SEL
     **/
    private Pin getSelect() {
        return inputs.get(inputs.size() - 1);
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.MULTIPLEXER
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.MULTIPLEXER;
    }

    /**
     * Returns the text at the top of the box.
     *
     * @return the title
     **/
    @Override
    public String getTitle() {
        return "MUX";
    }

    /**
     * Returns the name of a pin.
     *
     * @param pin a pin of this component
     * @return "Q", "SEL", or "D" with the number that chooses this input
     **/
    @Override
    public String getPinLabel(Pin pin) {
        if (pin.getType() == PinType.OUTPUT) {
            return "Q";
        }
        return pin == getSelect() ? "SEL" : "D" + pin.getIndex();
    }

    /**
     * Returns the numbers that can be changed.
     *
     * @return the number of bits of the values and of SEL
     **/
    @Override
    public List<Setting> getSettings() {
        return Arrays.asList(Setting.bits(outputs.get(0).getBits()),
                new Setting(Setting.SELECT, "Bits of SEL", getSelect().getBits(), 1, MAX_SELECT));
    }

    /**
     * Changes the size.
     *
     * @param values the new number of bits of the values and of SEL
     **/
    @Override
    protected void applySettings(Map<String, Integer> values) {
        setSize(values.get(Setting.BITS), values.get(Setting.SELECT));
    }

    /**
     * Copies the chosen input to Q.
     **/
    @Override
    public void computeNext() {
        setNextOutput(0, inputs.get(getSelect().getNumber()).getNumber());
    }
}
