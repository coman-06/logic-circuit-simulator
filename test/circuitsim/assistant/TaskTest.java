/*
    File: TaskTest.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.util.List;

import org.junit.Test;

import circuitsim.model.Circuit;

/**
 * Solves the 14 tasks with prepared replies, over the real connection and with the real tools, but with a server on
 * this computer. This does not show how clever Claude is; it shows that everything around it works and that the checks
 * find mistakes.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class TaskTest {

    /**
     * Every task can be solved with the tools.
     *
     * @throws Exception if the server cannot start
     **/
    @Test
    public void solvesAllTasks() throws Exception {
        List<AssistantTask> tasks = AssistantTasks.createAll();
        assertEquals(14, tasks.size());
        FakeServer server = new FakeServer();
        System.setProperty("anthropic.baseUrl", server.getAddress());
        try {
            for (AssistantTask task : tasks) {
                for (ModelReply reply : task.getReplies()) {
                    server.reply(reply);
                }
                TaskRunner.Result result = TaskRunner.run(task, new ModelFactory().create("test-key"));
                assertNull(task.getName() + ": " + result.getMistake(), result.getMistake());
                assertFalse(result.getAnswer().isEmpty());
            }
            assertEquals("[]", server.getProblems().toString());
        } finally {
            System.clearProperty("anthropic.baseUrl");
            server.stop();
        }
    }

    /**
     * The checks are strict: without any one of the wires, a good circuit is not accepted any more.
     *
     * @throws Exception if a task cannot be read
     **/
    @Test
    public void findsEveryMissingWire() throws Exception {
        for (AssistantTask task : AssistantTasks.createAll()) {
            if (task.isExplanation()) {
                continue;
            }
            Circuit board = AssistantTasks.read(task.getBoard());
            assertNotNull(task.getName() + " is not solved at the beginning", task.findMistake(board));
            Circuit good = solve(task);
            assertNull(task.getName(), task.findMistake(good.copy()));
            for (int i = 0; i < good.getWires().size(); i++) {
                Circuit damaged = good.copy();
                damaged.disconnect(damaged.getWires().get(i));
                assertNotNull(task.getName() + " without " + good.getWires().get(i), task.findMistake(damaged));
            }
        }
    }

    /** Solves a task with its prepared replies and returns the circuit. **/
    private static Circuit solve(AssistantTask task) throws Exception {
        final Circuit[] result = new Circuit[1];
        AssistantTask copy = new AssistantTask(task.getName(), task.getBoard(), task.getQuestion(), circuit -> {
            result[0] = circuit;
            return null;
        });
        FakeModel model = new FakeModel();
        model.prepare((Object[]) task.getReplies());
        TaskRunner.run(copy, model);
        return result[0];
    }
}
