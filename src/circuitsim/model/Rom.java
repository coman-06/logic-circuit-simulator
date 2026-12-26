/*
    File: Rom.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import circuitsim.exceptions.InvalidValueException;

/**
 * A memory that can only be read: Q shows the word at the address A. The user writes the words, and they are saved with
 * the circuit.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Rom extends BoxComponent implements Memory {

    private static final long serialVersionUID = 1L;

    /** The position of the address. **/
    private static final int A = 0;

    /** The names of the inputs, in order. **/
    private static final String[] INPUT_NAMES = {"A"};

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
    public Rom(String label, int x, int y) {
        super(label, x, y, 0, 0);
        updatePins();
    }

    /**
     * Gives the component the pins that belong to its size.
     **/
    private void updatePins() {
        setPins(new int[] {words.getAddressBits()}, new int[] {words.getBits()});
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.ROM
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.ROM;
    }

    /**
     * Returns the text at the top of the box.
     *
     * @return the title
     **/
    @Override
    public String getTitle() {
        return "ROM " + words.getCount() + " x " + words.getBits();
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
     * Changes the size. The words that no longer fit are lost.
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
     * Returns the words as text, for the file.
     *
     * @return hexadecimal numbers separated by commas, without the zeros at the end
     **/
    @Override
    public String getData() {
        return words.toText();
    }

    /**
     * Changes all the words.
     *
     * @param data hexadecimal numbers separated by commas or spaces
     * @throws InvalidValueException if a word is wrong or there are too many; then nothing is changed
     **/
    @Override
    void setData(String data) throws InvalidValueException {
        words.setText(data);
    }

    /**
     * Copies the chosen word to Q.
     **/
    @Override
    public void computeNext() {
        setNextOutput(0, words.get(getAddress()));
    }
}
