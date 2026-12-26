/*
    File: Signal.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Values with several bits
*/

package circuitsim.sim;

import java.util.ArrayList;
import java.util.List;

import circuitsim.model.Component;
import circuitsim.model.Pin;

/**
 * The history of one pin: its value after each of the last ticks. The recorder adds the values.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Signal {

    /** The pin that is watched. **/
    private final Pin pin;

    /** One value for each recorded tick, the oldest first; null if the pin was not in the circuit then. **/
    private final List<Integer> values = new ArrayList<Integer>();

    /**
     * Creates the history of a pin that was not in the circuit until now.
     *
     * @param pin     the pin
     * @param missing the number of ticks already recorded for the other pins
     **/
    Signal(Pin pin, int missing) {
        this.pin = pin;
        for (int i = 0; i < missing; i++) {
            values.add(null);
        }
    }

    /**
     * Adds the value after the newest tick.
     *
     * @param value the value, or null if the pin is not in the circuit
     **/
    void add(Integer value) {
        values.add(value);
    }

    /**
     * Forgets the oldest value.
     **/
    void removeOldest() {
        values.remove(0);
    }

    /**
     * Returns the pin that is watched.
     *
     * @return the pin
     **/
    public Pin getPin() {
        return pin;
    }

    /**
     * Returns the name shown to the user.
     *
     * @return the label of the component, followed by the name of the pin if there are several outputs
     **/
    public String getName() {
        Component owner = pin.getOwner();
        return owner.getOutputs().size() > 1 ? owner.getLabel() + "." + owner.getPinLabel(pin) : owner.getLabel();
    }

    /**
     * Returns a recorded value.
     *
     * @param index the number of the sample, 0 for the oldest one
     * @return the value, or null if the pin was not in the circuit then
     **/
    public Integer getValue(int index) {
        return values.get(index);
    }

    /**
     * Tells whether there is no value at all.
     *
     * @return true if the pin was in the circuit at none of the recorded ticks
     **/
    boolean isEmpty() {
        for (Integer value : values) {
            if (value != null) {
                return false;
            }
        }
        return true;
    }
}
