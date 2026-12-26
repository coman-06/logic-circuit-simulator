/*
    File: Workspace.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Number inputs keep their values too
*/

package circuitsim.assistant;

import java.awt.Dimension;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import circuitsim.exceptions.CircuitException;
import circuitsim.exceptions.CircuitFileException;
import circuitsim.exceptions.InvalidValueException;
import circuitsim.io.CircuitFileManager;
import circuitsim.logic.Layout;
import circuitsim.model.BlockDefinition;
import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.Geometry;
import circuitsim.model.InputComponent;
import circuitsim.model.Wire;

/**
 * The circuit the assistant works on: a copy of the one on the board. A change that has a mistake is refused as a
 * whole, so the copy is always a correct circuit.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Workspace {

    /** The largest number of components on the board of the assistant. **/
    public static final int MAX_COMPONENTS = 200;

    /** The largest number of components, also counting those inside blocks. **/
    public static final int MAX_PARTS = 5000;

    /** Reads and writes the circuit as text. **/
    private final CircuitFileManager fileManager = new CircuitFileManager();

    /** The blocks of the palette. **/
    private final Collection<BlockDefinition> blocks;

    /** The circuit as it is now. **/
    private Circuit circuit;

    /** Whether the circuit is not the one from the board any more. **/
    private boolean changed;

    /**
     * Copies the circuit from the board. This must be done on the thread of the window; after that, the workspace
     * can be used from another thread.
     *
     * @param board  the circuit on the board; it is not changed
     * @param blocks the blocks of the palette
     **/
    public Workspace(Circuit board, Collection<BlockDefinition> blocks) {
        this.circuit = board.copy();
        this.blocks = new ArrayList<BlockDefinition>(blocks);
    }

    /**
     * Returns the circuit as it is now.
     *
     * @return the circuit
     **/
    public Circuit getCircuit() {
        return circuit;
    }

    /**
     * Returns the blocks that can be used.
     *
     * @return the blocks of the palette
     **/
    public Collection<BlockDefinition> getBlocks() {
        return blocks;
    }

    /**
     * Tells whether the assistant changed the circuit.
     *
     * @return true if there is something to put on the board
     **/
    public boolean isChanged() {
        return changed;
    }

    /**
     * Returns the circuit as text, in the format of the files.
     *
     * @return the lines
     **/
    public String getText() {
        return fileManager.toText(circuit);
    }

    /**
     * Replaces the circuit with one written as text, and arranges it on the board.
     *
     * @param text the lines, in the format of the files; the positions in them are not used
     * @throws CircuitException if the text has a mistake or the circuit is too large
     **/
    public void write(String text) throws CircuitException {
        Circuit result = read(text);
        arrange(result);
        accept(result);
    }

    /**
     * Replaces the circuit with one that is already built and arranged.
     *
     * @param result the new circuit
     * @throws CircuitException if the circuit is too large
     **/
    public void replace(Circuit result) throws CircuitException {
        checkSize(result);
        accept(result);
    }

    /**
     * Changes some parts of the circuit. The components stay where the user put them, unless there are new ones for
     * which there is no place.
     *
     * @param removed the labels of the components to delete, or whole WIRE lines
     * @param added   new COMPONENT and WIRE lines
     * @throws CircuitException if a line has a mistake; then nothing is changed
     **/
    public void change(List<String> removed, List<String> added) throws CircuitException {
        Circuit smaller = circuit.copy();
        for (String item : removed) {
            remove(smaller, item.trim());
        }
        String rest = fileManager.toText(smaller);
        int oldLines = rest.split("\n").length - (rest.isEmpty() ? 1 : 0);
        Circuit result;
        try {
            result = read(rest + String.join("\n", added));
        } catch (CircuitFileException e) {
            String problem = e.getMessage().replaceFirst("Line \\d+: ", "");
            throw new InvalidValueException("Added line " + (e.getLineNumber() - oldLines) + ": " + problem);
        }
        if (!keepPlaces(result)) {
            arrange(result);
        }
        accept(result);
    }

    /**
     * Deletes a component or a wire.
     *
     * @param target the circuit that is changed
     * @param item   the label of the component, or a WIRE line
     * @throws InvalidValueException if there is no such thing
     **/
    private void remove(Circuit target, String item) throws InvalidValueException {
        if (target.getComponent(item) != null) {
            target.removeComponent(target.getComponent(item));
            return;
        }
        String[] words = item.split("\\s+");
        if (words.length == 3 && words[0].equals("WIRE")) {
            for (Wire wire : target.getWires()) {
                if (wire.getFrom().getName().equals(words[1]) && wire.getTo().getName().equals(words[2])) {
                    target.disconnect(wire);
                    return;
                }
            }
        }
        throw new InvalidValueException("Cannot remove \"" + item + "\": it is neither the label of a component nor "
                + "the line of a wire, for example WIRE S1.out0 g1.in0. (The wires of a removed component are "
                + "removed with it.)");
    }

    /**
     * Reads a circuit from text and checks its size.
     *
     * @param text the lines
     * @return the circuit
     * @throws CircuitException if the text has a mistake or the circuit is too large
     **/
    private Circuit read(String text) throws CircuitException {
        try {
            Circuit result = fileManager.load(new BufferedReader(new StringReader(text)), blocks);
            checkSize(result);
            return result;
        } catch (IOException e) {
            throw new IllegalStateException(e);                         // cannot happen in memory
        }
    }

    /**
     * Refuses a circuit that would make the program slow.
     *
     * @param result the circuit
     * @throws InvalidValueException if it is too large
     **/
    private void checkSize(Circuit result) throws InvalidValueException {
        int parts = 0;
        for (Component component : result.getComponents()) {
            parts += component.getPartCount();
        }
        if (result.getComponents().size() > MAX_COMPONENTS || parts > MAX_PARTS) {
            throw new InvalidValueException("The circuit is too large: at most " + MAX_COMPONENTS
                    + " components are allowed, and " + MAX_PARTS + " with those inside blocks.");
        }
    }

    /**
     * Gives the components their old places, also to a new component that replaces one with the same label and size.
     *
     * @param result the new circuit
     * @return false if a component has no old place
     **/
    private boolean keepPlaces(Circuit result) {
        for (Component component : result.getComponents()) {
            Component old = circuit.getComponent(component.getLabel());
            Dimension size = Geometry.getBounds(component).getSize();
            if (old == null || !Geometry.getBounds(old).getSize().equals(size)) {
                return false;
            }
            component.moveTo(old.getX(), old.getY());
        }
        return true;
    }

    /**
     * Arranges a circuit on the board.
     *
     * @param result the circuit
     * @throws InvalidValueException if it does not fit
     **/
    private void arrange(Circuit result) throws InvalidValueException {
        if (!new Layout(result).arrange()) {
            throw new InvalidValueException("The circuit does not fit on the board: there is place for about 11 "
                    + "components one after another and 11 under each other. Use fewer gates, or put a part of the "
                    + "circuit in a block (DEFINE ... END).");
        }
    }

    /**
     * Makes a circuit the present one. The switches and number inputs that existed before keep
     * their values.
     *
     * @param result the new circuit
     **/
    private void accept(Circuit result) {
        for (Component component : result.getComponents()) {
            Component old = circuit.getComponent(component.getLabel());
            if (component instanceof InputComponent && old != null && old.getType() == component.getType()) {
                ((InputComponent) component).setNumber(((InputComponent) old).getNumber());
            }
        }
        circuit = result;
        changed = true;
    }
}
