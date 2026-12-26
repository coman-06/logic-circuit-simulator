/*
    File: CircuitException.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
*/

package circuitsim.exceptions;

/**
 * Common parent of all the errors of the Logic Circuit Simulator.
 * <p>
 * It is a checked exception, so every method that can fail must declare it and every caller must
 * handle it. Because all the specific errors extend this class, the GUI can catch all of them with a
 * single <code>catch (CircuitException e)</code> and show <code>e.getMessage()</code> to the user.
 * The class is abstract: only its subclasses are thrown.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public abstract class CircuitException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Creates an error with a message that can be shown to the user.
     *
     * @param message description of what went wrong
     **/
    public CircuitException(String message) {
        super(message);
    }

    /**
     * Creates an error caused by another exception, for example an I/O error while reading a file.
     *
     * @param message description of what went wrong
     * @param cause   the exception that caused this error
     **/
    public CircuitException(String message, Throwable cause) {
        super(message, cause);
    }
}
