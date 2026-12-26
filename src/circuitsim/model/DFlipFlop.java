/*
    File: DFlipFlop.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

/**
 * D flip-flop: remembers one bit. When the clock input CLK changes from 0 to 1 (the rising edge), it copies the
 * input D; the rest of the time it keeps its value, whatever D does. Output Q is the remembered bit and NQ is its
 * opposite.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class DFlipFlop extends Component {

    private static final long serialVersionUID = 1L;

    /** The position of the input pin D. **/
    public static final int D = 0;

    /** The position of the input pin CLK. **/
    public static final int CLK = 1;

    /** The remembered bit. **/
    private boolean stored;

    /** The value of CLK one tick ago, needed to find the rising edge. **/
    private boolean previousClock;

    /**
     * Creates a flip-flop that remembers 0.
     *
     * @param label unique name of the flip-flop
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public DFlipFlop(String label, int x, int y) {
        super(label, x, y, 2, 2);
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.D_FLIP_FLOP
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.D_FLIP_FLOP;
    }

    /**
     * Returns the usual names of the pins of a flip-flop.
     *
     * @param pin a pin of this flip-flop
     * @return "D", "CLK", "Q" or "NQ"
     **/
    @Override
    public String getPinLabel(Pin pin) {
        if (pin.getType() == PinType.INPUT) {
            return pin.getIndex() == D ? "D" : "CLK";
        }
        return pin.getIndex() == 0 ? "Q" : "NQ";
    }

    /**
     * Copies D if CLK has just changed from 0 to 1, and prepares both outputs.
     **/
    @Override
    public void computeNext() {
        boolean clock = inputs.get(CLK).getValue();
        if (clock && !previousClock) {
            stored = inputs.get(D).getValue();
        }
        previousClock = clock;
        setNextOutput(0, stored);
        setNextOutput(1, !stored);
    }

    /**
     * Forgets the bit: the flip-flop remembers 0 again.
     **/
    @Override
    public void reset() {
        super.reset();
        stored = false;
        previousClock = false;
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
