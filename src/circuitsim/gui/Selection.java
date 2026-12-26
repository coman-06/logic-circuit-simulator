/*
    File: Selection.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.gui;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import circuitsim.model.Component;
import circuitsim.model.Wire;

/**
 * What is selected on the board: one or more components, or one wire, or nothing.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Selection {

    /** The selected components. **/
    private final Set<Component> components = new LinkedHashSet<Component>();

    /** The selected wire, or null. **/
    private Wire wire;

    /**
     * Selects nothing.
     **/
    public void clear() {
        components.clear();
        wire = null;
    }

    /**
     * Selects only one component.
     *
     * @param component the component
     **/
    public void select(Component component) {
        clear();
        components.add(component);
    }

    /**
     * Selects only some components.
     *
     * @param selected the components
     **/
    public void select(Collection<Component> selected) {
        clear();
        components.addAll(selected);
    }

    /**
     * Selects only a wire.
     *
     * @param selected the wire, or null to select nothing
     **/
    public void select(Wire selected) {
        clear();
        wire = selected;
    }

    /**
     * Adds a component to the selection, or takes it out if it is already selected.
     *
     * @param component the component
     **/
    public void toggle(Component component) {
        wire = null;
        if (!components.remove(component)) {
            components.add(component);
        }
    }

    /**
     * Adds components to the selection.
     *
     * @param more the components
     **/
    public void add(Collection<Component> more) {
        wire = null;
        components.addAll(more);
    }

    /**
     * Tells whether a component is selected.
     *
     * @param component the component
     * @return true if it is selected, alone or with others
     **/
    public boolean contains(Component component) {
        return components.contains(component);
    }

    /**
     * Returns the selected components.
     *
     * @return a new list; empty if a wire or nothing is selected
     **/
    public List<Component> getComponents() {
        return new ArrayList<Component>(components);
    }

    /**
     * Returns the component, if only one is selected.
     *
     * @return the component, or null if nothing, a wire or several components are selected
     **/
    public Component getSingle() {
        return components.size() == 1 ? components.iterator().next() : null;
    }

    /**
     * Returns the selected wire.
     *
     * @return the wire, or null
     **/
    public Wire getWire() {
        return wire;
    }

    /**
     * Returns everything that is drawn with a blue frame.
     *
     * @return the components, or the wire
     **/
    public Collection<?> getAll() {
        return wire == null ? components : Collections.singleton(wire);
    }
}
