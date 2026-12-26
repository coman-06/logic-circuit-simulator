/*
    File: Implicant.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.logic;

/**
 * A group of rows of a truth table that can be written as one AND of variables, used by the {@link Minimizer}. For
 * example, with the variables A, B and C, the group 1-0 contains the rows 100 and 110 and is written A &amp; !C.
 *
 * @author Darian Coman
 * @version 3.0
 **/
class Implicant {

    /** The values of the variables that matter; 0 for the others. **/
    private final int value;

    /** One bit for each variable that does not matter. **/
    private final int mask;

    /**
     * Creates a group.
     *
     * @param value the values of the variables that matter
     * @param mask  the variables that do not matter
     **/
    Implicant(int value, int mask) {
        this.value = value;
        this.mask = mask;
    }

    /**
     * Returns the group that differs only in one variable.
     *
     * @param bit the bit of the variable
     * @return the neighbour, or null if the variable does not matter in this group
     **/
    Implicant getNeighbour(int bit) {
        return (mask & bit) != 0 ? null : new Implicant(value ^ bit, mask);
    }

    /**
     * Joins this group with its neighbour, so that the variable no longer matters.
     *
     * @param bit the bit of the variable
     * @return the group of double size
     **/
    Implicant without(int bit) {
        return new Implicant(value & ~bit, mask | bit);
    }

    /**
     * Tells whether a row belongs to the group.
     *
     * @param row the number of the row
     * @return true if the row is in the group
     **/
    boolean covers(int row) {
        return (row & ~mask) == value;
    }

    /**
     * Compares the sizes of two groups.
     *
     * @param other the other group
     * @return true if this group has more rows
     **/
    boolean isLargerThan(Implicant other) {
        return Integer.bitCount(mask) > Integer.bitCount(other.mask);
    }

    /**
     * Returns the values of the variables that matter, as one number.
     *
     * @return the number of the first row of the group
     **/
    int getValue() {
        return value;
    }

    /**
     * Returns the value of a variable in this group.
     *
     * @param bit the bit of the variable
     * @return the value, or null if the variable does not matter
     **/
    Boolean getValue(int bit) {
        return (mask & bit) != 0 ? null : (value & bit) != 0;
    }

    /**
     * Compares two groups.
     *
     * @param other the other group
     * @return true if both contain the same rows
     **/
    @Override
    public boolean equals(Object other) {
        return other instanceof Implicant && ((Implicant) other).value == value && ((Implicant) other).mask == mask;
    }

    /**
     * Returns a number for hash tables, equal for equal groups.
     *
     * @return the number
     **/
    @Override
    public int hashCode() {
        return 1024 * mask + value;
    }
}
