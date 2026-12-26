/*
    File: SubCircuit.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Pins with several bits; every kind of output
    2026-12-24    Darian Coman  Drawn as a box with a title
*/

package circuitsim.model;

import java.util.List;

/**
 * A block: a component that contains a whole circuit, which may contain other blocks (the "composite" pattern). For
 * the circuit around it, a block is a component like any other.
 * <p>
 * The input pins give their values to the switches inside, and the LEDs inside give theirs to the output pins. Neither
 * takes any time, so a block is exactly as fast as the same gates drawn directly on the board.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class SubCircuit extends BoxComponent {

    private static final long serialVersionUID = 1L;

    /** The definition from which the block was made. **/
    private final BlockDefinition definition;

    /** The circuit inside; every block has its own. **/
    private final Circuit inner;

    /** The components inside that receive the values of the input pins, in the same order. **/
    private final List<InputComponent> innerInputs;

    /** The components inside that give the values of the output pins, in the same order. **/
    private final List<OutputComponent> innerOutputs;

    /**
     * Creates a block.
     *
     * @param definition the saved circuit
     * @param label      unique name of the block
     * @param x          horizontal position on the board
     * @param y          vertical position on the board
     **/
    public SubCircuit(BlockDefinition definition, String label, int x, int y) {
        super(label, x, y, BlockDefinition.findInputs(definition.getCircuit()).size(),
                BlockDefinition.findOutputs(definition.getCircuit()).size());
        this.definition = definition;
        this.inner = definition.createCircuit();
        this.innerInputs = BlockDefinition.findInputs(inner);
        this.innerOutputs = BlockDefinition.findOutputs(inner);
        setPins(countBits(innerInputs), countBits(innerOutputs));
    }

    /**
     * Collects the number of bits of the inputs or outputs of the circuit inside.
     *
     * @param pins the input components, or the LEDs and number displays
     * @return the number of bits of each of them
     **/
    private static int[] countBits(List<? extends Component> pins) {
        int[] bits = new int[pins.size()];
        for (int i = 0; i < bits.length; i++) {
            Component component = pins.get(i);
            bits[i] = component instanceof InputComponent ? ((InputComponent) component).getBits()
                    : ((OutputComponent) component).getBits();
        }
        return bits;
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.BLOCK
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.BLOCK;
    }

    /**
     * Returns the text at the top of the box.
     *
     * @return the name of the block
     **/
    @Override
    public String getTitle() {
        return definition.getName();
    }

    /**
     * Returns the definition from which the block was made.
     *
     * @return the definition
     **/
    public BlockDefinition getDefinition() {
        return definition;
    }

    /**
     * Returns the circuit inside, to look at it while it works.
     *
     * @return the circuit; it must not be changed
     **/
    public Circuit getInner() {
        return inner;
    }

    /**
     * Gives the values of the input pins to the switches inside, and lets the circuit inside compute.
     **/
    @Override
    public void computeNext() {
        for (int i = 0; i < innerInputs.size(); i++) {
            int number = inputs.get(i).getNumber();
            innerInputs.get(i).setNumber(number);
            innerInputs.get(i).getOutputs().get(0).setNumber(number);     // at once, not one tick later
        }
        inner.transferWires();
        inner.computeNext();
    }

    /**
     * Finishes the tick inside, then shows the values of the LEDs at the output pins.
     **/
    @Override
    public void commit() {
        inner.commit();
        for (int i = 0; i < innerOutputs.size(); i++) {
            setNextOutput(i, innerOutputs.get(i).getNumber());
        }
        super.commit();
    }

    /**
     * Resets the pins and everything inside.
     **/
    @Override
    public void reset() {
        super.reset();
        inner.reset();
    }

    /**
     * Collects the values of the pins of the block and of all the pins inside.
     *
     * @param values the list that receives the values
     **/
    @Override
    void addPinValues(List<Integer> values) {
        super.addPinValues(values);
        inner.addPinValues(values);
    }

    /**
     * Returns the number of components inside, also counting those inside other blocks.
     *
     * @return the number of components, with the block itself
     **/
    @Override
    public int getPartCount() {
        int count = 1;
        for (Component component : inner.getComponents()) {
            count += component.getPartCount();
        }
        return count;
    }

    /**
     * Returns the label of the switch or LED behind a pin.
     *
     * @param pin a pin of this block
     * @return the label
     **/
    @Override
    public String getPinLabel(Pin pin) {
        boolean isInput = pin.getType() == PinType.INPUT;
        return (isInput ? innerInputs.get(pin.getIndex()) : innerOutputs.get(pin.getIndex())).getLabel();
    }

    /**
     * Tells whether the circuit inside remembers something.
     *
     * @return true if it has a loop or a component with a memory
     **/
    @Override
    public boolean hasMemory() {
        return inner.hasMemory();
    }

    /**
     * Tells whether there is a clock inside.
     *
     * @return true if there is a clock
     **/
    @Override
    public boolean hasClock() {
        return inner.hasClock();
    }
}
