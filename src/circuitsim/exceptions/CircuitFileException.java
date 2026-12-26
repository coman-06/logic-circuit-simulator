/*
    File: CircuitFileException.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
*/

package circuitsim.exceptions;

/**
 * Error thrown when a circuit file (.circ) or a session file (.ser) cannot be read.
 * <p>
 * For a circuit file it remembers the line where the problem was found, and the message starts with
 * that line, for example "Line 7: unknown component type XOR3". For errors that are not about a
 * specific line (a damaged session file) the line number is -1.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class CircuitFileException extends CircuitException {

    private static final long serialVersionUID = 1L;

    /** Line of the file where the error was found, or -1 if the error is not about a line. **/
    private final int lineNumber;

    /**
     * Creates an error about a specific line of a circuit file.
     *
     * @param message    description of the problem
     * @param lineNumber the line of the file where the problem was found (counted from 1)
     **/
    public CircuitFileException(String message, int lineNumber) {
        super("Line " + lineNumber + ": " + message);
        this.lineNumber = lineNumber;
    }

    /**
     * Creates an error that is not about a specific line, caused by another exception
     * (for example a session file that is damaged or was saved by another version).
     *
     * @param message description of the problem
     * @param cause   the exception that caused this error
     **/
    public CircuitFileException(String message, Throwable cause) {
        super(message, cause);
        this.lineNumber = -1;
    }

    /**
     * Returns the line of the file where the error was found.
     *
     * @return the line number, or -1 if the error is not about a specific line
     **/
    public int getLineNumber() {
        return this.lineNumber;
    }
}
