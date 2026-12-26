/*
    File: NorGate.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
    2026-12-24    Darian Coman  Works with 2 to 4 inputs
*/

package circuitsim.model;

/**
 * NOR gate (NOT OR): its output is 1 only when all its inputs are 0.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class NorGate extends Gate {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the gate with two inputs and one output.
     *
     * @param label unique name of the gate
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public NorGate(String label, int x, int y) {
        super(label, x, y, 2);
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.NOR
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.NOR;
    }

    /**
     * Computes the output of the gate.
     *
     * @param inputs the values of the input pins
     * @return 1 if all the inputs are 0, otherwise 0
     **/
    @Override
    protected boolean apply(boolean[] inputs) {
        for (boolean input : inputs) {
            if (input) {
                return false;
            }
        }
        return true;
    }
}
