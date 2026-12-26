/*
    File: ChallengeChecker.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.challenge;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import circuitsim.exceptions.TruthTableException;
import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.ComponentType;
import circuitsim.sim.TruthTable;
import circuitsim.sim.TruthTableGenerator;

/**
 * Decides whether a circuit solves a challenge, by comparing its truth table with the formulas of the challenge.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ChallengeChecker {

    /**
     * Checks a circuit.
     *
     * @param challenge the challenge
     * @param circuit   the circuit; it is not changed
     * @return the stars, or the first mistake
     **/
    public ChallengeResult check(Challenge challenge, Circuit circuit) {
        String mistake = findWrongComponent(challenge, circuit);
        if (mistake == null && circuit.hasMemory()) {
            mistake = "The output must depend only on the switches, so the circuit cannot have loops.";
        }
        if (mistake == null) {
            try {
                mistake = findWrongRow(challenge, new TruthTableGenerator().generate(circuit));
            } catch (TruthTableException e) {
                mistake = e.getMessage();
            }
        }
        if (mistake != null) {
            return new ChallengeResult(0, mistake);
        }

        int count = countGates(circuit);
        int stars = challenge.getStars(count);
        String message = "Solved with " + count + (count == 1 ? " gate." : " gates.");
        if (stars == Challenge.MAX_STARS) {
            message += " It cannot be done with fewer.";
        } else {
            message += " It can be done with " + challenge.getBestCount() + ".";
        }
        return new ChallengeResult(stars, message);
    }

    /**
     * Counts the gates of a circuit, also the ones that are not connected.
     *
     * @param circuit the circuit
     * @return the number of gates
     **/
    public int countGates(Circuit circuit) {
        int count = 0;
        for (Component component : circuit.getComponents()) {
            if (component.getType().getGroup().equals("GATES")) {
                count++;
            }
        }
        return count;
    }

    /**
     * Looks for components that are not allowed, and for missing or additional switches and LEDs.
     *
     * @param challenge the challenge
     * @param circuit   the circuit
     * @return the first mistake, or null if there is none
     **/
    private String findWrongComponent(Challenge challenge, Circuit circuit) {
        for (Component component : circuit.getComponents()) {
            ComponentType type = component.getType();
            String label = component.getLabel();
            if (!challenge.getAllowed().contains(type)) {
                return type.getDisplayName() + " is not allowed in this challenge. Remove " + label + ".";
            }
            boolean isExtraSwitch = type == ComponentType.SWITCH && !challenge.getInputNames().contains(label);
            boolean isExtraLed = type == ComponentType.LED && !challenge.getExpected().containsKey(label);
            if (isExtraSwitch || isExtraLed) {
                return label + " does not belong to this challenge. Remove it or give it back its name.";
            }
        }
        for (String name : challenge.getInputNames()) {
            Component input = circuit.getComponent(name);
            if (input == null || input.getType() != ComponentType.SWITCH) {
                return "The switch " + name + " is missing.";
            }
        }
        for (String name : challenge.getExpected().keySet()) {
            Component output = circuit.getComponent(name);
            if (output == null || output.getType() != ComponentType.LED) {
                return "The LED " + name + " is missing.";
            }
        }
        return null;
    }

    /**
     * Compares the truth table of the circuit with the formulas.
     *
     * @param challenge the challenge
     * @param table     the truth table of the circuit
     * @return a description of the first wrong value, or null if all of them are right
     **/
    private String findWrongRow(Challenge challenge, TruthTable table) {
        List<String> names = table.getColumnNames();
        for (int row = 0; row < table.getRowCount(); row++) {
            Map<String, Boolean> inputs = new HashMap<String, Boolean>();
            StringBuilder situation = new StringBuilder();
            for (int column = 0; column < table.getInputCount(); column++) {
                String value = table.getValue(row, column);
                inputs.put(names.get(column), value.equals("1"));
                situation.append(column == 0 ? "" : ", ").append(names.get(column)).append(" = ").append(value);
            }
            for (int column = table.getInputCount(); column < names.size(); column++) {
                String name = names.get(column);
                String right = challenge.getExpected().get(name).evaluate(inputs) ? "1" : "0";
                String shown = table.getValue(row, column);
                if (!shown.equals(right)) {
                    return "When " + situation + ": " + name + " must be " + right + ", but it is " + shown + ".";
                }
            }
        }
        return null;
    }
}
