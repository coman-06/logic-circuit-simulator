/*
    File: AssistantException.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.exceptions;

/**
 * Error thrown when the assistant cannot answer: no internet, a wrong key, no credit, or a question that was stopped.
 * The message is written for the user.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class AssistantException extends CircuitException {

    private static final long serialVersionUID = 1L;

    /** Whether the key is missing or wrong, so the user must give another one. **/
    private final boolean keyProblem;

    /**
     * Creates the error.
     *
     * @param message what happened and what the user can do
     **/
    public AssistantException(String message) {
        this(message, null, false);
    }

    /**
     * Creates an error caused by another exception.
     *
     * @param message    what happened and what the user can do
     * @param cause      the exception that caused this error
     * @param keyProblem true if the key is missing or wrong
     **/
    public AssistantException(String message, Throwable cause, boolean keyProblem) {
        super(message, cause);
        this.keyProblem = keyProblem;
    }

    /**
     * Tells whether the user must give another key.
     *
     * @return true if the key is missing or wrong
     **/
    public boolean isKeyProblem() {
        return keyProblem;
    }
}
