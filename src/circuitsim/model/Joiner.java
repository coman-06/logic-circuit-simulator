/*
    File: Joiner.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

/**
 * Joins several inputs into one bus, for example 4 normal wires into a number with 4 bits.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Joiner extends BusAdapter {

    private static final long serialVersionUID = 1L;

    /**
     * Creates a joiner for 4 bits.
     *
     * @param label unique name of the joiner
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public Joiner(String label, int x, int y) {
        super(label, x, y);
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.JOINER
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.JOINER;
    }

    /**
     * The bus is the output.
     *
     * @return false
     **/
    @Override
    protected boolean isSplitter() {
        return false;
    }

    /**
     * Puts the inputs next to each other in one number.
     **/
    @Override
    public void computeNext() {
        int number = 0;
        for (int i = 0; i < inputs.size(); i++) {
            number |= inputs.get(i).getNumber() << getShift(i);
        }
        setNextOutput(0, number);
    }
}
