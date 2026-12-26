/*
    File: Gate.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
    2026-12-24    Darian Coman  The number of inputs can be changed
    2026-12-24    Darian Coman  Settings; gates that work on several bits
*/

package circuitsim.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Base class of the logic gates. A gate has one or more inputs and exactly one output, whose value
 * is a Boolean function of the input values.
 * <p>
 * {@link #computeNext()} is the same for every gate: read the input values, apply the function,
 * keep the result for {@link #commit()}. Each gate only defines its own function in
 * {@link #apply(boolean[])} (the "template method" pattern).
 *
 * @author Darian Coman
 * @version 3.0
 **/
public abstract class Gate extends Component {

    private static final long serialVersionUID = 1L;

    /** The smallest number of inputs of a gate, except NOT, which always has one. **/
    public static final int MIN_INPUTS = 2;

    /** The largest number of inputs of a gate. **/
    public static final int MAX_INPUTS = 4;

    /**
     * Creates a gate with the given number of inputs and one output.
     *
     * @param label      unique name of the gate
     * @param x          horizontal position on the board
     * @param y          vertical position on the board
     * @param inputCount number of input pins
     **/
    protected Gate(String label, int x, int y, int inputCount) {
        super(label, x, y, inputCount, 1);       // every gate has exactly one output
    }

    /**
     * Returns the number of bits of the inputs and the output.
     *
     * @return 1 for a normal gate
     **/
    public int getBits() {
        return outputs.get(0).getBits();
    }

    /**
     * Returns the numbers that can be changed.
     *
     * @return the number of inputs, except for NOT, and the number of bits
     **/
    @Override
    public List<Setting> getSettings() {
        List<Setting> settings = new ArrayList<Setting>();
        if (getType() != ComponentType.NOT) {
            settings.add(new Setting(Setting.INPUTS, "Number of inputs", inputs.size(), MIN_INPUTS, MAX_INPUTS));
        }
        settings.add(Setting.bits(getBits()));
        return settings;
    }

    /**
     * Changes the number of inputs and of bits. The inputs are added or removed at the end of the list.
     *
     * @param values the new values; NOT has no number of inputs
     **/
    @Override
    protected void applySettings(Map<String, Integer> values) {
        int[] inputBits = new int[values.getOrDefault(Setting.INPUTS, 1)];
        Arrays.fill(inputBits, values.get(Setting.BITS));
        setPins(inputBits, new int[] {values.get(Setting.BITS)});
    }

    /**
     * Reads the values of the input pins, applies the function of the gate and keeps the result as the next value of
     * the output. A gate with several bits works like one small gate for every bit.
     **/
    @Override
    public void computeNext() {
        boolean[] values = new boolean[inputs.size()];
        int result = 0;
        for (int bit = 0; bit < getBits(); bit++) {
            for (int i = 0; i < inputs.size(); i++) {
                values[i] = ((inputs.get(i).getNumber() >> bit) & 1) == 1;
            }
            if (apply(values)) {
                result |= 1 << bit;
            }
        }
        setNextOutput(0, result);
    }

    /**
     * The Boolean function of the gate.
     *
     * @param inputs the values of the input pins, in order
     * @return the value of the output
     **/
    protected abstract boolean apply(boolean[] inputs);
}
