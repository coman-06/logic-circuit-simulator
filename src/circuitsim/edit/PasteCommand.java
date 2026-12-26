/*
    File: PasteCommand.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.edit;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import circuitsim.exceptions.CircuitException;
import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.Wire;

/**
 * Adds copied components, with the wires between them, to a circuit. A component whose label is already used gets a
 * new one: a copy of g1 becomes g2, a copy of DATA becomes DATA2.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class PasteCommand extends GroupCommand {

    /** The components that are added. **/
    private final List<Component> components;

    /**
     * Creates the command.
     *
     * @param circuit the circuit that receives the components
     * @param parts   the copied components and wires; this circuit is emptied
     * @param dx      how far to the right of their old place they are put, in pixels
     * @param dy      how far below their old place they are put, in pixels
     * @throws CircuitException if the parts cannot be used
     **/
    public PasteCommand(Circuit circuit, Circuit parts, int dx, int dy) throws CircuitException {
        super("paste " + describe(parts.getComponents()));
        components = new ArrayList<Component>(parts.getComponents());
        chooseLabels(circuit, parts);
        List<Wire> wires = new ArrayList<Wire>(parts.getWires());
        for (Component component : components) {
            parts.removeComponent(component);               // also deletes its wires; they are drawn again below
            component.moveTo(component.getX() + dx, component.getY() + dy);
            add(new AddComponentCommand(circuit, component));
        }
        for (Wire wire : wires) {
            add(new ConnectCommand(circuit, wire.getFrom(), wire.getTo()));
        }
    }

    /**
     * Names some components in the texts for the user.
     *
     * @param components the components
     * @return the label if there is only one, otherwise for example "3 parts"
     **/
    public static String describe(Collection<Component> components) {
        return components.size() == 1 ? components.iterator().next().getLabel() : components.size() + " parts";
    }

    /**
     * Gives a new label to every component whose label is used in the circuit.
     *
     * @param circuit the circuit that receives the components
     * @param parts   the copied components
     * @throws CircuitException never, because the new labels are free
     **/
    private void chooseLabels(Circuit circuit, Circuit parts) throws CircuitException {
        Set<String> used = new HashSet<String>();
        for (Component component : circuit.getComponents()) {
            used.add(component.getLabel());
        }
        for (Component component : components) {
            String label = component.getLabel();
            if (used.contains(label)) {
                String start = label.replaceFirst("[0-9]+$", "");
                int number = start.equals(label) ? 2 : 1;
                while (used.contains(start + number) || parts.getComponent(start + number) != null) {
                    number++;
                }
                parts.renameComponent(component, start + number);
            }
        }
    }

    /**
     * Returns the components that are added.
     *
     * @return the components, for example to select them
     **/
    public List<Component> getComponents() {
        return components;
    }
}
