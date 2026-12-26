/*
    File: GroupCommand.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.edit;

import java.util.ArrayList;
import java.util.List;

import circuitsim.exceptions.CircuitException;

/**
 * Several changes that are done and undone together, for example when many components are deleted at once
 * (Composite).
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class GroupCommand implements Command {

    /** The name for the Edit menu. **/
    private final String name;

    /** The changes, in the order in which they are done. **/
    private final List<Command> commands = new ArrayList<Command>();

    /**
     * Creates a group without changes.
     *
     * @param name the name for the Edit menu
     **/
    public GroupCommand(String name) {
        this.name = name;
    }

    /**
     * Adds a change at the end of the group. All the changes are added before the group is executed.
     *
     * @param command the change
     **/
    public void add(Command command) {
        commands.add(command);
    }

    /**
     * Does all the changes. If one of them is refused, the ones before it are taken back.
     *
     * @throws CircuitException if a change is refused; then nothing is changed
     **/
    @Override
    public void execute() throws CircuitException {
        for (int i = 0; i < commands.size(); i++) {
            try {
                commands.get(i).execute();
            } catch (CircuitException e) {
                undoFirst(i);
                throw e;
            }
        }
    }

    /**
     * Takes back all the changes, the last one first.
     *
     * @throws CircuitException if the circuit was changed in the meantime without a command
     **/
    @Override
    public void undo() throws CircuitException {
        undoFirst(commands.size());
    }

    /**
     * Takes back the changes from the start of the list, the last one first.
     *
     * @param count how many of them were done
     * @throws CircuitException if a change cannot be taken back
     **/
    private void undoFirst(int count) throws CircuitException {
        for (int i = count - 1; i >= 0; i--) {
            commands.get(i).undo();
        }
    }

    /**
     * Returns the name for the Edit menu.
     *
     * @return for example "delete 3 parts"
     **/
    @Override
    public String getName() {
        return name;
    }
}
