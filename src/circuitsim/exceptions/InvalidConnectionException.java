/*
    File: InvalidConnectionException.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
*/

package circuitsim.exceptions;

/**
 * Error thrown when a wire cannot be created because it breaks a connection rule: it does not go
 * from an output to an input, the input already has a wire, or a pin is not part of the circuit.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class InvalidConnectionException extends CircuitException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error.
     *
     * @param message the rule that was broken, shown to the user in the status bar
     **/
    public InvalidConnectionException(String message) {
        super(message);
    }
}
