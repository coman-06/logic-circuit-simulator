/*
    File: OrGate.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
    2026-12-24    Darian Coman  Works with 2 to 4 inputs
*/

package circuitsim.model;

/**
 * OR gate: its output is 1 when at least one input is 1.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class OrGate extends Gate {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the gate with two inputs and one output.
     *
     * @param label unique name of the gate
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public OrGate(String label, int x, int y) {
        super(label, x, y, 2);
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.OR
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.OR;
    }

    /**
     * Computes the output of the gate.
     *
     * @param inputs the values of the input pins
     * @return 1 if at least one input is 1, otherwise 0
     **/
    @Override
    protected boolean apply(boolean[] inputs) {
        for (boolean input : inputs) {
            if (input) {
                return true;
            }
        }
        return false;
    }
}
