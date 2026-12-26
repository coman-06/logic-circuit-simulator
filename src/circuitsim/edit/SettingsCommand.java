/*
    File: SettingsCommand.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Remembers the contents of a ROM
*/

package circuitsim.edit;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import circuitsim.exceptions.CircuitException;
import circuitsim.exceptions.InvalidValueException;
import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.Setting;
import circuitsim.model.Wire;

/**
 * Changes the settings of a component, for example its number of bits or of inputs. The wires that no longer fit are
 * deleted; undo connects them again.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class SettingsCommand implements Command {

    /** The circuit that is changed. **/
    private final Circuit circuit;

    /** The component whose settings change. **/
    private final Component component;

    /** The settings before the change. **/
    private final Map<String, Integer> oldValues = new LinkedHashMap<String, Integer>();

    /** The contents before the change; a smaller ROM loses some of them. **/
    private final String oldData;

    /** The settings after the change. **/
    private final Map<String, Integer> newValues;

    /** The wires deleted by the last {@link #execute()}. **/
    private final List<Connection> connections = new ArrayList<Connection>();

    /**
     * Creates the command.
     *
     * @param circuit   the circuit to change
     * @param component a component of the circuit
     * @param newValues the names and the new values of the settings that change
     **/
    public SettingsCommand(Circuit circuit, Component component, Map<String, Integer> newValues) {
        this.circuit = circuit;
        this.component = component;
        this.newValues = new LinkedHashMap<String, Integer>(newValues);
        this.oldData = component.getData();
        for (Setting setting : component.getSettings()) {
            oldValues.put(setting.getName(), setting.getValue());
        }
    }

    /**
     * Deletes the wires that do not fit any more and changes the settings.
     *
     * @throws InvalidValueException if a value is not allowed; then nothing is changed
     **/
    @Override
    public void execute() throws InvalidValueException {
        List<Wire> misfits = circuit.findMisfits(component, newValues);     // refuses wrong values
        connections.clear();
        for (Wire wire : misfits) {
            connections.add(new Connection(wire));
            circuit.disconnect(wire);
        }
        circuit.changeSettings(component, newValues);
    }

    /**
     * Returns the number of wires that the change deleted.
     *
     * @return 0 if all the wires still fit
     **/
    public int getDeletedWireCount() {
        return connections.size();
    }

    /**
     * Puts back the old settings and the deleted wires.
     *
     * @throws CircuitException if the circuit was changed in the meantime without a command
     **/
    @Override
    public void undo() throws CircuitException {
        circuit.changeSettings(component, oldValues);
        if (!oldData.isEmpty()) {
            circuit.changeData(component, oldData);
        }
        for (Connection connection : connections) {
            connection.connect(circuit);
        }
    }

    /**
     * Returns the text for the Edit menu.
     *
     * @return for example "settings of g1"
     **/
    @Override
    public String getName() {
        return "settings of " + component.getLabel();
    }
}
