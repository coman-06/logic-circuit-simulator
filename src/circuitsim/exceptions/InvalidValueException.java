/*
    File: InvalidValueException.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
*/

package circuitsim.exceptions;

/**
 * Error thrown when a value given by the user is not allowed: an empty, duplicate or badly formed
 * component label, or a clock half-period outside the range 1 to 100 ticks.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class InvalidValueException extends CircuitException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error.
     *
     * @param message explanation of why the value is not allowed
     **/
    public InvalidValueException(String message) {
        super(message);
    }
}
