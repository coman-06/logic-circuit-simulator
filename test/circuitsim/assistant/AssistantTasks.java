/*
    File: AssistantTasks.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Two tasks with numbers and a ROM
*/

package circuitsim.assistant;

import static circuitsim.assistant.FakeModel.call;
import static circuitsim.assistant.FakeModel.says;
import static circuitsim.assistant.FakeModel.uses;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import circuitsim.exceptions.CircuitException;
import circuitsim.io.CircuitFileManager;
import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.ComponentType;
import circuitsim.model.InputComponent;
import circuitsim.model.OutputComponent;
import circuitsim.sim.Simulator;
import circuitsim.sim.TruthTable;
import circuitsim.sim.TruthTableGenerator;

/**
 * The 14 tasks: ten circuits to build, two to repair and two to explain.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public final class AssistantTasks {

    /** Calculates what the outputs of a circuit should be. **/
    private interface Rule {

        /**
         * Calculates the outputs.
         *
         * @param in the inputs, in the order of the names
         * @return the outputs, in the order of the names
         **/
        boolean[] apply(boolean[] in);
    }

    /** A half adder in which CARRY has the wrong gate. **/
    private static final String WRONG_GATE = "COMPONENT SWITCH A 60 40\nCOMPONENT SWITCH B 60 180\n"
            + "COMPONENT XOR x1 260 40\nCOMPONENT OR g1 260 180\nCOMPONENT LED SUM 460 40\n"
            + "COMPONENT LED CARRY 460 180\nWIRE A.out0 x1.in0\nWIRE B.out0 x1.in1\n"
            + "WIRE A.out0 g1.in0\nWIRE B.out0 g1.in1\n"
            + "WIRE x1.out0 SUM.in0\nWIRE g1.out0 CARRY.in0\n";

    /** The wire that is missing in the second circuit to repair. **/
    private static final String MISSING = "WIRE C.out0 x2.in1\n";

    /** The board of the last task. **/
    private static final String BLINKER = "COMPONENT NOT n1 220 80\nCOMPONENT LED L1 420 80\nWIRE n1.out0 n1.in0\n"
            + "WIRE n1.out0 L1.in0\n";

    /**
     * Not meant to be instantiated: use the static methods.
     **/
    private AssistantTasks() {
        // only static methods
    }

    /**
     * Creates the tasks.
     *
     * @return the 14 tasks
     * @throws IOException if the example circuits cannot be read
     **/
    public static List<AssistantTask> createAll() throws IOException {
        String adder = readExample("full_adder");
        List<AssistantTask> tasks = new ArrayList<AssistantTask>();
        tasks.add(new AssistantTask("Half adder", "",
                "Build a half adder. The switches are A and B, the LEDs are SUM and CARRY.",
                c -> compare(c, "A B", "SUM CARRY", in -> new boolean[] {in[0] ^ in[1], in[0] && in[1]}),
                uses(call("1", "build_from_formulas", "formulas", "SUM = A ^ B\nCARRY = A & B", "simplify", false)),
                uses(call("2", "get_truth_table")), says("The half adder is ready.")));
        tasks.add(new AssistantTask("2-bit comparator", "",
                "Compare two numbers of 2 bits, A1 A0 and B1 B0 (A1 and B1 are worth 2). The LEDs are GREATER (A is "
                + "greater than B), EQUAL and LESS.",
                c -> compare(c, "A1 A0 B1 B0", "GREATER EQUAL LESS", in -> {
                    int difference = toNumber(in, 0, 2) - toNumber(in, 2, 2);
                    return new boolean[] {difference > 0, difference == 0, difference < 0};
                }),
                uses(call("1", "build_from_formulas", "simplify", true, "formulas",
                        "EQUAL = !(A1 ^ B1) & !(A0 ^ B0)\nGREATER = A1 & !B1 | !(A1 ^ B1) & A0 & !B0\n"
                        + "LESS = !A1 & B1 | !(A1 ^ B1) & !A0 & B0")),
                uses(call("2", "get_truth_table")), says("The comparator is ready.")));
        tasks.add(new AssistantTask("Majority of 3", "",
                "The LED M must be 1 when at least two of the switches A, B and C are 1.",
                c -> compare(c, "A B C", "M", in -> new boolean[] {toCount(in) >= 2}),
                uses(call("1", "build_from_formulas", "formulas", "M = A & B | A & C | B & C", "simplify", true),
                        call("2", "get_truth_table")), says("M follows the majority.")));
        tasks.add(new AssistantTask("2-to-4 decoder", "",
                "Build a 2-to-4 decoder. The inputs are A1 (worth 2) and A0. Only the LED Y0, Y1, Y2 or Y3 with the "
                + "number of the inputs is 1.",
                c -> compare(c, "A1 A0", "Y0 Y1 Y2 Y3", in -> {
                    boolean[] out = new boolean[4];
                    out[toNumber(in, 0, 2)] = true;
                    return out;
                }),
                uses(call("1", "build_from_formulas", "simplify", true, "formulas",
                        "Y0 = !A1 & !A0\nY1 = !A1 & A0\nY2 = A1 & !A0\nY3 = A1 & A0")),
                uses(call("2", "get_truth_table")), says("The decoder is ready.")));
        tasks.add(createNandTask());
        tasks.add(createAdderTask());
        tasks.add(createLatchTask());
        tasks.add(createCounterTask());
        tasks.add(createNumberTask());
        tasks.add(createMemoryTask());
        tasks.add(new AssistantTask("Repair: wrong gate", WRONG_GATE,
                "This should be a half adder, but CARRY is wrong. Repair it.",
                c -> {
                    String moved = findMoved(c, WRONG_GATE);
                    return moved != null ? moved : compare(c, "A B", "SUM CARRY",
                            in -> new boolean[] {in[0] ^ in[1], in[0] && in[1]});
                },
                uses(call("1", "get_truth_table")),
                uses(call("2", "change_circuit", "remove", new String[] {"g1"}, "add", new String[] {
                    "COMPONENT AND g1 0 0", "WIRE A.out0 g1.in0", "WIRE B.out0 g1.in1", "WIRE g1.out0 CARRY.in0"})),
                uses(call("3", "get_truth_table")), says("g1 was OR. It must be AND.")));
        String broken = adder.replace(MISSING, "");
        tasks.add(new AssistantTask("Repair: missing wire", broken,
                "This full adder gives wrong results. Find the mistake and repair it.",
                c -> {
                    String moved = findMoved(c, broken);
                    return moved != null ? moved : compare(c, "A B C", "SUM CARRY",
                            in -> new boolean[] {toCount(in) % 2 == 1, toCount(in) >= 2});
                },
                uses(call("1", "read_circuit"), call("2", "get_truth_table")),
                uses(call("3", "change_circuit", "add", new String[] {MISSING.trim()})),
                uses(call("4", "get_truth_table")), says("The wire from C to x2 was missing.")));
        tasks.add(new AssistantTask("Explain: multiplexer", readExample("multiplexer"),
                "What does this circuit do, and how?", null, uses(call("1", "get_truth_table")),
                says("It is a multiplexer: SEL chooses which input is shown.")));
        tasks.add(new AssistantTask("Explain: NOT in a loop", BLINKER, "Why does the LED blink?", null,
                uses(call("1", "simulate", "steps", new String[] {"ticks=10"})),
                says("The NOT gate reads its own output, one tick later, so it changes at every tick.")));
        return tasks;
    }

    /** XOR only from NAND; the prepared replies make a mistake first and correct it. **/
    private static AssistantTask createNandTask() {
        String gates = "COMPONENT SWITCH A 0 0\nCOMPONENT SWITCH B 0 0\nCOMPONENT NAND n1 0 0\nCOMPONENT NAND n2 0 0\n"
                + "COMPONENT NAND n3 0 0\nCOMPONENT NAND n4 0 0\nCOMPONENT LED X 0 0\nWIRE A.out0 n1.in0\n"
                + "WIRE B.out0 n1.in1\nWIRE A.out0 n2.in0\nWIRE n1.out0 n2.in1\nWIRE n1.out0 n3.in0\n"
                + "WIRE n2.out0 n4.in0\nWIRE n3.out0 n4.in1\nWIRE n4.out0 X.in0\n";
        return new AssistantTask("XOR from NAND", "",
                "Build X = A XOR B, using only NAND gates.",
                c -> {
                    for (Component part : c.getComponents()) {
                        if (!Arrays.asList(ComponentType.SWITCH, ComponentType.LED, ComponentType.NAND)
                                .contains(part.getType())) {
                            return part + " is not a NAND gate";
                        }
                    }
                    return compare(c, "A B", "X", in -> new boolean[] {in[0] ^ in[1]});
                },
                uses(call("1", "write_circuit", "circuit", gates)), uses(call("2", "get_truth_table")),
                uses(call("3", "change_circuit", "add", new String[] {"WIRE B.out0 n3.in5"})),
                uses(call("4", "change_circuit", "add", new String[] {"WIRE B.out0 n3.in1"})),
                uses(call("5", "get_truth_table")), says("Four NAND gates make an XOR."));
    }

    /** The adder of two numbers of 4 bits from the blocks of the palette. **/
    private static AssistantTask createAdderTask() {
        StringBuilder text = new StringBuilder();
        for (int i = 3; i >= 0; i--) {
            text.append("COMPONENT SWITCH A" + i + " 0 0\nCOMPONENT SWITCH B" + i + " 0 0\nCOMPONENT LED S" + i
                    + " 0 0\n");
        }
        text.append("COMPONENT LED COUT 0 0\n");
        for (int i = 0; i < 4; i++) {
            text.append("COMPONENT BLOCK U" + i + " 0 0 FULL_ADDER\nWIRE A" + i + ".out0 U" + i + ".in0\nWIRE B" + i
                    + ".out0 U" + i + ".in1\nWIRE U" + i + ".out0 S" + i + ".in0\n");
            text.append(i == 0 ? "" : "WIRE U" + (i - 1) + ".out1 U" + i + ".in2\n");
        }
        text.append("WIRE U3.out1 COUT.in0\n");
        return new AssistantTask("4-bit adder", "",
                "Use the block FULL_ADDER to add two numbers of 4 bits: A3 A2 A1 A0 and B3 B2 B1 B0. The result is on "
                + "the LEDs S3 S2 S1 S0, and the last carry on COUT.",
                c -> {
                    int blocks = 0;
                    for (Component part : c.getComponents()) {
                        blocks += part.getType() == ComponentType.BLOCK ? 1 : 0;
                    }
                    return blocks == 0 ? "no block is used" : compare(c, "A3 A2 A1 A0 B3 B2 B1 B0", "COUT S3 S2 S1 S0",
                            in -> {
                                int sum = toNumber(in, 0, 4) + toNumber(in, 4, 4);
                                boolean[] out = new boolean[5];
                                for (int i = 0; i < 5; i++) {
                                    out[i] = (sum >> (4 - i) & 1) == 1;
                                }
                                return out;
                            });
                },
                uses(call("1", "write_circuit", "circuit", text.toString())), uses(call("2", "get_truth_table")),
                says("The adder is ready."));
    }

    /** The SR latch; it is checked in time, because it has a memory. **/
    private static AssistantTask createLatchTask() {
        String latch = "COMPONENT SWITCH S 0 0\nCOMPONENT SWITCH R 0 0\nCOMPONENT NOR g1 0 0\nCOMPONENT NOR g2 0 0\n"
                + "COMPONENT LED Q 0 0\nCOMPONENT LED NQ 0 0\nWIRE R.out0 g1.in0\nWIRE g2.out0 g1.in1\n"
                + "WIRE S.out0 g2.in0\nWIRE g1.out0 g2.in1\nWIRE g1.out0 Q.in0\nWIRE g2.out0 NQ.in0\n";
        return new AssistantTask("SR latch", "",
                "Build an SR latch with the switches S (set) and R (reset) and the LEDs Q and NQ. S and R work when "
                + "they are 1.",
                c -> {
                    Simulator simulator = start(c);
                    String[] steps = {"S", "", "R", "", "S", "R", "S", ""};
                    boolean[] expected = {true, true, false, false, true, false, true, true};
                    for (int i = 0; i < steps.length; i++) {
                        set(c, "S", steps[i].equals("S"));
                        set(c, "R", steps[i].equals("R"));
                        run(simulator, 60);
                        if (read(c, "Q") != expected[i] || read(c, "NQ") == expected[i]) {
                            return "Q or NQ is wrong at step " + (i + 1);
                        }
                    }
                    return null;
                },
                uses(call("1", "write_circuit", "circuit", latch)),
                uses(call("2", "simulate", "steps", new String[] {"S=1", "S=0", "R=1", "R=0"})),
                says("The latch is ready."));
    }

    /** The adder of two numbers with the ready-made adder. **/
    private static AssistantTask createNumberTask() {
        String text = "COMPONENT NUMBER_IN A 0 0 bits=8\nCOMPONENT NUMBER_IN B 0 0 bits=8\n"
                + "COMPONENT ADDER ADD1 0 0 bits=8\nCOMPONENT NUMBER_OUT SUM 0 0 bits=8\nCOMPONENT LED CARRY 0 0\n"
                + "WIRE A.out0 ADD1.in0\nWIRE B.out0 ADD1.in1\nWIRE ADD1.out0 SUM.in0\nWIRE ADD1.out1 CARRY.in0\n";
        return new AssistantTask("Adding numbers", "",
                "Add two numbers of 8 bits. Use the number inputs A and B, the number display SUM and the LED CARRY.",
                c -> {
                    if (!(c.getComponent("SUM") instanceof OutputComponent)) {
                        return "there is no display SUM";
                    }
                    Simulator simulator = start(c);
                    for (int i = 0; i < 100; i++) {
                        int a = i * 37 % 256;
                        int b = i * 101 % 256;
                        ((InputComponent) c.getComponent("A")).setNumber(a);
                        ((InputComponent) c.getComponent("B")).setNumber(b);
                        run(simulator, 60);
                        int sum = ((OutputComponent) c.getComponent("SUM")).getNumber() + (read(c, "CARRY") ? 256 : 0);
                        if (sum != a + b) {
                            return a + " + " + b + " gives " + sum;
                        }
                    }
                    return null;
                },
                uses(call("1", "write_circuit", "circuit", text)),
                uses(call("2", "simulate", "steps", new String[] {"A=200 B=0x64"})), says("The adder is ready."));
    }

    /** A pattern from a ROM. **/
    private static AssistantTask createMemoryTask() {
        String text = "COMPONENT CLOCK C1 0 0 10\nCOMPONENT COUNTER CNT1 0 0 bits=2\n"
                + "COMPONENT ROM ROM1 0 0 address=2 bits=4 data=1,2,4,8\nCOMPONENT NUMBER_OUT V 0 0 bits=4\n"
                + "WIRE C1.out0 CNT1.in2\nWIRE CNT1.out0 ROM1.in0\nWIRE ROM1.out0 V.in0\n";
        return new AssistantTask("Pattern from a ROM", "",
                "With a clock, a counter and a ROM, show the numbers 1, 2, 4, 8 again and again on the number display "
                + "V of 4 bits.",
                c -> {
                    if (!(c.getComponent("V") instanceof OutputComponent)) {
                        return "there is no display V";
                    }
                    Simulator simulator = start(c);
                    run(simulator, 5);
                    int last = 1;
                    int changes = 0;
                    for (int tick = 0; tick < 2000; tick++) {
                        int value = ((OutputComponent) c.getComponent("V")).getNumber();
                        if (value != last && value != (last == 8 ? 1 : 2 * last)) {
                            return value + " comes after " + last;
                        }
                        changes += value == last ? 0 : 1;
                        last = value;
                        run(simulator, 1);
                    }
                    return changes < 8 ? "it does not change" : null;
                },
                uses(call("1", "write_circuit", "circuit", text)),
                uses(call("2", "simulate", "steps", new String[] {"ticks=100"})), says("The pattern runs."));
    }

    /** The counter; its values are looked at only after they are stable. **/
    private static AssistantTask createCounterTask() {
        String counter = "COMPONENT CLOCK C1 0 0 10\nCOMPONENT DFF F0 0 0\nCOMPONENT DFF F1 0 0\nCOMPONENT XOR x1 0 0\n"
                + "COMPONENT LED Q0 0 0\nCOMPONENT LED Q1 0 0\nWIRE C1.out0 F0.in1\nWIRE C1.out0 F1.in1\n"
                + "WIRE F0.out1 F0.in0\nWIRE F0.out0 x1.in0\nWIRE F1.out0 x1.in1\nWIRE x1.out0 F1.in0\n"
                + "WIRE F0.out0 Q0.in0\nWIRE F1.out0 Q1.in0\n";
        return new AssistantTask("Counter 0 to 3", "",
                "Build a counter that counts 0, 1, 2, 3 and then starts again, by itself, with a clock. Show the "
                + "number on the LEDs Q1 (worth 2) and Q0.",
                c -> {
                    Simulator simulator = start(c);
                    List<Integer> values = new ArrayList<Integer>();
                    int last = -1;
                    int stable = 0;
                    for (int tick = 0; tick < 3000; tick++) {
                        run(simulator, 1);
                        int value = (read(c, "Q1") ? 2 : 0) + (read(c, "Q0") ? 1 : 0);
                        stable = value == last ? stable + 1 : 0;
                        last = value;
                        if (stable == 5 && (values.isEmpty() || values.get(values.size() - 1) != value)) {
                            values.add(value);
                        }
                    }
                    for (int i = 1; i < values.size(); i++) {
                        if (values.get(i) != (values.get(i - 1) + 1) % 4) {
                            return "it counts " + values.subList(0, Math.min(12, values.size()));
                        }
                    }
                    return values.size() < 8 ? "it does not count" : null;
                },
                uses(call("1", "write_circuit", "circuit", counter)),
                uses(call("2", "simulate", "steps", new String[] {"ticks=200"})), says("The counter is ready."));
    }

    // ---------- the checks ----------

    /** Compares the truth table of a circuit with a rule. **/
    private static String compare(Circuit circuit, String inputs, String outputs, Rule rule) throws CircuitException {
        List<String> in = Arrays.asList(inputs.split(" "));
        List<String> out = Arrays.asList(outputs.split(" "));
        TruthTable table = new TruthTableGenerator().generate(circuit);
        List<String> names = table.getColumnNames();
        if (table.getInputCount() != in.size() || !names.containsAll(in) || !names.containsAll(out)) {
            return "the names are " + names;
        }
        for (int row = 0; row < table.getRowCount(); row++) {
            boolean[] values = new boolean[in.size()];
            for (int i = 0; i < values.length; i++) {
                values[i] = table.getValue(row, names.indexOf(in.get(i))).equals("1");
            }
            boolean[] expected = rule.apply(values);
            for (int i = 0; i < expected.length; i++) {
                if (!table.getValue(row, names.indexOf(out.get(i))).equals(expected[i] ? "1" : "0")) {
                    return out.get(i) + " is wrong for " + inputs + " = " + Arrays.toString(values);
                }
            }
        }
        return null;
    }

    /** Checks that a repair left the components of the user where they were. **/
    private static String findMoved(Circuit circuit, String before) throws CircuitException, IOException {
        for (Component old : read(before).getComponents()) {
            Component now = circuit.getComponent(old.getLabel());
            if (now != null && (now.getX() != old.getX() || now.getY() != old.getY())) {
                return old.getLabel() + " was moved";
            }
        }
        return null;
    }

    /** Reads a circuit from text. **/
    static Circuit read(String text) throws CircuitException, IOException {
        return new CircuitFileManager().load(new BufferedReader(new StringReader(text)));
    }

    /** Reads one of the examples of the program. **/
    private static String readExample(String name) throws IOException {
        byte[] bytes = Files.readAllBytes(Paths.get("examples", name + ".circ"));
        return new String(bytes, StandardCharsets.UTF_8).replace("\r", "");
    }

    /** Prepares a simulation from tick 0. **/
    private static Simulator start(Circuit circuit) {
        Simulator simulator = new Simulator(circuit);
        simulator.reset();
        return simulator;
    }

    /** Runs a number of ticks. **/
    private static void run(Simulator simulator, int ticks) {
        for (int i = 0; i < ticks; i++) {
            simulator.tick();
        }
    }

    /** Changes a switch. **/
    private static void set(Circuit circuit, String label, boolean value) {
        ((InputComponent) circuit.getComponent(label)).setValue(value);
    }

    /** Reads an LED. **/
    private static boolean read(Circuit circuit, String label) {
        return circuit.getComponent(label).getInputs().get(0).getValue();
    }

    /** Reads a number from bits, the first one worth the most. **/
    private static int toNumber(boolean[] bits, int start, int length) {
        int number = 0;
        for (int i = start; i < start + length; i++) {
            number = number * 2 + (bits[i] ? 1 : 0);
        }
        return number;
    }

    /** Counts the bits that are 1. **/
    private static int toCount(boolean[] bits) {
        int count = 0;
        for (boolean bit : bits) {
            count += bit ? 1 : 0;
        }
        return count;
    }
}
