/*
    File: Operator.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.logic;

/**
 * The operations with two or more operands, from the weakest to the strongest.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public enum Operator {
    /** 1 if at least one operand is 1. **/
    OR("|"),
    /** 1 if an odd number of operands are 1. **/
    XOR("^"),
    /** 1 if all the operands are 1. **/
    AND("&");

    /** How the operation is written. **/
    private final String symbol;

    /**
     * Creates an operation.
     *
     * @param symbol how it is written
     **/
    Operator(String symbol) {
        this.symbol = symbol;
    }

    /**
     * Returns the symbol of the operation.
     *
     * @return the symbol, for example "&amp;"
     **/
    public String getSymbol() {
        return symbol;
    }

    /**
     * Calculates the operation for two values.
     *
     * @param a the first value
     * @param b the second value
     * @return the result
     **/
    public boolean apply(boolean a, boolean b) {
        switch (this) {
            case AND:
                return a && b;
            case OR:
                return a || b;
            default:
                return a != b;
        }
    }
}
