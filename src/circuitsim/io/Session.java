/*
    File: Session.java

    Date          Author        Changes
    2026-12-22    Darian Coman  Created
*/

package circuitsim.io;

import java.io.File;
import java.io.Serializable;

import circuitsim.model.Circuit;
import circuitsim.sim.Simulator;

/**
 * Everything the user is working on: the circuit, the simulator that runs it, the file it belongs to
 * and whether it has changes that are not saved yet.
 * <p>
 * A session can be serialized, so the work can continue later exactly where it stopped, with the
 * same pin values, tick count and clocks (see {@link SessionManager}).
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Session implements Serializable {

    private static final long serialVersionUID = 1L;

    /** The circuit of the session. **/
    private final Circuit circuit;

    /** The simulator that runs the circuit of the session. **/
    private final Simulator simulator;

    /** The circuit file (.circ), or null if the circuit was never saved to one. **/
    private File file;

    /** True if the circuit has changes that are not saved in its file. **/
    private boolean modified;

    /**
     * Creates a session for a circuit, with a new simulator that starts at tick 0.
     *
     * @param circuit the circuit; it must not be null
     * @param file    the file the circuit comes from, or null if it has none
     **/
    public Session(Circuit circuit, File file) {
        this.circuit = circuit;
        this.file = file;
        this.simulator = new Simulator(circuit);
    }

    /**
     * Creates a session with an empty circuit that has no file yet.
     **/
    public Session() {
        this(new Circuit(), null);
    }

    /**
     * Returns the circuit of the session.
     *
     * @return the circuit, never null
     **/
    public Circuit getCircuit() {
        return this.circuit;
    }

    /**
     * Returns the simulator that runs the circuit of the session.
     *
     * @return the simulator
     **/
    public Simulator getSimulator() {
        return this.simulator;
    }

    /**
     * Returns the file of the circuit.
     *
     * @return the circuit file, or null if the circuit was never saved to one
     **/
    public File getFile() {
        return this.file;
    }

    /**
     * Changes the file of the circuit, after it was saved under a new name.
     *
     * @param file the new circuit file
     **/
    public void setFile(File file) {
        this.file = file;
    }

    /**
     * Tells whether the circuit has changes that are not saved in its file.
     *
     * @return true if there are unsaved changes
     **/
    public boolean isModified() {
        return this.modified;
    }

    /**
     * Records whether the circuit has unsaved changes.
     *
     * @param modified true after a change, false after saving
     **/
    public void setModified(boolean modified) {
        this.modified = modified;
    }
}
