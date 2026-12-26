/*
    File: ChangeCircuitTool.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

import java.util.Arrays;
import java.util.List;

import circuitsim.exceptions.CircuitException;
import circuitsim.exceptions.InvalidValueException;

/**
 * Changes some parts of the circuit and leaves the rest as it is.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ChangeCircuitTool implements Tool {

    /**
     * Returns the name by which Claude asks for the tool.
     *
     * @return the name
     **/
    @Override
    public String getName() {
        return "change_circuit";
    }

    /**
     * Returns the explanation for Claude.
     *
     * @return the description
     **/
    @Override
    public String getDescription() {
        return "Removes and adds components and wires, and leaves the rest of the circuit where the user put it. First "
                + "everything in remove is deleted, then the lines in add are read. To replace a gate, remove its "
                + "label and add a COMPONENT line with the same label, then add its wires again, because they are "
                + "removed with it. If something is wrong, nothing changes.";
    }

    /**
     * Returns what the tool needs to know.
     *
     * @return the parameters
     **/
    @Override
    public List<ToolParameter> getParameters() {
        return Arrays.asList(
                new ToolParameter("remove", ToolParameter.Kind.TEXT_LIST, false,
                        "Labels of components, or whole lines of wires such as WIRE S1.out0 g1.in0"),
                new ToolParameter("add", ToolParameter.Kind.TEXT_LIST, false,
                        "New lines in the circuit format, first the components and then their wires"));
    }

    /**
     * Returns what the user sees while the tool works.
     *
     * @return a few words
     **/
    @Override
    public String getProgressText() {
        return "Changing the circuit";
    }

    /**
     * Makes the changes, all or none.
     *
     * @param workspace the circuit the assistant works on
     * @param input     the values of the parameters
     * @return the description of the changed circuit
     * @throws CircuitException if it is not possible; the message explains why
     **/
    @Override
    public String run(Workspace workspace, ToolInput input) throws CircuitException {
        List<String> removed = input.getTexts("remove");
        List<String> added = input.getTexts("add");
        if (removed.isEmpty() && added.isEmpty()) {
            throw new InvalidValueException("There is nothing to remove and nothing to add.");
        }
        workspace.change(removed, added);
        return new CircuitReport(workspace.getCircuit()).describe();
    }
}
