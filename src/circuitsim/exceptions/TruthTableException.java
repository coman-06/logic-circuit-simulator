/*
    File: TruthTableException.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
*/

package circuitsim.exceptions;

/**
 * Error thrown when the truth table of a circuit cannot be built: the circuit has no inputs or no
 * LEDs, has more than 8 inputs, or contains a clock.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class TruthTableException extends CircuitException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error.
     *
     * @param message explanation of why the truth table cannot be built
     **/
    public TruthTableException(String message) {
        super(message);
    }
}
