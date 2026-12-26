/*
    File: SessionManager.java

    Date          Author        Changes
    2026-12-22    Darian Coman  Created
    2026-12-23    Darian Coman  Damaged files are closed and never stop the program
    2026-12-24    Darian Coman  Own file for the automatic session
*/

package circuitsim.io;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import circuitsim.exceptions.CircuitFileException;

/**
 * Saves whole sessions with Java serialization and loads them back.
 * <p>
 * Unlike a circuit file, a session file also keeps the state of the simulation, but it is binary and
 * can only be read by this program.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class SessionManager {

    /** The file the session is saved to when the program closes, in the home folder of the user. **/
    public static final File AUTO_SESSION_FILE =
            new File(System.getProperty("user.home"), "logic-circuit-simulator-session.ser");

    /**
     * Writes a session to a file. An existing file is replaced.
     *
     * @param session the session to save
     * @param file    the file to write
     * @throws IOException if the file cannot be written
     **/
    public void save(Session session, File file) throws IOException {
        try (ObjectOutputStream output = new ObjectOutputStream(new FileOutputStream(file))) {
            output.writeObject(session);      // also writes the circuit and the simulator
        }
    }

    /**
     * Reads a session from a file.
     *
     * @param file the file to read
     * @return the saved session
     * @throws IOException          if the file does not exist or cannot be opened
     * @throws CircuitFileException if the file is damaged or was saved by another version
     **/
    public Session load(File file) throws IOException, CircuitFileException {
        try (FileInputStream bytes = new FileInputStream(file);
                ObjectInputStream input = new ObjectInputStream(bytes)) {
            return (Session) input.readObject();
        } catch (FileNotFoundException e) {
            throw e;                          // a missing file is not a damaged one
        } catch (IOException | ClassNotFoundException | RuntimeException | Error e) {
            // a damaged file can cause almost anything here, for example an OutOfMemoryError
            throw new CircuitFileException("The session file is damaged or comes from another version.", e);
        }
    }
}
