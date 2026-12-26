/*
    File: SimulatorTest.java

    Date          Author        Changes
    2026-12-22    Darian Coman  Created
*/

package circuitsim.sim;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import circuitsim.exceptions.CircuitException;
import circuitsim.exceptions.OscillationException;
import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.ComponentFactory;
import circuitsim.model.ComponentType;
import circuitsim.model.Led;
import circuitsim.model.PushButton;
import circuitsim.model.Switch;

/**
 * Unit tests for {@link Simulator}. Each test builds a small circuit and checks what happens when it runs.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class SimulatorTest {

    /** The circuit that is simulated, empty at the start of every test. **/
    private Circuit circuit;

    /** The simulator under test. **/
    private Simulator simulator;

    /**
     * Creates an empty circuit and its simulator before every test.
     **/
    @Before
    public void setUp() {
        circuit = new Circuit();
        simulator = new Simulator(circuit);
    }

    /**
     * A half adder gives the right sum and carry for all four pairs of bits.
     *
     * @throws CircuitException if the circuit cannot be built or does not settle
     **/
    @Test
    public void halfAdderAddsTwoBits() throws CircuitException {
        Switch a = (Switch) add(ComponentType.SWITCH, "A");
        Switch b = (Switch) add(ComponentType.SWITCH, "B");
        Component xor = add(ComponentType.XOR, "x1");
        Component and = add(ComponentType.AND, "a1");
        Led sum = (Led) add(ComponentType.LED, "SUM");
        Led carry = (Led) add(ComponentType.LED, "CARRY");
        wire(a, xor, 0);
        wire(b, xor, 1);
        wire(a, and, 0);
        wire(b, and, 1);
        wire(xor, sum, 0);
        wire(and, carry, 0);

        for (int i = 0; i < 4; i++) {
            a.setValue(i / 2 == 1);
            b.setValue(i % 2 == 1);
            simulator.settle();
            assertEquals("A + B for row " + i, bit(a.getValue()) + bit(b.getValue()),
                    2 * bit(carry.isLit()) + bit(sum.isLit()));
        }
    }

    /**
     * A latch made of two NOR gates keeps its value after S or R goes back to 0.
     *
     * @throws CircuitException if the circuit cannot be built or does not settle
     **/
    @Test
    public void latchRemembersItsValue() throws CircuitException {
        Switch s = (Switch) add(ComponentType.SWITCH, "S");
        Switch r = (Switch) add(ComponentType.SWITCH, "R");
        Component n1 = add(ComponentType.NOR, "n1");
        Component n2 = add(ComponentType.NOR, "n2");
        Led q = (Led) add(ComponentType.LED, "Q");
        wire(r, n1, 0);
        wire(n2, n1, 1);
        wire(s, n2, 0);
        wire(n1, n2, 1);
        wire(n1, q, 0);

        s.setValue(true);
        simulator.settle();
        assertTrue("S = 1 sets the latch", q.isLit());
        s.setValue(false);
        simulator.settle();
        assertTrue("it remembers 1", q.isLit());
        r.setValue(true);
        simulator.settle();
        assertFalse("R = 1 resets the latch", q.isLit());
        r.setValue(false);
        simulator.settle();
        assertFalse("it remembers 0", q.isLit());
    }

    /**
     * A NOT gate wired to itself never becomes stable, so settle() must report it.
     *
     * @throws CircuitException the OscillationException expected by the test
     **/
    @Test(expected = OscillationException.class)
    public void settleGivesUpOnAnOscillator() throws CircuitException {
        Component not = add(ComponentType.NOT, "n1");
        wire(not, not, 0);
        simulator.settle();
    }

    /**
     * A reset sets the pins and the tick count to 0 and releases the buttons, but keeps the switches.
     *
     * @throws CircuitException if the circuit cannot be built or does not settle
     **/
    @Test
    public void resetClearsEverythingExceptTheSwitches() throws CircuitException {
        Switch a = (Switch) add(ComponentType.SWITCH, "A");
        PushButton button = (PushButton) add(ComponentType.PUSH_BUTTON, "B1");
        Led led = (Led) add(ComponentType.LED, "L1");
        wire(a, led, 0);
        a.press(0);
        button.press(0);
        simulator.settle();
        assertTrue("the LED is on before the reset", led.isLit());

        simulator.reset();
        assertFalse("the LED is off", led.isLit());
        assertEquals("tick count", 0, simulator.getTickCount());
        assertTrue("the switch keeps its position", a.getValue());
        assertFalse("the button is released", button.getValue());
    }

    /**
     * Creates a component and adds it to the circuit.
     *
     * @param type  the kind of component
     * @param label its label
     * @return the new component
     * @throws CircuitException if the label is refused
     **/
    private Component add(ComponentType type, String label) throws CircuitException {
        Component component = ComponentFactory.create(type, label, 0, 0);
        circuit.addComponent(component);
        return component;
    }

    /**
     * Connects the output of a component to an input of another one.
     *
     * @param from  the component the value comes from
     * @param to    the component the value goes to
     * @param input the position of the input pin, starting at 0
     * @throws CircuitException if the connection is refused
     **/
    private void wire(Component from, Component to, int input) throws CircuitException {
        circuit.connect(from.getOutputs().get(0), to.getInputs().get(input));
    }

    /**
     * Shows a value as a number, so that it can be added.
     *
     * @param value the value
     * @return 1 for true, 0 for false
     **/
    private static int bit(boolean value) {
        return value ? 1 : 0;
    }
}
