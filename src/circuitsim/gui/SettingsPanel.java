/*
    File: SettingsPanel.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.gui;

import java.awt.GridLayout;
import java.text.ParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

import circuitsim.exceptions.InvalidValueException;
import circuitsim.model.Setting;

/**
 * The content of the window with the settings of a component: a name and a number field for each setting. It works for
 * every kind of component, because it only knows the class Setting.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class SettingsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    /** The field of every setting, by the name of the setting. **/
    private final Map<String, JSpinner> fields = new LinkedHashMap<String, JSpinner>();

    /**
     * Creates the fields and fills in the values.
     *
     * @param settings the settings of a component
     **/
    public SettingsPanel(List<Setting> settings) {
        setLayout(new GridLayout(0, 2, 12, 8));
        for (Setting setting : settings) {
            JSpinner field = new JSpinner(new SpinnerNumberModel(setting.getValue(), setting.getMin(),
                    setting.getMax(), 1));
            field.setFont(Theme.FONT);
            fields.put(setting.getName(), field);
            add(new JLabel(setting.getTitle() + " (" + setting.getMin() + " to " + setting.getMax() + "):"));
            add(field);
        }
    }

    /**
     * Returns the numbers in the fields.
     *
     * @return the names of the settings and their values
     * @throws InvalidValueException if a field has a text that is not a number or is outside the limits
     **/
    public Map<String, Integer> getValues() throws InvalidValueException {
        Map<String, Integer> values = new LinkedHashMap<String, Integer>();
        for (String name : fields.keySet()) {
            try {
                fields.get(name).commitEdit();              // takes over a number that is still being written
            } catch (ParseException e) {
                throw new InvalidValueException("Write whole numbers between the limits.");
            }
            values.put(name, (Integer) fields.get(name).getValue());
        }
        return values;
    }
}
