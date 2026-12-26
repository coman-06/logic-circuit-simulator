/*
    File: NumberDisplay.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * An output of the circuit that shows a value with several bits as a number, in hexadecimal and in decimal.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class NumberDisplay extends OutputComponent {

    private static final long serialVersionUID = 1L;

    /** The number of bits of a new display. **/
    private static final int DEFAULT_BITS = 4;

    /**
     * Creates a display with 4 bits.
     *
     * @param label unique name of the display
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public NumberDisplay(String label, int x, int y) {
        super(label, x, y);
        setPins(new int[] {DEFAULT_BITS}, new int[0]);
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.NUMBER_DISPLAY
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.NUMBER_DISPLAY;
    }

    /**
     * Returns the number of bits, which can be changed.
     *
     * @return one setting
     **/
    @Override
    public List<Setting> getSettings() {
        return Collections.singletonList(Setting.bits(getBits()));
    }

    /**
     * Changes the number of bits.
     *
     * @param values the new number of bits
     **/
    @Override
    protected void applySettings(Map<String, Integer> values) {
        setPins(new int[] {values.get(Setting.BITS)}, new int[0]);
    }
}
