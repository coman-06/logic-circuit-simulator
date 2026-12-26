/*
    File: NumberInput.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import circuitsim.exceptions.InvalidValueException;

/**
 * An input of the circuit with several bits. The user clicks a bit to change it, or writes the whole number.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class NumberInput extends InputComponent {

    private static final long serialVersionUID = 1L;

    /** The number of bits of a new number input. **/
    private static final int DEFAULT_BITS = 4;

    /**
     * Creates a number input with 4 bits and the value 0.
     *
     * @param label unique name of the input
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public NumberInput(String label, int x, int y) {
        super(label, x, y);
        setPins(new int[0], new int[] {DEFAULT_BITS});
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.NUMBER_INPUT
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.NUMBER_INPUT;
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
     * Changes the number of bits. If there are fewer than before, the highest bits of the value are lost.
     *
     * @param values the new number of bits
     **/
    @Override
    protected void applySettings(Map<String, Integer> values) {
        setPins(new int[0], new int[] {values.get(Setting.BITS)});
        setNumber(getNumber());
    }

    /**
     * Reads a number written by the user.
     *
     * @param text a decimal number, or a hexadecimal one that starts with 0x
     * @param bits the number of bits it may have
     * @return the number
     * @throws InvalidValueException if the text is not a number or it needs more bits
     **/
    public static int parse(String text, int bits) throws InvalidValueException {
        String digits = text.trim().toLowerCase();
        boolean isHexadecimal = digits.startsWith("0x");
        try {
            int number = isHexadecimal ? Integer.parseInt(digits.substring(2), 16) : Integer.parseInt(digits);
            if (number >= 0 && number < (1 << bits)) {
                return number;
            }
        } catch (NumberFormatException e) {
            throw new InvalidValueException("\"" + text + "\" is not a whole number.");
        }
        throw new InvalidValueException(text.trim() + " does not fit in " + bits + (bits == 1 ? " bit." : " bits."));
    }

    /**
     * Changes one bit: 0 becomes 1 and 1 becomes 0.
     *
     * @param bit the clicked bit; bit 0 is worth 1
     **/
    @Override
    public void press(int bit) {
        setNumber(getNumber() ^ (1 << bit));
    }

    /**
     * Does nothing: the input keeps its value when the mouse button is released.
     **/
    @Override
    public void release() {
        // the input keeps its value when the mouse button is released
    }
}
