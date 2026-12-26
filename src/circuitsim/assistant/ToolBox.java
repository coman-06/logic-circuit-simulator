/*
    File: ToolBox.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

import java.util.ArrayList;
import java.util.List;

import circuitsim.exceptions.CircuitException;

/**
 * The tools that Claude may use for a question, together with the circuit they work on. During a challenge only the
 * tools that change nothing are in the box, so the assistant can give hints but cannot build the solution.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ToolBox {

    /** The circuit the tools work on. **/
    private final Workspace workspace;

    /** The tools. **/
    private final List<Tool> tools;

    /**
     * Fills the box.
     *
     * @param workspace the circuit the tools work on
     * @param hintsOnly true to leave out the tools that change the circuit or give a finished solution
     **/
    public ToolBox(Workspace workspace, boolean hintsOnly) {
        this.workspace = workspace;
        this.tools = createTools(hintsOnly);
    }

    /**
     * Creates the tools, always in the same order.
     *
     * @param hintsOnly true for a challenge
     * @return the tools
     **/
    public static List<Tool> createTools(boolean hintsOnly) {
        List<Tool> tools = new ArrayList<Tool>();
        tools.add(new ReadCircuitTool());
        tools.add(new TruthTableTool());
        tools.add(new SimulateTool());
        if (!hintsOnly) {
            tools.add(new WriteCircuitTool());
            tools.add(new ChangeCircuitTool());
            tools.add(new BuildFormulasTool());
            tools.add(new FindFormulasTool());
        }
        return tools;
    }

    /**
     * Returns the circuit the tools work on.
     *
     * @return the workspace
     **/
    public Workspace getWorkspace() {
        return workspace;
    }

    /**
     * Returns what the user should see while a tool works.
     *
     * @param call the request
     * @return a few words
     **/
    public String getProgressText(ToolCall call) {
        Tool tool = find(call.getName());
        return tool == null ? "Trying something that does not exist" : tool.getProgressText();
    }

    /**
     * Does what Claude asked for. A problem never stops the conversation: it becomes an answer that explains it.
     *
     * @param call the request
     * @return the answer
     **/
    public ToolResult run(ToolCall call) {
        Tool tool = find(call.getName());
        if (tool == null) {
            return new ToolResult(call.getId(), "There is no tool with the name " + call.getName() + ".", true);
        }
        if (call.getInput() == null) {
            return new ToolResult(call.getId(), "The parameters could not be read: they are not valid JSON.", true);
        }
        try {
            String text = tool.run(workspace, new ToolInput(call.getInput()));
            return new ToolResult(call.getId(), text, false);
        } catch (CircuitException e) {
            return new ToolResult(call.getId(), e.getMessage(), true);
        } catch (RuntimeException e) {                      // a mistake in our code must not end the conversation
            return new ToolResult(call.getId(), "The tool failed because of an internal problem: " + e, true);
        }
    }

    /**
     * Finds a tool.
     *
     * @param name its name
     * @return the tool, or null if it is not in the box
     **/
    private Tool find(String name) {
        for (Tool tool : tools) {
            if (tool.getName().equals(name)) {
                return tool;
            }
        }
        return null;
    }
}
