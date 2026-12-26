/*
    File: SignalRecorder.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Values with several bits
*/

package circuitsim.sim;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.OutputComponent;
import circuitsim.model.Pin;

/**
 * Records the values of a circuit after every tick, for the timing diagram. The signals are the outputs of all the
 * components and the inputs of the LEDs. Only the last {@link #MAX_SAMPLES} ticks are kept.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class SignalRecorder {

    /** The largest number of ticks that are remembered. **/
    public static final int MAX_SAMPLES = 1000;

    /** The circuit that is watched. **/
    private final Circuit circuit;

    /** The history of each pin. **/
    private final Map<Pin, Signal> signals = new LinkedHashMap<Pin, Signal>();

    /** The number of ticks that are remembered now. **/
    private int sampleCount;

    /** The number of the newest recorded tick. **/
    private long lastTick;

    /**
     * Creates a recorder without any values.
     *
     * @param circuit the circuit to watch
     **/
    public SignalRecorder(Circuit circuit) {
        this.circuit = circuit;
    }

    /**
     * Records the present values of all the signals.
     *
     * @param tick the number of the tick that has just ended
     **/
    public void record(long tick) {
        Set<Pin> pins = new LinkedHashSet<Pin>(findPins());     // a set answers contains() at once
        for (Pin pin : pins) {
            if (!signals.containsKey(pin)) {
                signals.put(pin, new Signal(pin, sampleCount));
            }
        }
        for (Signal signal : signals.values()) {
            signal.add(pins.contains(signal.getPin()) ? signal.getPin().getNumber() : null);
        }
        sampleCount++;
        lastTick = tick;
        if (sampleCount > MAX_SAMPLES) {
            sampleCount--;
            Iterator<Signal> iterator = signals.values().iterator();
            while (iterator.hasNext()) {
                Signal signal = iterator.next();
                signal.removeOldest();
                if (signal.isEmpty()) {                 // deleted long ago
                    iterator.remove();
                }
            }
        }
    }

    /**
     * Forgets all the values.
     **/
    public void clear() {
        signals.clear();
        sampleCount = 0;
        lastTick = 0;
    }

    /**
     * Returns the signals of the components that are in the circuit now, in the order of the components.
     *
     * @return a new list; a component that was added after the last tick has only missing values
     **/
    public List<Signal> getSignals() {
        List<Signal> result = new ArrayList<Signal>();
        for (Pin pin : findPins()) {
            Signal signal = signals.get(pin);
            result.add(signal != null ? signal : new Signal(pin, sampleCount));
        }
        return result;
    }

    /**
     * Returns the number of ticks that are remembered.
     *
     * @return the number of samples of each signal
     **/
    public int getSampleCount() {
        return sampleCount;
    }

    /**
     * Returns the tick at which a sample was recorded.
     *
     * @param index the number of the sample, 0 for the oldest one
     * @return the number of the tick
     **/
    public long getTick(int index) {
        return lastTick - sampleCount + 1 + index;
    }

    /**
     * Finds the pins worth recording.
     *
     * @return the outputs of the components and the inputs of the LEDs
     **/
    private List<Pin> findPins() {
        List<Pin> pins = new ArrayList<Pin>();
        for (Component component : circuit.getComponents()) {
            pins.addAll(component instanceof OutputComponent ? component.getInputs() : component.getOutputs());
        }
        return pins;
    }
}
