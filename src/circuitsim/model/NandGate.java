/*
    File: NandGate.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
    2026-12-24    Darian Coman  Works with 2 to 4 inputs
*/

package circuitsim.model;

/**
 * NAND gate (NOT AND): its output is 0 only when all its inputs are 1.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class NandGate extends Gate {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the gate with two inputs and one output.
     *
     * @param label unique name of the gate
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public NandGate(String label, int x, int y) {
        super(label, x, y, 2);
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.NAND
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.NAND;
    }

    /**
     * Computes the output of the gate.
     *
     * @param inputs the values of the input pins
     * @return 0 if all the inputs are 1, otherwise 1
     **/
    @Override
    protected boolean apply(boolean[] inputs) {
        for (boolean input : inputs) {
            if (!input) {
                return true;
            }
        }
        return false;
    }
}
