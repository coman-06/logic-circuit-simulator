/*
    File: Setting.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

/**
 * One number of a component that the user can change, for example the number of bits of a register. The window with
 * the settings, the circuit files and the undo command use only this class, so they do not have to know which kinds
 * of components exist.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Setting {

    /** The name of the number of bits. **/
    public static final String BITS = "bits";

    /** The name of the number of inputs of a gate. **/
    public static final String INPUTS = "inputs";

    /** The name of the number of ticks between two changes of a clock. **/
    public static final String PERIOD = "period";

    /** The name of the number of parts of a splitter or joiner. **/
    public static final String PARTS = "parts";

    /** The name of the number of bits of the address of a memory. **/
    public static final String ADDRESS = "address";

    /** The name of the number of bits that choose an input of a multiplexer. **/
    public static final String SELECT = "select";

    /** The name used in circuit files. **/
    private final String name;

    /** The name shown to the user. **/
    private final String title;

    /** The value at this moment. **/
    private final int value;

    /** The smallest value allowed. **/
    private final int min;

    /** The largest value allowed. **/
    private final int max;

    /**
     * Creates the description of a setting.
     *
     * @param name  the name used in circuit files
     * @param title the name shown to the user
     * @param value the value at this moment
     * @param min   the smallest value allowed
     * @param max   the largest value allowed
     **/
    public Setting(String name, String title, int value, int min, int max) {
        this.name = name;
        this.title = title;
        this.value = value;
        this.min = min;
        this.max = max;
    }

    /**
     * Describes the number of bits of a component.
     *
     * @param value the number at this moment
     * @return the setting, from 1 to {@link Pin#MAX_BITS}
     **/
    static Setting bits(int value) {
        return new Setting(BITS, "Number of bits", value, 1, Pin.MAX_BITS);
    }

    /**
     * Returns the name used in circuit files.
     *
     * @return the name, for example "bits"
     **/
    public String getName() {
        return name;
    }

    /**
     * Returns the name shown to the user.
     *
     * @return the title, for example "Number of bits"
     **/
    public String getTitle() {
        return title;
    }

    /**
     * Returns the value at the moment this object was created.
     *
     * @return the value
     **/
    public int getValue() {
        return value;
    }

    /**
     * Returns the smallest value allowed.
     *
     * @return the minimum
     **/
    public int getMin() {
        return min;
    }

    /**
     * Returns the largest value allowed.
     *
     * @return the maximum
     **/
    public int getMax() {
        return max;
    }
}
