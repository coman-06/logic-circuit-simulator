/*
    File: BusTest.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.BufferedReader;
import java.io.File;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.Test;

import circuitsim.exceptions.CircuitException;
import circuitsim.io.CircuitFileManager;
import circuitsim.io.Session;
import circuitsim.io.SessionManager;
import circuitsim.sim.Simulator;
import circuitsim.sim.TruthTable;
import circuitsim.sim.TruthTableGenerator;

/**
 * Tests the wires with several bits and the components that belong to them.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class BusTest {

    /** Always the same random numbers, so that a mistake can be found again. **/
    private final Random random = new Random(3);

    /**
     * A gate with several bits gives the same result as the operators of Java, for every width and random values.
     *
     * @throws CircuitException if a setting is refused
     **/
    @Test
    public void gatesWorkOnEveryBit() throws CircuitException {
        ComponentType[] types = {ComponentType.AND, ComponentType.NAND, ComponentType.OR, ComponentType.NOR,
            ComponentType.XOR, ComponentType.XNOR, ComponentType.NOT};
        for (ComponentType type : types) {
            for (int bits = 1; bits <= Pin.MAX_BITS; bits++) {
                Component gate = ComponentFactory.create(type, "g1", 0, 0);
                int count = type == ComponentType.NOT ? 1 : 2 + random.nextInt(3);
                Map<String, Integer> values = settings("bits", bits);
                if (type != ComponentType.NOT) {
                    values.put("inputs", count);
                }
                gate.changeSettings(values);
                assertEquals(count, gate.getInputs().size());
                for (int round = 0; round < 20; round++) {
                    int and = -1;
                    int or = 0;
                    int xor = 0;
                    for (Pin input : gate.getInputs()) {
                        input.setNumber(random.nextInt(1 << bits));
                        and &= input.getNumber();
                        or |= input.getNumber();
                        xor ^= input.getNumber();
                    }
                    int[] results = {and, ~and, or, ~or, xor, ~xor, ~or};
                    gate.computeNext();
                    gate.commit();
                    int expected = results[java.util.Arrays.asList(types).indexOf(type)] & ((1 << bits) - 1);
                    assertEquals(type + " with " + bits + " bits", expected, gate.getOutputs().get(0).getNumber());
                }
            }
        }
    }

    /**
     * Splitting a number and joining its parts gives the number back, for every allowed combination of parts and bits.
     *
     * @throws CircuitException if an allowed setting is refused
     **/
    @Test
    public void joinerPutsTheSplitPartsTogether() throws CircuitException {
        int combinations = 0;
        for (int parts = 2; parts <= Pin.MAX_BITS; parts++) {
            for (int bits = 1; bits <= Pin.MAX_BITS / 2; bits++) {
                Circuit circuit = new Circuit();
                Map<String, Integer> values = settings("parts", parts);
                values.put("bits", bits);
                NumberInput number = (NumberInput) add(circuit, ComponentType.NUMBER_INPUT, "N1", null);
                Component splitter = add(circuit, ComponentType.SPLITTER, "P1", null);
                if (parts * bits > Pin.MAX_BITS) {
                    refuse(circuit, splitter, values, "at most 16 bits");
                    assertEquals("nothing was changed", 4, splitter.getOutputs().size());
                    continue;
                }
                combinations++;
                circuit.changeSettings(splitter, values);
                circuit.changeSettings(number, settings("bits", parts * bits));
                Component joiner = add(circuit, ComponentType.JOINER, "J1", values);
                NumberDisplay display = (NumberDisplay) add(circuit, ComponentType.NUMBER_DISPLAY, "V1",
                        settings("bits", parts * bits));
                connect(circuit, "N1.out0 P1.in0", "J1.out0 V1.in0");
                for (int i = 0; i < parts; i++) {
                    connect(circuit, "P1.out" + i + " J1.in" + i);
                }
                number.setNumber(random.nextInt(1 << (parts * bits)));
                Simulator simulator = new Simulator(circuit);
                for (int i = 0; i < 4; i++) {
                    simulator.tick();
                }
                assertEquals(parts + " parts of " + bits, number.getNumber(), display.getNumber());
                assertEquals("the top part has the highest bits", number.getNumber() >> ((parts - 1) * bits),
                        splitter.getOutputs().get(0).getNumber());
            }
        }
        assertTrue(combinations > 30);
        Component splitter = ComponentFactory.create(ComponentType.SPLITTER, "P1", 0, 0);
        splitter.changeSettings(settings("bits", 2));
        assertEquals("7-6", splitter.getPinLabel(splitter.getOutputs().get(0)));
        assertEquals("7-0", splitter.getPinLabel(splitter.getInputs().get(0)));
    }

    /**
     * A wire needs the same number of bits at both ends, and a setting cannot change while a wire is in the way.
     *
     * @throws CircuitException if an allowed change is refused
     **/
    @Test
    public void widthsMustAgree() throws CircuitException {
        Circuit circuit = new Circuit();
        Component number = add(circuit, ComponentType.NUMBER_INPUT, "N1", null);
        Component led = add(circuit, ComponentType.LED, "L1", null);
        Component display = add(circuit, ComponentType.NUMBER_DISPLAY, "V1", null);
        try {
            circuit.connect(number.getOutputs().get(0), led.getInputs().get(0));
            fail("4 bits were connected to 1 bit");
        } catch (CircuitException e) {
            assertTrue(e.getMessage(), e.getMessage().startsWith("N1.out0 has 4 bits, but L1.in0 has 1 bit."));
        }
        circuit.connect(number.getOutputs().get(0), display.getInputs().get(0));
        refuse(circuit, number, settings("bits", 5), "Delete the wire N1.out0 -> V1.in0 first");
        refuse(circuit, number, settings("bits", 17), "must be between 1 and 16");
        refuse(circuit, number, settings("size", 4), "has no setting");
        refuse(circuit, led, settings("bits", 1), "has no setting");
        circuit.changeSettings(number, settings("bits", 4));            // the same number: the wire can stay
        assertEquals(1, circuit.getWires().size());
    }

    /**
     * The user can write a value as a decimal or a hexadecimal number, but only one that fits.
     *
     * @throws CircuitException if a good text is refused
     **/
    @Test
    public void numbersAreRead() throws CircuitException {
        assertEquals(12, NumberInput.parse(" 12 ", 4));
        assertEquals(255, NumberInput.parse("0xfF", 8));
        for (String text : new String[] {"16", "-1", "0x10", "", "0x", "ten", "99999999999", "0x-1", "1.5"}) {
            try {
                NumberInput.parse(text, 4);
                fail(text + " was accepted");
            } catch (CircuitException e) {
                assertTrue(e.getMessage().endsWith("."));
            }
        }
        NumberInput input = new NumberInput("N1", 0, 0);
        input.press(3);
        input.press(0);
        input.release();
        assertEquals(9, input.getNumber());
        input.press(3);
        assertEquals(1, input.getNumber());
    }

    /**
     * A truth table has a row for every value of a number, and writes the numbers in hexadecimal.
     *
     * @throws CircuitException if the circuit is wrong
     **/
    @Test
    public void truthTableWithNumbers() throws CircuitException {
        Circuit circuit = load("COMPONENT NUMBER_IN A 0 0 bits=5", "COMPONENT SWITCH B 0 80",
                "COMPONENT NOT g1 100 0 bits=5", "COMPONENT NUMBER_OUT X 200 0 bits=5", "COMPONENT LED Y 200 80",
                "WIRE A.out0 g1.in0", "WIRE g1.out0 X.in0", "WIRE B.out0 Y.in0");
        TruthTable table = new TruthTableGenerator().generate(circuit);
        assertEquals("[A, B, X, Y]", table.getColumnNames().toString());
        assertEquals(64, table.getRowCount());
        assertTrue(table.hasNumbers());
        for (int row = 0; row < 64; row++) {
            assertEquals(String.format("%02X", row / 2), table.getValue(row, 0));
            assertEquals("" + row % 2, table.getValue(row, 1));
            assertEquals(String.format("%02X", 31 - row / 2), table.getValue(row, 2));
            assertEquals("" + row % 2, table.getValue(row, 3));
        }
        circuit.addComponent(ComponentFactory.create(ComponentType.NUMBER_INPUT, "C", 0, 0));
        try {
            new TruthTableGenerator().generate(circuit);
            fail("10 input bits were accepted");
        } catch (CircuitException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("at most 8 inputs"));
        }
    }

    /**
     * The number inputs and displays of a circuit become pins of its block, with the same number of bits.
     *
     * @throws CircuitException if the block is refused
     **/
    @Test
    public void blocksHaveBuses() throws CircuitException {
        Circuit inside = load("COMPONENT NUMBER_IN A 0 0 bits=6", "COMPONENT NUMBER_IN B 0 80 bits=6",
                "COMPONENT XOR g1 200 0 bits=6", "COMPONENT NUMBER_OUT X 400 0 bits=6", "WIRE A.out0 g1.in0",
                "WIRE B.out0 g1.in1", "WIRE g1.out0 X.in0");
        SubCircuit block = new SubCircuit(new BlockDefinition("MIX", inside), "U1", 0, 0);
        assertEquals(6, block.getInputs().get(1).getBits());
        assertEquals(6, block.getOutputs().get(0).getBits());
        block.getInputs().get(0).setNumber(0b101010);
        block.getInputs().get(1).setNumber(0b110011);
        block.computeNext();
        block.commit();
        assertEquals(0b101010 ^ 0b110011, block.getOutputs().get(0).getNumber());
        Circuit outside = new Circuit();
        outside.addComponent(block);
        String text = new CircuitFileManager().toText(outside);
        assertEquals(text, new CircuitFileManager().toText(load(text.split("\n"))));
    }

    /**
     * Files keep the settings, a circuit without new components is written as before, and wrong settings are refused.
     *
     * @throws CircuitException if a good file is refused
     **/
    @Test
    public void filesKeepTheSettings() throws CircuitException {
        String text = "COMPONENT AND g1 0 0 3\nCOMPONENT AND g2 0 0\nCOMPONENT AND g3 0 0 4 bits=8\n"
                + "COMPONENT NOT g4 0 0 bits=16\nCOMPONENT CLOCK C1 0 0 7\nCOMPONENT SPLITTER P1 0 0 parts=2 bits=8\n"
                + "COMPONENT JOINER J1 0 0 parts=16 bits=1\nCOMPONENT NUMBER_IN N1 0 0 bits=1\n"
                + "COMPONENT NUMBER_OUT V1 0 0 bits=16\nWIRE g4.out0 V1.in0\n";
        assertEquals(text, new CircuitFileManager().toText(load(text.split("\n"))));
        assertEquals("the names are accepted too", "COMPONENT AND g1 0 0 3\n",
                new CircuitFileManager().toText(load("COMPONENT AND g1 0 0 bits=1 inputs=3")));
        String[][] wrong = {{"AND g1 0 0 bits=17", "must be between 1 and 16"}, {"AND g1 0 0 bits=", "whole number"},
            {"AND g1 0 0 bits=2 bits=3", "appears twice"}, {"AND g1 0 0 3 inputs=3", "appears twice"},
            {"AND g1 0 0 bits=2 3", "unexpected text 3"}, {"AND g1 0 0 =3", "unexpected text =3"},
            {"NOT g1 0 0 1", "unexpected text 1"}, {"NOT g1 0 0 inputs=1", "has no setting"},
            {"SPLITTER P1 0 0 parts=5 bits=4", "at most 16 bits"}, {"SPLITTER P1 0 0 4", "unexpected text 4"},
            {"LED L1 0 0 bits=4", "unexpected text bits=4"}, {"SWITCH S1 0 0 4", "unexpected text 4"},
            {"NUMBER_IN N1 0 0 bits=-1", "negative"}, {"NUMBER_IN N1 0 0 bits=3 parts=2", "has no setting"}};
        for (String[] line : wrong) {
            try {
                load("COMPONENT " + line[0]);
                fail(line[0] + " was accepted");
            } catch (CircuitException e) {
                assertTrue(line[0] + ": " + e.getMessage(), e.getMessage().contains(line[1]));
            }
        }
    }

    /**
     * A session saved before the buses were added opens with the same values in every pin, and goes on in the same way.
     *
     * @throws Exception if the files cannot be read
     **/
    @Test
    public void oldSessionsStillWork() throws Exception {
        Session session = new SessionManager().load(new File("test/data/session-one-bit.ser"));
        List<String> lines = Files.readAllLines(new File("test/data/session-one-bit.txt").toPath(),
                StandardCharsets.UTF_8);
        String text = new CircuitFileManager().toText(session.getCircuit());
        assertEquals(lines.get(0), text.replace("\n", "|"));
        for (String expected : lines.subList(1, lines.size())) {
            StringBuilder values = new StringBuilder();
            for (Component component : session.getCircuit().getComponents()) {
                for (Pin pin : component.getInputs()) {
                    values.append(pin.getNumber());
                }
                for (Pin pin : component.getOutputs()) {
                    values.append(pin.getNumber());
                }
                values.append(" ");
            }
            assertEquals(expected, values.toString());
            session.getSimulator().tick();
        }
    }

    /** Starts a list of settings. **/
    private Map<String, Integer> settings(String name, int value) {
        Map<String, Integer> values = new HashMap<String, Integer>();
        values.put(name, value);
        return values;
    }

    /** Adds a component with other settings than the usual ones; null keeps those. **/
    private Component add(Circuit circuit, ComponentType type, String label, Map<String, Integer> values)
            throws CircuitException {
        Component component = ComponentFactory.create(type, label, 0, 0);
        circuit.addComponent(component);
        if (values != null) {
            circuit.changeSettings(component, values);
        }
        return component;
    }

    /** Connects pins; every text has the name of an output and the name of an input. **/
    private void connect(Circuit circuit, String... wires) throws CircuitException {
        for (String wire : wires) {
            String[] names = wire.split("[ .]");
            circuit.connect(circuit.getComponent(names[0]).getOutputs().get(Integer.parseInt(names[1].substring(3))),
                    circuit.getComponent(names[2]).getInputs().get(Integer.parseInt(names[3].substring(2))));
        }
    }

    /** Checks that a change of the settings is refused with the right message. **/
    private void refuse(Circuit circuit, Component component, Map<String, Integer> values, String message) {
        try {
            circuit.changeSettings(component, values);
            fail(values + " was accepted");
        } catch (CircuitException e) {
            assertTrue(e.getMessage(), e.getMessage().contains(message));
        }
    }

    /** Reads a circuit from lines of text. **/
    private Circuit load(String... lines) throws CircuitException {
        try {
            return new CircuitFileManager().load(new BufferedReader(new StringReader(String.join("\n", lines))));
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
