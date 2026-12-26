/*
    File: AssistantTask.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

import circuitsim.model.Circuit;

/**
 * One of the tasks that show whether the assistant is good enough: a board, a question and a way to check the result
 * without believing the answer.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class AssistantTask {

    /** Checks a finished circuit. **/
    public interface Check {

        /**
         * Looks for a mistake.
         *
         * @param circuit the circuit of the assistant
         * @return the mistake, or null if the circuit is good
         * @throws Exception if the circuit cannot be checked, which is also a mistake
         **/
        String findMistake(Circuit circuit) throws Exception;
    }

    /** The name in the table of results. **/
    private final String name;

    /** The board at the beginning, as text. **/
    private final String board;

    /** What the user asks. **/
    private final String question;

    /** Checks the circuit; null if the board must stay as it is and the answer is read by a person. **/
    private final Check check;

    /** Replies that solve the task, for the tests without internet. **/
    private final ModelReply[] replies;

    /**
     * Describes a task.
     *
     * @param name     the name in the table of results
     * @param board    the board at the beginning, as text
     * @param question what the user asks
     * @param check    checks the circuit, or null if the board must not change
     * @param replies  replies that solve the task
     **/
    public AssistantTask(String name, String board, String question, Check check, ModelReply... replies) {
        this.name = name;
        this.board = board;
        this.question = question;
        this.check = check;
        this.replies = replies;
    }

    /**
     * Returns the name.
     *
     * @return the name in the table of results
     **/
    public String getName() {
        return name;
    }

    /**
     * Returns the board at the beginning.
     *
     * @return the circuit as text
     **/
    public String getBoard() {
        return board;
    }

    /**
     * Returns the question.
     *
     * @return what the user asks
     **/
    public String getQuestion() {
        return question;
    }

    /**
     * Tells whether the result is an explanation and not a circuit.
     *
     * @return true if a person must read the answer
     **/
    public boolean isExplanation() {
        return check == null;
    }

    /**
     * Returns the prepared replies.
     *
     * @return replies that solve the task
     **/
    public ModelReply[] getReplies() {
        return replies;
    }

    /**
     * Looks for a mistake in the result.
     *
     * @param workspace the workspace after the answer
     * @return the mistake, or null if the task is solved
     **/
    public String findMistake(Workspace workspace) {
        if (isExplanation()) {
            return workspace.isChanged() ? "the circuit was changed, but only an explanation was asked for" : null;
        }
        return workspace.isChanged() ? findMistake(workspace.getCircuit()) : "nothing was built";
    }

    /**
     * Looks for a mistake in a circuit.
     *
     * @param circuit the circuit
     * @return the mistake, or null if the circuit is good
     **/
    public String findMistake(Circuit circuit) {
        try {
            return check.findMistake(circuit);
        } catch (Exception e) {
            return e.toString();
        }
    }
}
