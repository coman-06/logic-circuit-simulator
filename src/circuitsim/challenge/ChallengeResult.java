/*
    File: ChallengeResult.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.challenge;

/**
 * What {@link ChallengeChecker} found out about a circuit.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ChallengeResult {

    /** The number of stars; 0 if the challenge is not solved. **/
    private final int stars;

    /** What to tell the user. **/
    private final String message;

    /**
     * Creates a result.
     *
     * @param stars   the number of stars; 0 if the challenge is not solved
     * @param message what to tell the user
     **/
    ChallengeResult(int stars, String message) {
        this.stars = stars;
        this.message = message;
    }

    /**
     * Tells whether the circuit is right.
     *
     * @return true if the challenge is solved
     **/
    public boolean isSolved() {
        return stars > 0;
    }

    /**
     * Returns the number of stars.
     *
     * @return 1 to 3, or 0 if the challenge is not solved
     **/
    public int getStars() {
        return stars;
    }

    /**
     * Returns the explanation for the user: the first mistake, or how good the solution is.
     *
     * @return the text
     **/
    public String getMessage() {
        return message;
    }
}
