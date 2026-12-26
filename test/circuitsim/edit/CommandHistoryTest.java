/*
    File: CommandHistoryTest.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Random changes also replace the whole circuit
    2026-12-24    Darian Coman  Random changes also paste and delete several components
*/

package circuitsim.edit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.Test;

import circuitsim.exceptions.CircuitException;
import circuitsim.model.BlockDefinition;
import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.ComponentFactory;
import circuitsim.model.ComponentType;
import circuitsim.model.Gate;
import circuitsim.model.Pin;
import circuitsim.model.Setting;
import circuitsim.model.SubCircuit;
import circuitsim.model.Wire;

/**
 * Unit tests for {@link CommandHistory} and for all the commands.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class CommandHistoryTest {

    /** The circuit that is changed. **/
    private final Circuit circuit = new Circuit();

    /** The history under test. **/
    private final CommandHistory history = new CommandHistory();

    /** Copies components. **/
    private final PartCopier copier = new PartCopier();

    /**
     * Undo after deleting a gate brings back the gate and all its wires, and a wire can still be undone after that.
     *
     * @throws CircuitException if a change is refused
     **/
    @Test
    public void undoBringsBackAGateWithItsWires() throws CircuitException {
        Component a = add(ComponentType.SWITCH, "A");
        Component gate = add(ComponentType.AND, "g1");
        Component led = add(ComponentType.LED, "L1");
        history.perform(new ConnectCommand(circuit, a.getOutputs().get(0), gate.getInputs().get(1)));
        history.perform(new ConnectCommand(circuit, led.getInputs().get(0), gate.getOutputs().get(0)));
        history.perform(new RemoveComponentCommand(circuit, gate));
        assertTrue(circuit.getWires().isEmpty());
        assertEquals("delete g1", history.undo());
        assertEquals(2, circuit.getWires().size());
        history.undo();                                     // the wire is a new object, but it is found
        assertEquals("[A.out0 -> g1.in1]", circuit.getWires().toString());
    }

    /**
     * A new change after an undo forgets what could be done again.
     *
     * @throws CircuitException if a change is refused
     **/
    @Test
    public void aNewChangeClearsRedo() throws CircuitException {
        add(ComponentType.LED, "L1");
        history.undo();
        assertEquals("add L1", history.getRedoName());
        add(ComponentType.LED, "L2");
        assertNull(history.getRedoName());
        assertNull(history.redo());
    }

    /**
     * A refused change is not remembered and leaves the circuit as it was.
     *
     * @throws CircuitException if the first change is refused
     **/
    @Test
    public void aRefusedChangeIsNotRemembered() throws CircuitException {
        Gate gate = (Gate) add(ComponentType.AND, "g1");
        history.perform(inputs(gate, 4));
        history.perform(new ConnectCommand(circuit, gate.getOutputs().get(0), gate.getInputs().get(3)));
        String before = describe();
        try {
            history.perform(inputs(gate, 1));
            fail("one input was accepted");
        } catch (CircuitException e) {
            assertEquals(before, describe());
            assertEquals("wire g1.out0 -> g1.in3", history.getUndoName());
        }
    }

    /**
     * The circuit counts as saved again when undo returns to the saved state.
     *
     * @throws CircuitException if a change is refused
     **/
    @Test
    public void knowsTheSavedState() throws CircuitException {
        add(ComponentType.LED, "L1");
        history.markSaved();
        add(ComponentType.LED, "L2");
        assertFalse(history.isSaved());
        history.undo();
        assertTrue(history.isSaved());
        history.undo();
        assertFalse(history.isSaved());
        history.redo();
        assertTrue(history.isSaved());
        history.undo();
        add(ComponentType.LED, "L3");                       // the saved state can never come back
        history.undo();
        assertFalse(history.isSaved());
    }

    /**
     * Hundreds of random changes: undoing all of them passes through every earlier state in reverse order, and
     * redoing them gives the same states again.
     *
     * @throws CircuitException if a change that must work is refused
     **/
    @Test
    public void randomChangesCanBeUndoneAndRedone() throws CircuitException {
        for (int seed = 0; seed < 20; seed++) {
            Random random = new Random(seed);
            history.clear(true);
            for (Component component : new ArrayList<Component>(circuit.getComponents())) {
                circuit.removeComponent(component);
            }
            List<String> states = new ArrayList<String>();
            states.add(describe());
            while (states.size() < 200) {
                try {
                    history.perform(randomCommand(random, states.size()));
                    states.add(describe());
                } catch (CircuitException e) {
                    assertEquals("a refused change", states.get(states.size() - 1), describe());
                }
            }
            for (int i = states.size() - 2; i >= 0; i--) {
                history.undo();
                assertEquals("undo " + i + ", seed " + seed, states.get(i), describe());
            }
            for (int i = 1; i < states.size(); i++) {
                history.redo();
                assertEquals("redo " + i + ", seed " + seed, states.get(i), describe());
            }
        }
    }

    /** Makes a random change; some of them are not allowed. **/
    private Command randomCommand(Random random, int number) throws CircuitException {
        List<Component> all = new ArrayList<Component>(circuit.getComponents());
        ComponentType[] types = ComponentType.values();
        int kind = random.nextInt(15);
        if (all.isEmpty() || kind < 3) {
            ComponentType type = types[random.nextInt(types.length)];
            Component added = type == ComponentType.BLOCK ? new SubCircuit(createBlock(), "c" + number, 20, 20)
                    : ComponentFactory.create(type, "c" + number, 20, 20);
            return new AddComponentCommand(circuit, added);
        }
        Component component = all.get(random.nextInt(all.size()));
        Component other = all.get(random.nextInt(all.size()));
        if (kind == 12) {
            Circuit replacement = random.nextInt(3) == 0 ? new Circuit() : circuit.copy();
            replacement.addComponent(ComponentFactory.create(ComponentType.XOR, "n" + number, 40, 40));
            return new ReplaceCircuitCommand(circuit, replacement, "replace the circuit");
        }
        if (kind == 13) {
            GroupCommand group = new GroupCommand("delete some parts");
            for (Component some : all) {
                if (random.nextInt(4) == 0) {
                    group.add(new RemoveComponentCommand(circuit, some));
                }
            }
            if (random.nextInt(4) == 0) {                   // refused at the end, so the parts must come back
                group.add(new AddComponentCommand(circuit, ComponentFactory.create(ComponentType.LED, "a b", 20, 20)));
            }
            return group;
        }
        if (kind == 14 && all.size() < 60) {
            Collections.shuffle(all, random);
            String text = copier.toText(circuit, all.subList(0, 1 + random.nextInt(all.size())));
            return new PasteCommand(circuit, copier.read(text, Collections.<BlockDefinition>emptyList()), 20, 20);
        }
        if (kind == 3) {
            return new RemoveComponentCommand(circuit, component);
        } else if (kind == 4 && !circuit.getWires().isEmpty()) {
            return new DisconnectCommand(circuit, circuit.getWires().get(random.nextInt(circuit.getWires().size())));
        } else if (kind == 5) {
            Point old = new Point(component.getX(), component.getY());
            return new MoveCommand(circuit, component, old, new Point(random.nextInt(50) * 20, 40));
        } else if (kind == 6) {
            return new RenameCommand(circuit, component, random.nextBoolean() ? "r" + number : other.getLabel());
        } else if ((kind == 7 || kind == 8) && !component.getSettings().isEmpty()) {
            Map<String, Integer> values = new HashMap<String, Integer>();
            for (Setting setting : component.getSettings()) {
                if (random.nextInt(3) > 0) {                // some values are not allowed
                    int wrong = random.nextInt(6) == 0 ? 1 : 0;
                    values.put(setting.getName(), setting.getMin() + random.nextInt(6) - wrong);
                }
            }
            return new SettingsCommand(circuit, component, values);
        }
        if (kind == 9 && component.getType() == ComponentType.ROM) {
            return new DataCommand(circuit, component, random.nextBoolean() ? "1,2,3" : "" + random.nextInt(30));
        }
        List<Pin> a = random.nextInt(8) == 0 ? component.getInputs() : component.getOutputs();
        List<Pin> b = other.getInputs();
        if (a.isEmpty() || b.isEmpty()) {
            Point old = new Point(component.getX(), component.getY());
            return new MoveCommand(circuit, component, old, new Point(60, 60));
        }
        return new ConnectCommand(circuit, a.get(random.nextInt(a.size())), b.get(random.nextInt(b.size())));
    }

    /** Makes the command that changes the number of inputs of a gate. **/
    private Command inputs(Gate gate, int count) {
        return new SettingsCommand(circuit, gate, Collections.singletonMap(Setting.INPUTS, count));
    }

    /** Makes a block with two inputs and one output. **/
    private BlockDefinition createBlock() throws CircuitException {
        Circuit inside = new Circuit();
        inside.addComponent(ComponentFactory.create(ComponentType.SWITCH, "A", 0, 0));
        inside.addComponent(ComponentFactory.create(ComponentType.SWITCH, "B", 0, 80));
        inside.addComponent(ComponentFactory.create(ComponentType.LED, "X", 80, 0));
        inside.connect(inside.getComponent("A").getOutputs().get(0), inside.getComponent("X").getInputs().get(0));
        return new BlockDefinition("TEST", inside);
    }

    /** Adds a new component as a command. **/
    private Component add(ComponentType type, String label) throws CircuitException {
        Component component = ComponentFactory.create(type, label, 20, 20);
        history.perform(new AddComponentCommand(circuit, component));
        return component;
    }

    /** Describes the whole circuit; the order of the components and wires does not matter. **/
    private String describe() {
        List<String> lines = new ArrayList<String>();
        for (Component component : circuit.getComponents()) {
            StringBuilder settings = new StringBuilder();
            for (Setting setting : component.getSettings()) {
                settings.append(" ").append(setting.getName()).append("=").append(setting.getValue());
            }
            lines.add(component + " " + component.getX() + " " + component.getY() + " " + component.getInputs()
                    + component.getOutputs() + settings + component.getData());
        }
        for (Wire wire : circuit.getWires()) {
            assertTrue("the pin knows its wire", wire.getTo().getWire() == wire);
            lines.add(wire.toString());
        }
        Collections.sort(lines);
        return lines.toString();
    }
}
