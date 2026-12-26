/*
    File: Wire.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
    2026-12-24    Darian Coman  Carries numbers
*/

package circuitsim.model;

import java.io.Serializable;

/**
 * A connection from an output pin of one component to an input pin of another (or of the same)
 * component. At every tick the wire copies the value of its output pin into its input pin.
 * <p>
 * The ends of a wire never change. Wires are created by {@link Circuit#connect(Pin, Pin)}, which
 * checks the connection rules first.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Wire implements Serializable {

    private static final long serialVersionUID = 1L;

    /** The output pin the value comes from. **/
    private final Pin from;

    /** The input pin the value goes to. **/
    private final Pin to;

    /**
     * Creates a wire between two pins.
     *
     * @param from the output pin the value comes from
     * @param to   the input pin the value goes to
     **/
    public Wire(Pin from, Pin to) {
        this.from = from;
        this.to = to;
    }

    /**
     * Returns the output pin the value comes from.
     *
     * @return the source pin
     **/
    public Pin getFrom() {
        return this.from;
    }

    /**
     * Returns the input pin the value goes to.
     *
     * @return the target pin
     **/
    public Pin getTo() {
        return this.to;
    }

    /**
     * Third phase of a tick: copies the value of the output pin into the input pin.
     **/
    public void transfer() {
        to.setNumber(from.getNumber());
    }

    /**
     * Tells whether one of the ends of the wire belongs to a component. Used to remove the wires of
     * a component that is deleted.
     *
     * @param component the component to check
     * @return true if the source or the target pin belongs to the component
     **/
    public boolean isAttachedTo(Component component) {
        return from.getOwner() == component || to.getOwner() == component;
    }

    /**
     * Returns the two ends of the wire, so that printing a wire shows for example "A.out0 -> g1.in0".
     *
     * @return the name of the source pin, an arrow and the name of the target pin
     **/
    @Override
    public String toString() {
        return from.getName() + " -> " + to.getName();
    }
}
