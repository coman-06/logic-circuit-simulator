/*
    File: Ram.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * A memory that can be read and written. Q always shows the word at the address A. When the clock goes from 0 to 1 and
 * WE (write enable) is 1, the word at this address becomes D. Reset makes all the words 0, because a real RAM also
 * forgets them without power.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Ram extends ClockedComponent implements Memory {

    private static final long serialVersionUID = 1L;

    /** The positions of the inputs; the clock comes after them. **/
    private static final int A = 0;
    private static final int D = 1;
    private static final int WE = 2;

    /** The names of the inputs, in order. **/
    private static final String[] INPUT_NAMES = {"A", "D", "WE", "CLK"};

    /** The names of the outputs, in order. **/
    private static final String[] OUTPUT_NAMES = {"Q"};

    /** The words. **/
    private final Words words = new Words(4, 4);

    /**
     * Creates the component with its usual size.
     *
     * @param label unique name of the component
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public Ram(String label, int x, int y) {
        super(label, x, y);
        updatePins();
    }

    /**
     * Gives the component the pins that belong to its size.
     **/
    private void updatePins() {
        setPins(new int[] {words.getAddressBits(), words.getBits(), 1, 1}, new int[] {words.getBits()});
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.RAM
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.RAM;
    }

    /**
     * Returns the text at the top of the box.
     *
     * @return the title
     **/
    @Override
    public String getTitle() {
        return "RAM " + words.getCount() + " x " + words.getBits();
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
     * Returns the numbers that can be changed.
     *
     * @return the number of bits of the address and of a word
     **/
    @Override
    public List<Setting> getSettings() {
        return Arrays.asList(new Setting(Setting.ADDRESS, "Bits of the address", words.getAddressBits(), 1,
                Words.MAX_ADDRESS_BITS), Setting.bits(words.getBits()));
    }

    /**
     * Changes the size.
     *
     * @param values the new number of bits of the address and of a word
     **/
    @Override
    protected void applySettings(Map<String, Integer> values) {
        words.resize(values.get(Setting.ADDRESS), values.get(Setting.BITS));
        updatePins();
    }

    /**
     * Returns the words.
     *
     * @return the words; only this component changes them
     **/
    @Override
    public Words getWords() {
        return words;
    }

    /**
     * Returns the address at the input A.
     *
     * @return the address of the word that Q shows
     **/
    @Override
    public int getAddress() {
        return inputs.get(A).getNumber();
    }

    /**
     * Writes D at the address A if WE is 1.
     **/
    @Override
    protected void onRisingEdge() {
        if (inputs.get(WE).getValue()) {
            words.set(getAddress(), inputs.get(D).getNumber());
        }
    }

    /**
     * Shows the word at the address A.
     **/
    @Override
    protected void showOutputs() {
        setNextOutput(0, words.get(getAddress()));
    }

    /**
     * Forgets all the words.
     **/
    @Override
    protected void clear() {
        words.clear();
    }
}
