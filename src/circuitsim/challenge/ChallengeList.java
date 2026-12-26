/*
    File: ChallengeList.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.challenge;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import circuitsim.model.ComponentType;

/**
 * The challenges that come with the program, from easy to hard.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public final class ChallengeList {

    /** All the challenges. **/
    private static final List<Challenge> CHALLENGES = new ArrayList<Challenge>();

    static {
        CHALLENGES.add(new Challenge("NOT from NAND", "X must be the opposite of A.",
                "X = !A", 1, ComponentType.NAND));
        CHALLENGES.add(new Challenge("AND from NAND", "X must be 1 only when A and B are both 1.",
                "X = A & B", 2, ComponentType.NAND));
        CHALLENGES.add(new Challenge("OR from NAND", "X must be 1 when at least one of A and B is 1.",
                "X = A | B", 3, ComponentType.NAND));
        CHALLENGES.add(new Challenge("XOR from the basic gates", "X must be 1 when A and B are different.",
                "X = A ^ B", 4, ComponentType.AND, ComponentType.OR, ComponentType.NOT));
        CHALLENGES.add(new Challenge("Majority", "X must be 1 when at least two of A, B and C are 1.",
                "X = A & B | A & C | B & C", 4, ComponentType.AND, ComponentType.OR));
        CHALLENGES.add(new Challenge("Multiplexer", "X must show A when SEL is 0, and B when SEL is 1.",
                "X = A & !SEL | B & SEL", 4, ComponentType.AND, ComponentType.OR, ComponentType.NOT));
        CHALLENGES.add(new Challenge("Equal numbers", "X must be 1 when the numbers A1 A0 and B1 B0 are equal.",
                "X = !(A1 ^ B1) & !(A0 ^ B0)", 3, ComponentType.AND, ComponentType.OR, ComponentType.NOT,
                ComponentType.NAND, ComponentType.NOR, ComponentType.XOR));
        CHALLENGES.add(new Challenge("XOR from NAND", "X must be 1 when A and B are different.",
                "X = A ^ B", 4, ComponentType.NAND));
        CHALLENGES.add(new Challenge("XNOR from NOR", "X must be 1 when A and B are equal.",
                "X = !(A ^ B)", 4, ComponentType.NOR));
        CHALLENGES.add(new Challenge("Half adder from NAND",
                "Add the bits A and B. For 1 + 1, CARRY is 1 and SUM is 0.",
                "CARRY = A & B; SUM = A ^ B", 5, ComponentType.NAND));
        CHALLENGES.add(new Challenge("Full adder", "Add the bits A, B and C. For 1 + 1 + 1, CARRY and SUM are both 1.",
                "CARRY = A & B | A & C | B & C; SUM = A ^ B ^ C", 4, ComponentType.AND, ComponentType.OR,
                ComponentType.XOR));
        CHALLENGES.add(new Challenge("Exactly one", "X must be 1 when exactly one of A, B and C is 1.",
                "X = A & !B & !C | !A & B & !C | !A & !B & C", 2, ComponentType.AND, ComponentType.OR,
                ComponentType.NOT, ComponentType.XOR));
    }

    /**
     * Not meant to be instantiated: use {@link #getAll()}.
     **/
    private ChallengeList() {
        // only static methods
    }

    /**
     * Returns all the challenges.
     *
     * @return the challenges, from easy to hard
     **/
    public static List<Challenge> getAll() {
        return Collections.unmodifiableList(CHALLENGES);
    }
}
