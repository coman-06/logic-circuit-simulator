/*
    File: ToolInput.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import circuitsim.exceptions.InvalidValueException;

/**
 * The values that Claude gave for the parameters of a tool. Nothing guarantees that they are right, so every value is
 * checked when it is read.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ToolInput {

    /** The longest text that is accepted; a full board needs less. **/
    public static final int MAX_LENGTH = 40000;

    /** The values by name, as they came. **/
    private final Map<String, Object> values;

    /**
     * Prepares the values for reading.
     *
     * @param values the values by name
     **/
    public ToolInput(Map<String, Object> values) {
        this.values = values;
    }

    /**
     * Reads a text that must be there.
     *
     * @param name the name of the parameter
     * @return the text, not empty
     * @throws InvalidValueException if it is missing, empty, too long or not a text
     **/
    public String getText(String name) throws InvalidValueException {
        Object value = values.get(name);
        if (!(value instanceof String) || ((String) value).trim().isEmpty()) {
            throw new InvalidValueException("The parameter " + name + " must be a text that is not empty.");
        }
        return checkLength(name, (String) value);
    }

    /**
     * Reads a list of texts. One text alone counts as a list with one element.
     *
     * @param name the name of the parameter
     * @return the texts; an empty list if the parameter is missing
     * @throws InvalidValueException if it is something else or too long
     **/
    public List<String> getTexts(String name) throws InvalidValueException {
        Object value = values.get(name);
        List<?> elements = value instanceof List ? (List<?>) value : Collections.singletonList(value);
        List<String> texts = new ArrayList<String>();
        int length = 0;
        if (value != null) {
            for (Object element : elements) {
                if (!(element instanceof String)) {
                    throw new InvalidValueException("The parameter " + name + " must be a list of texts.");
                }
                texts.add((String) element);
                length += ((String) element).length();
            }
        }
        if (length > MAX_LENGTH) {
            throw new InvalidValueException("The parameter " + name + " is too long.");
        }
        return texts;
    }

    /**
     * Reads a yes or no.
     *
     * @param name         the name of the parameter
     * @param defaultValue the value if the parameter is missing
     * @return the value
     * @throws InvalidValueException if it is neither true nor false
     **/
    public boolean getFlag(String name, boolean defaultValue) throws InvalidValueException {
        Object value = values.get(name);
        if (value != null && !(value instanceof Boolean)) {
            throw new InvalidValueException("The parameter " + name + " must be true or false.");
        }
        return value == null ? defaultValue : (Boolean) value;
    }

    /**
     * Refuses a text that is too long.
     *
     * @param name the name of the parameter
     * @param text the text
     * @return the same text
     * @throws InvalidValueException if it is too long
     **/
    private String checkLength(String name, String text) throws InvalidValueException {
        if (text.length() > MAX_LENGTH) {
            throw new InvalidValueException("The parameter " + name + " is too long.");
        }
        return text;
    }
}
