/*
    File: MainFrame.java

    Date          Author        Changes
    2026-12-22    Darian Coman  Created
    2026-12-22    Darian Coman  Edit menu, Save and Save As
    2026-12-22    Darian Coman  Running simulation, Simulation menu
    2026-12-22    Darian Coman  New look
    2026-12-23    Darian Coman  Names of the examples
    2026-12-23    Darian Coman  Truth table
    2026-12-23    Darian Coman  Unsaved changes, sessions, Help menu
    2026-12-24    Darian Coman  Undo and redo, palette with a scroll bar
    2026-12-24    Darian Coman  Timing diagram
    2026-12-24    Darian Coman  Formulas
    2026-12-24    Darian Coman  Blocks
    2026-12-24    Darian Coman  Challenges
    2026-12-24    Darian Coman  Assistant
    2026-12-24    Darian Coman  Settings and number inputs in the Edit menu
    2026-12-24    Darian Coman  Contents of the memories
    2026-12-24    Darian Coman  Copy and paste, View menu
    2026-12-24    Darian Coman  Export as Verilog
*/

package circuitsim.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;

import circuitsim.Main;
import circuitsim.assistant.Workspace;
import circuitsim.challenge.Challenge;
import circuitsim.challenge.ChallengeChecker;
import circuitsim.challenge.ChallengeList;
import circuitsim.challenge.ChallengeProgress;
import circuitsim.challenge.ChallengeResult;
import circuitsim.edit.Command;
import circuitsim.edit.CommandHistory;
import circuitsim.edit.ReplaceCircuitCommand;
import circuitsim.exceptions.CircuitException;
import circuitsim.exceptions.CircuitFileException;
import circuitsim.exceptions.InvalidValueException;
import circuitsim.exceptions.TruthTableException;
import circuitsim.io.BlockLibrary;
import circuitsim.io.CircuitFileManager;
import circuitsim.io.Session;
import circuitsim.io.SessionManager;
import circuitsim.logic.Expression;
import circuitsim.logic.FormulaFinder;
import circuitsim.model.BlockDefinition;
import circuitsim.model.Circuit;
import circuitsim.model.CircuitListener;
import circuitsim.model.Component;
import circuitsim.model.Memory;
import circuitsim.model.SubCircuit;
import circuitsim.sim.SignalRecorder;
import circuitsim.sim.TruthTable;
import circuitsim.sim.TruthTableGenerator;
import circuitsim.verilog.VerilogWriter;

/**
 * The main window: menu bar, palette, board, control bar and status bar.
 * <p>
 * The window holds the open {@link Session} and carries out the commands of the user. It listens to the
 * circuit, so it notices every change, no matter which part of the program made it.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class MainFrame extends JFrame implements CircuitListener {

    private static final long serialVersionUID = 1L;

    /** The entries of the Examples menu. The file of "Half Adder" is half_adder.circ. **/
    private static final String[] EXAMPLES = {"Half Adder", "Full Adder", "SR Latch", "Multiplexer", "Blinker",
        "Counter", "4 Bit Adder", "ALU", "Accumulator", "Light Show", "RAM"};

    /** The text of Help > How to use. **/
    private static final String HELP =
            "Place a component: click it in the palette, then click the board.\n"
            + "Connect two pins: drag from one pin to the other.\n"
            + "Move a component: drag it.\n"
            + "Select several: drag a frame around them, or Shift+click. Copy: Ctrl+C, paste: Ctrl+V.\n"
            + "Rename, delete, change the settings: right-click a component or a wire.\n"
            + "Undo a change: Ctrl+Z. Do it again: Ctrl+Y.\n"
            + "Zoom: Ctrl and the mouse wheel. See the whole circuit: Ctrl+9.\n"
            + "Use a switch: click it. A push button is 1 while you hold it.\n\n"
            + "Run (F5) starts the simulation, Pause (F6) stops it.\n"
            + "Step (F7) advances by one tick, Reset (F8) goes back to tick 0.\n"
            + "Green means 1, grey means 0. A thick violet wire carries a number with several bits.\n"
            + "Truth table shows the outputs for all the inputs.\n"
            + "Timing (F9) shows how the values change from tick to tick.\n\n"
            + "The Tools menu can build a circuit from a formula (Ctrl+B) and find the\n"
            + "simplest formulas of a circuit (Ctrl+F).\n"
            + "Save as block turns the circuit into one component of the palette: its switches\n"
            + "become inputs and its LEDs become outputs. Double-click a block or a memory to look\n"
            + "inside.\n"
            + "Challenges are puzzles: build a circuit with only a few kinds of gates.\n"
            + "The assistant (F4) builds, explains and repairs circuits when you ask in your own\n"
            + "words. It needs internet and an API key.\n"
            + "File > Export as Verilog writes the circuit in the language used to design chips.\n\n"
            + "The Examples menu has ready-made circuits to start with.";

    /** The line at the bottom: the result of the last action. **/
    private final JLabel statusLabel = new JLabel("Ready");

    /** The size of the board, at the right of the status bar. **/
    private final JLabel zoomLabel = new JLabel("100%");

    /** The control bar. **/
    private final ControlPanel controls = new ControlPanel(this);

    /** The board. **/
    private final CircuitCanvas canvas = new CircuitCanvas(this);

    /** The palette; created after the board, because it needs it. **/
    private final PalettePanel palette = new PalettePanel(this, canvas);

    /** Reads and writes the circuit files. **/
    private final CircuitFileManager fileManager = new CircuitFileManager();

    /** Reads and writes the session files. **/
    private final SessionManager sessionManager = new SessionManager();

    /** The open session; replaced only by setSession. **/
    private Session session;

    /** The changes of the circuit that can be undone. **/
    private final CommandHistory history = new CommandHistory();

    /** Remembers the values of the last ticks. **/
    private SignalRecorder recorder;

    /** The window with the timing diagram; null until it is opened for the first time. **/
    private TimingDialog timingDialog;

    /** The blocks in the palette. **/
    private final BlockLibrary library = new BlockLibrary(BlockLibrary.OWN_BLOCKS_FILE);

    /** The challenge that is being solved, or null. **/
    private Challenge challenge;

    /** The best results of the challenges. **/
    private final ChallengeProgress progress = new ChallengeProgress(ChallengeProgress.PROGRESS_FILE);

    /** Checks the solutions of the challenges. **/
    private final ChallengeChecker checker = new ChallengeChecker();

    /** The strip above the board during a challenge. **/
    private final ChallengeBar challengeBar = new ChallengeBar(this);

    /** The conversation with the assistant, at the right of the board. **/
    private final AssistantPanel assistantPanel = new AssistantPanel(this);

    /** The open windows that show the inside of a block or a memory. **/
    private final List<InsideDialog> insideDialogs = new ArrayList<InsideDialog>();

    /** The formulas written last. **/
    private String formulaText = "SUM = A ^ B\nCARRY = A & B";

    /** The menu entry that undoes the last change; its text names the change. **/
    private JMenuItem undoItem;

    /** The menu entry that does the last undone change again. **/
    private JMenuItem redoItem;

    /**
     * Calls tick() at regular intervals while the simulation runs. It starts with 100 ms between two ticks,
     * that is 10 ticks per second, like the slider.
     **/
    private final Timer timer = new Timer(100, e -> tick());

    /**
     * Builds the window and shows a session in it. The window is not visible until setVisible(true) is called.
     *
     * @param session the session to start with
     **/
    public MainFrame(Session session) {
        setTitle(Main.getTitle());
        setLayout(new BorderLayout());

        statusLabel.setOpaque(true);
        statusLabel.setBackground(Theme.STATUS);
        statusLabel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE),
                BorderFactory.createEmptyBorder(7, 14, 7, 14)));
        JPanel bottom = new JPanel(new BorderLayout());
        zoomLabel.setOpaque(true);
        zoomLabel.setBackground(Theme.STATUS);
        zoomLabel.setBorder(statusLabel.getBorder());
        JPanel status = new JPanel(new BorderLayout());
        status.add(statusLabel, BorderLayout.CENTER);
        status.add(zoomLabel, BorderLayout.EAST);
        bottom.add(status, BorderLayout.SOUTH);
        bottom.add(controls, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        JScrollPane scroll = new JScrollPane(canvas);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(CircuitCanvas.GRID_SIZE);     // speed of the mouse wheel
        scroll.getHorizontalScrollBar().setUnitIncrement(CircuitCanvas.GRID_SIZE);
        JPanel middle = new JPanel(new BorderLayout());
        middle.add(challengeBar, BorderLayout.NORTH);
        middle.add(scroll, BorderLayout.CENTER);
        add(middle, BorderLayout.CENTER);
        add(assistantPanel, BorderLayout.EAST);

        JPanel left = new JPanel(new BorderLayout());
        left.setBackground(Theme.PANEL);
        left.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.LINE));
        left.add(palette, BorderLayout.NORTH);
        JScrollPane paletteScroll = new JScrollPane(left, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        paletteScroll.setBorder(BorderFactory.createEmptyBorder());
        Dimension size = paletteScroll.getPreferredSize();
        size.width += paletteScroll.getVerticalScrollBar().getPreferredSize().width;    // never over the buttons
        paletteScroll.setPreferredSize(size);
        paletteScroll.getVerticalScrollBar().setUnitIncrement(CircuitCanvas.GRID_SIZE);
        add(paletteScroll, BorderLayout.WEST);

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);      // exit() decides whether the window closes
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                exit();
            }
        });
        setSize(1240, 760);
        setMinimumSize(new Dimension(960, 680));
        setLocationRelativeTo(null);            // in the middle of the screen

        setJMenuBar(buildMenuBar());
        String problem = null;
        try {
            library.loadOwnBlocks();                        // before the blocks of the first circuit are added
        } catch (IOException | CircuitFileException e) {
            problem = "Your saved blocks could not be read: " + e.getMessage();
        }
        setSession(session);
        if (problem != null) {
            showStatus(problem);
        }
    }

    /**
     * Shows a message in the status bar.
     *
     * @param message the text to show
     **/
    public void showStatus(String message) {
        statusLabel.setText(message);
    }

    /**
     * Shows the message of an exception in a dialog.
     *
     * @param error the exception to report
     **/
    public void showError(Exception error) {
        JOptionPane.showMessageDialog(this, error.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Replaces the open session. New, Open and the examples all go through this method, so the listener,
     * the board and the title always belong to the same circuit. The new circuit starts paused.
     *
     * @param newSession the session to show
     **/
    private void setSession(Session newSession) {
        pause();
        if (session != null) {
            session.getCircuit().removeListener(this);      // stop listening to the old circuit
        }
        session = newSession;
        session.getCircuit().addListener(this);
        canvas.setCircuit(session.getCircuit());
        history.clear(!session.isModified());
        recorder = new SignalRecorder(session.getCircuit());
        recorder.record(session.getSimulator().getTickCount());         // the starting state
        if (timingDialog != null) {
            timingDialog.setRecorder(recorder);
        }
        for (InsideDialog dialog : insideDialogs) {
            dialog.dispose();
        }
        showNewBlocks();
        setChallenge(null);
        refresh();
    }

    /**
     * Brings the title, the tick counter and the board up to date. A star after the file name means that the
     * circuit has unsaved changes.
     **/
    private void refresh() {
        String name = "untitled";
        if (session.getFile() != null) {
            name = session.getFile().getName();
        }
        String mark = session.isModified() ? "*" : "";
        setTitle(name + mark + " - " + Main.getTitle());
        controls.setTick(session.getSimulator().getTickCount());
        showName(undoItem, "Undo", history.getUndoName());
        showName(redoItem, "Redo", history.getRedoName());
        canvas.repaint();
        if (challenge != null) {
            challengeBar.setGateCount(checker.countGates(session.getCircuit()), challenge.getBestCount());
        }
        if (timingDialog != null && timingDialog.isVisible()) {
            timingDialog.update();
        }
        for (InsideDialog dialog : insideDialogs) {
            if (session.getCircuit().getComponents().contains(dialog.getRoot())) {
                dialog.update();
            } else {
                dialog.dispose();                       // the block or the memory was deleted
            }
        }
        insideDialogs.removeIf(dialog -> !dialog.isDisplayable());
    }

    /**
     * Shows in the Edit menu what Undo or Redo would do.
     *
     * @param item   the menu entry
     * @param action "Undo" or "Redo"
     * @param name   the name of the change, or null if there is none
     **/
    private void showName(JMenuItem item, String action, String name) {
        item.setEnabled(name != null);
        item.setText(name == null ? action : action + " " + name);
    }

    /**
     * Shows how much the board is enlarged, at the right of the status bar.
     *
     * @param percent the size of the board, 100 for the normal one
     **/
    public void showZoom(int percent) {
        zoomLabel.setText(percent + "%");
    }

    /**
     * Returns the blocks of the palette.
     *
     * @return the blocks
     **/
    public Collection<BlockDefinition> getBlocks() {
        return library.getBlocks();
    }

    /**
     * Adds the blocks that the circuit uses to the palette.
     **/
    public void showNewBlocks() {
        library.addBlocksOf(session.getCircuit());
        palette.setBlocks(library.getBlocks());
    }

    /**
     * Returns the circuit on the board.
     *
     * @return the circuit
     **/
    public Circuit getCircuit() {
        return session.getCircuit();
    }

    /**
     * Does a change of the circuit and remembers it for Undo.
     *
     * @param command the change
     * @throws CircuitException if the change is not allowed; its message says why
     **/
    public void perform(Command command) throws CircuitException {
        history.perform(command);
        updateSavedState();
    }

    /**
     * Compares the circuit with the saved one and shows or hides the star in the title.
     **/
    public void updateSavedState() {
        session.setModified(!history.isSaved());
        refresh();
    }

    /**
     * Takes back the last change.
     **/
    public void undo() {
        canvas.stopActions();
        try {
            String name = history.undo();
            showStatus(name == null ? "Nothing to undo" : "Undone: " + name);
        } catch (CircuitException e) {
            showError(e);
        }
        updateSavedState();
    }

    /**
     * Does the last undone change again.
     **/
    public void redo() {
        canvas.stopActions();
        try {
            String name = history.redo();
            showStatus(name == null ? "Nothing to redo" : "Done again: " + name);
        } catch (CircuitException e) {
            showError(e);
        }
        updateSavedState();
    }

    /**
     * Called by the circuit after every change: marks the session as modified and refreshes the window.
     *
     * @param circuit the circuit that changed
     **/
    @Override
    public void circuitChanged(Circuit circuit) {
        session.setModified(true);
        refresh();
    }

    /**
     * Asks what to do with unsaved changes, before the open circuit is replaced or the program closes. Without
     * changes there is no question.
     *
     * @return true if the circuit may be thrown away: nothing was changed, it is saved now, or the user does
     *         not want to save it
     **/
    private boolean confirmDiscardChanges() {
        if (!session.isModified()) {
            return true;
        }
        int answer = JOptionPane.showConfirmDialog(this, "The circuit has unsaved changes. Save them first?",
                "Unsaved changes", JOptionPane.YES_NO_CANCEL_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            saveFile();
            return !session.isModified();               // still modified: the user cancelled the file dialog
        }
        return answer == JOptionPane.NO_OPTION;         // Cancel, or the X of the dialog: false
    }

    /**
     * Starts a new, empty circuit, after the question about unsaved changes.
     **/
    public void newCircuit() {
        if (!confirmDiscardChanges()) {
            return;
        }
        setSession(new Session());
        showStatus("New circuit");
    }

    /**
     * Lets the user choose a circuit file and opens it. If the file cannot be read or contains a mistake,
     * an error is shown and the open circuit stays as it was.
     **/
    public void openFile() {
        if (!confirmDiscardChanges()) {
            return;
        }
        File file = chooseFileToOpen("Circuit files", "circ");
        if (file == null) {
            return;
        }
        try {
            setSession(new Session(fileManager.load(file), file));
            showStatus("Opened " + file.getName());
        } catch (IOException | CircuitFileException e) {
            showError(e);
        }
    }

    /**
     * Saves the circuit in its file. If it has no file yet, the user is asked for one.
     **/
    public void saveFile() {
        if (session.getFile() == null) {
            saveFileAs();
        } else {
            writeFile(session.getFile());
        }
    }

    /**
     * Asks the user for a file and saves the circuit in it. The extension .circ is added if it is missing, and
     * an existing file is replaced only if the user agrees.
     **/
    public void saveFileAs() {
        File file = chooseFileToSave("Circuit files", "circ");
        if (file != null) {
            writeFile(file);
        }
    }

    /**
     * Lets the user choose an existing file.
     *
     * @param description the kind of files, for example "Circuit files"
     * @param extension   the extension of these files, without the dot
     * @return the file, or null if the user clicked Cancel
     **/
    private File chooseFileToOpen(String description, String extension) {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter(description + " (*." + extension + ")", extension));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return null;                                // the user clicked Cancel
        }
        return chooser.getSelectedFile();
    }

    /**
     * Lets the user choose where to save. The extension is added if it is missing, and an existing file is
     * returned only if the user agrees to replace it.
     *
     * @param description the kind of files, for example "Circuit files"
     * @param extension   the extension of these files, without the dot
     * @return the file, or null if the user changed their mind
     **/
    private File chooseFileToSave(String description, String extension) {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter(description + " (*." + extension + ")", extension));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return null;                                // the user clicked Cancel
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith("." + extension)) {
            file = new File(file.getPath() + "." + extension);
        }
        if (file.exists()) {
            int answer = JOptionPane.showConfirmDialog(this, file.getName() + " already exists. Replace it?",
                    "Save", JOptionPane.YES_NO_OPTION);
            if (answer != JOptionPane.YES_OPTION) {
                return null;
            }
        }
        return file;
    }

    /**
     * Writes the circuit to a file, which becomes the file of the session. If this fails, an error is shown and
     * the circuit still counts as unsaved.
     *
     * @param file the file to write
     **/
    private void writeFile(File file) {
        try {
            fileManager.save(session.getCircuit(), file);
            session.setFile(file);
            history.markSaved();
            updateSavedState();
            showStatus("Saved " + file.getName());
        } catch (IOException e) {
            showError(e);
        }
    }

    /**
     * Saves the whole session, with the state of the simulation, in a file chosen by the user. The circuit still
     * counts as unsaved, because its own file was not written.
     **/
    public void saveSession() {
        File file = chooseFileToSave("Session files", "ser");
        if (file == null) {
            return;
        }
        try {
            sessionManager.save(session, file);
            showStatus("Saved the session in " + file.getName());
        } catch (IOException e) {
            showError(e);
        }
    }

    /**
     * Lets the user choose a file and writes the circuit there in Verilog. This is a copy for other programs: the
     * simulator cannot open it, so the circuit still has to be saved.
     **/
    public void exportVerilog() {
        if (session.getCircuit().getComponents().isEmpty()) {
            showStatus("There is no circuit to export");
            return;
        }
        File file = chooseFileToSave("Verilog files", "v");
        if (file == null) {
            return;
        }
        String name = file.getName().substring(0, file.getName().length() - 2);
        try {
            Files.write(file.toPath(), VerilogWriter.toVerilog(session.getCircuit(), name)
                    .getBytes(StandardCharsets.UTF_8));
            showStatus("Exported the circuit to " + file.getName());
        } catch (IOException e) {
            showError(e);
        }
    }

    /**
     * Lets the user choose a session file and continues from it. If the file is damaged, an error is shown and the
     * open circuit stays as it was.
     **/
    public void restoreSession() {
        if (!confirmDiscardChanges()) {
            return;
        }
        File file = chooseFileToOpen("Session files", "ser");
        if (file == null) {
            return;
        }
        try {
            setSession(sessionManager.load(file));
            showStatus("Restored the session from " + file.getName());
        } catch (IOException | CircuitFileException e) {
            showError(e);
        }
    }

    /**
     * Opens one of the example circuits that are packed with the program. It has no file name, so an
     * example cannot be overwritten by accident.
     *
     * @param name the name of the example, without the extension
     **/
    public void loadExample(String name) {
        if (!confirmDiscardChanges()) {
            return;
        }
        String fileName = name.toLowerCase().replace(' ', '_') + ".circ";
        InputStream input = MainFrame.class.getResourceAsStream("/" + fileName);
        if (input == null) {
            showError(new IOException("The example " + fileName + " was not found."));
            return;
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            setSession(new Session(fileManager.load(reader), null));
            showStatus("Loaded the example " + name);
        } catch (IOException | CircuitFileException e) {
            showError(e);
        }
    }

    /**
     * Closes the program, after the question about unsaved changes. The session is saved first, so the work can
     * continue at the next start; an empty board is not kept.
     **/
    private void exit() {
        if (!confirmDiscardChanges()) {
            return;
        }
        File file = SessionManager.AUTO_SESSION_FILE;
        try {
            if (session.getCircuit().getComponents().isEmpty()) {
                file.delete();                          // nobody wants to continue with an empty board
            } else {
                sessionManager.save(session, file);
            }
        } catch (IOException e) {
            showError(e);
        }
        System.exit(0);
    }

    /**
     * Creates the menu bar.
     *
     * @return the menu bar with all the menus
     **/
    private JMenuBar buildMenuBar() {
        JMenu fileMenu = new JMenu("File");
        addItem(fileMenu, "New", () -> newCircuit());
        addItem(fileMenu, "Open...", () -> openFile());
        addItem(fileMenu, "Save", () -> saveFile()).setAccelerator(KeyStroke.getKeyStroke("ctrl S"));
        addItem(fileMenu, "Save As...", () -> saveFileAs());
        fileMenu.addSeparator();
        addItem(fileMenu, "Export as Verilog...", () -> exportVerilog());
        fileMenu.addSeparator();
        addItem(fileMenu, "Save session...", () -> saveSession());
        addItem(fileMenu, "Restore session...", () -> restoreSession());
        fileMenu.addSeparator();
        addItem(fileMenu, "Exit", () -> exit());

        JMenu editMenu = new JMenu("Edit");
        undoItem = addItem(editMenu, "Undo", () -> undo());
        undoItem.setAccelerator(KeyStroke.getKeyStroke("ctrl Z"));
        redoItem = addItem(editMenu, "Redo", () -> redo());
        redoItem.setAccelerator(KeyStroke.getKeyStroke("ctrl Y"));
        editMenu.addSeparator();
        addItem(editMenu, "Cut", () -> canvas.cutSelection()).setAccelerator(KeyStroke.getKeyStroke("ctrl X"));
        addItem(editMenu, "Copy", () -> canvas.copySelection()).setAccelerator(KeyStroke.getKeyStroke("ctrl C"));
        addItem(editMenu, "Paste", () -> canvas.paste(null)).setAccelerator(KeyStroke.getKeyStroke("ctrl V"));
        addItem(editMenu, "Duplicate", () -> canvas.duplicateSelection())
                .setAccelerator(KeyStroke.getKeyStroke("ctrl D"));
        addItem(editMenu, "Select all", () -> canvas.selectAll()).setAccelerator(KeyStroke.getKeyStroke("ctrl A"));
        JMenuItem deleteItem = addItem(editMenu, "Delete", () -> canvas.deleteSelection());
        deleteItem.setAccelerator(KeyStroke.getKeyStroke("DELETE"));
        editMenu.addSeparator();
        addItem(editMenu, "Rename...", () -> canvas.renameSelection());
        addItem(editMenu, "Settings...", () -> canvas.changeSettings())
                .setAccelerator(KeyStroke.getKeyStroke("ctrl E"));
        addItem(editMenu, "Value of a number input...", () -> canvas.changeValue());

        JMenu viewMenu = new JMenu("View");
        addItem(viewMenu, "Zoom in", () -> canvas.zoom(true)).setAccelerator(KeyStroke.getKeyStroke("ctrl PLUS"));
        addItem(viewMenu, "Zoom out", () -> canvas.zoom(false)).setAccelerator(KeyStroke.getKeyStroke("ctrl MINUS"));
        addItem(viewMenu, "Normal size", () -> canvas.zoomNormal()).setAccelerator(KeyStroke.getKeyStroke("ctrl 0"));
        addItem(viewMenu, "Whole circuit", () -> canvas.zoomToFit()).setAccelerator(KeyStroke.getKeyStroke("ctrl 9"));

        JMenu simulationMenu = new JMenu("Simulation");
        addItem(simulationMenu, "Run", () -> run()).setAccelerator(KeyStroke.getKeyStroke("F5"));
        addItem(simulationMenu, "Pause", () -> pause()).setAccelerator(KeyStroke.getKeyStroke("F6"));
        addItem(simulationMenu, "Step", () -> step()).setAccelerator(KeyStroke.getKeyStroke("F7"));
        addItem(simulationMenu, "Reset", () -> resetSimulation()).setAccelerator(KeyStroke.getKeyStroke("F8"));
        simulationMenu.addSeparator();
        addItem(simulationMenu, "Truth table", () -> showTruthTable());
        addItem(simulationMenu, "Timing diagram", () -> showTimingDiagram())
                .setAccelerator(KeyStroke.getKeyStroke("F9"));

        JMenu toolsMenu = new JMenu("Tools");
        addItem(toolsMenu, "Circuit from a formula...", () -> buildFromFormula())
                .setAccelerator(KeyStroke.getKeyStroke("ctrl B"));
        addItem(toolsMenu, "Formulas of the circuit...", () -> showFormulas())
                .setAccelerator(KeyStroke.getKeyStroke("ctrl F"));

        toolsMenu.addSeparator();
        addItem(toolsMenu, "Save as block...", () -> saveAsBlock());
        addItem(toolsMenu, "Look inside the block", () -> canvas.lookInside());
        addItem(toolsMenu, "Contents of the memory", () -> canvas.lookInside());

        toolsMenu.addSeparator();
        addItem(toolsMenu, "Challenges...", () -> chooseChallenge());
        addItem(toolsMenu, "Assistant", () -> toggleAssistant()).setAccelerator(KeyStroke.getKeyStroke("F4"));

        JMenu examplesMenu = new JMenu("Examples");
        for (String name : EXAMPLES) {
            addItem(examplesMenu, name, () -> loadExample(name));
        }

        JMenu helpMenu = new JMenu("Help");
        addItem(helpMenu, "How to use", () -> showHelp()).setAccelerator(KeyStroke.getKeyStroke("F1"));
        addItem(helpMenu, "About", () -> showAbout());

        JMenuBar menuBar = new JMenuBar();
        menuBar.add(fileMenu);
        menuBar.add(editMenu);
        menuBar.add(viewMenu);
        menuBar.add(simulationMenu);
        menuBar.add(toolsMenu);
        menuBar.add(examplesMenu);
        menuBar.add(helpMenu);
        return menuBar;
    }

    /**
     * Adds an entry to a menu.
     *
     * @param menu   the menu to add to
     * @param text   the text of the entry
     * @param action what to do when the entry is chosen
     * @return the new entry, so that it can also get a shortcut key
     **/
    private JMenuItem addItem(JMenu menu, String text, Runnable action) {
        JMenuItem item = new JMenuItem(text);
        item.addActionListener(e -> action.run());
        menu.add(item);
        return item;
    }

    /**
     * Shows how to use the program.
     **/
    public void showHelp() {
        JOptionPane.showMessageDialog(this, HELP, "How to use", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Shows the name and version of the program and its author.
     **/
    public void showAbout() {
        String text = Main.getTitle() + "\nDarian Coman";
        JOptionPane.showMessageDialog(this, text, "About", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Advances the simulation by one tick and shows the result. Called by the timer and by step().
     **/
    private void tick() {
        session.getSimulator().tick();
        recorder.record(session.getSimulator().getTickCount());
        refresh();
    }

    /**
     * Starts the simulation. The timer sends its events on the Swing event thread, so a tick and a mouse
     * click never happen at the same time.
     **/
    public void run() {
        timer.start();
        controls.setRunning(true);
    }

    /**
     * Stops the simulation. The values on the pins stay as they are.
     **/
    public void pause() {
        timer.stop();
        controls.setRunning(false);
    }

    /**
     * Pauses the simulation and advances it by exactly one tick.
     **/
    public void step() {
        pause();
        tick();
    }

    /**
     * Brings the simulation back to tick 0. Switches keep their position, and a running simulation goes on.
     **/
    public void resetSimulation() {
        session.getSimulator().reset();
        recorder.clear();
        recorder.record(0);
        refresh();
    }

    /**
     * Changes the speed of the simulation.
     *
     * @param ticksPerSecond the number of ticks per second, from 1 to 50
     **/
    public void setSpeed(int ticksPerSecond) {
        timer.setDelay(1000 / ticksPerSecond);
        showStatus("Speed: " + ticksPerSecond + " ticks per second");
    }

    /**
     * Lets the user write formulas and opens the circuit built from them. The text is kept for the next time.
     **/
    public void buildFromFormula() {
        FormulaDialog dialog = new FormulaDialog(this, "Circuit from a formula",
                "Write one formula in each line. The names become switches and LEDs.", formulaText);
        dialog.setVisible(true);
        formulaText = dialog.getText();
        openBuiltCircuit(dialog.getResult());
    }

    /**
     * Shows the simplified formulas of the circuit on the board.
     **/
    public void showFormulas() {
        try {
            Map<String, Expression> formulas = new FormulaFinder().find(session.getCircuit());
            StringBuilder text = new StringBuilder();
            for (String name : formulas.keySet()) {
                text.append(name).append(" = ").append(formulas.get(name)).append("\n");
            }
            FormulaDialog dialog = new FormulaDialog(this, "Formulas of the circuit",
                    "These are the simplified formulas of the LEDs. You can change them and build a new circuit.",
                    text.toString().trim());
            dialog.setVisible(true);
            openBuiltCircuit(dialog.getResult());
        } catch (TruthTableException e) {
            showError(e);
        }
    }

    /**
     * Opens a circuit that was built from formulas, in place of the present one.
     *
     * @param circuit the new circuit, or null if none was built
     **/
    private void openBuiltCircuit(Circuit circuit) {
        if (circuit != null && confirmDiscardChanges()) {
            openUnsaved(circuit);
            showStatus("Built a circuit with " + circuit.getComponents().size() + " components");
        }
    }

    /**
     * Shows a circuit that is not in any file yet, in place of the present one.
     *
     * @param circuit the new circuit
     **/
    private void openUnsaved(Circuit circuit) {
        Session unsaved = new Session(circuit, null);
        unsaved.setModified(true);
        setSession(unsaved);
    }

    /**
     * Asks for a name and saves the circuit on the board as a block. The block appears in the palette.
     **/
    public void saveAsBlock() {
        String name = "";
        while (true) {
            name = (String) JOptionPane.showInputDialog(this, "Name of the block:", "Save as block",
                    JOptionPane.PLAIN_MESSAGE, null, null, name);
            if (name == null) {
                return;                                 // Cancel
            }
            name = name.trim();
            try {
                BlockDefinition block = new BlockDefinition(name, session.getCircuit());
                if (canUseName(name)) {
                    library.add(block);
                    showStatus("The block " + name + " is now in the palette");
                    return;
                }
            } catch (InvalidValueException e) {
                showError(e);
            } catch (IOException e) {
                showError(new IOException("The block can be used now, but it could not be saved: " + e.getMessage()));
                return;
            } finally {
                palette.setBlocks(library.getBlocks());
            }
        }
    }

    /**
     * Checks that a new block does not replace another one by accident.
     *
     * @param name the name of the new block
     * @return true if the name is free or the user agrees to replace the old block
     **/
    private boolean canUseName(String name) {
        if (!library.contains(name)) {
            return true;
        }
        if (!library.isOwn(name)) {
            showError(new InvalidValueException("There is already a block with this name. Choose another one."));
            return false;
        }
        int answer = JOptionPane.showConfirmDialog(this, "Replace the block " + name
                + "? The ones already on the board keep their old circuit.", "Save as block",
                JOptionPane.YES_NO_OPTION);
        return answer == JOptionPane.YES_OPTION;
    }

    /**
     * Opens the circuit of a block, so that it can be changed and saved as a block again.
     *
     * @param block the block
     **/
    public void openBlock(BlockDefinition block) {
        if (confirmDiscardChanges()) {
            setSession(new Session(block.createCircuit(), null));
            showStatus("Opened the block " + block.getName() + ". Use Tools > Save as block to keep your changes");
        }
    }

    /**
     * Removes one of the user's blocks from the palette, after a question.
     *
     * @param block the block
     **/
    public void removeBlock(BlockDefinition block) {
        String name = block.getName();
        if (!library.isOwn(name)) {
            showStatus("Only the blocks that you saved can be removed");
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this, "Remove the block " + name
                + " from the palette? This cannot be undone.", "Remove block", JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            try {
                library.remove(name);
                showStatus("Removed the block " + name);
            } catch (IOException e) {
                showError(e);
            }
            palette.setBlocks(library.getBlocks());
        }
    }

    /**
     * Opens a window with the circuit inside a block or the words of a memory, or brings it to the front if it is
     * already open.
     *
     * @param component the block or the memory; nothing happens for another component
     * @param root      the component on the board that contains it, or the same one
     **/
    public void lookInside(Component component, Component root) {
        for (InsideDialog dialog : insideDialogs) {
            if (dialog.getShown() == component && dialog.isShowing()) {
                dialog.toFront();
                return;
            }
        }
        InsideDialog dialog;
        if (component instanceof SubCircuit) {
            dialog = new BlockDialog(this, (SubCircuit) component, root);
        } else if (component instanceof Memory) {
            dialog = new MemoryDialog(this, component, root);
        } else {
            return;
        }
        insideDialogs.add(dialog);
        dialog.setVisible(true);
    }

    /**
     * Shows the list of challenges and starts the chosen one.
     **/
    public void chooseChallenge() {
        ChallengeDialog dialog = new ChallengeDialog(this, progress);
        dialog.setVisible(true);                        // waits here until the window is closed
        if (dialog.getResult() != null && confirmDiscardChanges()) {
            startChallenge(dialog.getResult());
        }
    }

    /**
     * Starts a challenge with a new circuit that has only the switches and the LEDs.
     *
     * @param chosen the challenge
     **/
    private void startChallenge(Challenge chosen) {
        setSession(new Session(chosen.createStart(), null));
        setChallenge(chosen);
        refresh();
        showStatus("Build the circuit, then click Check");
    }

    /**
     * Changes the challenge that is being solved. During a challenge the palette has only the allowed gates.
     *
     * @param challenge the challenge, or null for none
     **/
    private void setChallenge(Challenge challenge) {
        this.challenge = challenge;
        challengeBar.setChallenge(challenge);
        palette.setAllowed(challenge == null ? null : challenge.getAllowed());
        assistantPanel.setChallenge(challenge);
    }

    /**
     * Ends the challenge. The circuit stays on the board.
     **/
    public void leaveChallenge() {
        canvas.stopActions();
        setChallenge(null);
        showStatus("You left the challenge. The circuit is still here");
    }

    /**
     * Checks the solution and shows the first mistake, or the stars.
     **/
    public void checkChallenge() {
        ChallengeResult result = checker.check(challenge, session.getCircuit());
        if (!result.isSolved()) {
            JOptionPane.showMessageDialog(this, result.getMessage(), "Not solved yet", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            progress.record(challenge, result.getStars());
        } catch (IOException e) {
            showError(new IOException("Your result could not be saved: " + e.getMessage()));
        }

        JLabel stars = new JLabel(ChallengeDialog.toText(result.getStars()));
        stars.setFont(Theme.STARS.deriveFont(36f));
        stars.setForeground(Theme.STAR);
        int next = ChallengeList.getAll().indexOf(challenge) + 1;
        boolean hasNext = next < ChallengeList.getAll().size();
        Object[] message = {stars, result.getMessage() + " ",
            hasNext ? "The next challenge starts with a new circuit." : "This was the last challenge."};
        Object[] buttons = hasNext ? new Object[] {"Next challenge", "Stay here"} : new Object[] {"Stay here"};
        int answer = JOptionPane.showOptionDialog(this, message, "Solved", JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, buttons, buttons[0]);
        if (hasNext && answer == 0) {
            startChallenge(ChallengeList.getAll().get(next));
        }
    }

    /**
     * Opens the panel of the assistant, or closes it.
     **/
    public void toggleAssistant() {
        boolean open = !assistantPanel.isVisible();
        assistantPanel.setOpen(open);
        if (!open) {
            canvas.requestFocusInWindow();
        }
    }

    /**
     * Copies the circuit for the assistant, with the blocks of the palette.
     *
     * @return the copy
     **/
    public Workspace createWorkspace() {
        return new Workspace(session.getCircuit(), library.getBlocks());
    }

    /**
     * Puts a circuit made by the assistant on the board, as one change that can be undone.
     *
     * @param circuit the new circuit; it must not be used anywhere else after this
     * @throws CircuitException if the change is not allowed
     **/
    public void applyCircuit(Circuit circuit) throws CircuitException {
        canvas.stopActions();
        perform(new ReplaceCircuitCommand(session.getCircuit(), circuit, "assistant's circuit"));
        showNewBlocks();
        showStatus("The circuit of the assistant is on the board. Ctrl+Z brings the old one back");
    }

    /**
     * Opens the window with the timing diagram. It stays open and follows the simulation.
     **/
    public void showTimingDiagram() {
        if (timingDialog == null) {
            timingDialog = new TimingDialog(this, recorder);
        }
        timingDialog.setVisible(true);
        timingDialog.update();
        timingDialog.scrollToEnd();
    }

    /**
     * Calculates the truth table of the circuit and shows it in its own window. If the circuit has none, an error
     * says why.
     **/
    public void showTruthTable() {
        try {
            TruthTable table = new TruthTableGenerator().generate(session.getCircuit());
            showStatus("Number of rows: " + table.getRowCount());
            new TruthTableDialog(this, table).setVisible(true);
        } catch (TruthTableException e) {
            showError(e);
        }
    }
}
