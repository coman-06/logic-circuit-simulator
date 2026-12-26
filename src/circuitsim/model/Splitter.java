/*
    File: Splitter.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

/**
 * Splits a bus into parts, for example 4 bits into 4 normal wires, or 8 bits into two numbers with 4 bits.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Splitter extends BusAdapter {

    private static final long serialVersionUID = 1L;

    /**
     * Creates a splitter for 4 bits.
     *
     * @param label unique name of the splitter
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public Splitter(String label, int x, int y) {
        super(label, x, y);
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.SPLITTER
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.SPLITTER;
    }

    /**
     * The bus is the input.
     *
     * @return true
     **/
    @Override
    protected boolean isSplitter() {
        return true;
    }

    /**
     * Gives every output its bits of the input.
     **/
    @Override
    public void computeNext() {
        int number = inputs.get(0).getNumber();
        for (int i = 0; i < outputs.size(); i++) {
            setNextOutput(i, (number >> getShift(i)) & ((1 << getPartBits()) - 1));
        }
    }
}
