/*
    File: Main.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created (Phase 0 - project setup check)
    2026-12-22    Darian Coman  Opens the main window (M5)
    2026-12-22    Darian Coman  Look of the application moved to Theme
    2026-12-23    Darian Coman  Offers to continue the last session
    2026-12-24    Darian Coman  Version 3.0
*/

package circuitsim;

import java.io.File;
import java.io.IOException;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import circuitsim.exceptions.CircuitFileException;
import circuitsim.gui.MainFrame;
import circuitsim.gui.Theme;
import circuitsim.io.Session;
import circuitsim.io.SessionManager;

/**
 * Entry point of the Logic Circuit Simulator.
 * <p>
 * Opens the main window with the session of the last time, if the user wants it, or with an empty one.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public final class Main {

    /** Name of the application, shown in the window title. **/
    public static final String APP_NAME = "Logic Circuit Simulator";

    /** Current version of the application. **/
    public static final String VERSION = "3.0";

    /** Utility class: no instances. **/
    private Main() {
    }

    /**
     * Returns the full title of the application, e.g. "Logic Circuit Simulator v3.0".
     *
     * @return application name followed by the version
     **/
    public static String getTitle() {
        return APP_NAME + " v" + VERSION;
    }

    /**
     * Chooses the session to start with. If a session was saved when the program was closed, the user is asked
     * whether to continue it.
     *
     * @return the saved session, or a new, empty one
     **/
    private static Session firstSession() {
        File file = SessionManager.AUTO_SESSION_FILE;
        if (!file.exists()) {
            return new Session();
        }
        int answer = JOptionPane.showConfirmDialog(null, "Continue where you stopped last time?",
                "Restore session", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            try {
                return new SessionManager().load(file);
            } catch (IOException | CircuitFileException e) {
                JOptionPane.showMessageDialog(null, e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
        return new Session();
    }

    /**
     * Starts the application. The window is created on the Swing event thread, the thread that also
     * handles the clicks and the drawing.
     *
     * @param args command-line arguments (not used)
     **/
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            new MainFrame(firstSession()).setVisible(true);
        });
    }
}
