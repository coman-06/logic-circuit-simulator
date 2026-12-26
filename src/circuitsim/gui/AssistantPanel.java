/*
    File: AssistantPanel.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import javax.swing.undo.UndoManager;

import circuitsim.assistant.Assistant;
import circuitsim.assistant.AssistantListener;
import circuitsim.assistant.ModelFactory;
import circuitsim.assistant.Workspace;
import circuitsim.challenge.Challenge;
import circuitsim.exceptions.AssistantException;
import circuitsim.exceptions.CircuitException;
import circuitsim.model.Circuit;

/**
 * The panel at the right of the board where the user talks to the assistant.
 * <p>
 * A question is answered on another thread, so the window can be used meanwhile. That thread only works with a copy of
 * the circuit, and everything it wants to show is done on the thread of the window. A finished circuit is not put on
 * the board by itself: the user looks at it first.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class AssistantPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    /** The width of the panel, in pixels. **/
    private static final int PANEL_WIDTH = 350;

    /** The first text of a conversation. **/
    private static final String GREETING = "Ask for a circuit, an explanation or a repair. For example:\n"
            + "\u2022 Build a 2-bit comparator.\n"
            + "\u2022 Why is SUM 0 when A and B are 1?\n"
            + "\u2022 Build the same with NAND gates only.\n\n";

    /** The first text during a challenge. **/
    private static final String HINT_GREETING = "During a challenge the assistant only gives hints. For example:\n"
            + "\u2022 How do I start?\n"
            + "\u2022 For which inputs is my circuit wrong?\n\n";

    /** What the user must know before the first question. **/
    private static final String NOTICE = "Your questions and the circuit on the board are sent to Claude, an AI "
            + "service of Anthropic. Every question costs a little money. Claude can make mistakes, "
            + "so check the circuit.\n\n";

    /** The look of the names and of the questions. **/
    private static final SimpleAttributeSet NAME = createStyle(Theme.ACCENT, true);

    /** The look of the answers. **/
    private static final SimpleAttributeSet TEXT = createStyle(Theme.INK, false);

    /** The look of the steps and notes. **/
    private static final SimpleAttributeSet NOTE = createStyle(new Color(95, 105, 115), false);

    /** The look of the problems. **/
    private static final SimpleAttributeSet PROBLEM = createStyle(new Color(190, 40, 40), false);

    /** The main window. **/
    private final MainFrame frame;

    /** Creates the connection to Claude. **/
    private final transient ModelFactory factory = new ModelFactory();

    /** The conversation. **/
    private final JTextPane conversation = new JTextPane();

    /** Where the user writes. **/
    private final JTextArea input = new JTextArea(3, 20);

    /** Remembers the changes in the text box, so that Ctrl+Z there does not change the board. **/
    private final UndoManager inputHistory = new UndoManager();

    /** What the assistant is doing now. **/
    private final JLabel statusLabel = new JLabel(" ");

    /** The approximate price of the conversation. **/
    private final JLabel costLabel = new JLabel(" ");

    /** Sends the question. **/
    private final JButton sendButton = new AppButton("Send");

    /** Stops the answer. **/
    private final JButton stopButton = new AppButton("Stop");

    /** Changes the key. **/
    private final JButton keyButton = new AppButton("Key...");

    /** The strip that is visible while a finished circuit waits for a decision. **/
    private final JPanel proposalBar = new JPanel(new BorderLayout());

    /** Counts the seconds of a question. **/
    private final Timer clock = new Timer(1000, e -> showSeconds());

    /** The conversation as the assistant knows it; null before the first question. **/
    private transient Assistant assistant;

    /** The question that is being answered, or null. **/
    private transient Question question;

    /** The finished circuit that waits for a decision, or null. **/
    private transient Circuit proposal;

    /** The board as it was when the finished circuit was asked for. **/
    private transient String proposalBoard;

    /** The challenge that is being solved, or null. **/
    private transient Challenge challenge;

    /** The key written by the user, or null. It is only kept in memory. **/
    private transient String key;

    /** Whether the key of this computer did not work, so the user must write one. **/
    private boolean keyRefused;

    /** The step that is shown in the status line. **/
    private String step = "";

    /** The number of seconds since the question was sent. **/
    private int seconds;

    /**
     * Creates the panel. It is hidden until it is opened from the Tools menu.
     *
     * @param frame the main window
     **/
    public AssistantPanel(MainFrame frame) {
        this.frame = frame;
        setLayout(new BorderLayout());
        setBackground(Theme.PANEL);
        setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, Theme.LINE));
        setPreferredSize(new Dimension(PANEL_WIDTH, 100));

        conversation.setEditable(false);
        conversation.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        JScrollPane scroll = new JScrollPane(conversation, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, Theme.LINE));

        add(createHeader(), BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(createBottom(), BorderLayout.SOUTH);
        setVisible(false);
        startConversation();
    }

    // ---------- the parts of the panel ----------

    /**
     * Creates the title and the buttons next to it.
     *
     * @return the top of the panel
     **/
    private JPanel createHeader() {
        JLabel title = new JLabel("Assistant");
        title.setFont(Theme.BOLD);
        JButton newButton = new AppButton("New");
        JButton closeButton = new AppButton("Close");
        newButton.setToolTipText("Start a new conversation. A short conversation is cheaper than a long one");
        keyButton.setToolTipText("Use another key");
        newButton.addActionListener(e -> {
            keyRefused = false;
            startConversation();
        });
        keyButton.addActionListener(e -> {
            if (askForKey()) {
                startConversation();
            }
        });
        closeButton.addActionListener(e -> frame.toggleAssistant());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 8));
        buttons.setOpaque(false);
        for (JButton button : new JButton[] {newButton, keyButton, closeButton}) {
            button.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
            buttons.add(button);
        }
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 4));
        header.add(title, BorderLayout.WEST);
        header.add(buttons, BorderLayout.CENTER);
        return header;
    }

    /**
     * Creates the strip of the finished circuit, the status line, the text box and the buttons.
     *
     * @return the bottom of the panel
     **/
    private JPanel createBottom() {
        JButton lookButton = new AppButton("Look at it");
        lookButton.addActionListener(e -> showProposal());
        JLabel readyLabel = new JLabel("The circuit is ready.");
        readyLabel.setFont(Theme.BOLD);
        proposalBar.setBackground(Theme.STATUS);
        proposalBar.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 10));
        proposalBar.add(readyLabel, BorderLayout.CENTER);
        proposalBar.add(lookButton, BorderLayout.EAST);
        proposalBar.setVisible(false);

        JPanel labels = new JPanel(new GridLayout(2, 1, 0, 2));
        labels.setOpaque(false);
        labels.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        labels.add(statusLabel);
        labels.add(costLabel);
        costLabel.setToolTipText("An estimate. The exact price is on platform.claude.com. A stopped answer may be "
                + "paid too, but it is not counted here");

        input.setFont(Theme.FONT);
        input.setLineWrap(true);
        input.setWrapStyleWord(true);
        input.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        input.getDocument().addUndoableEditListener(inputHistory);
        input.getInputMap().put(KeyStroke.getKeyStroke("shift ENTER"), "insert-break");
        bind("ENTER", () -> send());
        bind("ctrl Z", () -> {
            if (inputHistory.canUndo()) {
                inputHistory.undo();
            }
        });
        bind("ctrl Y", () -> {
            if (inputHistory.canRedo()) {
                inputHistory.redo();
            }
        });
        JScrollPane inputScroll = new JScrollPane(input);
        inputScroll.setBorder(BorderFactory.createLineBorder(Theme.LINE));

        stopButton.setEnabled(false);
        sendButton.setToolTipText("Enter sends the question, Shift+Enter starts a new line");
        sendButton.addActionListener(e -> send());
        stopButton.addActionListener(e -> stop());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        buttons.setOpaque(false);
        buttons.add(sendButton);
        buttons.add(stopButton);
        JPanel writing = new JPanel(new BorderLayout());
        writing.setOpaque(false);
        writing.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 4));
        JPanel box = new JPanel(new BorderLayout());
        box.setOpaque(false);
        box.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));
        box.add(inputScroll, BorderLayout.CENTER);
        writing.add(box, BorderLayout.CENTER);
        writing.add(buttons, BorderLayout.SOUTH);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.add(proposalBar, BorderLayout.NORTH);
        bottom.add(labels, BorderLayout.CENTER);
        bottom.add(writing, BorderLayout.SOUTH);
        return bottom;
    }

    /**
     * Gives a key of the text box a meaning.
     *
     * @param keys   the key, for example "ctrl Z"
     * @param action what it does
     **/
    private void bind(String keys, Runnable action) {
        input.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(keys), keys);
        input.getActionMap().put(keys, new AbstractAction() {

            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent event) {
                action.run();
            }
        });
    }

    /**
     * Creates a look for the texts of the conversation.
     *
     * @param color the colour
     * @param bold  whether it is bold
     * @return the look
     **/
    private static SimpleAttributeSet createStyle(Color color, boolean bold) {
        SimpleAttributeSet style = new SimpleAttributeSet();
        StyleConstants.setFontFamily(style, Theme.FONT.getFamily());
        StyleConstants.setFontSize(style, Theme.FONT.getSize());
        StyleConstants.setForeground(style, color);
        StyleConstants.setBold(style, bold);
        return style;
    }

    // ---------- the conversation ----------

    /**
     * Shows or hides the panel.
     *
     * @param open true to show it
     **/
    public void setOpen(boolean open) {
        setVisible(open);
        if (open) {
            input.requestFocusInWindow();
        }
    }

    /**
     * Changes the challenge. The assistant must not remember solutions from before or build during a challenge, so a
     * new conversation begins.
     *
     * @param newChallenge the challenge, or null for none
     **/
    public void setChallenge(Challenge newChallenge) {
        if (newChallenge != challenge) {
            challenge = newChallenge;
            startConversation();
        }
    }

    /**
     * Forgets the conversation and begins a new one. A question that is being answered is stopped.
     **/
    private void startConversation() {
        if (question != null) {
            question.drop();
        }
        assistant = null;
        setProposal(null, null);
        conversation.setText("");
        costLabel.setText(" ");
        append(challenge == null ? GREETING : HINT_GREETING, TEXT);
        append(NOTICE, NOTE);
        if (!factory.isAvailable()) {
            append(ModelFactory.MISSING + "\n\n", PROBLEM);
        }
        setQuestion(null);
    }

    /**
     * Sends the question in the text box. If there is no key yet, the user is asked for one.
     **/
    private void send() {
        String text = input.getText().trim();
        if (question != null || text.isEmpty()) {
            return;
        }
        if (assistant == null) {
            boolean needsKey = key == null && (keyRefused || !factory.hasKey());
            if (factory.isAvailable() && needsKey && !askForKey()) {
                return;                                     // Cancel: the question stays in the text box
            }
            try {
                assistant = new Assistant(factory.create(key), challenge);
            } catch (AssistantException e) {
                showProblem(e);
                return;
            }
        }
        input.setText("");
        inputHistory.discardAllEdits();
        append("You\n", NAME);
        append(text + "\n\n", TEXT);
        append("Assistant\n", NAME);
        Question started = new Question(assistant, text, frame.createWorkspace());
        setQuestion(started);
        Thread thread = new Thread(started, "Assistant");
        thread.setDaemon(true);                             // does not keep the program open
        thread.start();
    }

    /**
     * Stops the answer. The conversation continues as if the question had not been asked.
     **/
    private void stop() {
        if (question != null) {
            question.stopping = true;
            stopButton.setEnabled(false);
            question.assistant.stop();
        }
    }

    /**
     * Asks for a key.
     *
     * @return true if the user gave one
     **/
    private boolean askForKey() {
        KeyDialog dialog = new KeyDialog(frame);
        dialog.setVisible(true);                            // waits here until the window is closed
        if (dialog.getKey() == null) {
            return false;
        }
        key = dialog.getKey();
        keyRefused = false;
        return true;
    }

    /**
     * Shows that a question is being answered, or that it is finished.
     *
     * @param running the question, or null
     **/
    private void setQuestion(Question running) {
        question = running;
        sendButton.setEnabled(running == null);
        keyButton.setEnabled(running == null);
        stopButton.setEnabled(false);                       // until the first step begins
        step = "";
        seconds = 0;
        statusLabel.setText(" ");
        if (running == null) {
            clock.stop();
        } else {
            clock.start();
        }
    }

    /**
     * Counts a second and shows it, so that the user sees that the assistant still works.
     **/
    private void showSeconds() {
        seconds++;
        statusLabel.setText(step + "... " + seconds + " s");
    }

    /**
     * Shows a new step.
     *
     * @param text what the assistant does now
     * @param cost the price of the conversation until now, in dollars
     **/
    private void showStep(String text, double cost) {
        step = text;
        statusLabel.setText(text + "... " + seconds + " s");
        showCost(cost);
        stopButton.setEnabled(!question.stopping);
        if (!text.equals(Assistant.THINKING)) {
            startLine();
            append("\u2022 " + text + "\n", NOTE);
        }
    }

    /**
     * Shows the price of the conversation.
     *
     * @param cost the price in dollars
     **/
    private void showCost(double cost) {
        if (cost > 0) {
            costLabel.setText(cost < 0.01 ? "Cost of this conversation: under $0.01"
                    : String.format("Cost of this conversation: about $%.2f", cost));
        }
    }

    /**
     * Shows a problem. If the key does not work, the next question asks for another one.
     *
     * @param problem the problem
     **/
    private void showProblem(AssistantException problem) {
        startLine();
        append(problem.getMessage() + "\n\n", PROBLEM);
        if (problem.isKeyProblem()) {
            key = null;
            keyRefused = true;
            assistant = null;                               // it has the old key
        }
    }

    /**
     * Finishes a question: shows the finished circuit or the problem.
     *
     * @param finished the question
     * @param problem  the problem, or null if there is an answer
     **/
    private void finish(Question finished, AssistantException problem) {
        setQuestion(null);
        showCost(finished.assistant.getCost());
        if (problem != null) {
            showProblem(problem);
            if (input.getText().isEmpty()) {
                input.setText(finished.text);               // so it can be sent again
            }
            return;
        }
        startLine();
        append("\n", TEXT);
        Workspace result = finished.workspace;
        if (result.isChanged() && !result.getText().equals(finished.board)) {
            setProposal(result.getCircuit(), finished.board);
        }
    }

    // ---------- the finished circuit ----------

    /**
     * Changes the circuit that waits for a decision.
     *
     * @param circuit the circuit, or null for none
     * @param board   the board as it was when the question was asked
     **/
    private void setProposal(Circuit circuit, String board) {
        proposal = circuit;
        proposalBoard = board;
        proposalBar.setVisible(circuit != null);
    }

    /**
     * Shows the finished circuit and does what the user decides.
     **/
    private void showProposal() {
        Circuit shown = proposal;
        boolean boardChanged = !frame.createWorkspace().getText().equals(proposalBoard);
        PreviewDialog dialog = new PreviewDialog(frame, shown, boardChanged);
        dialog.setVisible(true);                            // waits here; meanwhile another circuit may be finished
        if (dialog.getDecision() == PreviewDialog.Decision.LATER) {
            return;
        }
        if (proposal == shown) {
            setProposal(null, null);
        }
        if (dialog.getDecision() == PreviewDialog.Decision.APPLY) {
            try {
                frame.applyCircuit(shown);
            } catch (CircuitException e) {
                frame.showError(e);
            }
        } else {
            frame.showStatus("The circuit of the assistant was discarded");
        }
    }

    // ---------- the text ----------

    /**
     * Begins a new line, unless the text already is at the beginning of one.
     **/
    private void startLine() {
        StyledDocument document = conversation.getStyledDocument();
        try {
            if (document.getLength() > 0 && !document.getText(document.getLength() - 1, 1).equals("\n")) {
                append("\n", TEXT);
            }
        } catch (BadLocationException e) {
            throw new IllegalStateException(e);             // cannot happen: the position is in the text
        }
    }

    /**
     * Adds text at the end of the conversation and scrolls there.
     *
     * @param text  the text
     * @param style its look
     **/
    private void append(String text, SimpleAttributeSet style) {
        StyledDocument document = conversation.getStyledDocument();
        try {
            document.insertString(document.getLength(), text, style);
        } catch (BadLocationException e) {
            throw new IllegalStateException(e);             // cannot happen: the end is always a good position
        }
        conversation.setCaretPosition(document.getLength());
    }

    /**
     * A question that is answered on another thread. What it wants to show is done on the thread of the window, and
     * only if the user has not started another conversation in the meantime.
     **/
    private class Question implements Runnable, AssistantListener {

        /** The conversation it belongs to. **/
        private final Assistant assistant;

        /** What the user wrote. **/
        private final String text;

        /** The copy of the circuit. **/
        private final Workspace workspace;

        /** The board when the question was asked. **/
        private final String board;

        /** Whether the conversation was ended, so nobody waits for the answer. **/
        private volatile boolean dropped;

        /** Whether the user pressed Stop. **/
        private boolean stopping;

        /**
         * Prepares a question.
         *
         * @param assistant the conversation
         * @param text      what the user wrote
         * @param workspace a copy of the board
         **/
        Question(Assistant assistant, String text, Workspace workspace) {
            this.assistant = assistant;
            this.text = text;
            this.workspace = workspace;
            this.board = workspace.getText();
        }

        /** Ends the question; what still comes from it is not shown. **/
        void drop() {
            dropped = true;
            assistant.stop();
        }

        /** Answers the question. **/
        @Override
        public void run() {
            AssistantException problem = null;
            try {
                assistant.ask(text, workspace, this);
            } catch (AssistantException e) {
                problem = e;
            } catch (RuntimeException | LinkageError e) {   // a mistake in the program or a damaged library
                problem = new AssistantException("The assistant stopped because of an internal problem ("
                        + e.getClass().getSimpleName() + ").", e, false);
            }
            AssistantException result = problem;
            show(() -> finish(this, result));
        }

        /**
         * Shows a piece of the answer.
         *
         * @param piece the piece
         **/
        @Override
        public void textReceived(String piece) {
            show(() -> append(piece, TEXT));
        }

        /**
         * Shows what the assistant does now.
         *
         * @param progress the step
         **/
        @Override
        public void progressChanged(String progress) {
            if (dropped) {
                assistant.stop();                           // the conversation was ended before the first step
            }
            double cost = assistant.getCost();
            show(() -> showStep(progress, cost));
        }

        /**
         * Does something on the thread of the window, unless the conversation was ended.
         *
         * @param action what to do
         **/
        private void show(Runnable action) {
            SwingUtilities.invokeLater(() -> {
                if (!dropped) {
                    action.run();
                }
            });
        }
    }
}
