/*
    File: Operation.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * An AND, OR or XOR of two or more formulas.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Operation extends Expression {

    /** The kind of operation. **/
    private final Operator operator;

    /** The operands; at least two. **/
    private final List<Expression> operands;

    /**
     * Creates an operation; see {@link #of(Operator, List)}.
     *
     * @param operator the kind of operation
     * @param operands the operands
     **/
    private Operation(Operator operator, List<Expression> operands) {
        this.operator = operator;
        this.operands = operands;
    }

    /**
     * Combines formulas. The result is as short as the simplest rules allow: A &amp; (B &amp; C) becomes one operation
     * with three operands, constants disappear, and so do repeated operands (A | A is A, and A ^ A is 0).
     *
     * @param operator the kind of operation
     * @param parts    the formulas; may be empty
     * @return the combination, which may be a simpler kind of expression
     **/
    public static Expression of(Operator operator, List<Expression> parts) {
        boolean inverted = false;                                   // only for XOR: every 1 inverts the result
        Map<String, Expression> operands = new LinkedHashMap<String, Expression>();
        for (Expression part : flatten(operator, parts)) {
            if (part instanceof Constant) {
                boolean one = (part == Constant.ONE);
                if (operator == Operator.XOR) {
                    inverted = inverted != one;
                } else if (one == (operator == Operator.OR)) {
                    return part;                                    // A | 1 is 1, A & 0 is 0
                }
            } else if (operator == Operator.XOR && operands.containsKey(part.toString())) {
                operands.remove(part.toString());
            } else {
                operands.put(part.toString(), part);
            }
        }
        List<Expression> rest = new ArrayList<Expression>(operands.values());
        Expression result;
        if (rest.isEmpty()) {
            result = Constant.of(operator == Operator.AND);
        } else if (rest.size() == 1) {
            result = rest.get(0);
        } else {
            result = new Operation(operator, rest);
        }
        return inverted ? Negation.of(result) : result;
    }

    /**
     * Replaces the parts that are operations of the same kind by their own operands.
     *
     * @param operator the kind of operation
     * @param parts    the formulas
     * @return the formulas without inner operations of this kind
     **/
    private static List<Expression> flatten(Operator operator, List<Expression> parts) {
        List<Expression> result = new ArrayList<Expression>();
        for (Expression part : parts) {
            if (part instanceof Operation && ((Operation) part).operator == operator) {
                result.addAll(((Operation) part).operands);
            } else {
                result.add(part);
            }
        }
        return result;
    }

    /**
     * Returns the kind of operation.
     *
     * @return the operator
     **/
    public Operator getOperator() {
        return operator;
    }

    /**
     * Returns the operands.
     *
     * @return the operands; the list cannot be changed
     **/
    public List<Expression> getOperands() {
        return Collections.unmodifiableList(operands);
    }

    /**
     * Calculates the operation.
     *
     * @param values the value of every variable
     * @return the result
     **/
    @Override
    public boolean evaluate(Map<String, Boolean> values) {
        boolean result = operands.get(0).evaluate(values);
        for (int i = 1; i < operands.size(); i++) {
            result = operator.apply(result, operands.get(i).evaluate(values));
        }
        return result;
    }

    /**
     * Returns the size: one gate plus the sizes of the operands.
     *
     * @return the size
     **/
    @Override
    public int getSize() {
        int size = 1;
        for (Expression operand : operands) {
            size += operand.getSize();
        }
        return size;
    }

    /**
     * Returns the strength of the operation.
     *
     * @return 0 for OR, 1 for XOR, 2 for AND
     **/
    @Override
    int getPrecedence() {
        return operator.ordinal();
    }

    /**
     * Adds the names of the variables of all the operands to a set.
     *
     * @param names the set
     **/
    @Override
    void collectVariables(Set<String> names) {
        for (Expression operand : operands) {
            operand.collectVariables(names);
        }
    }

    /**
     * Writes the operation.
     *
     * @return for example "A &amp; B | !C"
     **/
    @Override
    public String toString() {
        StringBuilder text = new StringBuilder();
        for (Expression operand : operands) {
            if (text.length() > 0) {
                text.append(" ").append(operator.getSymbol()).append(" ");
            }
            text.append(write(operand, getPrecedence()));
        }
        return text.toString();
    }
}
