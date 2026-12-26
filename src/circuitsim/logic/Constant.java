/*
    File: Constant.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.logic;

import java.util.Map;
import java.util.Set;

/**
 * The formula that is always 0 or always 1.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Constant extends Expression {

    /** Always 0. **/
    public static final Constant ZERO = new Constant(false);

    /** Always 1. **/
    public static final Constant ONE = new Constant(true);

    /** The value. **/
    private final boolean value;

    /**
     * Creates a constant; there are only two of them.
     *
     * @param value the value
     **/
    private Constant(boolean value) {
        this.value = value;
    }

    /**
     * Returns the constant with a value.
     *
     * @param value the value
     * @return {@link #ONE} or {@link #ZERO}
     **/
    public static Constant of(boolean value) {
        return value ? ONE : ZERO;
    }

    /**
     * Returns the value, whatever the variables are.
     *
     * @param values not used
     * @return the value
     **/
    @Override
    public boolean evaluate(Map<String, Boolean> values) {
        return value;
    }

    /**
     * Returns the size of a constant.
     *
     * @return 0, because it needs no gate
     **/
    @Override
    public int getSize() {
        return 0;
    }

    /**
     * Returns the strength of a leaf.
     *
     * @return {@link Expression#LEAF_PRECEDENCE}
     **/
    @Override
    int getPrecedence() {
        return LEAF_PRECEDENCE;
    }

    /**
     * Adds nothing: a constant has no variables.
     *
     * @param names the set
     **/
    @Override
    void collectVariables(Set<String> names) {
        // nothing to add
    }

    /**
     * Writes the constant.
     *
     * @return "1" or "0"
     **/
    @Override
    public String toString() {
        return value ? "1" : "0";
    }
}
