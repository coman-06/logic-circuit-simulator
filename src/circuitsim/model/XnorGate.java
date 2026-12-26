/*
    File: XnorGate.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

/**
 * XNOR gate (NOT XOR): its output is 1 when the two inputs are equal. With more inputs, it is 1 when an even
 * number of them are 1.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class XnorGate extends Gate {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the gate with two inputs and one output.
     *
     * @param label unique name of the gate
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public XnorGate(String label, int x, int y) {
        super(label, x, y, 2);
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.XNOR
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.XNOR;
    }

    /**
     * Computes the output of the gate.
     *
     * @param inputs the values of the input pins
     * @return 1 if an even number of inputs are 1, otherwise 0
     **/
    @Override
    protected boolean apply(boolean[] inputs) {
        boolean result = true;
        for (boolean input : inputs) {
            result = result != input;           // changes with every input that is 1
        }
        return result;
    }
}
