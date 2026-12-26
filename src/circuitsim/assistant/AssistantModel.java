/*
    File: AssistantModel.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

import java.util.List;

import circuitsim.exceptions.AssistantException;

/**
 * The one who answers. The assistant does not know who it is: in the program it is Claude, over the internet; in the
 * tests it is an object with prepared answers. The model keeps the conversation.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public interface AssistantModel {

    /**
     * Starts a new conversation and forgets the old one.
     *
     * @param instructions what the model must know from the beginning
     * @param tools        what it can ask the program to do
     **/
    void start(String instructions, List<Tool> tools);

    /**
     * Sends a message of the user and waits for the reply.
     *
     * @param message  the message
     * @param listener receives the text while it is written
     * @return the reply
     * @throws AssistantException if there is no reply; the message explains why
     **/
    ModelReply ask(String message, AssistantListener listener) throws AssistantException;

    /**
     * Sends the answers of the tools and waits for the next reply.
     *
     * @param results  one answer for every request in the last reply; none to let the model continue by itself
     * @param listener receives the text while it is written
     * @return the reply
     * @throws AssistantException if there is no reply; the message explains why
     **/
    ModelReply answer(List<ToolResult> results, AssistantListener listener) throws AssistantException;

    /**
     * Returns the length of the conversation, to be able to return to this moment.
     *
     * @return the number of messages
     **/
    int getLength();

    /**
     * Forgets the end of the conversation.
     *
     * @param length the number of messages that are kept
     **/
    void shorten(int length);

    /**
     * Stops waiting for a reply. It can be called from any thread, also when nothing is happening.
     **/
    void cancel();
}
