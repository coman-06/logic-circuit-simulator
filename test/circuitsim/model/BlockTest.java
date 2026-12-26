/*
    File: BlockTest.java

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
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.Test;

import circuitsim.exceptions.CircuitException;
import circuitsim.exceptions.InvalidValueException;
import circuitsim.io.BlockLibrary;
import circuitsim.io.CircuitFileManager;
import circuitsim.sim.Simulator;
import circuitsim.sim.TruthTable;
import circuitsim.sim.TruthTableGenerator;

/**
 * Unit tests for the blocks: {@link BlockDefinition}, {@link SubCircuit} and {@link BlockLibrary}.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class BlockTest {

    /** Reads and writes circuits. **/
    private final CircuitFileManager manager = new CircuitFileManager();

    /**
     * Random circuits with loops, clocks and flip-flops: a block, a block inside a block and the same gates drawn
     * directly show the same values at every single tick.
     *
     * @throws CircuitException if a circuit cannot be built
     **/
    @Test
    public void aBlockIsExactlyAsFastAsItsGates() throws CircuitException {
        for (int seed = 0; seed < 60; seed++) {
            Random random = new Random(seed);
            Circuit direct = createRandomCircuit(random);
            Circuit once = wrap(new BlockDefinition("ONCE", direct));
            Circuit twice = wrap(new BlockDefinition("TWICE", once));
            Circuit copy = once.copy();                     // like a restored session
            Simulator[] simulators = {new Simulator(direct), new Simulator(once), new Simulator(twice),
                new Simulator(copy)};
            for (int tick = 0; tick < 120; tick++) {
                if (random.nextInt(6) == 0) {
                    String name = "S" + random.nextInt(3);
                    for (Simulator simulator : simulators) {
                        ((Switch) simulator.getCircuit().getComponent(name)).press(0);
                    }
                }
                if (tick == 80) {
                    for (Simulator simulator : simulators) {
                        simulator.reset();
                    }
                }
                String expected = null;
                for (Simulator simulator : simulators) {
                    simulator.tick();
                    String shown = readLeds(simulator.getCircuit());
                    expected = expected == null ? shown : expected;
                    assertEquals("seed " + seed + ", tick " + tick, expected, shown);
                }
            }
        }
    }

    /**
     * The adder with blocks gives the right sum for all the 256 pairs of numbers.
     *
     * @throws Exception if the example cannot be read
     **/
    @Test
    public void theAdderExampleAdds() throws Exception {
        Circuit circuit = manager.load(new File("examples/4_bit_adder.circ"));
        Simulator simulator = new Simulator(circuit);
        for (int a = 0; a < 16; a++) {
            for (int b = 0; b < 16; b++) {
                for (int bit = 0; bit < 4; bit++) {
                    ((Switch) circuit.getComponent("A" + bit)).setValue(((a >> bit) & 1) == 1);
                    ((Switch) circuit.getComponent("B" + bit)).setValue(((b >> bit) & 1) == 1);
                }
                simulator.settle();                         // must also wait for the gates inside the blocks
                int sum = ((SevenSegmentDisplay) circuit.getComponent("D1")).getDigit()
                        + (((Led) circuit.getComponent("CO")).isLit() ? 16 : 0);
                assertEquals(a + " + " + b, a + b, sum);
            }
        }
    }

    /**
     * The blocks that come with the program have the right truth tables.
     *
     * @throws Exception if a table cannot be calculated
     **/
    @Test
    public void builtInBlocksWork() throws Exception {
        File none = new File("does_not_exist.circ");
        for (BlockDefinition block : new BlockLibrary(none).getBlocks()) {
            Circuit circuit = wrap(block);
            assertFalse(circuit.hasMemory());
            TruthTable table = new TruthTableGenerator().generate(circuit);
            for (int row = 0; row < table.getRowCount(); row++) {
                int a = Integer.parseInt(table.getValue(row, 0));
                int b = Integer.parseInt(table.getValue(row, 1));
                int c = table.getInputCount() > 2 ? Integer.parseInt(table.getValue(row, 2)) : 0;
                String first = table.getValue(row, table.getInputCount());
                if (block.getName().equals("MUX")) {
                    assertEquals("" + (c == 1 ? b : a), first);
                } else {                                    // the carry comes before the sum in the alphabet
                    int sum = a + b + c;
                    assertEquals("" + sum / 2, first);
                    assertEquals("" + sum % 2, table.getValue(row, table.getInputCount() + 1));
                }
            }
        }
    }

    /**
     * The pins have the names of the switches and LEDs, from top to bottom, and a definition does not change when the
     * original circuit does.
     *
     * @throws CircuitException if a circuit cannot be built
     **/
    @Test
    public void definitionsAreIndependent() throws CircuitException {
        Circuit circuit = new Circuit();
        circuit.addComponent(new Switch("LOW", 0, 100));
        circuit.addComponent(new Switch("HIGH", 0, 20));
        circuit.addComponent(new Led("X", 100, 0));
        circuit.connect(circuit.getComponent("LOW").getOutputs().get(0), circuit.getComponent("X").getInputs().get(0));
        BlockDefinition definition = new BlockDefinition("TEST", circuit);
        circuit.removeComponent(circuit.getComponent("LOW"));
        SubCircuit block = new SubCircuit(definition, "U1", 0, 0);
        assertEquals("HIGH", block.getPinLabel(block.getInputs().get(0)));
        assertEquals("LOW", block.getPinLabel(block.getInputs().get(1)));
        block.getInputs().get(1).setValue(true);
        block.computeNext();
        block.commit();
        assertTrue(block.getOutputs().get(0).getValue());
        assertFalse("another block has its own circuit",
                new SubCircuit(definition, "U2", 0, 0).getInner().getWires().get(0).getFrom().getValue());
    }

    /**
     * Circuits that cannot be a block are refused, also when the size grows because of blocks inside blocks.
     *
     * @throws CircuitException if a circuit cannot be built
     **/
    @Test
    public void limitsAreChecked() throws CircuitException {
        Circuit circuit = new Circuit();
        refuse("X", circuit, "at least one LED");
        circuit.addComponent(new Led("L0", 0, 0));
        refuse("two words", circuit, "letters, digits");
        BlockDefinition definition = new BlockDefinition("X", circuit);
        Circuit doubled = null;
        for (int i = 0; i < 9; i++) {
            doubled = new Circuit();
            doubled.addComponent(new SubCircuit(definition, "U1", 0, 0));
            doubled.addComponent(new SubCircuit(definition, "U2", 0, 0));
            doubled.addComponent(new Led("L0", 0, 0));
            if (i < 8) {
                definition = new BlockDefinition("X", doubled);
            }
        }
        refuse("X", doubled, "too large");
        for (int i = 1; i < 9; i++) {
            circuit.addComponent(new Led("L" + i, 0, 0));
        }
        refuse("X", circuit, "at most 8");
    }

    /**
     * Two different blocks with the same name are kept apart in a file and in the library, and equal ones are not
     * repeated. The user's blocks are read again from their file.
     *
     * @throws Exception if a file cannot be read or written
     **/
    @Test
    public void namesDoNotClash() throws Exception {
        Circuit circuit = new Circuit();
        circuit.addComponent(new SubCircuit(createSmallBlock(ComponentType.AND), "U1", 0, 0));
        circuit.addComponent(new SubCircuit(createSmallBlock(ComponentType.OR), "U2", 200, 0));
        circuit.addComponent(new SubCircuit(createSmallBlock(ComponentType.AND), "U3", 400, 0));
        String text = manager.toText(circuit);
        assertEquals(3, text.split("DEFINE").length);
        Circuit loaded = manager.load(new BufferedReader(new StringReader(text)));
        assertEquals("SMALL_2", ((SubCircuit) loaded.getComponent("U2")).getDefinition().getName());
        assertEquals("the second file is the same", text, manager.toText(loaded));

        File file = File.createTempFile("blocks", ".circ");
        assertTrue(file.delete());
        BlockLibrary library = new BlockLibrary(file);
        int builtIn = library.getBlocks().size();
        library.addBlocksOf(circuit);
        library.addBlocksOf(loaded);
        assertEquals(builtIn + 2, library.getBlocks().size());
        library.add(createSmallBlock(ComponentType.NOR));
        BlockLibrary next = new BlockLibrary(file);
        next.loadOwnBlocks();
        assertEquals(builtIn + 1, next.getBlocks().size());
        assertTrue(next.isOwn("SMALL") && !next.isOwn("MUX"));
        next.remove("SMALL");
        next = new BlockLibrary(file);
        next.loadOwnBlocks();
        assertEquals(builtIn, next.getBlocks().size());
        assertTrue(file.delete());
    }

    /** Makes a block with one gate. **/
    private BlockDefinition createSmallBlock(ComponentType type) throws CircuitException {
        Circuit circuit = new Circuit();
        circuit.addComponent(new Switch("A", 0, 0));
        circuit.addComponent(new Led("X", 300, 0));
        circuit.addComponent(ComponentFactory.create(type, "g1", 100, 0));
        circuit.connect(circuit.getComponent("A").getOutputs().get(0), circuit.getComponent("g1").getInputs().get(0));
        circuit.connect(circuit.getComponent("g1").getOutputs().get(0), circuit.getComponent("X").getInputs().get(0));
        return new BlockDefinition("SMALL", circuit);
    }

    /** Checks that a circuit is refused as a block. **/
    private void refuse(String name, Circuit circuit, String message) {
        try {
            new BlockDefinition(name, circuit);
            fail("accepted " + name);
        } catch (InvalidValueException e) {
            assertTrue(e.getMessage(), e.getMessage().contains(message));
        }
    }

    /** Puts a block on an empty board, with a switch at every input and an LED at every output. **/
    private Circuit wrap(BlockDefinition definition) throws CircuitException {
        Circuit circuit = new Circuit();
        SubCircuit block = new SubCircuit(definition, "U1", 200, 0);
        circuit.addComponent(block);
        for (Pin pin : block.getInputs()) {
            Switch input = new Switch(block.getPinLabel(pin), 0, 80 * pin.getIndex());
            circuit.addComponent(input);
            circuit.connect(input.getOutputs().get(0), pin);
        }
        for (Pin pin : block.getOutputs()) {
            Led output = new Led(block.getPinLabel(pin), 400, 80 * pin.getIndex());
            circuit.addComponent(output);
            circuit.connect(pin, output.getInputs().get(0));
        }
        return circuit;
    }

    /** Makes a circuit with 3 switches, 3 LEDs and random parts and wires between them, also backwards. **/
    private Circuit createRandomCircuit(Random random) throws CircuitException {
        Circuit circuit = new Circuit();
        List<Component> parts = new ArrayList<Component>();
        for (int i = 0; i < 3; i++) {
            circuit.addComponent(new Switch("S" + i, 0, 80 * i));
        }
        ComponentType[] types = ComponentType.values();
        while (parts.size() < 8) {
            ComponentType type = types[random.nextInt(types.length)];
            if (type.getGroup().equals("GATES") || type == ComponentType.D_FLIP_FLOP || type == ComponentType.CLOCK) {
                Component part = ComponentFactory.create(type, "p" + parts.size(), 200, 100);
                parts.add(part);
                circuit.addComponent(part);
            }
        }
        for (Component part : parts) {
            for (Pin input : part.getInputs()) {
                int source = random.nextInt(parts.size() + 3);
                Component from = source < 3 ? circuit.getComponent("S" + source) : parts.get(source - 3);
                circuit.connect(from.getOutputs().get(random.nextInt(from.getOutputs().size())), input);
            }
        }
        for (int i = 0; i < 3; i++) {
            Led led = new Led("L" + i, 400, 80 * i);
            circuit.addComponent(led);
            Component from = parts.get(random.nextInt(parts.size()));
            circuit.connect(from.getOutputs().get(0), led.getInputs().get(0));
        }
        return circuit;
    }

    /** Writes the values of the three LEDs. **/
    private String readLeds(Circuit circuit) {
        String text = "";
        for (int i = 0; i < 3; i++) {
            text += ((Led) circuit.getComponent("L" + i)).isLit() ? "1" : "0";
        }
        return text;
    }
}
