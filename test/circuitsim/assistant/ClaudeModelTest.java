/*
    File: ClaudeModelTest.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

import static circuitsim.assistant.FakeModel.call;
import static circuitsim.assistant.FakeModel.says;
import static circuitsim.assistant.FakeModel.stops;
import static circuitsim.assistant.FakeModel.uses;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.fasterxml.jackson.databind.JsonNode;

import circuitsim.exceptions.AssistantException;
import circuitsim.model.BlockDefinition;
import circuitsim.model.Circuit;

/**
 * Tests the real connection against a small server on this computer. Nothing is sent over the internet and no real key
 * is needed.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ClaudeModelTest {

    /** The name of the property with the address of the service. **/
    private static final String ADDRESS = "anthropic.baseUrl";

    /** The server. **/
    private FakeServer server;

    /** The conversation under test. **/
    private Assistant assistant;

    /** The circuit it works on. **/
    private Workspace workspace;

    /** The pieces of text that were received. **/
    private final List<String> pieces = Collections.synchronizedList(new ArrayList<String>());

    /**
     * Starts the server and connects to it.
     *
     * @throws Exception if that is not possible
     **/
    @Before
    public void connect() throws Exception {
        server = new FakeServer();
        System.setProperty(ADDRESS, server.getAddress());
        assistant = new Assistant(new ModelFactory().create("test-key"), null);
        workspace = new Workspace(new Circuit(), new ArrayList<BlockDefinition>());
    }

    /** Stops the server. **/
    @After
    public void disconnect() {
        System.clearProperty(ADDRESS);
        server.stop();
    }

    /**
     * A whole conversation: text, several tools at once, damaged parameters, a second question.
     *
     * @throws Exception if there is no answer
     **/
    @Test
    public void hasAConversation() throws Exception {
        server.reply(uses(call("a", "build_from_formulas", "formulas", "X = A & B", "simplify", true),
                call("b", "simulate", "steps", new String[] {"A=1", "B=1"})));
        server.damaged("write_circuit", "{\"circuit\": \"COMPONENT LED");
        server.reply(stops("", ModelReply.Reason.PAUSED));
        server.reply(says("Gata: X este 1 c\u00e2nd A \u0219i B sunt 1."));
        assertEquals("Gata: X este 1 c\u00e2nd A \u0219i B sunt 1.", ask("F\u0103 un AND"));
        assertEquals("Gata: X este 1 c\u00e2nd A \u0219i B sunt 1.", String.join("", pieces));
        assertTrue(pieces.size() > 5);
        assertEquals(4, workspace.getCircuit().getComponents().size());
        assertEquals(4 * 11300, assistant.getTokens());
        assertEquals(4 * (100 * 4 + 1000 * 5 + 10000 * 0.2 + 200 * 20) / 1e6, assistant.getCost(), 1e-9);

        server.reply(says("Yes."));
        assertEquals("Yes.", ask("Is it good?"));
        JsonNode messages = server.getRequests().get(4).get("messages");
        assertTrue(messages.get(0).get("content").asText().endsWith("F\u0103 un AND"));
        JsonNode results = messages.get(2).get("content");
        assertTrue(results.get(0).get("content").asText().contains("1 1 | 1"));
        assertFalse(results.get(1).path("is_error").asBoolean());
        assertTrue(messages.get(4).get("content").get(0).get("is_error").asBoolean());
        assertEquals("test-key", server.getKeys().get(0));
        assertEquals("ephemeral", server.getRequests().get(0).at("/system/0/cache_control/type").asText());
        assertEquals("ephemeral", server.getRequests().get(0).at("/cache_control/type").asText());
        assertEquals("[]", server.getProblems().toString());
    }

    /**
     * Every error has a message that the user understands, and the conversation continues after it.
     *
     * @throws Exception if the last question has no answer
     **/
    @Test
    public void explainsErrors() throws Exception {
        server.error(401, "authentication_error", "invalid x-api-key", null, false);
        assertTrue(fails("does not accept this key").isKeyProblem());
        server.error(402, "billing_error", "Payment required", null, false);
        assertFalse(fails("no credit left").isKeyProblem());
        server.error(400, "invalid_request_error", "Your credit balance is too low", null, false);
        fails("no credit left");
        server.error(403, "permission_error", "No", null, false);
        fails("not allowed");
        server.error(404, "not_found_error", "model", null, false);
        fails("not available for this key");
        server.error(429, "rate_limit_error", "Slow down", null, false);
        fails("Wait a minute");
        server.error(429, "rate_limit_error", "Limit", "enforced_spend_limit_reached", false);
        fails("spending limit");
        server.error(529, "overloaded_error", "Overloaded", null, false);
        fails("too busy");
        server.error(500, "api_error", "Oops", null, false);
        fails("too busy");
        server.error(400, "invalid_request_error", "Data retention must be enabled.", null, false);
        fails("could not read the request: Data retention must be enabled.");
        server.broken("overloaded_error");
        fails("too busy");
        server.broken(null);
        fails("no connection to Claude");
        server.reply(stops("I can", ModelReply.Reason.REFUSED));
        fails("refused");
        server.reply(stops("I can", ModelReply.Reason.OTHER));
        fails("unknown reason");
        server.error(529, "overloaded_error", "Overloaded", null, true).reply(says("Second try."));
        assertEquals("the library tries again by itself", "Second try.", ask("Hello"));
        assertEquals("[]", server.getProblems().toString());
        assertEquals(1, server.getRequests().get(server.getRequests().size() - 1).get("messages").size());
    }

    /**
     * Stop works at once, before the reply begins, in the middle of it and in the middle of a slow text.
     *
     * @throws Exception if the last question has no answer
     **/
    @Test(timeout = 20000)
    public void stopsAtOnce() throws Exception {
        ask("Warm up", says("Hello."));
        server.silent(false);
        stopsAfter(300);
        server.silent(true);
        stopsAfter(300);
        server.setDelay(100);
        server.reply(says("one two three four five six seven eight nine ten eleven twelve thirteen fourteen"));
        pieces.clear();
        stopsAfter(800);
        int count = pieces.size();
        Thread.sleep(400);
        assertTrue("some text came: " + count, count > 0);
        assertTrue("almost nothing comes after Stop", pieces.size() <= count + 1);
        server.setDelay(0);
        ask("Still there?", says("Yes."));
        assertEquals("[]", server.getProblems().toString());
    }

    /**
     * A key with strange letters is refused before anything is sent, and never repeated in a message.
     *
     * @throws Exception if the good key does not work
     **/
    @Test
    public void checksTheKey() throws Exception {
        for (String key : new String[] {"", "two words", "sk-\u0103", "line\nbreak"}) {
            try {
                new ModelFactory().create(key);
                fail("accepted " + key);
            } catch (AssistantException e) {
                assertTrue(e.isKeyProblem());
                assertTrue(e.getMessage(), key.isEmpty() || !e.getMessage().contains(key));
            }
        }
        String secret = "sk-ant-secret-value";
        assistant = new Assistant(new ModelFactory().create(secret), null);
        server.error(401, "authentication_error", "invalid x-api-key", null, false);
        AssistantException error = fails("does not accept");
        for (Throwable e = error; e != null; e = e.getCause()) {
            assertFalse(String.valueOf(e.getMessage()).contains(secret));
        }
        assertEquals(secret, server.getKeys().get(0));
    }

    /**
     * The key of the computer is used if the user did not write one.
     *
     * @throws Exception if there is no answer
     **/
    @Test
    public void usesTheKeyOfTheComputer() throws Exception {
        System.setProperty("anthropic.apiKey", "computer-key");
        try {
            assertTrue(new ModelFactory().hasKey());
            assistant = new Assistant(new ModelFactory().create(null), null);
            ask("Hello", says("Hello."));
            assertEquals("computer-key", server.getKeys().get(0));
            assistant = new Assistant(new ModelFactory().create("my-key"), null);
            ask("Hello", says("Hello."));
            assertEquals("my-key", server.getKeys().get(1));
        } finally {
            System.clearProperty("anthropic.apiKey");
        }
    }

    /**
     * Without internet the message says so.
     *
     * @throws Exception never
     **/
    @Test
    public void explainsThatThereIsNoInternet() throws Exception {
        server.stop();
        fails("no connection to Claude");
        assertNotEquals("the library is there", false, new ModelFactory().isAvailable());
    }

    /** Asks a question. **/
    private String ask(String question) throws AssistantException {
        return assistant.ask(question, workspace, new AssistantListener() {
            @Override
            public void textReceived(String piece) {
                pieces.add(piece);
            }

            @Override
            public void progressChanged(String text) {
                // not used
            }
        });
    }

    /** Asks a question for which a reply is prepared, and checks the answer. **/
    private void ask(String question, ModelReply reply) throws AssistantException {
        server.reply(reply);
        assertEquals(reply.getText(), ask(question));
    }

    /** Asks a question that must fail with a certain message. **/
    private AssistantException fails(String message) {
        try {
            throw new AssertionError("There was an answer: " + ask("A question"));
        } catch (AssistantException e) {
            assertTrue(e.getMessage() + " / " + e.getCause(), e.getMessage().contains(message));
            return e;
        }
    }

    /** Asks a question, presses Stop after some time and checks that it ends quickly. **/
    private void stopsAfter(int milliseconds) throws Exception {
        Thread other = new Thread(() -> {
            try {
                Thread.sleep(milliseconds);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            assistant.stop();
        });
        long start = System.nanoTime();
        other.start();
        fails("Stopped.");
        long duration = (System.nanoTime() - start) / 1000000;
        assertTrue("it took " + duration + " ms", duration < milliseconds + 500);
        other.join();
    }
}
