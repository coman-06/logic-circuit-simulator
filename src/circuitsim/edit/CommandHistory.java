/*
    File: CommandHistory.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.edit;

import java.util.ArrayDeque;
import java.util.Deque;

import circuitsim.exceptions.CircuitException;

/**
 * Remembers the commands that changed a circuit, so that they can be undone and done again. There are two stacks:
 * Undo moves a command from the first one to the second one, and Redo moves it back.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class CommandHistory {

    /** The commands that can be undone; the last one is on top. **/
    private final Deque<Command> undoStack = new ArrayDeque<Command>();

    /** The commands that were undone and can be done again. **/
    private final Deque<Command> redoStack = new ArrayDeque<Command>();

    /** The command on top of the undo stack when the circuit was saved; null if the stack was empty. **/
    private Command savedAt;

    /** False if no state in this history is the one in the file. **/
    private boolean hasSavedState = true;

    /**
     * Does a command and remembers it. The commands that could be done again are forgotten, because they no longer
     * fit the circuit.
     *
     * @param command the new command
     * @throws CircuitException if the command is not allowed; it is then not remembered
     **/
    public void perform(Command command) throws CircuitException {
        command.execute();
        undoStack.push(command);
        redoStack.clear();
    }

    /**
     * Takes back the last command.
     *
     * @return the name of the command, or null if there is nothing to undo
     * @throws CircuitException if the circuit was changed without this history
     **/
    public String undo() throws CircuitException {
        if (undoStack.isEmpty()) {
            return null;
        }
        Command command = undoStack.peek();
        command.undo();
        redoStack.push(undoStack.pop());
        return command.getName();
    }

    /**
     * Does the last undone command again.
     *
     * @return the name of the command, or null if there is nothing to redo
     * @throws CircuitException if the circuit was changed without this history
     **/
    public String redo() throws CircuitException {
        if (redoStack.isEmpty()) {
            return null;
        }
        Command command = redoStack.peek();
        command.execute();
        undoStack.push(redoStack.pop());
        return command.getName();
    }

    /**
     * Returns the name of the command that Undo would take back.
     *
     * @return the name, or null if there is nothing to undo
     **/
    public String getUndoName() {
        return undoStack.isEmpty() ? null : undoStack.peek().getName();
    }

    /**
     * Returns the name of the command that Redo would do again.
     *
     * @return the name, or null if there is nothing to redo
     **/
    public String getRedoName() {
        return redoStack.isEmpty() ? null : redoStack.peek().getName();
    }

    /**
     * Forgets everything, for a circuit that has just been opened.
     *
     * @param saved true if this circuit is the same as in its file
     **/
    public void clear(boolean saved) {
        undoStack.clear();
        redoStack.clear();
        savedAt = null;
        hasSavedState = saved;
    }

    /**
     * Remembers that the circuit has just been saved.
     **/
    public void markSaved() {
        savedAt = undoStack.peek();
        hasSavedState = true;
    }

    /**
     * Tells whether the circuit is the same as in its file. This is also true after a change was undone.
     *
     * @return true if there is nothing to save
     **/
    public boolean isSaved() {
        return hasSavedState && undoStack.peek() == savedAt;
    }
}
