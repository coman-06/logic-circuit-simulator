/*
    File: BoxesTest.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import org.junit.Test;

import circuitsim.edit.CommandHistory;
import circuitsim.edit.DataCommand;
import circuitsim.edit.SettingsCommand;
import circuitsim.exceptions.CircuitException;
import circuitsim.io.CircuitFileManager;
import circuitsim.sim.Simulator;

/**
 * Tests the larger components: register, counter, adder, multiplexer, RAM and ROM. Each one is compared with the same
 * calculation written in Java, for many sizes and random inputs.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class BoxesTest {

    /** Always the same random numbers, so that a mistake can be found again. **/
    private final Random random = new Random(5);

    /**
     * The adder gives the sum and the carry.
     *
     * @throws CircuitException if a setting is refused
     **/
    @Test
    public void adderAdds() throws CircuitException {
        for (int bits = 1; bits <= Pin.MAX_BITS; bits++) {
            Component adder = create(ComponentType.ADDER, "bits", bits);
            for (int round = 0; round < 100; round++) {
                int a = random.nextInt(1 << bits);
                int b = round == 0 ? (1 << bits) - 1 : random.nextInt(1 << bits);
                int carry = random.nextInt(2);
                tick(adder, a, b, carry);
                int sum = a + b + carry;
                assertEquals(sum % (1 << bits), adder.getOutputs().get(0).getNumber());
                assertEquals(sum / (1 << bits), adder.getOutputs().get(1).getNumber());
            }
        }
    }

    /**
     * The multiplexer shows the chosen input.
     *
     * @throws CircuitException if a setting is refused
     **/
    @Test
    public void multiplexerChooses() throws CircuitException {
        for (int select = 1; select <= 3; select++) {
            Component multiplexer = create(ComponentType.MULTIPLEXER, "select", select, "bits", 5);
            int count = 1 << select;
            assertEquals(count + 1, multiplexer.getInputs().size());
            assertEquals("SEL", multiplexer.getPinLabel(multiplexer.getInputs().get(count)));
            for (int round = 0; round < 50; round++) {
                int[] values = new int[count + 1];
                for (int i = 0; i < count; i++) {
                    values[i] = random.nextInt(32);
                }
                values[count] = random.nextInt(count);
                tick(multiplexer, values);
                assertEquals(values[values[count]], multiplexer.getOutputs().get(0).getNumber());
            }
        }
    }

    /**
     * The register, the counter and the RAM change only at a rising edge, and only if their other inputs allow it.
     *
     * @throws CircuitException if a setting is refused
     **/
    @Test
    public void memoriesFollowTheClock() throws CircuitException {
        Component register = create(ComponentType.REGISTER, "bits", 6);
        Component counter = create(ComponentType.COUNTER, "bits", 3);
        Component ram = create(ComponentType.RAM, "address", 3, "bits", 9);
        int stored = 0;
        int count = 0;
        int[] words = new int[8];
        int previous = 0;
        for (int round = 0; round < 5000; round++) {
            int d = random.nextInt(64);
            int enable = random.nextInt(4) == 0 ? 0 : 1;
            int clear = random.nextInt(12) == 0 ? 1 : 0;
            int address = random.nextInt(8);
            int word = random.nextInt(512);
            int clock = random.nextInt(2);
            if (clock == 1 && previous == 0) {
                stored = clear == 1 ? 0 : enable == 1 ? d : stored;
                count = clear == 1 ? 0 : (count + enable) % 8;
                words[address] = enable == 1 ? word : words[address];
            }
            previous = clock;
            tick(register, d, enable, clear, clock);
            tick(counter, enable, clear, clock);
            tick(ram, address, word, enable, clock);
            assertEquals(stored, register.getOutputs().get(0).getNumber());
            assertEquals(count, counter.getOutputs().get(0).getNumber());
            assertEquals(count == 7 && enable == 1, counter.getOutputs().get(1).getValue());
            assertEquals(words[address], ram.getOutputs().get(0).getNumber());
            if (round % 1000 == 999) {                      // after a reset everything is 0 again
                register.reset();
                counter.reset();
                ram.reset();
                stored = 0;
                count = 0;
                words = new int[8];
                previous = 0;
            }
        }
        assertTrue(register.hasMemory() && counter.hasMemory() && ram.hasMemory());
        assertFalse(create(ComponentType.ROM).hasMemory());
    }

    /**
     * EN counts as 1 while it has no wire, also after a wire was deleted and after a reset.
     *
     * @throws CircuitException if the circuit is wrong
     **/
    @Test
    public void enableIsOneWithoutWire() throws CircuitException {
        Circuit circuit = load("COMPONENT COUNTER K 0 0 bits=8", "COMPONENT CLOCK C 0 0 1", "COMPONENT SWITCH S 0 0",
                "COMPONENT NUMBER_OUT V 0 0 bits=8", "WIRE C.out0 K.in2", "WIRE K.out0 V.in0");
        Simulator simulator = new Simulator(circuit);
        assertTrue(count(simulator, 40) >= 15);
        circuit.connect(circuit.getComponent("S").getOutputs().get(0), circuit.getComponent("K").getInputs().get(0));
        simulator.reset();
        assertEquals("S is 0", 0, count(simulator, 40));
        circuit.disconnect(circuit.getComponent("K").getInputs().get(0).getWire());
        assertTrue(count(simulator, 40) >= 15);
        simulator.reset();
        assertTrue(count(simulator, 40) >= 15);
    }

    /**
     * The words of a ROM are read at the right addresses, saved, copied, and refused if they are wrong.
     *
     * @throws CircuitException if a good text is refused
     **/
    @Test
    public void romKeepsItsWords() throws CircuitException {
        for (int address = 1; address <= 8; address++) {
            for (int bits = 1; bits <= Pin.MAX_BITS; bits++) {
                int[] words = new int[1 << address];
                StringBuilder data = new StringBuilder();
                for (int i = 0; i < words.length; i++) {
                    words[i] = random.nextInt(3) == 0 ? 0 : random.nextInt(1 << bits);
                    data.append(i == 0 ? "" : ",").append(Pin.toText(words[i], bits));
                }
                Circuit circuit = load("COMPONENT ROM R 0 0 address=" + address + " bits=" + bits + " data=" + data);
                String text = new CircuitFileManager().toText(circuit);
                for (Circuit same : new Circuit[] {circuit, load(text.split("\n")), circuit.copy()}) {
                    Component rom = same.getComponent("R");
                    assertEquals(text, new CircuitFileManager().toText(same));
                    for (int i = 0; i < words.length; i++) {
                        tick(rom, i);
                        assertEquals(words[i], rom.getOutputs().get(0).getNumber());
                    }
                }
            }
        }
        String[][] wrong = {{"ROM R 0 0 data=10", "does not fit in 4 bits"}, {"ROM R 0 0 data=G", "not a hexadecimal"},
            {"ROM R 0 0 data=1,,2", "not a hexadecimal"}, {"ROM R 0 0 data=1,", "not a hexadecimal"},
            {"ROM R 0 0 address=1 data=1,2,3", "only 2 addresses"}, {"ROM R 0 0 data=1 data=2", "appears twice"},
            {"ROM R 0 0 data=-1", "not a hexadecimal"}, {"RAM R 0 0 data=1", "no contents"},
            {"ROM R 0 0 address=9", "between 1 and 8"}, {"MUX R 0 0 select=4", "between 1 and 3"},
            {"LED L 0 0 data=1", "no contents"}};
        for (String[] line : wrong) {
            try {
                load("COMPONENT " + line[0]);
                fail(line[0] + " was accepted");
            } catch (CircuitException e) {
                assertTrue(line[0] + ": " + e.getMessage(), e.getMessage().contains(line[1]));
            }
        }
        assertEquals("short words and spaces are accepted", "COMPONENT ROM R 0 0 address=4 bits=8 data=0A,FF\n",
                new CircuitFileManager().toText(load("COMPONENT ROM R 0 0 bits=8 data=a,00ff,0")));
    }

    /**
     * Undo brings back the words that were lost when a ROM became smaller, and the words before a change.
     *
     * @throws CircuitException if a change is refused
     **/
    @Test
    public void undoBringsTheWordsBack() throws CircuitException {
        Circuit circuit = load("COMPONENT ROM R 0 0 address=3 bits=8 data=11,22,33,44,55,66,77,88");
        CommandHistory history = new CommandHistory();
        Component rom = circuit.getComponent("R");
        history.perform(new SettingsCommand(circuit, rom, settings("address", 1, "bits", 4)));
        assertEquals("1,2", rom.getData());
        history.perform(new DataCommand(circuit, rom, " 7 , 9 "));
        assertEquals("7,9", rom.getData());
        history.undo();
        assertEquals("1,2", rom.getData());
        history.undo();
        assertEquals("11,22,33,44,55,66,77,88", rom.getData());
        history.redo();
        history.redo();
        assertEquals("7,9", rom.getData());
        try {
            history.perform(new DataCommand(circuit, rom, "1,2,3"));
            fail("3 words were accepted");
        } catch (CircuitException e) {
            assertEquals("7,9", rom.getData());
        }
    }

    /**
     * The examples with buses do what they promise.
     *
     * @throws Exception if an example cannot be read
     **/
    @Test
    public void examplesWork() throws Exception {
        CircuitFileManager manager = new CircuitFileManager();
        Circuit alu = manager.load(new File("examples/alu.circ"));
        Simulator simulator = new Simulator(alu);
        for (int round = 0; round < 60; round++) {
            int a = random.nextInt(256);
            int b = random.nextInt(256);
            int[] results = {(a + b) % 256, a & b, a | b, a ^ b};
            set(alu, "A", a);
            set(alu, "B", b);
            set(alu, "OP", round % 4);
            simulator.settle();
            assertEquals(results[round % 4], show(alu, "RESULT"));
            assertEquals(a + b > 255 ? 1 : 0, show(alu, "CARRY"));
        }

        Circuit accumulator = manager.load(new File("examples/accumulator.circ"));
        simulator = new Simulator(accumulator);
        int total = 0;
        for (int i = 1; i <= 30; i++) {
            set(accumulator, "X", i);
            simulator.settle();
            ((Interactive) accumulator.getComponent("ADD")).press(0);
            simulator.settle();
            ((Interactive) accumulator.getComponent("ADD")).release();
            simulator.settle();
            total += i;
            assertEquals(total % 256, show(accumulator, "TOTAL"));
        }

        Circuit ram = manager.load(new File("examples/ram.circ"));
        simulator = new Simulator(ram);
        for (int write = 1; write >= 0; write--) {
            set(ram, "WRITE", write);
            for (int i = 0; i < 16; i++) {
                set(ram, "ADDRESS", i);
                set(ram, "DATA", write == 1 ? 200 - i : 0);
                simulator.settle();
                set(ram, "CLOCK", 1);
                simulator.settle();
                set(ram, "CLOCK", 0);
                simulator.settle();
                assertEquals(200 - i, show(ram, "WORD"));
            }
        }

        Circuit show = manager.load(new File("examples/light_show.circ"));
        simulator = new Simulator(show);
        int[] words = {0x01, 0x02, 0x04, 0x08, 0x10, 0x20, 0x40, 0x80, 0x81, 0x42, 0x24, 0x18, 0x24, 0x42, 0x81, 0xFF};
        for (int tick = 1; tick <= 200; tick++) {
            simulator.tick();
            if (tick % 8 == 2 && tick > 8) {                // the clock rises at tick 4, 12, 20...
                int lights = 0;
                for (int i = 0; i < 8; i++) {
                    lights |= show(show, "L" + i) << i;
                }
                assertEquals("tick " + tick, words[tick / 8 % 16], lights);
            }
        }
    }

    /** Lets a simulation run and returns how much the display V went up. **/
    private int count(Simulator simulator, int ticks) {
        for (int i = 0; i < 3; i++) {
            simulator.tick();
        }
        int start = show(simulator.getCircuit(), "V");
        for (int i = 0; i < ticks; i++) {
            simulator.tick();
        }
        return show(simulator.getCircuit(), "V") - start;
    }

    /** Sets a switch, a push button or a number input. **/
    private void set(Circuit circuit, String label, int number) {
        ((InputComponent) circuit.getComponent(label)).setNumber(number);
    }

    /** Reads an LED or a number display. **/
    private int show(Circuit circuit, String label) {
        return ((OutputComponent) circuit.getComponent(label)).getNumber();
    }

    /** Puts numbers at the inputs of a component and lets it work for one tick. **/
    private void tick(Component component, int... values) {
        for (int i = 0; i < values.length; i++) {
            component.getInputs().get(i).setNumber(values[i]);
        }
        component.computeNext();
        component.commit();
    }

    /** Creates a component with some settings: names and values, one after the other. **/
    private Component create(ComponentType type, Object... settings) throws CircuitException {
        Component component = ComponentFactory.create(type, "X", 0, 0);
        component.changeSettings(settings(settings));
        return component;
    }

    /** Makes a list of settings: names and values, one after the other. **/
    private Map<String, Integer> settings(Object... settings) {
        Map<String, Integer> values = new HashMap<String, Integer>();
        for (int i = 0; i < settings.length; i += 2) {
            values.put((String) settings[i], (Integer) settings[i + 1]);
        }
        return values;
    }

    /** Reads a circuit from lines of text. **/
    private Circuit load(String... lines) throws CircuitException {
        try {
            return new CircuitFileManager().load(new BufferedReader(new StringReader(String.join("\n", lines))));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
