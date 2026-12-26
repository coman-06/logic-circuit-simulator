/*
    File: Pin.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
    2026-12-23    Darian Coman  The wire is not saved in session files
    2026-12-24    Darian Coman  A pin can have several bits (a bus)
*/

package circuitsim.model;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;

/**
 * One connection point of a component: an input or an output.
 * <p>
 * Every pin keeps its own value: 0 or 1, or a whole number if it has several bits (a bus). An input pin can receive
 * at most one wire; an output pin can feed any number of wires (it does not keep a reference to them). Only
 * {@link Circuit} may attach a wire to a pin, because only the circuit checks the connection rules. A wire joins two
 * pins with the same number of bits.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Pin implements Serializable {

    private static final long serialVersionUID = 1L;

    /** The largest number of bits of a pin. **/
    public static final int MAX_BITS = 16;

    /** The component this pin belongs to. **/
    private final Component owner;

    /** Whether this is an input or an output pin. **/
    private final PinType type;

    /** Position of the pin among the inputs or outputs of its component, starting at 0. **/
    private final int index;

    /** The number of bits, from 1 to MAX_BITS. **/
    private int bits = 1;

    /** Current value of the pin: 0 or 1, or a larger number if the pin has several bits. **/
    private int number;

    /** The value of an input without a wire: normally 0. **/
    private int idleNumber;

    /** The value in a session saved before version 3.0, when a pin had one bit. Not used for anything else. **/
    private boolean value;

    /**
     * The wire connected to this input pin, or null if there is none (always null for outputs). It is transient:
     * otherwise Java would follow pin, wire, pin... through the whole circuit when a session is saved, too deep for
     * long chains of gates. {@link Circuit} connects the pins again after loading.
     **/
    private transient Wire wire;

    /**
     * Creates a pin with the value 0 and no wire.
     *
     * @param owner the component the pin belongs to
     * @param type  INPUT or OUTPUT
     * @param index position of the pin among the inputs or outputs of the component
     **/
    public Pin(Component owner, PinType type, int index) {
        this.owner = owner;
        this.type = type;
        this.index = index;
    }

    /**
     * Returns the component this pin belongs to.
     *
     * @return the owner component
     **/
    public Component getOwner() {
        return this.owner;
    }

    /**
     * Returns whether this is an input or an output pin.
     *
     * @return the type of the pin
     **/
    public PinType getType() {
        return this.type;
    }

    /**
     * Returns the position of the pin among the inputs or outputs of its component.
     *
     * @return the index, starting at 0
     **/
    public int getIndex() {
        return this.index;
    }

    /**
     * Returns the number of bits of the pin.
     *
     * @return 1 for a normal pin, up to {@link #MAX_BITS} for a bus
     **/
    public int getBits() {
        return this.bits;
    }

    /**
     * Changes the number of bits and forgets the value. Package-private: only the component calls it, when its
     * settings change.
     *
     * @param bits the new number of bits
     **/
    void setBits(int bits) {
        this.bits = bits;
        clear();
    }

    /**
     * Returns the current value of a pin with one bit.
     *
     * @return true for 1, false for 0; with several bits, true if at least one of them is 1
     **/
    public boolean getValue() {
        return this.number != 0;
    }

    /**
     * Sets the current value of a pin with one bit.
     *
     * @param value true for 1, false for 0
     **/
    public void setValue(boolean value) {
        setNumber(value ? 1 : 0);
    }

    /**
     * Returns the current value as a whole number.
     *
     * @return 0 or 1 for a normal pin, 0 to 15 for one with 4 bits, and so on
     **/
    public int getNumber() {
        return this.number;
    }

    /**
     * Sets the current value as a whole number. Only the bits that the pin has are kept.
     *
     * @param number the new value
     **/
    public void setNumber(int number) {
        this.number = number & ((1 << bits) - 1);
    }

    /**
     * Chooses the value that this input has while it has no wire, and gives it that value.
     *
     * @param idleNumber the value without a wire
     **/
    void setIdleNumber(int idleNumber) {
        this.idleNumber = idleNumber;
        clear();
    }

    /**
     * Returns the value that this input has while it has no wire.
     *
     * @return 0 for most inputs
     **/
    public int getIdleNumber() {
        return this.idleNumber;
    }

    /**
     * Sets the value back to the one from the start: 0, or for an input without a wire its value without a wire.
     **/
    void clear() {
        setNumber(isConnected() ? 0 : idleNumber);
    }

    /**
     * Returns the current value as a text for the user.
     *
     * @return "0" or "1" for one bit; with several bits the number in hexadecimal, always with all its digits
     **/
    public String getText() {
        return toText(number, bits);
    }

    /**
     * Writes a value as a text for the user.
     *
     * @param number the value
     * @param bits   how many bits it has
     * @return the number in hexadecimal, always with all its digits, for example "0A" for 10 with 8 bits
     **/
    public static String toText(int number, int bits) {
        return String.format("%0" + (bits + 3) / 4 + "X", number);
    }

    /**
     * Returns the wire connected to this input pin.
     *
     * @return the wire, or null if the pin is not connected
     **/
    public Wire getWire() {
        return this.wire;
    }

    /**
     * Attaches a wire to this input pin, or removes it. Package-private: only {@link Circuit}
     * calls it, after checking the connection rules.
     *
     * @param wire the new wire, or null to disconnect the pin
     **/
    void setWire(Wire wire) {
        this.wire = wire;
    }

    /**
     * Tells whether a wire is connected to this input pin.
     *
     * @return true if the pin has a wire
     **/
    public boolean isConnected() {
        return this.wire != null;
    }

    /**
     * Returns the name of the pin as used in circuit files and messages.
     *
     * @return the label of the owner, a dot, "in" or "out" and the index, for example "x1.in0"
     **/
    public String getName() {
        return owner.getLabel() + "." + (type == PinType.INPUT ? "in" : "out") + index;
    }

    /**
     * Returns the name of the pin, so that printing a pin shows for example "x1.in0".
     *
     * @return the same text as {@link #getName()}
     **/
    @Override
    public String toString() {
        return getName();
    }

    /**
     * Reads the pin from a session file. The files from before version 3.0 have no number of bits, and the value is
     * true or false.
     *
     * @param in the stream to read from
     * @throws IOException            if reading fails
     * @throws ClassNotFoundException if the file contains an unknown class
     **/
    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        if (bits == 0) {
            bits = 1;
            number = value ? 1 : 0;
        }
    }
}
