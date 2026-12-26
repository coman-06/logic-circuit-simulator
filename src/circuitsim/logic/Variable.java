/*
    File: Variable.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.logic;

import java.util.Map;
import java.util.Set;

/**
 * A variable of a formula. In a circuit, it is a switch with the same name.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Variable extends Expression {

    /** The name. **/
    private final String name;

    /**
     * Creates a variable.
     *
     * @param name its name
     **/
    public Variable(String name) {
        this.name = name;
    }

    /**
     * Returns the name.
     *
     * @return the name
     **/
    public String getName() {
        return name;
    }

    /**
     * Looks up the value of the variable.
     *
     * @param values the value of every variable
     * @return the value of this one
     **/
    @Override
    public boolean evaluate(Map<String, Boolean> values) {
        return values.get(name);
    }

    /**
     * Returns the size of a single variable.
     *
     * @return 1
     **/
    @Override
    public int getSize() {
        return 1;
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
     * Adds the name to the set.
     *
     * @param names the set
     **/
    @Override
    void collectVariables(Set<String> names) {
        names.add(name);
    }

    /**
     * Writes the variable.
     *
     * @return the name
     **/
    @Override
    public String toString() {
        return name;
    }
}
