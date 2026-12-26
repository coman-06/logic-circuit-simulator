/*
    File: CircuitTest.java

    Date          Author        Changes
    2026-12-22    Darian Coman  Created
*/

package circuitsim.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import org.junit.Before;
import org.junit.Test;

import circuitsim.exceptions.InvalidConnectionException;
import circuitsim.exceptions.InvalidValueException;

/**
 * Unit tests for {@link Circuit}: connecting pins, the refused connections and labels, removing a
 * component, finding feedback loops, and saving and loading.
 * <p>
 * Every test starts with a new circuit that contains a switch A, an AND gate g1 and an LED L1,
 * without any wires.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class CircuitTest {

    /** The circuit under test, created again for every test. **/
    private Circuit circuit;

    /** The switch A of the circuit. **/
    private Switch a;

    /** The AND gate g1 of the circuit. **/
    private AndGate and;

    /** The LED L1 of the circuit. **/
    private Led led;

    /**
     * Creates the circuit before every test.
     *
     * @throws InvalidValueException if a component cannot be added
     **/
    @Before
    public void setUp() throws InvalidValueException {
        circuit = new Circuit();
        a = new Switch("A", 0, 0);
        and = new AndGate("g1", 0, 0);
        led = new Led("L1", 0, 0);
        circuit.addComponent(a);
        circuit.addComponent(and);
        circuit.addComponent(led);
    }

    /**
     * Connecting two pins adds one wire to the circuit and attaches it to the input pin only.
     *
     * @throws InvalidConnectionException if a connection that must be accepted is refused
     **/
    @Test
    public void connectCreatesAWire() throws InvalidConnectionException {
        Wire wire = circuit.connect(out(a), in(and, 0));
        assertEquals(1, circuit.getWires().size());
        assertSame(wire, circuit.getWires().get(0));
        assertSame(wire, in(and, 0).getWire());
        assertFalse(in(and, 1).isConnected());
    }

    /**
     * A wire must start at an output, so two inputs cannot be connected.
     *
     * @throws InvalidConnectionException expected by the test
     **/
    @Test(expected = InvalidConnectionException.class)
    public void refusesInputToInput() throws InvalidConnectionException {
        circuit.connect(in(led, 0), in(and, 0));
    }

    /**
     * An input can have only one wire; the refused second wire leaves the first one in place.
     *
     * @throws InvalidConnectionException if the first connection is refused
     **/
    @Test
    public void refusesASecondWireOnAnInput() throws InvalidConnectionException {
        Wire first = circuit.connect(out(a), in(led, 0));
        try {
            circuit.connect(out(and), in(led, 0));
            fail("a second wire was accepted");
        } catch (InvalidConnectionException e) {
            assertEquals(1, circuit.getWires().size());
            assertSame(first, in(led, 0).getWire());
        }
    }

    /**
     * Two components cannot have the same label.
     *
     * @throws InvalidValueException expected by the test
     **/
    @Test(expected = InvalidValueException.class)
    public void refusesADuplicateLabel() throws InvalidValueException {
        circuit.addComponent(new Switch("A", 0, 0));
    }

    /**
     * Removing a component also removes all its wires and frees the inputs they fed.
     *
     * @throws InvalidConnectionException if a connection that must be accepted is refused
     **/
    @Test
    public void removingAComponentRemovesItsWires() throws InvalidConnectionException {
        circuit.connect(out(a), in(and, 0));
        circuit.connect(out(and), in(led, 0));
        circuit.removeComponent(and);
        assertNull(circuit.getComponent("g1"));
        assertTrue(circuit.getWires().isEmpty());
        assertFalse(in(led, 0).isConnected());
    }

    /**
     * Two gates that feed each other form a feedback loop; a single wire between them does not.
     *
     * @throws InvalidConnectionException if a connection that must be accepted is refused
     * @throws InvalidValueException if the second gate cannot be added
     **/
    @Test
    public void findsALoopOfTwoGates() throws InvalidConnectionException, InvalidValueException {
        Gate nor = new NorGate("g2", 0, 0);
        circuit.addComponent(nor);
        circuit.connect(out(nor), in(and, 0));
        assertFalse("one wire is not a loop", circuit.hasFeedback());
        circuit.connect(out(and), in(nor, 0));
        assertTrue("the second wire closes the loop", circuit.hasFeedback());
    }

    /**
     * A circuit that is saved and loaded has the same components and wires, and can still be changed.
     *
     * @throws Exception if saving or loading fails
     **/
    @Test
    public void canBeSavedAndLoaded() throws Exception {
        circuit.connect(out(a), in(led, 0));

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream output = new ObjectOutputStream(bytes);
        output.writeObject(circuit);
        output.close();
        ObjectInputStream input = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()));
        Circuit loaded = (Circuit) input.readObject();
        input.close();

        assertEquals(3, loaded.getComponents().size());
        assertEquals("A.out0 -> L1.in0", loaded.getWires().get(0).toString());
        loaded.addComponent(new Led("L2", 0, 0));     // fails if the transient list was not recreated
        assertEquals(4, loaded.getComponents().size());
    }

    /**
     * Returns the first output pin of a component.
     *
     * @param component the component
     * @return its output pin 0
     **/
    private static Pin out(Component component) {
        return component.getOutputs().get(0);
    }

    /**
     * Returns one input pin of a component.
     *
     * @param component the component
     * @param index     the position of the pin, starting at 0
     * @return the input pin
     **/
    private static Pin in(Component component, int index) {
        return component.getInputs().get(index);
    }
}
