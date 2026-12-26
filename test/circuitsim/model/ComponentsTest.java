/*
    File: ComponentsTest.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.Collections;

import org.junit.Test;

import circuitsim.exceptions.InvalidValueException;
import circuitsim.io.CircuitFileManager;
import circuitsim.sim.Simulator;

/**
 * Unit tests for the gates with more inputs, the D flip-flop, the display and the counter example.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ComponentsTest {

    /**
     * Every gate, with 2, 3 and 4 inputs, gives the right output for all the combinations.
     *
     * @throws InvalidValueException if a number of inputs is refused
     **/
    @Test
    public void gatesWorkWithTwoToFourInputs() throws InvalidValueException {
        for (int count = Gate.MIN_INPUTS; count <= Gate.MAX_INPUTS; count++) {
            for (int bits = 0; bits < (1 << count); bits++) {
                int ones = Integer.bitCount(bits);
                check(ComponentType.AND, count, bits, ones == count);
                check(ComponentType.NAND, count, bits, ones != count);
                check(ComponentType.OR, count, bits, ones > 0);
                check(ComponentType.NOR, count, bits, ones == 0);
                check(ComponentType.XOR, count, bits, ones % 2 == 1);
                check(ComponentType.XNOR, count, bits, ones % 2 == 0);
            }
        }
    }

    /**
     * A NOT gate keeps its single input.
     *
     * @throws InvalidValueException expected by the test
     **/
    @Test(expected = InvalidValueException.class)
    public void notHasOneInput() throws InvalidValueException {
        new Circuit().changeSettings(new NotGate("g1", 0, 0), Collections.singletonMap(Setting.INPUTS, 2));
    }

    /** The flip-flop copies D only when CLK changes from 0 to 1. **/
    @Test
    public void flipFlopCopiesOnTheRisingEdge() {
        DFlipFlop flipFlop = new DFlipFlop("F1", 0, 0);
        assertFalse("starts with 0", after(flipFlop, true, false));
        assertTrue("copies D on the edge", after(flipFlop, true, true));
        assertTrue("ignores D while CLK is 1", after(flipFlop, false, true));
        assertTrue("ignores the falling edge", after(flipFlop, false, false));
        assertFalse("copies D on the next edge", after(flipFlop, false, true));
        assertTrue("NQ is the opposite", flipFlop.getOutputs().get(1).getValue());
        after(flipFlop, true, false);
        after(flipFlop, true, true);
        flipFlop.reset();
        assertFalse("reset forgets the bit", after(flipFlop, false, false));
    }

    /** The first input of the display is worth 8 and the last one 1. **/
    @Test
    public void displayReadsABinaryNumber() {
        SevenSegmentDisplay display = new SevenSegmentDisplay("D1", 0, 0);
        display.getInputs().get(0).setValue(true);
        display.getInputs().get(3).setValue(true);
        assertEquals(9, display.getDigit());
    }

    /**
     * The counter example shows 0, 1, ... 9, 0, 1 and so on.
     *
     * @throws Exception if the example cannot be read
     **/
    @Test
    public void counterCountsToNine() throws Exception {
        Circuit circuit = new CircuitFileManager().load(new File("examples/counter.circ"));
        SevenSegmentDisplay display = (SevenSegmentDisplay) circuit.getComponent("D1");
        Simulator simulator = new Simulator(circuit);
        for (int i = 0; i < 10; i++) {
            simulator.tick();
        }
        for (int number = 1; number <= 25; number++) {
            for (int i = 0; i < 20; i++) {
                simulator.tick();
            }
            assertEquals(number % 10, display.getDigit());
        }
    }

    /** Sets the inputs of a new gate and checks its output. **/
    private static void check(ComponentType type, int count, int bits, boolean expected)
            throws InvalidValueException {
        Gate gate = (Gate) ComponentFactory.create(type, "g1", 0, 0);
        new Circuit().changeSettings(gate, Collections.singletonMap(Setting.INPUTS, count));
        for (int i = 0; i < count; i++) {
            gate.getInputs().get(i).setValue(((bits >> i) & 1) == 1);
        }
        gate.computeNext();
        gate.commit();
        assertEquals(type + " " + count + " inputs, " + bits, expected, gate.getOutputs().get(0).getValue());
    }

    /** Gives a flip-flop new inputs and returns its output Q one tick later. **/
    private static boolean after(DFlipFlop flipFlop, boolean d, boolean clock) {
        flipFlop.getInputs().get(DFlipFlop.D).setValue(d);
        flipFlop.getInputs().get(DFlipFlop.CLK).setValue(clock);
        flipFlop.computeNext();
        flipFlop.commit();
        return flipFlop.getOutputs().get(0).getValue();
    }
}
