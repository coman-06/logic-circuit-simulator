/*
    File: Challenge.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.challenge;

import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import circuitsim.exceptions.CircuitException;
import circuitsim.logic.Expression;
import circuitsim.logic.FormulaParser;
import circuitsim.model.Circuit;
import circuitsim.model.ComponentType;
import circuitsim.model.Led;
import circuitsim.model.Switch;

/**
 * A puzzle: build a circuit that does the same as some formulas, using only certain gates.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Challenge {

    /** The largest number of stars. **/
    public static final int MAX_STARS = 3;

    /** The name, shown in the list. **/
    private final String title;

    /** What must be built. **/
    private final String task;

    /** The formula of every LED, by its label. **/
    private final Map<String, Expression> expected;

    /** The smallest number of gates with which the challenge can be solved. **/
    private final int bestCount;

    /** The kinds of components that can be used. **/
    private final Set<ComponentType> allowed = new LinkedHashSet<ComponentType>();

    /**
     * Creates a challenge.
     *
     * @param title     the name
     * @param task      what must be built, in one sentence
     * @param formulas  what the LEDs must show, one formula in each line
     * @param bestCount the smallest number of gates that is enough
     * @param gates     the gates that can be used
     **/
    public Challenge(String title, String task, String formulas, int bestCount, ComponentType... gates) {
        this.title = title;
        this.task = task;
        this.bestCount = bestCount;
        this.allowed.add(ComponentType.SWITCH);
        this.allowed.add(ComponentType.LED);
        this.allowed.addAll(Arrays.asList(gates));
        try {
            this.expected = new FormulaParser().parse(formulas);
        } catch (CircuitException e) {
            throw new IllegalArgumentException("Wrong formula in the challenge " + title, e);
        }
    }

    /**
     * Returns the name of the challenge.
     *
     * @return the name
     **/
    public String getTitle() {
        return title;
    }

    /**
     * Returns the sentence that says what must be built.
     *
     * @return the sentence
     **/
    public String getTask() {
        return task;
    }

    /**
     * Returns the formulas that the circuit must follow.
     *
     * @return the formula of every LED, by its label
     **/
    public Map<String, Expression> getExpected() {
        return expected;
    }

    /**
     * Returns the labels of the switches.
     *
     * @return the variables of the formulas, in alphabetical order
     **/
    public Collection<String> getInputNames() {
        Set<String> names = new TreeSet<String>();
        for (Expression expression : expected.values()) {
            names.addAll(expression.getVariables());
        }
        return names;
    }

    /**
     * Returns the smallest number of gates that is enough.
     *
     * @return the number of gates for the most stars
     **/
    public int getBestCount() {
        return bestCount;
    }

    /**
     * Returns the kinds of components that can be used.
     *
     * @return the allowed gates, the switch and the LED
     **/
    public Set<ComponentType> getAllowed() {
        return allowed;
    }

    /**
     * Rates a solution: 3 stars for the smallest possible circuit, 2 for at most half more gates, otherwise 1.
     *
     * @param gateCount the number of gates of the solution
     * @return the number of stars
     **/
    public int getStars(int gateCount) {
        if (gateCount <= bestCount) {
            return MAX_STARS;
        }
        return 2 * gateCount <= 3 * bestCount + 1 ? 2 : 1;
    }

    /**
     * Makes the circuit from which the user starts: only the switches and the LEDs.
     *
     * @return a new circuit without gates
     **/
    public Circuit createStart() {
        Circuit circuit = new Circuit();
        try {
            int y = 80;
            for (String name : getInputNames()) {
                circuit.addComponent(new Switch(name, 40, y));
                y += 100;
            }
            y = 80;
            for (String name : expected.keySet()) {
                circuit.addComponent(new Led(name, 760, y));
                y += 100;
            }
        } catch (CircuitException e) {
            throw new IllegalStateException(e);                 // the parser already checked the names
        }
        return circuit;
    }
}
