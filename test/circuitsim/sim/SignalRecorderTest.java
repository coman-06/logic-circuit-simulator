/*
    File: SignalRecorderTest.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.sim;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import circuitsim.exceptions.CircuitException;
import circuitsim.model.Circuit;
import circuitsim.model.Clock;
import circuitsim.model.DFlipFlop;
import circuitsim.model.Led;

/**
 * Unit tests for {@link SignalRecorder}.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class SignalRecorderTest {

    /** A clock that changes every 2 ticks, connected to an LED. **/
    private final Circuit circuit = new Circuit();

    /** Runs the circuit. **/
    private final Simulator simulator = new Simulator(circuit);

    /** The object under test. **/
    private final SignalRecorder recorder = new SignalRecorder(circuit);

    /**
     * Builds the circuit and records the state at tick 0.
     *
     * @throws CircuitException if the circuit cannot be built
     **/
    @Before
    public void setUp() throws CircuitException {
        Clock clock = new Clock("C1", 0, 0);
        clock.setHalfPeriod(2);
        circuit.addComponent(clock);
        circuit.addComponent(new Led("L1", 0, 0));
        circuit.connect(clock.getOutputs().get(0), circuit.getComponent("L1").getInputs().get(0));
        recorder.record(0);
    }

    /** The values of the clock are recorded in the right order, and the LED shows the same. **/
    @Test
    public void recordsAClock() {
        run(8);
        assertEquals("001100110", text(0));
        assertEquals(text(0), text(1));
        assertEquals(0, recorder.getTick(0));
        assertEquals(8, recorder.getTick(8));
    }

    /** Only the last ticks are kept, and their numbers stay right. **/
    @Test
    public void forgetsTheOldestTicks() {
        run(2500);
        assertEquals(SignalRecorder.MAX_SAMPLES, recorder.getSampleCount());
        assertEquals(1501, recorder.getTick(0));
        assertEquals(2500, recorder.getTick(recorder.getSampleCount() - 1));
        assertEquals((Integer) ((1501 / 2) % 2), recorder.getSignals().get(0).getValue(0));
    }

    /**
     * A component has no values for the ticks when it was not in the circuit.
     *
     * @throws CircuitException if the flip-flop cannot be added
     **/
    @Test
    public void componentsCanAppearAndDisappear() throws CircuitException {
        run(3);
        DFlipFlop flipFlop = new DFlipFlop("F1", 0, 0);
        circuit.addComponent(flipFlop);
        assertEquals("a new signal has no values", "????", text(2));
        run(2);
        assertEquals("????00", text(2));
        assertEquals("F1.NQ", recorder.getSignals().get(3).getName());
        circuit.removeComponent(flipFlop);
        assertEquals(2, recorder.getSignals().size());
        run(1);
        circuit.addComponent(flipFlop);
        run(1);
        assertEquals("????00?0", text(2));
        assertNull(recorder.getSignals().get(2).getValue(6));
        recorder.clear();
        assertTrue(recorder.getSampleCount() == 0 && text(2).isEmpty());
    }

    /** Advances and records some ticks. **/
    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) {
            simulator.tick();
            recorder.record(simulator.getTickCount());
        }
    }

    /** Writes a signal as text: 0, 1 or ? for a missing value. **/
    private String text(int signal) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < recorder.getSampleCount(); i++) {
            Integer value = recorder.getSignals().get(signal).getValue(i);
            text.append(value == null ? "?" : "" + value);
        }
        return text.toString();
    }
}
