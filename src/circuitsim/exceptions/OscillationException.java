/*
    File: OscillationException.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
*/

package circuitsim.exceptions;

/**
 * Error thrown when a circuit does not become stable: its values are still changing after the
 * maximum number of ticks the simulator waits (for example a NOT gate whose output feeds its own input).
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class OscillationException extends CircuitException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the error.
     *
     * @param ticks the number of ticks after which the circuit was still changing
     **/
    public OscillationException(int ticks) {
        super("The circuit is still changing after " + ticks + " ticks: it oscillates.");
    }
}
