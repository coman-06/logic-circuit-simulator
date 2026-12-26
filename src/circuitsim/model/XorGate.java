/*
    File: XorGate.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
    2026-12-24    Darian Coman  Works with 2 to 4 inputs
*/

package circuitsim.model;

/**
 * XOR gate (exclusive OR): its output is 1 when the two inputs are different. With more
 * inputs, it is 1 when an odd number of them are 1.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class XorGate extends Gate {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the gate with two inputs and one output.
     *
     * @param label unique name of the gate
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public XorGate(String label, int x, int y) {
        super(label, x, y, 2);
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.XOR
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.XOR;
    }

    /**
     * Computes the output of the gate.
     *
     * @param inputs the values of the input pins
     * @return 1 if an odd number of inputs are 1, otherwise 0
     **/
    @Override
    protected boolean apply(boolean[] inputs) {
        boolean result = false;
        for (boolean input : inputs) {
            result = result != input;           // changes with every input that is 1
        }
        return result;
    }
}
