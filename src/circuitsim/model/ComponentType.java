/*
    File: ComponentType.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
    2026-12-22    Darian Coman  Names for the palette
    2026-12-23    Darian Coman  Descriptions for the tooltips
    2026-12-24    Darian Coman  Display, XNOR, D flip-flop and the groups of the palette
    2026-12-24    Darian Coman  Buses
    2026-12-24    Darian Coman  Larger components
*/

package circuitsim.model;

/**
 * All the kinds of components the simulator offers.
 * <p>
 * Each kind knows the word that names it in a circuit file (for example "AND" in
 * <code>COMPONENT AND g1 160 80</code>), the prefix used to build automatic labels
 * (S1, S2 for switches, L1 for LEDs, g1, g2 for gates), the name shown to the user and a short
 * description for the tooltips.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public enum ComponentType {
    /** A switch that keeps its value until it is clicked again. **/
    SWITCH("SWITCH", "S", "Switch", "Click it to change between 0 and 1", "INPUTS"),
    /** A push button that outputs 1 only while it is held down. **/
    PUSH_BUTTON("BUTTON", "B", "Push button", "1 only while you hold it down", "INPUTS"),
    /** A clock that inverts its output every few ticks. **/
    CLOCK("CLOCK", "C", "Clock", "Changes between 0 and 1 by itself while the simulation runs", "INPUTS"),
    /** An input with several bits. **/
    NUMBER_INPUT("NUMBER_IN", "N", "Number in", "A number with several bits. Click a bit to change it", "INPUTS"),
    /** An LED that lights up when its input is 1. **/
    LED("LED", "L", "LED", "Lights up when its input is 1", "OUTPUTS"),
    /** A display for one digit, from 0 to F. **/
    DISPLAY("DISPLAY", "D", "Display", "Shows the binary number at its inputs as a digit, 0 to F", "OUTPUTS"),
    /** A display for a value with several bits. **/
    NUMBER_DISPLAY("NUMBER_OUT", "V", "Number out", "Shows a value with several bits as a number", "OUTPUTS"),
    /** AND gate. **/
    AND("AND", "g", "AND", "1 when all the inputs are 1", "GATES"),
    /** OR gate. **/
    OR("OR", "g", "OR", "1 when at least one input is 1", "GATES"),
    /** NOT gate (inverter). **/
    NOT("NOT", "g", "NOT", "The opposite of its input", "GATES"),
    /** NAND gate. **/
    NAND("NAND", "g", "NAND", "0 only when all the inputs are 1", "GATES"),
    /** NOR gate. **/
    NOR("NOR", "g", "NOR", "1 only when all the inputs are 0", "GATES"),
    /** XOR (exclusive OR) gate. **/
    XOR("XOR", "g", "XOR", "1 when the inputs are different", "GATES"),
    /** XNOR gate. **/
    XNOR("XNOR", "g", "XNOR", "1 when the inputs are equal", "GATES"),
    /** D flip-flop, remembers one bit. **/
    D_FLIP_FLOP("DFF", "F", "D flip-flop", "Remembers D when CLK changes from 0 to 1", "MEMORY"),
    /** Remembers a value with several bits. **/
    REGISTER("REGISTER", "REG", "Register", "Remembers a value when CLK changes from 0 to 1", "MEMORY"),
    /** Counts the clock. **/
    COUNTER("COUNTER", "CNT", "Counter", "Counts how many times CLK changes from 0 to 1", "MEMORY"),
    /** A memory that can be read and written. **/
    RAM("RAM", "RAM", "RAM", "A memory with many words. Writes D at the address A", "MEMORY"),
    /** A memory whose words are written by the user. **/
    ROM("ROM", "ROM", "ROM", "A memory with fixed words. Double-click it to write them", "MEMORY"),
    /** Adds two numbers. **/
    ADDER("ADDER", "ADD", "Adder", "Adds two numbers", "BUSES"),
    /** Chooses one of several values. **/
    MULTIPLEXER("MUX", "MUX", "Multiplexer", "Shows one of its inputs, chosen by SEL", "BUSES"),
    /** Splits a bus into parts. **/
    SPLITTER("SPLITTER", "P", "Splitter", "Splits a bus into parts. The highest bits are at the top", "BUSES"),
    /** Joins several values into a bus. **/
    JOINER("JOINER", "J", "Joiner", "Joins wires into a bus. The highest bits are at the top", "BUSES"),
    /** A whole circuit used as one component. **/
    BLOCK("BLOCK", "U", "Block", "A circuit saved as one component", "BLOCKS");

    /** The word that names this kind of component in a circuit file. **/
    private final String fileName;

    /** The start of the automatic labels of this kind of component. **/
    private final String labelPrefix;

    /** The name shown to the user, for example in the palette. **/
    private final String displayName;

    /** What the component does, in a few words. **/
    private final String description;

    /** The part of the palette where it is shown. **/
    private final String group;

    /**
     * Creates a kind of component.
     *
     * @param fileName    the word used in circuit files
     * @param labelPrefix the start of the automatic labels
     * @param displayName the name shown to the user
     * @param description what the component does, in a few words
     * @param group       the part of the palette where it is shown
     **/
    ComponentType(String fileName, String labelPrefix, String displayName, String description, String group) {
        this.fileName = fileName;
        this.labelPrefix = labelPrefix;
        this.displayName = displayName;
        this.description = description;
        this.group = group;
    }

    /**
     * Returns the part of the palette where this kind of component is shown.
     *
     * @return the title of the group, for example "GATES"
     **/
    public String getGroup() {
        return this.group;
    }

    /**
     * Returns the word that names this kind of component in a circuit file.
     *
     * @return the file name, for example "AND" or "BUTTON"
     **/
    public String getFileName() {
        return this.fileName;
    }

    /**
     * Returns the prefix used to build automatic labels for this kind of component.
     *
     * @return the label prefix, for example "S" for switches or "g" for gates
     **/
    public String getLabelPrefix() {
        return this.labelPrefix;
    }

    /**
     * Returns the name of this kind of component that is shown to the user.
     *
     * @return the display name, for example "Push button"
     **/
    public String getDisplayName() {
        return this.displayName;
    }

    /**
     * Returns a short description of this kind of component, for the tooltips.
     *
     * @return the description, for example "1 when all the inputs are 1"
     **/
    public String getDescription() {
        return this.description;
    }

    /**
     * Finds the kind of component named by a word read from a circuit file.
     *
     * @param name the word read from the file, for example "XOR"
     * @return the matching kind of component, or <code>null</code> if no kind has this name
     **/
    public static ComponentType fromFileName(String name) {
        for(ComponentType type : values()) {
            if(type.fileName.equals(name)) {
                return type;
            }
        }
        return null;
    }
}
