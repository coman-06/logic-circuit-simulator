/*
    File: Component.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
    2026-12-24    Darian Coman  hasMemory and hasClock
    2026-12-24    Darian Coman  Settings; pins with several bits
    2026-12-24    Darian Coman  Contents of a memory
*/

package circuitsim.model;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import circuitsim.exceptions.InvalidValueException;

/**
 * Base class of every part of a circuit: gates, switches, push buttons, clocks and LEDs.
 * <p>
 * A component has a unique label, a position on the board, and input and output pins. Some kinds have settings, for
 * example the number of bits, and changing them can change the pins. The simulation works in two phases:
 * {@link #computeNext()} calculates the new output values from the current input values and keeps them aside, then
 * {@link #commit()} writes them to the output pins. Because every component computes before any of them commits, all
 * of them read the values of the same moment.
 * <p>
 * Each subclass says what kind of component it is ({@link #getType()}) and how it computes its
 * outputs ({@link #computeNext()}).
 *
 * @author Darian Coman
 * @version 3.0
 **/
public abstract class Component implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Unique name of the component in its circuit, for example "A" or "g1". **/
    private String label;

    /** Horizontal position on the board, in pixels. **/
    private int x;

    /** Vertical position on the board, in pixels. **/
    private int y;

    /** The input pins, in order (in0, in1, ...). **/
    protected final List<Pin> inputs;

    /** The output pins, in order (out0, ...). **/
    protected final List<Pin> outputs;

    /** Output values computed by computeNext() and not yet written by commit(). **/
    private int[] nextValues;

    /**
     * Creates a component and its pins. All pins start with the value 0.
     *
     * @param label       unique name of the component
     * @param x           horizontal position on the board
     * @param y           vertical position on the board
     * @param inputCount  number of input pins
     * @param outputCount number of output pins
     **/
    protected Component(String label, int x, int y, int inputCount, int outputCount) {
        this.label = label;
        this.x = x;
        this.y = y;

        inputs = new ArrayList<Pin>();
        for (int i = 0; i < inputCount; i++) {
            inputs.add(new Pin(this, PinType.INPUT, i));
        }
        outputs = new ArrayList<Pin>();
        for (int i = 0; i < outputCount; i++) {
            outputs.add(new Pin(this, PinType.OUTPUT, i));
        }

        nextValues = new int[outputCount];
    }

    /**
     * Gives the component these pins. A pin that stays the same is kept, with its value and its wire. Subclasses
     * call it in the constructor and when a setting changes.
     *
     * @param inputBits  the number of bits of every input, in order
     * @param outputBits the number of bits of every output, in order
     **/
    protected void setPins(int[] inputBits, int[] outputBits) {
        changePins(inputs, PinType.INPUT, inputBits);
        changePins(outputs, PinType.OUTPUT, outputBits);
        nextValues = new int[outputBits.length];
    }

    /**
     * Changes a list of pins: removes the ones at the end or adds new ones, and corrects the number of bits.
     *
     * @param pins the inputs or the outputs
     * @param type the type of the pins
     * @param bits the number of bits of every pin the list must have
     **/
    private void changePins(List<Pin> pins, PinType type, int[] bits) {
        while (pins.size() > bits.length) {
            pins.remove(pins.size() - 1);
        }
        for (int i = 0; i < bits.length; i++) {
            if (i == pins.size()) {
                pins.add(new Pin(this, type, i));
            }
            if (pins.get(i).getBits() != bits[i]) {
                pins.get(i).setBits(bits[i]);
            }
        }
    }

    /**
     * Returns the numbers of this component that the user can change.
     *
     * @return the settings with their values, in the order in which they are shown; empty for most components
     **/
    public List<Setting> getSettings() {
        return Collections.emptyList();
    }

    /**
     * Adds the settings that do not change to the ones that do, and checks the values.
     *
     * @param changes the names and the new values of some settings
     * @return the values of all the settings, after the change
     * @throws InvalidValueException if a name is unknown or a value is not allowed
     **/
    public Map<String, Integer> completeSettings(Map<String, Integer> changes) throws InvalidValueException {
        Map<String, Integer> values = new LinkedHashMap<String, Integer>();
        for (Setting setting : getSettings()) {
            Integer value = changes.getOrDefault(setting.getName(), setting.getValue());
            if (value < setting.getMin() || value > setting.getMax()) {
                throw new InvalidValueException("\"" + setting.getTitle() + "\" must be between " + setting.getMin()
                        + " and " + setting.getMax() + ".");
            }
            values.put(setting.getName(), value);
        }
        for (String name : changes.keySet()) {
            if (!values.containsKey(name)) {
                throw new InvalidValueException(getType().getDisplayName() + " has no setting \"" + name + "\".");
            }
        }
        return values;
    }

    /**
     * Changes some settings. Package-private: only {@link Circuit} calls it, because it knows the wires that would
     * no longer fit.
     *
     * @param changes the names and the new values
     * @throws InvalidValueException if a name is unknown or a value is not allowed; then nothing is changed
     **/
    void changeSettings(Map<String, Integer> changes) throws InvalidValueException {
        applySettings(completeSettings(changes));
    }

    /**
     * Takes over the new values of the settings. A component with settings overrides this method.
     *
     * @param values the values of all the settings, each of them between its limits
     * @throws InvalidValueException if the values do not fit together; then nothing is changed
     **/
    protected void applySettings(Map<String, Integer> values) throws InvalidValueException {
        // most components have no settings
    }

    /**
     * Returns what the user wrote into the component, for the file.
     *
     * @return a text without spaces; empty for every component except a ROM
     **/
    public String getData() {
        return "";
    }

    /**
     * Changes what the user wrote into the component. Package-private: only {@link Circuit} calls it.
     *
     * @param data the new text
     * @throws InvalidValueException if the text is wrong, or the component has no contents; then nothing is changed
     **/
    void setData(String data) throws InvalidValueException {
        throw new InvalidValueException(getType().getDisplayName() + " has no contents that can be written.");
    }

    /**
     * Returns the label of the component.
     *
     * @return the label, for example "g1"
     **/
    public String getLabel() {
        return label;
    }

    /**
     * Changes the label. Package-private: only {@link Circuit} calls it, after checking that the
     * new label is valid and not used by another component.
     *
     * @param label the new label
     **/
    void setLabel(String label) {
        this.label = label;
    }

    /**
     * Returns the horizontal position on the board.
     *
     * @return x in pixels
     **/
    public int getX() {
        return this.x;
    }

    /**
     * Returns the vertical position on the board.
     *
     * @return y in pixels
     **/
    public int getY() {
        return this.y;
    }

    /**
     * Moves the component to a new position on the board.
     *
     * @param x new horizontal position, in pixels
     * @param y new vertical position, in pixels
     **/
    public void moveTo(int x, int y) {
        this.x = x;
        this.y = y;
    }

    /**
     * Returns the input pins. The list cannot be changed by the caller.
     *
     * @return the input pins, in order
     **/
    public List<Pin> getInputs() {
        return Collections.unmodifiableList(this.inputs);
    }

    /**
     * Returns the output pins. The list cannot be changed by the caller.
     *
     * @return the output pins, in order
     **/
    public List<Pin> getOutputs() {
        return Collections.unmodifiableList(this.outputs);
    }

    /**
     * Returns the kind of this component.
     *
     * @return the component type, for example ComponentType.AND
     **/
    public abstract ComponentType getType();

    /**
     * First phase of a tick: computes the new output values from the current input values and
     * keeps them with {@link #setNextOutput(int, int)}, without changing the output pins yet.
     **/
    public abstract void computeNext();

    /**
     * Second phase of a tick: writes the values computed by {@link #computeNext()} to the output pins.
     **/
    public void commit() {
        for (int i = 0; i < outputs.size(); i++) {
            outputs.get(i).setNumber(nextValues[i]);
        }
    }

    /**
     * Sets every pin and every computed value back to the one from the start, normally 0. Subclasses that keep more
     * state override this method and call <code>super.reset()</code> first.
     **/
    public void reset() {
        for (int i = 0; i < inputs.size(); i++) {
            inputs.get(i).clear();
        }
        for (int i = 0; i < outputs.size(); i++) {
            outputs.get(i).clear();
        }
        Arrays.fill(nextValues, 0);
    }

    /**
     * Keeps a computed output value until {@link #commit()} writes it to the output pin.
     * Called by the subclasses from {@link #computeNext()}.
     *
     * @param index which output, starting at 0
     * @param value the computed value
     **/
    protected void setNextOutput(int index, boolean value) {
        setNextOutput(index, value ? 1 : 0);
    }

    /**
     * The same for an output with several bits.
     *
     * @param index which output, starting at 0
     * @param value the computed value
     **/
    protected void setNextOutput(int index, int value) {
        this.nextValues[index] = value;
    }

    /**
     * Collects the values of all the pins of the component.
     *
     * @param values the list that receives the values
     **/
    void addPinValues(List<Integer> values) {
        for (Pin pin : inputs) {
            values.add(pin.getNumber());
        }
        for (Pin pin : outputs) {
            values.add(pin.getNumber());
        }
    }

    /**
     * Returns the number of components this one stands for.
     *
     * @return 1, or more for a block
     **/
    public int getPartCount() {
        return 1;
    }

    /**
     * Returns the name of a pin inside this component, shown to the user.
     *
     * @param pin a pin of this component
     * @return the name, for example "in0" for a gate or "CLK" for a flip-flop
     **/
    public String getPinLabel(Pin pin) {
        return (pin.getType() == PinType.INPUT ? "in" : "out") + pin.getIndex();
    }

    /**
     * Tells whether the outputs depend on what happened before, and not only on the inputs.
     *
     * @return true for a component that remembers something, for example a flip-flop
     **/
    public boolean hasMemory() {
        return false;
    }

    /**
     * Tells whether the component changes its outputs by itself, while the inputs stay the same.
     *
     * @return true for a clock
     **/
    public boolean hasClock() {
        return false;
    }

    /**
     * Returns the label and the kind of the component, so that printing a component shows for
     * example "g1 (XOR)".
     *
     * @return the label followed by the type in brackets
     **/
    @Override
    public String toString() {
        return label + " (" + getType() + ")";
    }

    /**
     * Reads the component from a session file. The files from before version 3.0 have no list of computed values, but
     * it is filled again in every tick.
     *
     * @param in the stream to read from
     * @throws IOException            if reading fails
     * @throws ClassNotFoundException if the file contains an unknown class
     **/
    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        if (nextValues == null) {
            nextValues = new int[outputs.size()];
        }
    }
}
