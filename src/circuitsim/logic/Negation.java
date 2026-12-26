/*
    File: Negation.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.logic;

import java.util.Map;
import java.util.Set;

/**
 * The opposite of another formula.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Negation extends Expression {

    /** The formula that is negated. **/
    private final Expression operand;

    /**
     * Creates a negation; see {@link #of(Expression)}.
     *
     * @param operand the formula that is negated
     **/
    private Negation(Expression operand) {
        this.operand = operand;
    }

    /**
     * Negates a formula. A constant becomes the other constant, and a double negation disappears.
     *
     * @param operand the formula
     * @return its opposite
     **/
    public static Expression of(Expression operand) {
        if (operand instanceof Constant) {
            return operand == Constant.ONE ? Constant.ZERO : Constant.ONE;
        }
        if (operand instanceof Negation) {
            return ((Negation) operand).operand;
        }
        return new Negation(operand);
    }

    /**
     * Returns the formula that is negated.
     *
     * @return the formula without the negation
     **/
    public Expression getOperand() {
        return operand;
    }

    /**
     * Calculates the opposite of the operand.
     *
     * @param values the value of every variable
     * @return the result
     **/
    @Override
    public boolean evaluate(Map<String, Boolean> values) {
        return !operand.evaluate(values);
    }

    /**
     * Returns the size. Negating an operation costs nothing, because NAND, NOR and XNOR are single gates too.
     *
     * @return the size
     **/
    @Override
    public int getSize() {
        return operand.getSize() + (operand instanceof Operation ? 0 : 1);
    }

    /**
     * Returns the strength of NOT.
     *
     * @return {@link Expression#NOT_PRECEDENCE}
     **/
    @Override
    int getPrecedence() {
        return NOT_PRECEDENCE;
    }

    /**
     * Adds the names of the variables of the operand to a set.
     *
     * @param names the set
     **/
    @Override
    void collectVariables(Set<String> names) {
        operand.collectVariables(names);
    }

    /**
     * Writes the negation.
     *
     * @return for example "!A" or "!(A &amp; B)"
     **/
    @Override
    public String toString() {
        return "!" + write(operand, NOT_PRECEDENCE);
    }
}
