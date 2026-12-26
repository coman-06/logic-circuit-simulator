/*
    File: Simulator.java

    Date          Author        Changes
    2026-12-22    Darian Coman  Created
    2026-12-24    Darian Coman  A tick and a reset are done by the circuit, also inside blocks
    2026-12-24    Darian Coman  Pins with several bits
*/

package circuitsim.sim;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import circuitsim.exceptions.OscillationException;
import circuitsim.model.Circuit;

/**
 * Runs a circuit in discrete steps called ticks and counts them.
 * <p>
 * At every tick all the components compute their new outputs from the same input values, and only
 * then the new values are published and carried along the wires. The result therefore does not
 * depend on the order in which the components are stored, and every gate adds a delay of one tick.
 * <p>
 * The simulator works with any kind of {@link circuitsim.model.Component} and does not know about the GUI: the
 * window only calls {@link #tick()} at regular intervals.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Simulator implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Number of ticks after which {@link #settle()} decides that the circuit oscillates. **/
    public static final int MAX_SETTLE_TICKS = 100;

    /** The circuit that is simulated. **/
    private final Circuit circuit;

    /** Number of ticks since the start or since the last reset. **/
    private long tickCount;

    /**
     * Creates a simulator for a circuit, starting at tick 0.
     *
     * @param circuit the circuit to simulate
     **/
    public Simulator(Circuit circuit) {
        this.circuit = circuit;
    }

    /**
     * Returns the circuit that is simulated.
     *
     * @return the circuit
     **/
    public Circuit getCircuit() {
        return this.circuit;
    }

    /**
     * Returns the number of ticks since the start or since the last reset.
     *
     * @return the tick count
     **/
    public long getTickCount() {
        return this.tickCount;
    }

    /**
     * Advances the circuit by one tick: every component computes its new outputs, then all of them
     * publish the new values, then the wires carry the values to the inputs they feed.
     **/
    public void tick() {
        circuit.computeNext();
        circuit.commit();
        tickCount++;
    }

    /**
     * Runs the circuit until it is stable, that is until a tick changes no pin.
     * <p>
     * It must not be used on a circuit with a clock: between two changes of the clock no pin
     * changes, so the circuit would be reported as stable although it changes again later.
     *
     * @return the number of ticks that were needed, including the last one, which changed nothing
     * @throws OscillationException if the circuit is still changing after MAX_SETTLE_TICKS ticks
     **/
    public int settle() throws OscillationException {
        for (int i = 1; i <= MAX_SETTLE_TICKS; i++) {
            List<Integer> valuesBefore = pinValues();
            tick();
            if (valuesBefore.equals(pinValues())) {
                return i;
            }
        }
        throw new OscillationException(MAX_SETTLE_TICKS);
    }

    /**
     * Copies the current values of all the pins, so that they can be compared before and after a
     * tick (helper of {@link #settle()}).
     *
     * @return the values of all the pins, also of those inside blocks
     **/
    private List<Integer> pinValues() {
        List<Integer> values = new ArrayList<Integer>();
        circuit.addPinValues(values);
        return values;
    }

    /**
     * Resets every component and starts counting the ticks from 0 again. Switches keep their position.
     **/
    public void reset() {
        circuit.reset();
        tickCount = 0;
    }
}
