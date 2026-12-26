/*
    File: BusAdapter.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import circuitsim.exceptions.InvalidValueException;

/**
 * Base class of the splitter and the joiner: a component between one bus and several smaller parts of it. All the
 * parts have the same number of bits. Part 0, at the top, has the highest bits, just as the top input of the display
 * is worth 8.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public abstract class BusAdapter extends Component {

    private static final long serialVersionUID = 1L;

    /** The number of parts of a new component. **/
    private static final int DEFAULT_PARTS = 4;

    /** The number of parts. **/
    private int partCount = DEFAULT_PARTS;

    /** The number of bits of each part. **/
    private int partBits = 1;

    /**
     * Creates the component with four parts of one bit.
     *
     * @param label unique name of the component
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    protected BusAdapter(String label, int x, int y) {
        super(label, x, y, 0, 0);
        updatePins();
    }

    /**
     * Gives the component the pins that belong to its settings.
     **/
    private void updatePins() {
        int[] bus = {partCount * partBits};
        int[] parts = new int[partCount];
        Arrays.fill(parts, partBits);
        setPins(isSplitter() ? bus : parts, isSplitter() ? parts : bus);
    }

    /**
     * Tells in which direction the values go.
     *
     * @return true if the bus is the input, false if it is the output
     **/
    protected abstract boolean isSplitter();

    /**
     * Returns the number of bits of a part.
     *
     * @return the number of bits
     **/
    protected int getPartBits() {
        return partBits;
    }

    /**
     * Returns the place of a part in the bus.
     *
     * @param part the index of the part; part 0 has the highest bits
     * @return the number of bits to the right of this part
     **/
    protected int getShift(int part) {
        return (partCount - 1 - part) * partBits;
    }

    /**
     * Returns the two numbers that can be changed.
     *
     * @return the number of parts and the number of bits of each part
     **/
    @Override
    public List<Setting> getSettings() {
        return Arrays.asList(new Setting(Setting.PARTS, "Number of parts", partCount, 2, Pin.MAX_BITS),
                new Setting(Setting.BITS, "Bits of each part", partBits, 1, Pin.MAX_BITS / 2));
    }

    /**
     * Changes the parts.
     *
     * @param values the new number of parts and of bits of each part
     * @throws InvalidValueException if all the parts together have too many bits
     **/
    @Override
    protected void applySettings(Map<String, Integer> values) throws InvalidValueException {
        int parts = values.get(Setting.PARTS);
        int bits = values.get(Setting.BITS);
        if (parts * bits > Pin.MAX_BITS) {
            throw new InvalidValueException("All the parts together can have at most " + Pin.MAX_BITS + " bits, not "
                    + parts * bits + ".");
        }
        partCount = parts;
        partBits = bits;
        updatePins();
    }

    /**
     * Names a part after its bits.
     *
     * @param pin a pin of this component
     * @return for example "3" or "7-4" for a part, and "3-0" for the bus
     **/
    @Override
    public String getPinLabel(Pin pin) {
        boolean isPart = (pin.getType() == PinType.OUTPUT) == isSplitter();
        int lowest = isPart ? getShift(pin.getIndex()) : 0;
        int highest = lowest + pin.getBits() - 1;
        return highest == lowest ? "" + lowest : highest + "-" + lowest;
    }
}
