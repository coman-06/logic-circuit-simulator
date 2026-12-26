/*
    File: Circuit.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
    2026-12-23    Darian Coman  Connects the pins again after loading a session
    2026-12-24    Darian Coman  Moving, periods and input counts, copy, hasMemory and hasClock
    2026-12-24    Darian Coman  Added swapContent
    2026-12-24    Darian Coman  Settings; wires with several bits
    2026-12-24    Darian Coman  Contents of a memory
*/

package circuitsim.model;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import circuitsim.exceptions.InvalidConnectionException;
import circuitsim.exceptions.InvalidValueException;

/**
 * A logic circuit: the components (stored by their unique label) and the wires between their pins.
 * <p>
 * The circuit is the only place where components are added, renamed and removed and where pins are
 * connected, so it can enforce the rules: labels are valid and unique, a wire goes from an output to
 * an input, and an input has at most one wire. Every change is reported to the registered
 * {@link CircuitListener}s (the window), so the model never needs to know about the GUI.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Circuit implements Serializable {

    private static final long serialVersionUID = 1L;

    /** The components by label, in the order they were added. **/
    private final Map<String, Component> components = new LinkedHashMap<String, Component>();

    /** The wires of the circuit, in the order they were created. **/
    private final List<Wire> wires = new ArrayList<Wire>();

    /** Objects told about every change; transient because the window is not saved with the circuit. **/
    private transient List<CircuitListener> listeners = new ArrayList<CircuitListener>();

    /**
     * Creates an empty circuit, with no components, no wires and no listeners.
     **/
    public Circuit() {
        // the fields are already initialised where they are declared
    }

    /**
     * Tells whether a text can be used as a component label: one or more letters, digits or underscores.
     *
     * @param label the text to check
     * @return true if the label is valid
     **/
    public static boolean isValidLabel(String label) {
        return label != null && label.matches("[A-Za-z0-9_]+");
    }

    /**
     * Adds a component to the circuit.
     *
     * @param component the component to add
     * @throws InvalidValueException if its label is not valid or is already used by another component
     **/
    public void addComponent(Component component) throws InvalidValueException {
        String label = component.getLabel();
        if (!isValidLabel(label)) {
            throw new InvalidValueException("Invalid label \"" + label
                    + "\": use only letters, digits and _.");
        }
        if (components.containsKey(label)) {
            throw new InvalidValueException("The label " + label + " is already used.");
        }
        components.put(label, component);
        fireChanged();
    }

    /**
     * Removes a component from the circuit, together with every wire connected to it.
     *
     * @param component the component to remove
     **/
    public void removeComponent(Component component) {
        // loop over a copy: disconnect() removes wires from the list we would be looping over
        for (Wire wire : new ArrayList<Wire>(wires)) {
            if (wire.isAttachedTo(component)) {
                disconnect(wire);
            }
        }
        components.remove(component.getLabel());
        fireChanged();
    }

    /**
     * Exchanges all the components and wires with those of another circuit. The components and wires stay the same
     * objects, and doing it again brings everything back.
     *
     * @param other the other circuit
     **/
    public void swapContent(Circuit other) {
        Map<String, Component> oldComponents = new LinkedHashMap<String, Component>(components);
        List<Wire> oldWires = new ArrayList<Wire>(wires);
        components.clear();
        components.putAll(other.components);
        wires.clear();
        wires.addAll(other.wires);
        other.components.clear();
        other.components.putAll(oldComponents);
        other.wires.clear();
        other.wires.addAll(oldWires);
        fireChanged();
        other.fireChanged();
    }

    /**
     * Gives a component a new label.
     *
     * @param component the component to rename
     * @param label     the new label
     * @throws InvalidValueException if the new label is not valid or is used by another component
     **/
    public void renameComponent(Component component, String label) throws InvalidValueException {
        if (!isValidLabel(label)) {
            throw new InvalidValueException("Invalid label \"" + label
                    + "\": use only letters, digits and _.");
        }
        if (!label.equals(component.getLabel()) && components.containsKey(label)) {
            throw new InvalidValueException("The label " + label + " is already used.");
        }
        List<Component> inOrder = new ArrayList<Component>(components.values());
        component.setLabel(label);
        components.clear();                              // fill the map again, so the component keeps its place
        for (Component c : inOrder) {
            components.put(c.getLabel(), c);
        }
        fireChanged();
    }

    /**
     * Moves a component to another place on the board.
     *
     * @param component a component of this circuit
     * @param x         the new horizontal position
     * @param y         the new vertical position
     **/
    public void moveComponent(Component component, int x, int y) {
        component.moveTo(x, y);
        fireChanged();
    }

    /**
     * Changes some settings of a component, for example the number of bits.
     *
     * @param component a component of this circuit
     * @param changes   the names and the new values
     * @throws InvalidValueException if a value is not allowed or a wire is in the way; then nothing is changed
     **/
    public void changeSettings(Component component, Map<String, Integer> changes) throws InvalidValueException {
        List<Wire> misfits = findMisfits(component, changes);
        if (!misfits.isEmpty()) {
            throw new InvalidValueException("Delete the wire " + misfits.get(0) + " first.");
        }
        component.changeSettings(changes);
        fireChanged();
    }

    /**
     * Changes the contents of a ROM.
     *
     * @param component a component of this circuit
     * @param data      the words, in hexadecimal, separated by commas
     * @throws InvalidValueException if the text is wrong or the component has no contents; then nothing is changed
     **/
    public void changeData(Component component, String data) throws InvalidValueException {
        component.setData(data);
        fireChanged();
    }

    /**
     * Finds the wires that would no longer fit after a change of the settings, because their pin disappears or gets
     * another number of bits. The change is tried on another component of the same kind.
     *
     * @param component a component of this circuit
     * @param changes   the names and the new values
     * @return the wires that have to be deleted before the change
     * @throws InvalidValueException if a value is not allowed
     **/
    public List<Wire> findMisfits(Component component, Map<String, Integer> changes) throws InvalidValueException {
        List<Wire> misfits = new ArrayList<Wire>();
        if (component.getSettings().isEmpty()) {
            component.completeSettings(changes);                // refuses every setting
            return misfits;
        }
        Component example = ComponentFactory.create(component.getType(), component.getLabel(), 0, 0);
        example.changeSettings(component.completeSettings(changes));
        for (Wire wire : wires) {
            boolean fits = (wire.getFrom().getOwner() != component || hasPin(example.getOutputs(), wire.getFrom()))
                    && (wire.getTo().getOwner() != component || hasPin(example.getInputs(), wire.getTo()));
            if (!fits) {
                misfits.add(wire);
            }
        }
        return misfits;
    }

    /**
     * Tells whether a list has a pin at the same place and with the same number of bits as another one.
     *
     * @param pins the pins after the change
     * @param pin  a pin from before the change
     * @return true if the wire of the pin can stay
     **/
    private static boolean hasPin(List<Pin> pins, Pin pin) {
        return pin.getIndex() < pins.size() && pins.get(pin.getIndex()).getBits() == pin.getBits();
    }

    /**
     * Returns the component with a given label.
     *
     * @param label the label to look for
     * @return the component, or null if there is none with this label
     **/
    public Component getComponent(String label) {
        return components.get(label);
    }

    /**
     * Returns all the components, in the order they were added. The collection cannot be changed.
     *
     * @return the components
     **/
    public Collection<Component> getComponents() {
        return Collections.unmodifiableCollection(components.values());
    }

    /**
     * Returns all the wires, in the order they were created. The list cannot be changed.
     *
     * @return the wires
     **/
    public List<Wire> getWires() {
        return Collections.unmodifiableList(wires);
    }

    /**
     * Connects an output pin to an input pin with a new wire, after checking the connection rules.
     *
     * @param from the output pin the value comes from
     * @param to   the input pin the value goes to
     * @return the new wire
     * @throws InvalidConnectionException if a pin is not part of this circuit, the wire does not go
     *                                    from an output to an input, the input already has a wire, or
     *                                    the pins have different numbers of bits
     **/
    public Wire connect(Pin from, Pin to) throws InvalidConnectionException {
        if (components.get(from.getOwner().getLabel()) != from.getOwner()
                || components.get(to.getOwner().getLabel()) != to.getOwner()) {
            throw new InvalidConnectionException("The pin is not part of this circuit.");
        }
        if (from.getType() != PinType.OUTPUT || to.getType() != PinType.INPUT) {
            throw new InvalidConnectionException("A wire must go from an output to an input.");
        }
        if (to.isConnected()) {
            throw new InvalidConnectionException(to.getName() + " already has a wire.");
        }
        if (from.getBits() != to.getBits()) {
            throw new InvalidConnectionException(from.getName() + " has " + countBits(from) + ", but " + to.getName()
                    + " has " + countBits(to) + ". Change the settings, or use a splitter or a joiner.");
        }

        Wire wire = new Wire(from, to);
        to.setWire(wire);
        wires.add(wire);
        fireChanged();
        return wire;
    }

    /**
     * Removes a wire. The input pin it fed is freed and gets back its value without a wire.
     *
     * @param wire the wire to remove
     **/
    public void disconnect(Wire wire) {
        wires.remove(wire);
        wire.getTo().setWire(null);
        wire.getTo().clear();
        fireChanged();
    }

    /**
     * Writes the number of bits of a pin.
     *
     * @param pin the pin
     * @return for example "1 bit" or "4 bits"
     **/
    private static String countBits(Pin pin) {
        return pin.getBits() + (pin.getBits() == 1 ? " bit" : " bits");
    }

    /**
     * Returns the first free automatic label for a kind of component: the prefix of the type
     * followed by the smallest number not used yet (S1, S2, L1, g1, ...).
     *
     * @param type the kind of component
     * @return a label not used by any component of the circuit
     **/
    public String generateLabel(ComponentType type) {
        int n = 1;
        while (components.containsKey(type.getLabelPrefix() + n)) {
            n++;
        }
        return type.getLabelPrefix() + n;
    }

    /**
     * Tells whether the circuit contains a feedback loop: a path of wires that leads from a
     * component back to itself (as in a latch, or a NOT gate wired to its own input).
     * <p>
     * Depth-first search over the graph "component A feeds component B": a component reached again
     * while it is still on the current path closes a cycle.
     *
     * @return true if the circuit has at least one feedback loop
     **/
    public boolean hasFeedback() {
        Set<Component> onPath = new HashSet<Component>();     // GREY: on the current search path
        Set<Component> finished = new HashSet<Component>();   // BLACK: completely explored
        for (Component component : components.values()) {
            if (!finished.contains(component) && visit(component, onPath, finished)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Explores everything reachable from one component (helper of {@link #hasFeedback()}).
     *
     * @param component the component to explore
     * @param onPath    the components on the current search path
     * @param finished  the components already completely explored
     * @return true if a cycle was found
     **/
    private boolean visit(Component component, Set<Component> onPath, Set<Component> finished) {
        onPath.add(component);
        for (Wire wire : wires) {
            if (wire.getFrom().getOwner() != component) {
                continue;                                   // this wire does not leave the component
            }
            Component next = wire.getTo().getOwner();
            if (onPath.contains(next)) {
                return true;                                // back on the current path: a cycle
            }
            if (!finished.contains(next) && visit(next, onPath, finished)) {
                return true;
            }
        }
        onPath.remove(component);
        finished.add(component);
        return false;
    }

    /**
     * First half of a tick: every component computes its new outputs, without showing them yet.
     **/
    public void computeNext() {
        for (Component component : components.values()) {
            component.computeNext();
        }
    }

    /**
     * Second half of a tick: every component publishes its new outputs, then the wires carry them on.
     **/
    public void commit() {
        for (Component component : components.values()) {
            component.commit();
        }
        transferWires();
    }

    /**
     * Makes every wire carry the value of its output pin to its input pin.
     **/
    void transferWires() {
        for (Wire wire : wires) {
            wire.transfer();
        }
    }

    /**
     * Resets every component. Switches keep their position.
     **/
    public void reset() {
        for (Component component : components.values()) {
            component.reset();
        }
    }

    /**
     * Collects the values of all the pins, also of those inside blocks, to find out whether something changed.
     *
     * @param values the list that receives the values
     **/
    public void addPinValues(List<Integer> values) {
        for (Component component : components.values()) {
            component.addPinValues(values);
        }
    }

    /**
     * Tells whether the outputs may depend on what happened before: the circuit has a feedback loop or a
     * component that remembers something.
     *
     * @return true if the circuit has a memory
     **/
    public boolean hasMemory() {
        for (Component component : components.values()) {
            if (component.hasMemory()) {
                return true;
            }
        }
        return hasFeedback();
    }

    /**
     * Tells whether the circuit has a component that works by itself.
     *
     * @return true if there is a clock
     **/
    public boolean hasClock() {
        for (Component component : components.values()) {
            if (component.hasClock()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Makes a complete copy: other components and wires, with the same values. The copy has no listeners. It is
     * made with serialization, in memory, because this already copies everything that belongs to the circuit.
     *
     * @return the copy
     **/
    public Circuit copy() {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ObjectOutputStream output = new ObjectOutputStream(bytes);
            output.writeObject(this);
            output.close();
            return (Circuit) new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray())).readObject();
        } catch (IOException | ClassNotFoundException e) {
            throw new IllegalStateException("The circuit could not be copied", e);     // cannot happen in memory
        }
    }

    /**
     * Registers an object to be told about every change of the circuit.
     *
     * @param listener the object to notify
     **/
    public void addListener(CircuitListener listener) {
        listeners.add(listener);
    }

    /**
     * Stops telling an object about the changes of the circuit.
     *
     * @param listener the object to remove
     **/
    public void removeListener(CircuitListener listener) {
        listeners.remove(listener);
    }

    /**
     * Tells every listener that the circuit has changed.
     **/
    private void fireChanged() {
        // loop over a copy, in case a listener adds or removes listeners while being notified
        for (CircuitListener listener : new ArrayList<CircuitListener>(listeners)) {
            listener.circuitChanged(this);
        }
    }

    /**
     * Called by Java when a circuit is read back from a session file. The transient fields are
     * not saved, so they are filled again here: the list of listeners and the wire of every connected pin.
     *
     * @param in the stream the circuit is read from
     * @throws IOException            if the stream cannot be read
     * @throws ClassNotFoundException if the stream contains an unknown class
     **/
    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();                          // reads all the normal (non-transient) fields
        listeners = new ArrayList<CircuitListener>();    // the transient field comes back null: recreate it
        for (Wire wire : wires) {
            wire.getTo().setWire(wire);                  // Pin.wire is transient too: connect the pins again
        }
    }
}
