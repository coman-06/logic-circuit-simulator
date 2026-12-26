/*
    File: LayoutTest.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.logic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.awt.Point;
import java.awt.Rectangle;
import java.io.BufferedReader;
import java.io.File;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.Test;

import circuitsim.exceptions.InvalidConnectionException;
import circuitsim.io.BlockLibrary;
import circuitsim.io.CircuitFileManager;
import circuitsim.model.BlockDefinition;
import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.ComponentFactory;
import circuitsim.model.ComponentType;
import circuitsim.model.Geometry;
import circuitsim.model.Pin;
import circuitsim.model.SubCircuit;
import circuitsim.model.Wire;

/**
 * Unit tests for {@link Layout} with circuits that do not come from formulas: loops, blocks, pins without a wire.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class LayoutTest {

    /**
     * In a latch no wire is hidden, and arranging it again changes nothing.
     *
     * @throws Exception if the circuit is refused
     **/
    @Test
    public void arrangesALatch() throws Exception {
        Circuit circuit = read("COMPONENT SWITCH S 0 0\nCOMPONENT SWITCH R 0 0\nCOMPONENT NOR n1 0 0\n"
                + "COMPONENT NOR n2 0 0\nCOMPONENT LED Q 0 0\nCOMPONENT LED P 0 0\nWIRE R.out0 n1.in0\n"
                + "WIRE n2.out0 n1.in1\nWIRE S.out0 n2.in1\nWIRE n1.out0 n2.in0\n"
                + "WIRE n1.out0 Q.in0\nWIRE n2.out0 P.in0\n");
        assertTrue(new Layout(circuit).arrange());
        checkPlaces(circuit);
        assertEquals(0, countHidden(circuit));
        String first = new CircuitFileManager().toText(circuit);
        assertTrue(new Layout(circuit).arrange());
        assertEquals(first, new CircuitFileManager().toText(circuit));
    }

    /**
     * An empty circuit is accepted, and one that is too large is refused without moving anything.
     *
     * @throws Exception if a circuit is refused
     **/
    @Test
    public void knowsWhenACircuitDoesNotFit() throws Exception {
        assertTrue(new Layout(new Circuit()).arrange());
        StringBuilder text = new StringBuilder("COMPONENT NOT g0 60 60\n");
        for (int i = 1; i < 30; i++) {
            text.append("COMPONENT NOT g" + i + " 60 60\nWIRE g" + (i - 1) + ".out0 g" + i + ".in0\n");
        }
        Circuit circuit = read(text.toString());
        String before = new CircuitFileManager().toText(circuit);
        assertFalse(new Layout(circuit).arrange());
        assertEquals(before, new CircuitFileManager().toText(circuit));
    }

    /**
     * Random circuits with all kinds of components: nothing overlaps, everything is on the board, and few wires are
     * hidden.
     *
     * @throws Exception if a correct component is refused
     **/
    @Test
    public void arrangesRandomCircuits() throws Exception {
        List<BlockDefinition> blocks = new ArrayList<BlockDefinition>(new BlockLibrary(new File("none")).getBlocks());
        ComponentType[] types = ComponentType.values();
        int arranged = 0;
        int wires = 0;
        int hidden = 0;
        for (int seed = 0; seed < 150; seed++) {
            Random random = new Random(seed);
            Circuit circuit = new Circuit();
            int count = 1 + random.nextInt(14);
            for (int i = 0; i < count; i++) {
                ComponentType type = types[random.nextInt(types.length)];
                circuit.addComponent(type == ComponentType.BLOCK
                        ? new SubCircuit(blocks.get(random.nextInt(blocks.size())), "c" + i, 0, 0)
                        : ComponentFactory.create(type, "c" + i, 0, 0));
            }
            connect(circuit, random, count * 2);
            if (new Layout(circuit).arrange()) {
                arranged++;
                checkPlaces(circuit);
                wires += circuit.getWires().size();
                hidden += countHidden(circuit);
            }
        }
        assertTrue("arranged " + arranged, arranged >= 145);
        assertTrue(hidden + " of " + wires + " wires are hidden", hidden * 20 <= wires);
    }

    /** Draws random wires; the ones that are not allowed are skipped. **/
    private void connect(Circuit circuit, Random random, int count) {
        List<Component> all = new ArrayList<Component>(circuit.getComponents());
        for (int i = 0; i < count; i++) {
            List<Pin> outputs = all.get(random.nextInt(all.size())).getOutputs();
            List<Pin> inputs = all.get(random.nextInt(all.size())).getInputs();
            if (!outputs.isEmpty() && !inputs.isEmpty()) {
                try {
                    circuit.connect(outputs.get(random.nextInt(outputs.size())),
                            inputs.get(random.nextInt(inputs.size())));
                } catch (InvalidConnectionException e) {
                    // the input already has a wire
                }
            }
        }
    }

    /** Checks that the components are on the board and on the grid, and do not touch. **/
    private void checkPlaces(Circuit circuit) {
        for (Component component : circuit.getComponents()) {
            Rectangle place = Geometry.getBounds(component);
            assertTrue("on the board: " + place, new Rectangle(0, 0, 2000, 1400).contains(place));
            assertEquals("on the grid", 0, place.x % Geometry.GRID + place.y % Geometry.GRID);
            for (Component other : circuit.getComponents()) {
                assertFalse("overlap", component != other && place.intersects(Geometry.getBounds(other)));
            }
        }
    }

    /** Counts the wires that pass behind a component. **/
    private int countHidden(Circuit circuit) {
        int count = 0;
        for (Wire wire : circuit.getWires()) {
            Point[] path = Geometry.getWirePath(wire);
            boolean isHidden = false;
            for (int i = 1; i < path.length; i++) {
                Rectangle part = new Rectangle(path[i - 1]);
                part.add(path[i]);
                part.grow(1, 1);
                for (Component component : circuit.getComponents()) {
                    isHidden |= !wire.isAttachedTo(component) && part.intersects(Geometry.getBounds(component));
                }
            }
            count += isHidden ? 1 : 0;
        }
        return count;
    }

    /** Reads a circuit from a text. **/
    private Circuit read(String text) throws Exception {
        return new CircuitFileManager().load(new BufferedReader(new StringReader(text)));
    }
}
