/*
    File: SimulateTool.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Numbers with several bits
*/

package circuitsim.assistant;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import circuitsim.exceptions.CircuitException;
import circuitsim.exceptions.InvalidValueException;
import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.InputComponent;
import circuitsim.model.NumberInput;
import circuitsim.model.OutputComponent;
import circuitsim.model.Pin;
import circuitsim.model.SevenSegmentDisplay;
import circuitsim.sim.Simulator;

/**
 * Runs the circuit through a sequence of steps and tells when the signals change. It is the way to test latches,
 * flip-flops and clocks, which have no useful truth table.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class SimulateTool implements Tool {

    /** The largest number of ticks of all the steps together. **/
    public static final int MAX_TICKS = 1000;

    /** The length of a step when it is not given. **/
    private static final int DEFAULT_TICKS = 50;

    /** The largest number of signals, and of changes that are listed for each. **/
    private static final int MAX_SIGNALS = 16;
    private static final int MAX_CHANGES = 40;

    /**
     * Returns the name by which Claude asks for the tool.
     *
     * @return the name
     **/
    @Override
    public String getName() {
        return "simulate";
    }

    /**
     * Returns the explanation for Claude.
     *
     * @return the description
     **/
    @Override
    public String getDescription() {
        return "Runs a copy of the circuit from the start, with all the switches and number inputs at 0, through a "
                + "sequence of steps, and returns the values at the end of every step and the ticks at which the "
                + "signals changed, in hexadecimal. Use it to test circuits with a clock, a memory or a loop. Every "
                + "gate needs one tick, so give the values enough time to arrive.";
    }

    /**
     * Returns what the tool needs to know.
     *
     * @return the parameters
     **/
    @Override
    public List<ToolParameter> getParameters() {
        return Arrays.asList(
                new ToolParameter("steps", ToolParameter.Kind.TEXT_LIST, true,
                        "For every step, the inputs that change and the number of ticks to wait after that, for "
                        + "example S=1 R=0 ticks=20. A number input takes a decimal number, or a hexadecimal one such "
                        + "as A=0x3F. Without ticks, a step has " + DEFAULT_TICKS + ". All the steps together can have "
                        + "at most " + MAX_TICKS + " ticks."),
                new ToolParameter("watch", ToolParameter.Kind.TEXT_LIST, false,
                        "The labels of the components to watch, or pins such as F1.out0. Without it, all the "
                        + "LEDs and displays are watched."));
    }

    /**
     * Returns what the user sees while the tool works.
     *
     * @return a few words
     **/
    @Override
    public String getProgressText() {
        return "Simulating the circuit";
    }

    /**
     * Runs all the steps.
     *
     * @param workspace the circuit the assistant works on
     * @param input     the values of the parameters
     * @return the values after each step and the changes of every signal
     * @throws CircuitException if it is not possible; the message explains why
     **/
    @Override
    public String run(Workspace workspace, ToolInput input) throws CircuitException {
        Circuit circuit = workspace.getCircuit().copy();
        Simulator simulator = new Simulator(circuit);
        simulator.reset();
        for (Component component : circuit.getComponents()) {
            if (component instanceof InputComponent) {
                ((InputComponent) component).setNumber(0);
            }
        }
        List<Probe> probes = findProbes(circuit, input.getTexts("watch"));
        List<String> steps = input.getTexts("steps");
        if (steps.isEmpty()) {
            throw new InvalidValueException("The parameter steps must have at least one step.");
        }

        StringBuilder text = new StringBuilder("Values at the end of every step:");
        for (String step : steps) {
            int ticks = prepareStep(circuit, step);
            if (simulator.getTickCount() + ticks > MAX_TICKS) {
                throw new InvalidValueException("All the steps together can have at most " + MAX_TICKS + " ticks.");
            }
            for (int i = 0; i < ticks; i++) {
                simulator.tick();
                for (Probe probe : probes) {
                    probe.record(simulator.getTickCount());
                }
            }
            text.append("\ntick ").append(simulator.getTickCount()).append(", after \"").append(step.trim())
                    .append("\":");
            for (Probe probe : probes) {
                text.append(" ").append(probe.name).append("=").append(probe.last);
            }
        }
        text.append("\nChanges (value@tick):");
        for (Probe probe : probes) {
            text.append("\n").append(probe.name).append(": ").append(probe.describe());
        }
        return text.toString();
    }

    /**
     * Sets the inputs of a step.
     *
     * @param circuit the circuit that is simulated
     * @param step    the step, for example "S=1 ticks=20"
     * @return the number of ticks of the step
     * @throws InvalidValueException if the step cannot be understood
     **/
    private int prepareStep(Circuit circuit, String step) throws InvalidValueException {
        int ticks = DEFAULT_TICKS;
        for (String word : step.trim().replaceAll("\\s*=\\s*", "=").split("[\\s,;]+")) {
            if (word.isEmpty()) {
                continue;                                   // a step may change nothing
            }
            String[] parts = word.split("=");
            if (parts.length == 2 && parts[0].equalsIgnoreCase("ticks") && parts[1].matches("[1-9]\\d{0,3}")) {
                ticks = Integer.parseInt(parts[1]);
            } else if (parts.length == 2 && parts[1].matches("(?i)\\d{1,5}|0x[0-9a-f]{1,4}")) {
                Component component = circuit.getComponent(parts[0]);
                if (!(component instanceof InputComponent)) {
                    throw new InvalidValueException("There is no switch, push button or number input with the label "
                            + parts[0] + ". The inputs are: " + listInputs(circuit) + ".");
                }
                InputComponent changed = (InputComponent) component;
                changed.setNumber(NumberInput.parse(parts[1], changed.getBits()));
            } else {
                throw new InvalidValueException("Cannot understand \"" + word + "\" in the step \"" + step
                        + "\". Write for example S=1 R=0 ticks=20.");
            }
        }
        return ticks;
    }

    /**
     * Lists the inputs of a circuit.
     *
     * @param circuit the circuit
     * @return their labels, or "none"
     **/
    private String listInputs(Circuit circuit) {
        List<String> labels = new ArrayList<String>();
        for (Component component : circuit.getComponents()) {
            if (component instanceof InputComponent) {
                labels.add(component.getLabel());
            }
        }
        return labels.isEmpty() ? "none" : String.join(", ", labels);
    }

    /**
     * Chooses the signals to watch.
     *
     * @param circuit the circuit that is simulated
     * @param names   the names given by Claude; if there are none, the LEDs and displays are watched
     * @return the signals
     * @throws InvalidValueException if a name is wrong, or there is nothing to watch or too much
     **/
    private List<Probe> findProbes(Circuit circuit, List<String> names) throws InvalidValueException {
        List<Probe> probes = new ArrayList<Probe>();
        if (names.isEmpty()) {
            for (Component component : circuit.getComponents()) {
                if (component instanceof OutputComponent || component instanceof SevenSegmentDisplay) {
                    addProbes(probes, component);
                }
            }
            if (probes.isEmpty()) {
                throw new InvalidValueException("The circuit has no LED and no display. Say in watch what to watch.");
            }
        }
        for (String name : names) {
            String label = name.trim().split("\\.", -1)[0];
            Component component = circuit.getComponent(label);
            int before = probes.size();
            if (component != null && name.trim().equals(label)) {
                addProbes(probes, component);
            } else if (component != null) {
                addPin(probes, component, name.trim());
            }
            if (probes.size() == before) {
                throw new InvalidValueException("There is no component or pin with the name " + name + ".");
            }
        }
        if (probes.size() > MAX_SIGNALS) {
            throw new InvalidValueException("At most " + MAX_SIGNALS
                    + " signals can be watched. Choose some in watch.");
        }
        return probes;
    }

    /**
     * Watches a component: the input of an LED, the digit of a display, or every output of the others.
     *
     * @param probes    receives the signals
     * @param component the component
     **/
    private void addProbes(List<Probe> probes, Component component) {
        if (component instanceof OutputComponent || component instanceof SevenSegmentDisplay) {
            probes.add(new Probe(component.getLabel(), component.getInputs()));
        } else {
            for (Pin pin : component.getOutputs()) {
                String name = component.getOutputs().size() == 1 ? component.getLabel()
                        : component.getLabel() + "." + component.getPinLabel(pin);
                probes.add(new Probe(name, Arrays.asList(pin)));
            }
        }
    }

    /**
     * Watches one pin.
     *
     * @param probes    receives the signal
     * @param component the component of the pin
     * @param name      the name of the pin, for example "F1.out0" or "F1.Q"
     **/
    private void addPin(List<Probe> probes, Component component, String name) {
        List<Pin> pins = new ArrayList<Pin>(component.getOutputs());
        pins.addAll(component.getInputs());
        for (Pin pin : pins) {
            String shown = component.getLabel() + "." + component.getPinLabel(pin);
            if (name.equals(pin.getName()) || name.equals(shown)) {
                probes.add(new Probe(name, Arrays.asList(pin)));
                return;
            }
        }
    }

    /**
     * Remembers the changes of one signal. The signal of a display has four pins and is written as one digit.
     **/
    private static class Probe {

        /** The name shown to Claude. **/
        private final String name;

        /** The pins, the highest bit first, as on a display. **/
        private final List<Pin> pins;

        /** The changes so far, for example "0@0". **/
        private final List<String> changes = new ArrayList<String>();

        /** The number of changes, also of those that are not listed. **/
        private int count;

        /** The present value. **/
        private String last;

        /**
         * Starts to watch, at tick 0.
         *
         * @param name the name
         * @param pins the pins
         **/
        Probe(String name, List<Pin> pins) {
            this.name = name;
            this.pins = pins;
            record(0);
        }

        /**
         * Looks at the value after a tick.
         *
         * @param tick the number of the tick
         **/
        void record(long tick) {
            int number = 0;
            for (Pin pin : pins) {
                number = number << pin.getBits() | pin.getNumber();
            }
            String value = Integer.toHexString(number).toUpperCase();
            if (!value.equals(last)) {
                last = value;
                count++;
                if (changes.size() < MAX_CHANGES) {
                    changes.add(value + "@" + tick);
                }
            }
        }

        /**
         * Lists the changes.
         *
         * @return the first ones, and how many are left out
         **/
        String describe() {
            String more = count > changes.size() ? " and " + (count - changes.size()) + " more changes" : "";
            return String.join(" ", changes) + more;
        }
    }
}
