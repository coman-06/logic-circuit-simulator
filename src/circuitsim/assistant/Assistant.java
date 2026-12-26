/*
    File: Assistant.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

import java.util.ArrayList;
import java.util.List;

import circuitsim.challenge.Challenge;
import circuitsim.exceptions.AssistantException;

/**
 * The agent: one conversation with a model that can use tools.
 * <p>
 * For every question it repeats the same steps: send what is new, wait for the reply, run the tools that were
 * requested, send back their answers. It ends when the model gives its final answer, when a limit is reached, when the
 * user stops it or when something goes wrong. In the last cases the unfinished question is taken out of the
 * conversation, so the next one starts from a clean state.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Assistant {

    /** The largest number of replies for one question, so that it cannot continue (and cost) without an end. **/
    public static final int MAX_REPLIES = 15;

    /** The step while Claude writes its next reply. **/
    public static final String THINKING = "Thinking";

    /** The longest circuit, as text, that is sent with a question. **/
    public static final int MAX_BOARD = 40000;

    /** What the tools answer in the last round. **/
    private static final String LIMIT = "Not done: the limit of steps for one question is reached. Do not use other "
            + "tools now. Tell the user what is done and what is missing.";

    /** The one who answers. **/
    private final AssistantModel model;

    /** Whether the user is solving a challenge, so the assistant only gives hints. **/
    private final boolean hintsOnly;

    /** The blocks of the palette, as they were last described to the model. **/
    private String knownBlocks = "";

    /** The tokens used in this conversation. **/
    private long tokens;

    /** The approximate price of this conversation, in dollars. **/
    private double cost;

    /** Whether the user wants to stop; it is set from another thread. **/
    private volatile boolean stopped;

    /**
     * Starts a conversation.
     *
     * @param model     the one who answers
     * @param challenge the challenge that the user is solving, or null if circuits can be built
     **/
    public Assistant(AssistantModel model, Challenge challenge) {
        this.model = model;
        this.hintsOnly = challenge != null;
        model.start(Instructions.write(challenge), ToolBox.createTools(hintsOnly));
    }

    /**
     * Answers a question. This takes a few seconds or minutes, so it must not be called on the thread of the window.
     *
     * @param question  what the user wrote
     * @param workspace a copy of the board; afterwards it contains the proposed circuit, if there is one
     * @param listener  finds out what is happening
     * @return the final answer
     * @throws AssistantException if there is no answer, or if the user stopped it
     **/
    public String ask(String question, Workspace workspace, AssistantListener listener) throws AssistantException {
        stopped = false;
        int start = model.getLength();
        boolean finished = false;
        try {
            String blocks = Instructions.describeBlocks(workspace.getBlocks());
            String message = writeMessage(question, workspace, blocks);
            listener.progressChanged(THINKING);
            checkStopped();
            String answer = finish(model.ask(message, listener), new ToolBox(workspace, hintsOnly), listener);
            knownBlocks = blocks;
            finished = true;
            return answer;
        } finally {
            if (!finished) {
                model.shorten(start);
            }
        }
    }

    /**
     * Stops the question that is being answered. It is called from the thread of the window.
     **/
    public void stop() {
        stopped = true;
        model.cancel();
    }

    /**
     * Returns how much was read and written in this conversation.
     *
     * @return the number of tokens
     **/
    public long getTokens() {
        return tokens;
    }

    /**
     * Returns the approximate price of this conversation.
     *
     * @return the price in dollars
     **/
    public double getCost() {
        return cost;
    }

    /**
     * Writes the message that is sent: the board, the blocks if they are new, and the question.
     *
     * @param question  what the user wrote
     * @param workspace the copy of the board
     * @param blocks    the description of the blocks
     * @return the message
     * @throws AssistantException if the circuit is too large to be sent
     **/
    private String writeMessage(String question, Workspace workspace, String blocks) throws AssistantException {
        String board = workspace.getText();
        if (board.length() > MAX_BOARD) {
            throw new AssistantException("The circuit on the board is too large for the assistant.");
        }
        StringBuilder message = new StringBuilder("<board>\n");
        message.append(board.isEmpty() ? "(empty)\n" : board).append("</board>\n");
        if (!blocks.equals(knownBlocks)) {
            message.append("<blocks>\nThe blocks in the palette now:\n").append(blocks).append("</blocks>\n");
        }
        return message.append("\n").append(question).toString();
    }

    /**
     * Runs the requested tools again and again, until the model has its final answer.
     *
     * @param first    the first reply
     * @param box      the tools
     * @param listener finds out what is happening
     * @return the final answer
     * @throws AssistantException if there is no final answer
     **/
    private String finish(ModelReply first, ToolBox box, AssistantListener listener) throws AssistantException {
        ModelReply reply = first;
        for (int count = 1; ; count++) {
            tokens += reply.getTokens();
            cost += reply.getCost();
            checkStopped();
            boolean goesOn = reply.getReason() == ModelReply.Reason.TOOLS
                    || reply.getReason() == ModelReply.Reason.PAUSED;
            if (!goesOn) {
                return checkAnswer(reply);
            }
            if (count == MAX_REPLIES) {
                throw new AssistantException("The assistant did not finish after " + MAX_REPLIES
                        + " steps. Try to ask for something smaller.");
            }
            List<ToolResult> results = new ArrayList<ToolResult>();
            for (ToolCall call : reply.getCalls()) {
                checkStopped();
                if (count == MAX_REPLIES - 1) {
                    results.add(new ToolResult(call.getId(), LIMIT, true));
                } else {
                    listener.progressChanged(box.getProgressText(call));
                    results.add(box.run(call));
                }
            }
            checkStopped();
            listener.progressChanged(THINKING);
            reply = model.answer(results, listener);
        }
    }

    /**
     * Checks that a reply is really an answer.
     *
     * @param reply the last reply
     * @return its text
     * @throws AssistantException if the answer is missing or not complete
     **/
    private String checkAnswer(ModelReply reply) throws AssistantException {
        switch (reply.getReason()) {
            case FINISHED:
                if (reply.getText().trim().isEmpty() || !reply.getCalls().isEmpty()) {
                    throw new AssistantException("The assistant gave no answer. Please ask again.");
                }
                return reply.getText().trim();
            case TOO_LONG:
                throw new AssistantException("The answer was too long, so it was cut off. Try to ask for something "
                        + "smaller.");
            case CONVERSATION_FULL:
                throw new AssistantException("This conversation is too long. Start a new one.");
            case REFUSED:
                throw new AssistantException("The assistant refused to answer this question. Try to write it in "
                        + "another way.");
            default:
                throw new AssistantException("The assistant stopped for an unknown reason. Please ask again.");
        }
    }

    /**
     * Ends the question if the user wants that.
     *
     * @throws AssistantException if the user pressed Stop
     **/
    private void checkStopped() throws AssistantException {
        if (stopped) {
            throw new AssistantException("Stopped.");
        }
    }
}
