/*
    File: VerilogWriterTest.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.verilog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.Test;

import circuitsim.exceptions.CircuitException;
import circuitsim.exceptions.InvalidValueException;
import circuitsim.io.CircuitFileManager;
import circuitsim.model.BlockDefinition;
import circuitsim.model.BusAdapter;
import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.ComponentFactory;
import circuitsim.model.ComponentType;
import circuitsim.model.InputComponent;
import circuitsim.model.OutputComponent;
import circuitsim.model.Pin;
import circuitsim.model.Setting;
import circuitsim.model.SevenSegmentDisplay;
import circuitsim.model.SubCircuit;
import circuitsim.sim.Simulator;

/**
 * Unit tests for {@link VerilogWriter}: the exported text is run by {@link VerilogSimulator} and must give the same
 * values as the circuit.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class VerilogWriterTest {

    /** The names of the examples whose clock goes directly to the parts. **/
    private static final String[] EXAMPLES = {"half_adder", "full_adder", "multiplexer", "blinker", "counter",
        "4_bit_adder", "alu", "accumulator", "light_show", "ram"};

    /** Reads circuits. **/
    private final CircuitFileManager fileManager = new CircuitFileManager();

    /**
     * Every example gives the same values in Verilog, for random inputs and clocks.
     *
     * @throws Exception if an example is refused
     **/
    @Test
    public void examplesWorkInVerilog() throws Exception {
        for (String name : EXAMPLES) {
            compare(name, read(readExample(name)), 150);
        }
    }

    /**
     * Hundreds of random circuits with all the kinds of components, and with blocks inside blocks.
     *
     * @throws Exception if a circuit is refused
     **/
    @Test
    public void randomCircuitsWorkInVerilog() throws Exception {
        BlockDefinition block = null;
        int blocks = 0;
        for (int seed = 0; seed < 400; seed++) {
            Random random = new Random(seed);
            Circuit circuit = createRandomCircuit(random, block);
            compare("seed " + seed, circuit, 25);
            try {
                block = new BlockDefinition("BLOCK" + seed % 3, circuit);
                blocks++;
            } catch (InvalidValueException e) {
                block = seed % 10 == 0 ? null : block;          // too many pins for a block
            }
        }
        assertTrue("only " + blocks + " blocks", blocks > 50);
    }

    /**
     * Labels that are words of Verilog, start with a digit or are used by the exporter itself get other names.
     *
     * @throws Exception if the circuit is refused
     **/
    @Test
    public void namesAreAllowedInVerilog() throws Exception {
        String text = "COMPONENT SWITCH module 20 40\nCOMPONENT SWITCH 1 20 120\nCOMPONENT DFF F 200 40\n"
                + "COMPONENT LED F_Q 380 40\nCOMPONENT LED n_1 380 120\nWIRE module.out0 F.in0\nWIRE 1.out0 F.in1\n"
                + "WIRE F.out0 F_Q.in0\nWIRE F.out1 n_1.in0\n";
        Circuit circuit = read(text);
        String verilog = VerilogWriter.toVerilog(circuit, "my circuit-1");
        assertTrue(verilog, verilog.contains("module my_circuit_1 ("));
        VerilogSimulator simulator = new VerilogSimulator(verilog);
        assertEquals(Arrays.asList("n_module", "n_1"), simulator.getPorts(true));
        assertEquals(Arrays.asList("F_Q", "n_1_2"), simulator.getPorts(false));
        simulator.set("n_module", 1);
        assertEquals(0, simulator.get("F_Q"));
        simulator.set("n_1", 1);
        assertEquals(1, simulator.get("F_Q"));
        assertEquals(0, simulator.get("n_1_2"));
    }

    /**
     * A clock becomes an input of the module. The clock inside a block becomes an input too, through all the levels.
     *
     * @throws Exception if the circuit is refused
     **/
    @Test
    public void clocksBecomeInputs() throws Exception {
        String text = "DEFINE A\nCOMPONENT CLOCK C1 20 40\nCOMPONENT COUNTER CNT1 200 40 bits=3\n"
                + "COMPONENT NUMBER_OUT V 400 40 bits=3\nWIRE C1.out0 CNT1.in2\nWIRE CNT1.out0 V.in0\nEND\n"
                + "DEFINE B\nCOMPONENT BLOCK U1 20 40 A\nCOMPONENT NUMBER_OUT W 200 40 bits=3\nWIRE U1.out0 W.in0\n"
                + "END\nCOMPONENT BLOCK U1 20 40 B\nCOMPONENT NUMBER_OUT X 200 40 bits=3\nWIRE U1.out0 X.in0\n";
        String verilog = VerilogWriter.toVerilog(read(text), "top");
        assertTrue(verilog, verilog.contains("// These inputs need a clock: U1_U1_C1\n"));
        VerilogSimulator simulator = new VerilogSimulator(verilog);
        for (int i = 0; i < 20; i++) {
            assertEquals(i % 8, simulator.get("X"));
            simulator.set("U1_U1_C1", 1);
            simulator.set("U1_U1_C1", 0);
        }
    }

    /**
     * Two different blocks with the same name become two modules; the same block used twice becomes one.
     *
     * @throws Exception if the circuit is refused
     **/
    @Test
    public void eachKindOfBlockIsOneModule() throws Exception {
        String verilog = VerilogWriter.toVerilog(read(readExample("4_bit_adder")), "FULL_ADDER");
        assertEquals(4, verilog.split("endmodule").length);     // half adder, full adder, the circuit, the end
        assertTrue(verilog, verilog.contains("module FULL_ADDER_2 ("));
        assertFalse(verilog, verilog.contains("clock"));
    }

    // ---------- helpers ----------

    /** Returns the text of an example. **/
    private String readExample(String name) throws Exception {
        StringBuilder text = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                getClass().getResourceAsStream("/" + name + ".circ"), StandardCharsets.UTF_8))) {
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                text.append(line).append("\n");
            }
        }
        return text.toString();
    }

    /** Reads a circuit from its text. **/
    private Circuit read(String text) throws Exception {
        String file = text.startsWith("#") ? text : CircuitFileManager.FORMAT_HEADER + "\n" + text;
        return fileManager.load(new BufferedReader(new StringReader(file)));
    }

    /**
     * Runs a circuit and its Verilog text side by side. The clocks of the circuit are replaced by switches, so that
     * both sides get the same clock at the same time.
     **/
    private void compare(String name, Circuit circuit, int steps) throws Exception {
        String verilog = VerilogWriter.toVerilog(circuit, "top");
        try {
            VerilogSimulator simulator = new VerilogSimulator(verilog);
            Circuit copy = read(fileManager.toText(circuit).replaceAll("COMPONENT CLOCK (\\w+ \\d+ \\d+).*",
                    "COMPONENT SWITCH $1"));
            List<InputComponent> clocks = new ArrayList<InputComponent>();
            List<InputComponent> inputs = new ArrayList<InputComponent>();
            for (Component component : copy.getComponents()) {
                if (component instanceof InputComponent) {
                    boolean isClock = component.getLabel().matches("C\\d*|CLK\\d*")
                            || component.getType() == ComponentType.PUSH_BUTTON;    // it is a clock in some examples
                    (isClock ? clocks : inputs).add((InputComponent) component);
                }
            }
            assertEquals(name, clocks.size() + inputs.size(), simulator.getPorts(true).size());
            Random random = new Random(1);
            check(name, copy, simulator);
            for (int i = 0; i < steps; i++) {
                for (InputComponent input : inputs) {
                    if (random.nextInt(3) == 0) {
                        input.setNumber(random.nextInt(1 << input.getBits()));
                        simulator.set(input.getLabel(), input.getNumber());
                    }
                }
                check(name + ", step " + i, copy, simulator);
                if (!clocks.isEmpty()) {
                    InputComponent clock = clocks.get(random.nextInt(clocks.size()));
                    clock.setNumber(1 - clock.getNumber());
                    simulator.set(clock.getLabel(), clock.getNumber());
                    check(name + ", clock " + i, copy, simulator);
                }
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            throw new AssertionError(name + ": " + e.getMessage() + "\n" + verilog, e);
        }
    }

    /** Lets the circuit settle and compares all its outputs. **/
    private void check(String name, Circuit circuit, VerilogSimulator simulator) throws CircuitException {
        new Simulator(circuit).settle();
        for (Component component : circuit.getComponents()) {
            if (component instanceof OutputComponent) {
                assertEquals(name + ", " + component.getLabel(), ((OutputComponent) component).getNumber(),
                        simulator.get(component.getLabel()));
            } else if (component instanceof SevenSegmentDisplay) {
                assertEquals(name + ", " + component.getLabel(), ((SevenSegmentDisplay) component).getDigit(),
                        simulator.get(component.getLabel()));
            }
        }
    }

    /** Creates a circuit. Its clocks go directly to the parts, and only registers can be part of a loop. **/
    private Circuit createRandomCircuit(Random random, BlockDefinition block) throws CircuitException {
        ComponentType[] types = ComponentType.values();
        Circuit circuit = new Circuit();
        circuit.addComponent(ComponentFactory.create(ComponentType.SWITCH, "C1", 20, 20));
        circuit.addComponent(ComponentFactory.create(ComponentType.SWITCH, "C2", 20, 60));
        List<Component> parts = new ArrayList<Component>();
        int count = 8 + random.nextInt(22);
        for (int i = 0; i < count; i++) {
            ComponentType type = types[random.nextInt(types.length)];
            if (type == ComponentType.CLOCK || type == ComponentType.BLOCK && block == null
                    || i > 12 && type.getGroup().equals("INPUTS")) {
                type = ComponentType.NUMBER_DISPLAY;
            }
            Component part = type == ComponentType.BLOCK ? new SubCircuit(block, "p" + i, 100 + 20 * i, 20 + 20 * i)
                    : ComponentFactory.create(type, "p" + i, 100 + 20 * i, 20 + 20 * i);
            circuit.addComponent(part);
            Map<String, Integer> values = new HashMap<String, Integer>();
            part.getSettings().forEach(setting -> values.put(setting.getName(),
                    Math.min(setting.getMax(), setting.getMin() + random.nextInt(4))));
            if (part instanceof BusAdapter) {
                values.put(Setting.PARTS, 2 + random.nextInt(2));
            }
            circuit.changeSettings(part, values);
            if (type == ComponentType.ROM) {
                int largest = (1 << part.getOutputs().get(0).getBits()) - 1;
                circuit.changeData(part, Integer.toHexString(random.nextInt(largest + 1)) + ",1");
            }
            parts.add(part);
        }
        for (int i = 0; i < count; i++) {
            Component part = parts.get(i);
            boolean isRegister = part.getType() == ComponentType.REGISTER
                    || part.getType() == ComponentType.D_FLIP_FLOP;
            for (Pin input : part.getInputs()) {
                String pinName = part.getPinLabel(input);
                if (pinName != null && pinName.matches("CLK|C1|C2") && random.nextInt(12) > 0) {
                    String clock = pinName.equals("CLK") ? "C" + (1 + random.nextInt(2)) : pinName;
                    circuit.connect(circuit.getComponent(clock).getOutputs().get(0), input);
                } else if (pinName == null || !pinName.matches("CLK|C1|C2")) {
                    connectRandomly(random, circuit, isRegister ? parts : parts.subList(0, i), input);
                }
            }
        }
        return circuit;
    }

    /** Connects an input to a random output with the same number of bits, if there is one. **/
    private void connectRandomly(Random random, Circuit circuit, List<Component> sources, Pin input)
            throws CircuitException {
        List<Pin> possible = new ArrayList<Pin>();
        for (Component source : sources) {
            for (Pin output : source.getOutputs()) {
                if (output.getBits() == input.getBits()) {
                    possible.add(output);
                }
            }
        }
        if (!possible.isEmpty() && random.nextInt(10) > 0) {
            circuit.connect(possible.get(random.nextInt(possible.size())), input);
        }
    }
}
