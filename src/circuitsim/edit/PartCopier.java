/*
    File: PartCopier.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.edit;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

import circuitsim.exceptions.CircuitException;
import circuitsim.exceptions.InvalidValueException;
import circuitsim.io.CircuitFileManager;
import circuitsim.model.BlockDefinition;
import circuitsim.model.Circuit;
import circuitsim.model.Component;

/**
 * Turns parts of a circuit into text and back, for copy and paste. The text is the same as in a circuit file, so parts
 * can also be copied between two windows of the program or sent in a message.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class PartCopier {

    /** Writes and reads the text. **/
    private final CircuitFileManager fileManager = new CircuitFileManager();

    /**
     * Describes some components and the wires between them.
     *
     * @param circuit the circuit
     * @param parts   some of its components
     * @return the text, which starts like a file
     **/
    public String toText(Circuit circuit, Collection<Component> parts) {
        Set<String> labels = new HashSet<String>();
        for (Component component : parts) {
            labels.add(component.getLabel());
        }
        Circuit copy = circuit.copy();
        for (Component component : new ArrayList<Component>(copy.getComponents())) {
            if (!labels.contains(component.getLabel())) {
                copy.removeComponent(component);
            }
        }
        return CircuitFileManager.FORMAT_HEADER + "\n" + fileManager.toText(copy);
    }

    /**
     * Reads components and wires from a text.
     *
     * @param text  the text
     * @param known the blocks that the text may use without defining them
     * @return a circuit with the parts
     * @throws CircuitException if the text does not describe parts of a circuit
     **/
    public Circuit read(String text, Collection<BlockDefinition> known) throws CircuitException {
        Circuit parts;
        try {
            parts = fileManager.load(new BufferedReader(new StringReader(text)), known);
        } catch (IOException e) {
            throw new IllegalStateException(e);             // cannot happen: the text is in memory
        }
        if (parts.getComponents().isEmpty()) {
            throw new InvalidValueException("There are no components.");
        }
        return parts;
    }
}
