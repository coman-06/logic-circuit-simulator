/*
    File: Memory.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

/**
 * A component with many words, whose contents can be shown in a window: a RAM or a ROM.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public interface Memory {

    /**
     * Returns the words, to show them. Only the memory itself changes them.
     *
     * @return the words
     **/
    Words getWords();

    /**
     * Returns the address at the input A.
     *
     * @return the address of the word that is read at this moment
     **/
    int getAddress();
}
