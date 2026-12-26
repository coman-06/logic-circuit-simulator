/*
    File: ToolParameter.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.assistant;

/**
 * Describes one value that a tool needs.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ToolParameter {

    /** The kinds of values. **/
    public enum Kind {
        /** A text. **/
        TEXT,
        /** A list of texts. **/
        TEXT_LIST,
        /** True or false. **/
        FLAG
    }

    /** The name of the parameter. **/
    private final String name;

    /** The kind of value. **/
    private final Kind kind;

    /** The explanation for Claude. **/
    private final String description;

    /** Whether the tool cannot work without it. **/
    private final boolean required;

    /**
     * Describes a parameter.
     *
     * @param name        its name
     * @param kind        the kind of value
     * @param required    true if the tool cannot work without it
     * @param description the explanation for Claude
     **/
    public ToolParameter(String name, Kind kind, boolean required, String description) {
        this.name = name;
        this.kind = kind;
        this.required = required;
        this.description = description;
    }

    /**
     * Returns the name.
     *
     * @return the name
     **/
    public String getName() {
        return name;
    }

    /**
     * Returns the kind of value.
     *
     * @return the kind
     **/
    public Kind getKind() {
        return kind;
    }

    /**
     * Returns the explanation for Claude.
     *
     * @return the description
     **/
    public String getDescription() {
        return description;
    }

    /**
     * Tells whether the tool cannot work without this value.
     *
     * @return true if it is required
     **/
    public boolean isRequired() {
        return required;
    }
}
