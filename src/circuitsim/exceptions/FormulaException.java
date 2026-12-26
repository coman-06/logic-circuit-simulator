/*
    File: FormulaException.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.exceptions;

/**
 * Thrown when a formula has a mistake or cannot be turned into a circuit.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class FormulaException extends CircuitException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the exception.
     *
     * @param message explains the problem to the user
     **/
    public FormulaException(String message) {
        super(message);
    }
}
