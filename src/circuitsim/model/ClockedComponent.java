/*
    File: ClockedComponent.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

/**
 * A box that remembers something and changes it only when its clock input goes from 0 to 1 (the rising edge). The
 * clock is always the last input. This class finds the edge; a subclass says what happens then and what the outputs
 * show (Template Method).
 *
 * @author Darian Coman
 * @version 3.0
 **/
public abstract class ClockedComponent extends BoxComponent {

    private static final long serialVersionUID = 1L;

    /** The value of the clock input one tick ago. **/
    private boolean previousClock;

    /**
     * Creates the component without pins; the subclass adds them.
     *
     * @param label unique name of the component
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    protected ClockedComponent(String label, int x, int y) {
        super(label, x, y, 0, 0);
    }

    /**
     * Changes what the component remembers. Called in the tick in which the clock went from 0 to 1.
     **/
    protected abstract void onRisingEdge();

    /**
     * Prepares the values of the outputs. Called in every tick, after {@link #onRisingEdge()}.
     **/
    protected abstract void showOutputs();

    /**
     * Forgets everything: the component is as at the start.
     **/
    protected abstract void clear();

    /**
     * Looks for the rising edge and lets the subclass react to it.
     **/
    @Override
    public final void computeNext() {
        boolean clock = inputs.get(inputs.size() - 1).getValue();
        if (clock && !previousClock) {
            onRisingEdge();
        }
        previousClock = clock;
        showOutputs();
    }

    /**
     * Puts the pins back to their first values and forgets everything.
     **/
    @Override
    public void reset() {
        super.reset();
        previousClock = false;
        clear();
    }

    /**
     * Tells that the outputs depend on the past, not only on the inputs.
     *
     * @return true
     **/
    @Override
    public boolean hasMemory() {
        return true;
    }
}
