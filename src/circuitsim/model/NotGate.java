/*
    File: NotGate.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
*/

package circuitsim.model;

/**
 * NOT gate (inverter): it has one input and its output is the opposite value.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class NotGate extends Gate {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the gate with one input and one output.
     *
     * @param label unique name of the gate
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public NotGate(String label, int x, int y) {
        super(label, x, y, 1);
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.NOT
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.NOT;
    }

    /**
     * Computes the output of the gate.
     *
     * @param inputs the values of the input pins
     * @return the opposite of the input
     **/
    @Override
    protected boolean apply(boolean[] inputs) {
        return !inputs[0];
    }
}
