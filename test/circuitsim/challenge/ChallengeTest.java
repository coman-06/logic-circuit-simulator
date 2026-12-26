/*
    File: ChallengeTest.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.challenge;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.BufferedReader;
import java.io.File;
import java.io.StringReader;
import java.nio.file.Files;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

import circuitsim.io.CircuitFileManager;
import circuitsim.logic.CircuitBuilder;
import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.ComponentFactory;
import circuitsim.model.ComponentType;
import circuitsim.model.Setting;

/**
 * Unit tests for the challenges.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ChallengeTest {

    /**
     * One solution with the smallest number of gates for every challenge, in the same order. Every gate is written as
     * its name, its kind and its inputs; the last word names the gates connected to the LEDs.
     **/
    private static final String[] SOLUTIONS = {
        "g1=NAND(A,A) X:g1",
        "g1=NAND(A,B) g2=NAND(g1,g1) X:g2",
        "g1=NAND(A,A) g2=NAND(B,B) g3=NAND(g1,g2) X:g3",
        "g1=OR(A,B) g2=AND(A,B) g3=NOT(g2) g4=AND(g1,g3) X:g4",
        "g1=OR(A,B) g2=AND(A,B) g3=AND(g1,C) g4=OR(g2,g3) X:g4",
        "g1=NOT(SEL) g2=AND(A,g1) g3=AND(B,SEL) g4=OR(g2,g3) X:g4",
        "g1=XOR(A1,B1) g2=XOR(A0,B0) g3=NOR(g1,g2) X:g3",
        "g1=NAND(A,B) g2=NAND(A,g1) g3=NAND(B,g1) g4=NAND(g2,g3) X:g4",
        "g1=NOR(A,B) g2=NOR(A,g1) g3=NOR(B,g1) g4=NOR(g2,g3) X:g4",
        "g1=NAND(A,B) g2=NAND(A,g1) g3=NAND(B,g1) g4=NAND(g2,g3) g5=NAND(g1,g1) CARRY:g5 SUM:g4",
        "g1=XOR(A,B,C) g2=AND(A,B,C) g3=OR(A,B,C) g4=XOR(g1,g2,g3) CARRY:g4 SUM:g1",
        "g1=AND(A,B,C) g2=XOR(A,B,C,g1) X:g2"};

    /** Checks the circuits. **/
    private final ChallengeChecker checker = new ChallengeChecker();

    /**
     * Every challenge can be solved with three stars. Without gates none is solved, and an additional gate costs a
     * star.
     *
     * @throws Exception if a solution cannot be built
     **/
    @Test
    public void everyChallengeCanBeSolved() throws Exception {
        List<Challenge> challenges = ChallengeList.getAll();
        assertEquals(SOLUTIONS.length, challenges.size());
        for (int i = 0; i < SOLUTIONS.length; i++) {
            Challenge challenge = challenges.get(i);
            Circuit circuit = challenge.createStart();
            ChallengeResult empty = checker.check(challenge, circuit);
            assertFalse(challenge.getTitle(), empty.isSolved());
            assertTrue(empty.getMessage(), empty.getMessage().startsWith("When "));

            solve(circuit, SOLUTIONS[i]);
            ChallengeResult result = checker.check(challenge, circuit);
            assertEquals(challenge.getTitle() + ": " + result.getMessage(), 3, result.getStars());
            assertEquals(challenge.getBestCount(), checker.countGates(circuit));

            ComponentType gate = null;
            for (ComponentType type : challenge.getAllowed()) {
                gate = type;                            // the last one is a gate
            }
            circuit.addComponent(ComponentFactory.create(gate, "extra", 0, 0));
            assertEquals(2, checker.check(challenge, circuit).getStars());
        }
    }

    /**
     * The circuit made from the formulas of the challenge has the right truth table, but may use forbidden gates.
     *
     * @throws Exception if a circuit cannot be built
     **/
    @Test
    public void mistakesAreExplained() throws Exception {
        Challenge xor = ChallengeList.getAll().get(7);
        expect(xor, new CircuitBuilder().build(xor.getExpected()), "XOR is not allowed in this challenge. Remove g1.");

        Circuit circuit = xor.createStart();
        solve(circuit, "g1=NAND(A,B) X:g1");
        expect(xor, circuit, "When A = 0, B = 0: X must be 0, but it is 1.");
        circuit.renameComponent(circuit.getComponent("A"), "C");
        expect(xor, circuit, "C does not belong to this challenge. Remove it or give it back its name.");
        circuit.removeComponent(circuit.getComponent("C"));
        expect(xor, circuit, "The switch A is missing.");

        circuit = xor.createStart();
        circuit.removeComponent(circuit.getComponent("X"));
        expect(xor, circuit, "The LED X is missing.");

        circuit = xor.createStart();
        solve(circuit, "g1=NAND(A,A) g2=NAND(B,B) X:g2");
        circuit.disconnect(circuit.getWires().get(1));                 // the second input of g1
        circuit.connect(circuit.getComponent("g1").getOutputs().get(0),
                circuit.getComponent("g1").getInputs().get(1));
        expect(xor, circuit, "The output must depend only on the switches, so the circuit cannot have loops.");
    }

    /**
     * The best result is kept in the file; a damaged file only means that there are no results.
     *
     * @throws Exception if the file cannot be used
     **/
    @Test
    public void progressIsRemembered() throws Exception {
        File file = File.createTempFile("progress", ".properties");
        assertTrue(file.delete());
        Challenge challenge = ChallengeList.getAll().get(2);
        ChallengeProgress progress = new ChallengeProgress(file);
        assertEquals(0, progress.getStars(challenge));
        progress.record(challenge, 2);
        progress.record(challenge, 1);
        assertEquals(2, new ChallengeProgress(file).getStars(challenge));
        progress.record(challenge, 3);
        assertEquals(3, new ChallengeProgress(file).getStars(challenge));
        for (String damaged : new String[] {"\\uZZZZ", "OR\\ from\\ NAND=many", "OR\\ from\\ NAND=9", ""}) {
            Files.write(file.toPath(), damaged.getBytes("UTF-8"));
            assertEquals(0, new ChallengeProgress(file).getStars(challenge));
        }
        assertTrue(file.delete());
    }

    /** Checks that a circuit is refused with a message. **/
    private void expect(Challenge challenge, Circuit circuit, String message) throws Exception {
        CircuitFileManager manager = new CircuitFileManager();
        String before = manager.toText(circuit);
        assertEquals(message, checker.check(challenge, circuit).getMessage());
        assertEquals("the circuit is not changed", before, manager.toText(circuit));
        manager.load(new BufferedReader(new StringReader(before)));
    }

    /** Adds the gates and the wires of a solution. **/
    private void solve(Circuit circuit, String solution) throws Exception {
        for (String word : solution.split(" ")) {
            if (word.contains("=")) {
                String[] parts = word.split("[=(),]");
                Component gate = ComponentFactory.create(ComponentType.valueOf(parts[1]), parts[0], 200, 100);
                circuit.addComponent(gate);
                if (parts.length > 4) {
                    circuit.changeSettings(gate, Collections.singletonMap(Setting.INPUTS, parts.length - 2));
                }
                for (int i = 2; i < parts.length; i++) {
                    circuit.connect(circuit.getComponent(parts[i]).getOutputs().get(0), gate.getInputs().get(i - 2));
                }
            } else {
                String[] parts = word.split(":");
                circuit.connect(circuit.getComponent(parts[1]).getOutputs().get(0),
                        circuit.getComponent(parts[0]).getInputs().get(0));
            }
        }
    }
}
