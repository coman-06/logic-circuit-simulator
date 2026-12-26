/*
    File: ToolBoxTest.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Numbers and memories
*/

package circuitsim.assistant;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.BufferedReader;
import java.io.File;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.Test;

import circuitsim.io.BlockLibrary;
import circuitsim.io.CircuitFileManager;
import circuitsim.model.Circuit;
import circuitsim.model.InputComponent;

/**
 * Unit tests for the tools of the assistant, used in the same way as Claude uses them.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ToolBoxTest {

    /** A half adder with a mistake: OR instead of AND. **/
    private static final String WRONG_ADDER = "COMPONENT SWITCH A 40 60\nCOMPONENT SWITCH B 40 180\n"
            + "COMPONENT XOR g1 200 60\nCOMPONENT OR g2 200 180\nCOMPONENT LED SUM 380 80\n"
            + "COMPONENT LED CARRY 380 200\n"
            + "WIRE A.out0 g1.in0\nWIRE B.out0 g1.in1\nWIRE A.out0 g2.in0\nWIRE B.out0 g2.in1\n"
            + "WIRE g1.out0 SUM.in0\nWIRE g2.out0 CARRY.in0\n";

    /** The table of a correct half adder; the outputs are in alphabetical order. **/
    private static final String ADDER_TABLE = "A B | CARRY SUM\n0 0 | 0 0\n0 1 | 0 1\n1 0 | 0 1\n1 1 | 1 0";

    /** An SR latch. **/
    private static final String LATCH = "COMPONENT SWITCH S 0 0\nCOMPONENT SWITCH R 0 0\nCOMPONENT NOR n1 0 0\n"
            + "COMPONENT NOR n2 0 0\nCOMPONENT LED Q 0 0\nWIRE R.out0 n1.in0\nWIRE n2.out0 n1.in1\nWIRE S.out0 n2.in1\n"
            + "WIRE n1.out0 n2.in0\nWIRE n1.out0 Q.in0\n";

    /** The box under test, with an empty board. **/
    private ToolBox box = createBox("", false);

    /**
     * A gate is replaced without moving anything, the board itself is not changed, and the switches keep their
     * positions.
     *
     * @throws Exception if the circuit cannot be read
     **/
    @Test
    public void repairsACircuit() throws Exception {
        Circuit board = read(WRONG_ADDER);
        ((InputComponent) board.getComponent("A")).setValue(true);
        box = new ToolBox(new Workspace(board, new BlockLibrary(new File("none")).getBlocks()), false);
        assertFalse(box.getWorkspace().isChanged());
        String answer = ok("change_circuit", "remove", Arrays.asList("g2"), "add", Arrays.asList(
                "COMPONENT AND g2 0 0", "WIRE A.out0 g2.in0", "WIRE B.out0 g2.in1", "WIRE g2.out0 CARRY.in0"));
        assertTrue(answer, answer.contains(ADDER_TABLE));
        assertTrue(box.getWorkspace().isChanged());
        assertEquals(WRONG_ADDER, new CircuitFileManager().toText(board));
        Circuit result = box.getWorkspace().getCircuit();
        assertEquals(200, result.getComponent("g2").getX());
        assertEquals(180, result.getComponent("g2").getY());
        assertTrue(((InputComponent) result.getComponent("A")).getValue());
        ok("change_circuit", "remove", Arrays.asList("WIRE g2.out0 CARRY.in0"));
        assertTrue(ok("read_circuit").contains("have no wire and read 0: CARRY.in0."));
    }

    /** Circuits are built from formulas and from text, also with the blocks of the palette. **/
    @Test
    public void buildsCircuits() {
        assertTrue(ok("build_from_formulas", "formulas", "SUM = A ^ B; CARRY = A & B").contains(ADDER_TABLE));
        assertEquals("CARRY = A & B\nSUM = A ^ B", ok("get_formulas"));
        String text = "COMPONENT SWITCH A 0 0\nCOMPONENT SWITCH B 0 0\nCOMPONENT BLOCK U1 0 0 HALF_ADDER\n"
                + "COMPONENT LED SUM 0 0\nCOMPONENT LED CARRY 0 0\nWIRE A.out0 U1.in0\nWIRE B.out0 U1.in1\n"
                + "WIRE U1.out0 SUM.in0\nWIRE U1.out1 CARRY.in0";
        String answer = ok("write_circuit", "circuit", text);
        assertTrue(answer, answer.startsWith("The circuit has 2 Switch, 1 HALF_ADDER, 2 LED."));
        assertTrue(answer, answer.contains(ADDER_TABLE));
        ok("change_circuit", "add", Arrays.asList("COMPONENT NOT g9 0 0", "COMPONENT LED X 0 0", "WIRE U1.out0 g9.in0",
                "WIRE g9.out0 X.in0"));
        assertTrue(ok("get_truth_table").contains("0 0 | 0 0 1"));
    }

    /** A latch remembers, a clock counts, and the ticks of the changes are correct. **/
    @Test
    public void simulatesSequences() {
        ok("write_circuit", "circuit", LATCH);
        String answer = ok("simulate", "steps", Arrays.asList("R=1", "R=0", "S = 1 ticks=20", "S=0"));
        assertTrue(answer, answer.contains("tick 100, after \"R=0\": Q=0"));
        assertTrue(answer, answer.contains("tick 170, after \"S=0\": Q=1"));
        assertTrue(answer, answer.endsWith("Q: 0@0 1@1 0@2 1@103"));
        ok("write_circuit", "circuit", "COMPONENT CLOCK C 0 0 10\nCOMPONENT DFF F 0 0\nCOMPONENT DISPLAY D1 0 0\n"
                + "WIRE C.out0 F.in1\nWIRE F.out1 F.in0\nWIRE F.out0 D1.in3\nWIRE C.out0 D1.in2");
        answer = ok("simulate", "steps", Arrays.asList("ticks=40"), "watch", Arrays.asList("D1", "F.Q", "C.out0"));
        assertTrue(answer, answer.contains("D1: 0@0 2@10 3@11 1@20 3@30 2@31 0@40"));
        assertTrue(answer, answer.contains("F.Q: 0@0 1@11 0@31"));
        assertTrue(answer, answer.contains("C.out0: 0@0 1@10 0@20 1@30 0@40"));
    }

    /** Numbers go in and out in every form, and a memory is written and read. **/
    @Test
    public void worksWithNumbers() {
        String text = "COMPONENT NUMBER_IN A 0 0 bits=3\nCOMPONENT NUMBER_IN D 0 0 bits=8\nCOMPONENT SWITCH WE 0 0\n"
                + "COMPONENT BUTTON CLK 0 0\nCOMPONENT RAM M 0 0 address=3 bits=8\nCOMPONENT NUMBER_OUT V 0 0 bits=8\n"
                + "WIRE A.out0 M.in0\nWIRE D.out0 M.in1\nWIRE WE.out0 M.in2\nWIRE CLK.out0 M.in3\nWIRE M.out0 V.in0";
        assertTrue(ok("write_circuit", "circuit", text).contains("No truth table"));
        String answer = ok("simulate", "steps", Arrays.asList("A=5 D=0xFE WE=1 ticks=5", "CLK=1", "A=2", "A=0X5 D=0"));
        assertTrue(answer, answer.contains("V=0\ntick 55, after \"CLK=1\": V=FE\ntick 105, after \"A=2\": V=0\n"));
        assertTrue(answer, answer.contains("after \"A=0X5 D=0\": V=FE"));
        refuse("simulate", "8 does not fit in 3 bits.", "steps", "A=8");
        refuse("simulate", "Cannot understand \"A=F\"", "steps", "A=F");
        refuse("change_circuit", "bits", "remove", Arrays.asList("WIRE A.out0 M.in0"), "add",
                Arrays.asList("WIRE D.out0 M.in0"));

        ((InputComponent) box.getWorkspace().getCircuit().getComponent("D")).setNumber(0x3C);
        answer = ok("change_circuit", "add", Arrays.asList("COMPONENT COUNTER C 0 0 bits=2", "COMPONENT ROM R 0 0 "
                + "address=2 bits=8 data=1,2,4,FF", "WIRE C.out0 R.in0"));
        assertTrue(answer, answer.contains("read 0: C.in1, C.in2."));           // EN reads 1
        assertEquals(0x3C, ((InputComponent) box.getWorkspace().getCircuit().getComponent("D")).getNumber());
        assertTrue(ok("read_circuit").contains("address=2 bits=8 data=01,02,04,FF"));

        answer = ok("write_circuit", "circuit", "COMPONENT NUMBER_IN A 0 0 bits=2\nCOMPONENT NOT g 0 0 bits=2\n"
                + "COMPONENT NUMBER_OUT N 0 0 bits=2\nWIRE A.out0 g.in0\nWIRE g.out0 N.in0");
        assertTrue(answer, answer.contains("hexadecimal:\nA | N\n0 | 3\n1 | 2\n2 | 1\n3 | 0"));
    }

    /** Every wrong request is explained and changes nothing. **/
    @Test
    public void explainsMistakes() {
        box = createBox(WRONG_ADDER, false);
        refuse("write_circuit", "Line 2: unknown pin x.out0", "circuit", "COMPONENT LED L 0 0\nWIRE x.out0 L.in0");
        refuse("write_circuit", "The parameter circuit must be a text that is not empty.");
        refuse("write_circuit", "The parameter circuit must be a text", "circuit", 5);
        refuse("change_circuit", "Added line 2: unknown pin", "add",
                Arrays.asList("COMPONENT NOT n 0 0", "WIRE q.out0 n.in0"));
        refuse("change_circuit", "Added line 1: The label g1 is already used.", "add",
                Arrays.asList("COMPONENT NOT g1 0 0"));
        refuse("change_circuit", "Cannot remove \"g7\"", "remove", Arrays.asList("g1", "g7"));
        refuse("change_circuit", "There is nothing to remove");
        refuse("change_circuit", "must be a list of texts", "add", Arrays.asList(1, 2));
        refuse("build_from_formulas", "", "formulas", "X = A &");
        refuse("build_from_formulas", "X is always 0", "formulas", "X = A & !A");
        refuse("build_from_formulas", "must be true or false", "formulas", "X = A", "simplify", "yes");
        refuse("simulate", "There is no switch, push button or number input with the label Z. The inputs are: A, B.",
                "steps", "Z=1");
        refuse("simulate", "2 does not fit in 1 bit.", "steps", "A=2");
        refuse("simulate", "at most 1000 ticks", "steps", Arrays.asList("ticks=999", "ticks=2"));
        refuse("simulate", "at least one step");
        refuse("simulate", "with the name Q.", "steps", "A=1", "watch", "Q");
        refuse("simulate", "with the name g1.out5.", "steps", "A=1", "watch", "g1.out5");
        refuse("format_disk", "There is no tool with the name format_disk.");
        assertTrue(box.run(new ToolCall("7", "read_circuit", null)).isError());
        assertFalse(box.getWorkspace().isChanged());
        assertEquals(WRONG_ADDER, box.getWorkspace().getText());
    }

    /** Circuits that are too large are refused quickly. **/
    @Test(timeout = 20000)
    public void refusesHugeCircuits() {
        StringBuilder many = new StringBuilder();
        for (int i = 0; i < 201; i++) {
            many.append("COMPONENT LED L" + i + " 0 0\n");
        }
        refuse("write_circuit", "too large", "circuit", many.toString());
        refuse("write_circuit", "does not fit", "circuit", many.substring(0, many.indexOf("COMPONENT LED L150 ")));
        refuse("write_circuit", "too long", "circuit", String.join("", Collections.nCopies(5000, "# comment\n")));
        StringBuilder nested = new StringBuilder("DEFINE B0\nCOMPONENT LED L 0 0\nEND\n");
        for (int level = 1; level < 9; level++) {
            nested.append("DEFINE B" + level + "\nCOMPONENT LED L 0 0\n");
            for (int i = 0; i < 10; i++) {
                nested.append("COMPONENT BLOCK U" + i + " 0 0 B" + (level - 1) + "\n");
            }
            nested.append("END\n");
        }
        refuse("write_circuit", "Line ", "circuit", nested.toString());
    }

    /** During a challenge nothing can be built. **/
    @Test
    public void onlyLooksDuringAChallenge() {
        box = createBox(WRONG_ADDER, true);
        assertTrue(ok("get_truth_table").contains("1 1 | 1 0"));
        for (String name : Arrays.asList("write_circuit", "change_circuit", "build_from_formulas", "get_formulas")) {
            refuse(name, "There is no tool", "circuit", LATCH);
        }
    }

    /** Thousands of requests with random content: there is always an answer, and never an internal problem. **/
    @Test
    public void survivesRandomRequests() {
        String[] names = {"read_circuit", "write_circuit", "change_circuit", "build_from_formulas", "get_truth_table",
            "get_formulas", "simulate"};
        String[] keys = {"circuit", "add", "remove", "formulas", "simplify", "steps", "watch"};
        String[] pieces = (LATCH + WRONG_ADDER).split("(?<=[ \n.])");
        int worked = 0;
        for (int seed = 0; seed < 4000; seed++) {
            Random random = new Random(seed);
            if (seed % 20 == 0) {
                box = createBox(random.nextBoolean() ? LATCH : WRONG_ADDER, false);
            }
            Map<String, Object> input = new HashMap<String, Object>();
            for (String key : keys) {
                input.put(key, randomValue(random, pieces));
            }
            ToolResult result = box.run(new ToolCall("" + seed, names[random.nextInt(names.length)], input));
            assertEquals("" + seed, result.getCallId());
            assertFalse(input + " " + result.getText(), result.getText().contains("internal problem"));
            worked += result.isError() ? 0 : 1;
        }
        assertTrue("worked " + worked, worked > 1000);
    }

    /** Makes a random value; some have the wrong kind. **/
    private Object randomValue(Random random, String[] pieces) {
        String[] texts = {"g1", "A", "n1", "", "  ", "=", "WIRE A.out0 g1.in0", "COMPONENT NOT x 0 0", "A=1",
            "S=1 ticks=5", "R=0;ticks = 9", "X = A | B", "X = !(A ^ B) & C", "g1.out0", ".", "..", "A.", "ticks=0",
            "Q", LATCH};
        switch (random.nextInt(9)) {
            case 0:
                return null;
            case 1:
                return random.nextInt();
            case 2:
                return random.nextBoolean();
            case 3:
                StringBuilder text = new StringBuilder();
                for (int i = random.nextInt(30); i >= 0; i--) {
                    text.append(pieces[random.nextInt(pieces.length)]);
                }
                return text.toString();
            case 4:
                return texts[random.nextInt(texts.length)];
            default:
                List<Object> list = new ArrayList<Object>();
                for (int i = random.nextInt(4); i > 0; i--) {
                    list.add(random.nextInt(40) == 0 ? (Object) 3.5 : texts[random.nextInt(texts.length)]);
                }
                return list;
        }
    }

    /** Uses a tool and checks that it worked. **/
    private String ok(String name, Object... input) {
        ToolResult result = box.run(call(name, input));
        assertFalse(result.getText(), result.isError());
        return result.getText();
    }

    /** Uses a tool and checks that it refused, with a message that contains a text. **/
    private void refuse(String name, String message, Object... input) {
        ToolResult result = box.run(call(name, input));
        assertTrue(name + " accepted " + Arrays.toString(input), result.isError());
        assertTrue(result.getText(), result.getText().contains(message) && !result.getText().contains("internal"));
    }

    /** Makes a request from names followed by values. **/
    private ToolCall call(String name, Object... input) {
        Map<String, Object> values = new HashMap<String, Object>();
        for (int i = 0; i < input.length; i += 2) {
            values.put((String) input[i], input[i + 1]);
        }
        return new ToolCall("1", name, values);
    }

    /** Makes a box for a circuit written as text. **/
    private ToolBox createBox(String text, boolean hintsOnly) {
        return new ToolBox(new Workspace(read(text), new BlockLibrary(new File("none")).getBlocks()), hintsOnly);
    }

    /** Reads a circuit. **/
    private Circuit read(String text) {
        try {
            return new CircuitFileManager().load(new BufferedReader(new StringReader(text)));
        } catch (Exception e) {
            throw new IllegalArgumentException(e);
        }
    }
}
