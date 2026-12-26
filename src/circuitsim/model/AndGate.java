/*
    File: AndGate.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
    2026-12-24    Darian Coman  Works with 2 to 4 inputs
*/

package circuitsim.model;

/**
 * AND gate: its output is 1 only when all its inputs are 1.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class AndGate extends Gate {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the gate with two inputs and one output.
     *
     * @param label unique name of the gate
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public AndGate(String label, int x, int y) {
        super(label, x, y, 2);
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.AND
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.AND;
    }

    /**
     * Computes the output of the gate.
     *
     * @param inputs the values of the input pins
     * @return 1 if all the inputs are 1, otherwise 0
     **/
    @Override
    protected boolean apply(boolean[] inputs) {
        for (boolean input : inputs) {
            if (!input) {
                return false;
            }
        }
        return true;
    }
}
