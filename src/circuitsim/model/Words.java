/*
    File: Words.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

import java.io.Serializable;
import java.util.Arrays;

import circuitsim.exceptions.InvalidValueException;

/**
 * The words of a memory. Each word is a number with the same number of bits, and its position is its address.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Words implements Serializable {

    private static final long serialVersionUID = 1L;

    /** The largest number of bits of an address: 256 words. **/
    static final int MAX_ADDRESS_BITS = 8;

    /** The number of bits of an address. **/
    private int addressBits;

    /** The number of bits of a word. **/
    private int bits;

    /** The words, by address. **/
    private int[] words;

    /**
     * Creates words that are all 0.
     *
     * @param addressBits the number of bits of an address
     * @param bits        the number of bits of a word
     **/
    Words(int addressBits, int bits) {
        this.addressBits = addressBits;
        this.bits = bits;
        this.words = new int[1 << addressBits];
    }

    /**
     * Changes the size. The words that still have a place stay, without the bits that no longer fit.
     *
     * @param newAddressBits the new number of bits of an address
     * @param newBits        the new number of bits of a word
     **/
    void resize(int newAddressBits, int newBits) {
        addressBits = newAddressBits;
        bits = newBits;
        words = Arrays.copyOf(words, 1 << addressBits);
        for (int i = 0; i < words.length; i++) {
            words[i] &= (1 << bits) - 1;
        }
    }

    /**
     * Returns the number of bits of an address.
     *
     * @return the number of bits, from 1 to 8
     **/
    public int getAddressBits() {
        return addressBits;
    }

    /**
     * Returns the number of bits of a word.
     *
     * @return the number of bits, from 1 to 16
     **/
    public int getBits() {
        return bits;
    }

    /**
     * Returns the number of words.
     *
     * @return for example 16 if an address has 4 bits
     **/
    public int getCount() {
        return words.length;
    }

    /**
     * Returns a word.
     *
     * @param address its address
     * @return its value
     **/
    public int get(int address) {
        return words[address];
    }

    /**
     * Changes a word.
     *
     * @param address its address
     * @param value   its new value
     **/
    void set(int address, int value) {
        words[address] = value;
    }

    /**
     * Makes all the words 0.
     **/
    void clear() {
        Arrays.fill(words, 0);
    }

    /**
     * Writes the words as text, in hexadecimal. The zeros at the end are left out.
     *
     * @return the words separated by commas, for example "0A,00,FF"; empty if all of them are 0
     **/
    public String toText() {
        int count = words.length;
        while (count > 0 && words[count - 1] == 0) {
            count--;
        }
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < count; i++) {
            text.append(i == 0 ? "" : ",").append(Pin.toText(words[i], bits));
        }
        return text.toString();
    }

    /**
     * Writes the words as text, as if one of them were different.
     *
     * @param address the address of the word that is different
     * @param value   its other value
     * @return the same kind of text as {@link #toText()}
     **/
    public String toText(int address, int value) {
        Words changed = new Words(addressBits, bits);
        changed.words = words.clone();
        changed.words[address] = value;
        return changed.toText();
    }

    /**
     * Reads all the words from a text.
     *
     * @param text hexadecimal numbers separated by commas or spaces; the words that are missing at the end become 0
     * @throws InvalidValueException if a word is wrong or there are too many; then nothing is changed
     **/
    void setText(String text) throws InvalidValueException {
        String[] parts = text.trim().isEmpty() ? new String[0] : text.trim().split("\\s*,\\s*|\\s+", -1);
        if (parts.length > words.length) {
            throw new InvalidValueException("There are " + parts.length + " words, but only " + words.length
                    + " addresses.");
        }
        int[] values = new int[words.length];
        for (int i = 0; i < parts.length; i++) {
            values[i] = parseWord(parts[i], bits);
        }
        words = values;
    }

    /**
     * Reads one word.
     *
     * @param text a hexadecimal number, for example "0A" or "a"
     * @param bits the number of bits it may have
     * @return the number
     * @throws InvalidValueException if it is not a hexadecimal number or it needs more bits
     **/
    public static int parseWord(String text, int bits) throws InvalidValueException {
        if (!text.matches("[0-9A-Fa-f]+")) {
            throw new InvalidValueException("\"" + text + "\" is not a hexadecimal number.");
        }
        String digits = text.replaceFirst("^0+(?=.)", "");          // without the zeros in front
        if (digits.length() > 4 || Integer.parseInt(digits, 16) >= (1 << bits)) {
            throw new InvalidValueException(text + " does not fit in " + bits + (bits == 1 ? " bit." : " bits."));
        }
        return Integer.parseInt(digits, 16);
    }
}
