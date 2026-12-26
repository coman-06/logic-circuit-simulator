/*
    File: Minimizer.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.logic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import circuitsim.sim.TruthTableGenerator;

/**
 * Finds a short formula for a truth table with the Quine-McCluskey method:
 * <ol>
 * <li>Every row with the result 1 is a group. Two groups that differ in only one variable are joined into a larger
 * one, again and again. The groups that cannot be joined any more are the prime implicants.</li>
 * <li>A prime implicant that is the only one to cover some row must be used.</li>
 * <li>The rows that are left are covered with the groups that cover most of them.</li>
 * </ol>
 * The same is done for the rows with the result 0, which gives the negated formula, and functions like A ^ B ^ C are
 * recognised separately. The shortest of the three formulas wins.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Minimizer {

    /**
     * Simplifies a formula.
     *
     * @param expression the formula
     * @return an equivalent formula, never longer; the same one if it has too many variables
     **/
    public Expression simplify(Expression expression) {
        List<String> names = new ArrayList<String>(expression.getVariables());
        if (names.size() > TruthTableGenerator.MAX_INPUTS) {
            return expression;
        }
        boolean[] results = new boolean[1 << names.size()];
        for (int row = 0; row < results.length; row++) {
            Map<String, Boolean> values = new HashMap<String, Boolean>();
            for (int i = 0; i < names.size(); i++) {
                values.put(names.get(i), (row & bitOf(i, names.size())) != 0);
            }
            results[row] = expression.evaluate(values);
        }
        return shorter(expression, minimize(names, results));
    }

    /**
     * Finds a formula for a truth table.
     *
     * @param names   the names of the inputs
     * @param results the output for every row; in the number of a row, the first input is the most significant bit
     * @return a short formula with these results
     **/
    public Expression minimize(List<String> names, boolean[] results) {
        Expression direct = cover(names, results, true);
        Expression negated = Negation.of(cover(names, results, false));
        Expression best = shorter(direct, negated);
        Expression parity = findParity(names, results);
        return parity == null ? best : shorter(best, parity);
    }

    /**
     * Chooses between two formulas.
     *
     * @param first  a formula
     * @param second another one
     * @return the shorter one; the first one if they have the same size
     **/
    private Expression shorter(Expression first, Expression second) {
        return second.getSize() < first.getSize() ? second : first;
    }

    /**
     * Returns the bit of a variable in the number of a row.
     *
     * @param index the position of the variable
     * @param count the number of variables
     * @return the bit
     **/
    private int bitOf(int index, int count) {
        return 1 << (count - 1 - index);
    }

    /**
     * Writes the rows with one of the two results as an OR of groups.
     *
     * @param names   the names of the inputs
     * @param results the output for every row
     * @param wanted  the result of the rows that are described
     * @return the formula that is 1 exactly for these rows
     **/
    private Expression cover(List<String> names, boolean[] results, boolean wanted) {
        Set<Integer> rows = new LinkedHashSet<Integer>();
        for (int row = results.length - 1; row >= 0; row--) {       // from the end: A & B before !A & !B
            if (results[row] == wanted) {
                rows.add(row);
            }
        }
        List<Expression> terms = new ArrayList<Expression>();
        for (Implicant implicant : choose(findPrimes(rows, names.size()), rows)) {
            terms.add(toExpression(implicant, names));
        }
        return Operation.of(Operator.OR, terms);
    }

    /**
     * Joins groups until nothing can be joined any more.
     *
     * @param rows  the rows to describe
     * @param count the number of variables
     * @return the prime implicants
     **/
    private List<Implicant> findPrimes(Set<Integer> rows, int count) {
        List<Implicant> primes = new ArrayList<Implicant>();
        Set<Implicant> groups = new LinkedHashSet<Implicant>();
        for (int row : rows) {
            groups.add(new Implicant(row, 0));
        }
        while (!groups.isEmpty()) {
            Set<Implicant> larger = new LinkedHashSet<Implicant>();
            for (Implicant group : groups) {
                boolean joined = false;
                for (int i = 0; i < count; i++) {
                    int bit = bitOf(i, count);
                    if (groups.contains(group.getNeighbour(bit))) {
                        larger.add(group.without(bit));
                        joined = true;
                    }
                }
                if (!joined) {
                    primes.add(group);
                }
            }
            groups = larger;                                        // the next round has groups of double size
        }
        return primes;
    }

    /**
     * Chooses enough prime implicants to cover all the rows.
     *
     * @param primes the prime implicants
     * @param rows   the rows to cover
     * @return the chosen ones, in the order in which they are written
     **/
    private List<Implicant> choose(List<Implicant> primes, Set<Integer> rows) {
        Set<Implicant> chosen = new LinkedHashSet<Implicant>();
        for (int row : rows) {
            List<Implicant> candidates = new ArrayList<Implicant>();
            for (Implicant prime : primes) {
                if (prime.covers(row)) {
                    candidates.add(prime);
                }
            }
            if (candidates.size() == 1) {                           // the only one for this row: it is essential
                chosen.add(candidates.get(0));
            }
        }
        Set<Integer> left = new LinkedHashSet<Integer>(rows);
        for (Implicant prime : chosen) {
            left.removeIf(row -> prime.covers(row));
        }
        while (!left.isEmpty()) {
            Implicant best = null;
            int bestCount = 0;
            for (Implicant prime : primes) {
                int covered = 0;
                for (int row : left) {
                    if (prime.covers(row)) {
                        covered++;
                    }
                }
                if (covered > bestCount || (covered == bestCount && best != null && prime.isLargerThan(best))) {
                    best = prime;
                    bestCount = covered;
                }
            }
            Implicant used = best;
            chosen.add(used);
            left.removeIf(row -> used.covers(row));
        }
        List<Implicant> inOrder = new ArrayList<Implicant>(chosen);
        inOrder.sort((a, b) -> b.getValue() - a.getValue());        // A & B before A & C before B & C
        return inOrder;
    }

    /**
     * Writes a group as an AND of variables.
     *
     * @param implicant the group
     * @param names     the names of the inputs
     * @return the formula
     **/
    private Expression toExpression(Implicant implicant, List<String> names) {
        List<Expression> factors = new ArrayList<Expression>();
        for (int i = 0; i < names.size(); i++) {
            Boolean value = implicant.getValue(bitOf(i, names.size()));
            if (value != null) {
                Expression variable = new Variable(names.get(i));
                factors.add(value ? variable : Negation.of(variable));
            }
        }
        return Operation.of(Operator.AND, factors);
    }

    /**
     * Recognises an XOR of some of the inputs. An input belongs to it if changing the input, starting from row 0,
     * changes the result; then all the rows are checked.
     *
     * @param names   the names of the inputs
     * @param results the output for every row
     * @return the XOR or its negation, or null if the table is something else
     **/
    private Expression findParity(List<String> names, boolean[] results) {
        int mask = 0;
        List<Expression> variables = new ArrayList<Expression>();
        for (int i = 0; i < names.size(); i++) {
            int bit = bitOf(i, names.size());
            if (results[bit] != results[0]) {
                mask |= bit;
                variables.add(new Variable(names.get(i)));
            }
        }
        for (int row = 0; row < results.length; row++) {
            boolean odd = Integer.bitCount(row & mask) % 2 == 1;
            if (results[row] != (results[0] != odd)) {
                return null;
            }
        }
        Expression parity = Operation.of(Operator.XOR, variables);
        return results[0] ? Negation.of(parity) : parity;
    }
}
