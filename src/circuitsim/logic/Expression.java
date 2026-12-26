/*
    File: Expression.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.logic;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * A Boolean formula, stored as a tree: the leaves are variables and constants, the other nodes are operations. The
 * objects cannot be changed after they are created.
 * <p>
 * The symbols are {@code !} for NOT, {@code &} for AND, {@code ^} for XOR and {@code |} for OR, from the strongest to
 * the weakest.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public abstract class Expression {

    /** How strongly NOT binds its operand; the other operations are weaker, a name or a bracket stronger. **/
    static final int NOT_PRECEDENCE = 3;

    /** The strength of an expression that never needs brackets. **/
    static final int LEAF_PRECEDENCE = 4;

    /**
     * Calculates the formula.
     *
     * @param values the value of every variable
     * @return the result
     **/
    public abstract boolean evaluate(Map<String, Boolean> values);

    /**
     * Returns a measure of the formula: the number of variables written in it plus the number of gates it needs.
     *
     * @return the size; a smaller formula is a simpler one
     **/
    public abstract int getSize();

    /**
     * Returns how strongly the outermost operation binds, which decides where brackets are needed.
     *
     * @return a number from 0 (OR) to {@link #LEAF_PRECEDENCE}
     **/
    abstract int getPrecedence();

    /**
     * Adds the names of the variables of this expression to a set.
     *
     * @param names the set
     **/
    abstract void collectVariables(Set<String> names);

    /**
     * Returns the names of the variables.
     *
     * @return a new set, in the order in which the names appear
     **/
    public Set<String> getVariables() {
        Set<String> names = new LinkedHashSet<String>();
        collectVariables(names);
        return names;
    }

    /**
     * Writes a part of this expression, in brackets if it is weaker than the operation around it.
     *
     * @param part   the part
     * @param around the strength of the operation around it
     * @return the text
     **/
    static String write(Expression part, int around) {
        return part.getPrecedence() < around ? "(" + part + ")" : part.toString();
    }
}
