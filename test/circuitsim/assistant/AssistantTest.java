/*
    File: AssistantTest.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Settings in the instructions
*/

package circuitsim.assistant;

import static circuitsim.assistant.FakeModel.call;
import static circuitsim.assistant.FakeModel.says;
import static circuitsim.assistant.FakeModel.stops;
import static circuitsim.assistant.FakeModel.uses;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import circuitsim.challenge.ChallengeList;
import circuitsim.exceptions.AssistantException;
import circuitsim.io.BlockLibrary;
import circuitsim.model.BlockDefinition;
import circuitsim.model.Circuit;
import circuitsim.model.Clock;
import circuitsim.model.ComponentType;
import circuitsim.model.Gate;
import circuitsim.model.Led;
import circuitsim.model.Switch;

/**
 * Unit tests for the loop of the assistant, with a model that gives prepared replies.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class AssistantTest {

    /** The model with the prepared replies. **/
    private final FakeModel model = new FakeModel();

    /** The conversation under test. **/
    private final Assistant assistant = new Assistant(model, null);

    /** The copy of an empty board. **/
    private Workspace workspace = createWorkspace();

    /** Everything that the listener was told. **/
    private final List<String> events = new ArrayList<String>();

    /** Writes down what the listener is told. **/
    private final AssistantListener listener = new AssistantListener() {
        @Override
        public void textReceived(String piece) {
            events.add("text " + piece);
        }

        @Override
        public void progressChanged(String text) {
            events.add(text);
        }
    };

    /**
     * A question without tools, and one with several tools at the same time.
     *
     * @throws Exception if there is no answer
     **/
    @Test
    public void answersWithAndWithoutTools() throws Exception {
        model.prepare(says(" An AND gate gives 1 when all inputs are 1. "));
        assertEquals("An AND gate gives 1 when all inputs are 1.", ask("What does AND do?"));
        String message = (String) model.getSent().get(0);
        assertTrue(message, message.startsWith("<board>\n(empty)\n</board>\n<blocks>\n"));
        assertTrue(message, message.contains("HALF_ADDER: in0 = A, in1 = B; out0 = SUM, out1 = CARRY\n"));
        assertTrue(message, message.endsWith("\n\nWhat does AND do?"));
        assertFalse(workspace.isChanged());

        model.prepare(uses(call("a", "build_from_formulas", "formulas", "X = A & B"), call("b", "get_formulas"),
                call("c", "no_such_tool")), says("Done."));
        assertEquals("Done.", ask("Build an AND"));
        assertFalse("the blocks are described only once", ((String) model.getSent().get(1)).contains("<blocks>"));
        List<ToolResult> results = model.getResults(2);
        assertEquals("a", results.get(0).getCallId());
        assertEquals("X = A & B", results.get(1).getText());
        assertEquals("b", results.get(1).getCallId());
        assertTrue(results.get(2).isError());
        assertTrue(workspace.isChanged());
        assertEquals(4, workspace.getCircuit().getComponents().size());
        assertEquals(6, model.getLength());
        assertEquals(300, assistant.getTokens());
        assertEquals(0.03, assistant.getCost(), 1e-9);
        assertEquals("Thinking", events.get(0));
        assertTrue(events.toString(), events.contains("text Done.") && events.contains("Finding the formulas"));
    }

    /**
     * The explanation of an error goes back to the model, which corrects its request. A pause is continued.
     *
     * @throws Exception if there is no answer
     **/
    @Test
    public void correctsErrors() throws Exception {
        model.prepare(uses(call("1", "write_circuit", "circuit", "COMPONENT LAMP L 0 0")),
                uses(new ToolCall("2", "write_circuit", null)), stops("", ModelReply.Reason.PAUSED),
                uses(call("3", "write_circuit", "circuit", "COMPONENT LED L 0 0")), says("Here is an LED."));
        assertEquals("Here is an LED.", ask("Draw an LED"));
        assertTrue(model.getResults(1).get(0).isError());
        assertTrue(model.getResults(1).get(0).getText().startsWith("Line 1: "));
        assertTrue(model.getResults(2).get(0).getText().contains("not valid JSON"));
        assertTrue(model.getResults(3).isEmpty());
        assertFalse(model.getResults(4).get(0).isError());
        assertTrue(workspace.isChanged());
    }

    /**
     * After every kind of failure the unfinished question is forgotten and the next question works.
     *
     * @throws Exception if the last question has no answer
     **/
    @Test
    public void survivesEveryReasonToStop() throws Exception {
        ModelReply build = uses(call("1", "read_circuit"));
        model.prepare(build, stops("Once upon a", ModelReply.Reason.TOO_LONG, call("2", "read_circuit")));
        fails("too long, so it was cut off");
        model.prepare(build, stops("", ModelReply.Reason.CONVERSATION_FULL));
        fails("Start a new one");
        model.prepare(stops("", ModelReply.Reason.REFUSED));
        fails("refused");
        model.prepare(stops("", ModelReply.Reason.OTHER));
        fails("unknown reason");
        model.prepare(says("  "));
        fails("no answer");
        model.prepare(stops("text", ModelReply.Reason.FINISHED, call("3", "read_circuit")));
        fails("no answer");
        model.prepare(new AssistantException("There is no connection to the internet."));
        fails("no connection");
        model.prepare(build, new AssistantException("There is no connection to the internet."));
        fails("no connection");
        model.prepare(says("Yes."));
        assertEquals("Yes.", ask("Does it still work?"));
        String last = (String) model.getSent().get(model.getSent().size() - 1);
        assertTrue("blocks from a forgotten question are described again", last.contains("<blocks>"));
        assertEquals(2, model.getLength());
    }

    /**
     * A model that never finishes is told to finish, and then it is stopped.
     *
     * @throws Exception if the first question has no answer
     **/
    @Test
    public void hasALimit() throws Exception {
        for (int i = 1; i < Assistant.MAX_REPLIES; i++) {
            model.prepare(uses(call("" + i, "read_circuit")));
        }
        model.prepare(says("I did only a part."));
        assertEquals("I did only a part.", ask("Work"));
        assertEquals(Assistant.MAX_REPLIES, model.getSent().size());
        assertFalse(model.getResults(Assistant.MAX_REPLIES - 2).get(0).isError());
        assertTrue(model.getResults(Assistant.MAX_REPLIES - 1).get(0).getText().contains("limit of steps"));
        for (int i = 1; i <= Assistant.MAX_REPLIES; i++) {
            model.prepare(uses(call("" + i, "read_circuit")));
        }
        fails("did not finish after 15 steps");
    }

    /**
     * Stop works while the model is thinking and also between two tools.
     *
     * @throws Exception if the last question has no answer
     **/
    @Test
    public void stopsWhenAsked() throws Exception {
        Runnable stop = new Runnable() {
            @Override
            public void run() {
                assistant.stop();
            }
        };
        model.prepare(stop, says("Too late."));
        fails("Stopped.");
        model.prepare(uses(call("1", "read_circuit")), stop, uses(call("2", "write_circuit", "circuit", "# nothing")));
        fails("Stopped.");
        assertFalse("nothing is done after Stop", workspace.isChanged());
        assertEquals(2, model.getCancelled());
        model.prepare(says("Hello again."));
        assertEquals("Hello again.", ask("Hello"));
    }

    /**
     * During a challenge the model knows the task, but it has no tool that builds circuits.
     *
     * @throws Exception if there is no answer
     **/
    @Test
    public void givesOnlyHintsDuringAChallenge() throws Exception {
        Assistant helper = new Assistant(model, ChallengeList.getAll().get(3));
        assertEquals(Arrays.asList("read_circuit", "get_truth_table", "simulate"), model.getToolNames());
        assertTrue(model.getInstructions().contains("The challenge is \"XOR from the basic gates\": X must be 1 when A "
                + "and B are different. Allowed components: SWITCH, LED, AND, OR, NOT."));
        assertTrue(model.getInstructions().contains("Do not give the finished solution"));
        model.prepare(uses(call("1", "write_circuit", "circuit", "# x")), says("A hint."));
        assertEquals("A hint.", helper.ask("Build it for me", workspace, listener));
        assertTrue(model.getResults(1).get(0).isError());
        assertFalse(workspace.isChanged());
    }

    /** The instructions describe every component, and are always the same, so that they can be cached. **/
    @Test
    public void explainsTheProgram() {
        String text = model.getInstructions();
        for (ComponentType type : ComponentType.values()) {
            assertTrue(type.name(), text.contains("- " + type.getFileName() + ": "));
        }
        assertTrue(text, text.contains("Pins: in0 = D, in1 = CLK, out0 = Q, out1 = NQ."));
        assertTrue(text, text.contains("- AND: 1 when all the inputs are 1. Pins: in0, in1, out0."));
        assertTrue(text, text.contains("Pins: in0 = A (4 bits), in1 = B (4 bits), in2 = CI, out0 = S (4 bits), "
                + "out1 = CO. Settings: bits from 1 to 16 ("));
        assertTrue(text, text.contains("inputs from " + Gate.MIN_INPUTS + " to " + Gate.MAX_INPUTS + " ("));
        assertTrue(text, text.contains("period from " + Clock.MIN_HALF_PERIOD + " to " + Clock.MAX_HALF_PERIOD
                + " (Ticks between two changes, normally " + Clock.DEFAULT_HALF_PERIOD + ")"));
        assertFalse(text, text.contains("2 to 8"));
        assertEquals(text, Instructions.write(null));
        assertEquals(7, model.getToolNames().size());
    }

    /**
     * A circuit that is too large is not sent, and nothing is paid.
     *
     * @throws Exception if the circuit cannot be made
     **/
    @Test
    public void refusesHugeBoards() throws Exception {
        Circuit board = new Circuit();
        for (int i = 0; i < 2000; i++) {
            board.addComponent(i % 2 == 0 ? new Switch("S" + i, 0, 0) : new Led("L" + i, 0, 0));
        }
        workspace = new Workspace(board, new ArrayList<BlockDefinition>());
        fails("too large");
        assertEquals(0, model.getSent().size());
    }

    /** Asks a question. **/
    private String ask(String question) throws AssistantException {
        return assistant.ask(question, workspace, listener);
    }

    /** Asks a question that must fail with a certain message, and checks that it is forgotten. **/
    private void fails(String message) {
        int length = model.getLength();
        try {
            fail("There was an answer: " + ask("A question"));
        } catch (AssistantException e) {
            assertTrue(e.getMessage(), e.getMessage().contains(message));
        }
        assertEquals(length, model.getLength());
    }

    /** Makes a copy of an empty board. **/
    private static Workspace createWorkspace() {
        return new Workspace(new Circuit(), new BlockLibrary(new File("none")).getBlocks());
    }
}
