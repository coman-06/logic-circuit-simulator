/*
    File: AssistantListener.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

/**
 * Finds out what the assistant is doing while it works. The methods are called on the thread of the assistant, not on
 * the thread of the window.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public interface AssistantListener {

    /**
     * Called when a new piece of the answer arrives.
     *
     * @param piece the text that follows after the pieces received before
     **/
    void textReceived(String piece);

    /**
     * Called when the assistant starts to do something else.
     *
     * @param text a few words, for example "Simulating the circuit"
     **/
    void progressChanged(String text);
}
