/*
    File: ComponentFactory.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
    2026-12-24    Darian Coman  Display, XNOR and D flip-flop
    2026-12-24    Darian Coman  Number input and display, splitter, joiner
    2026-12-24    Darian Coman  Larger components
*/

package circuitsim.model;

/**
 * Creates components from their kind (the factory pattern).
 * <p>
 * The palette of the window and the circuit file reader only know the kind of component they need
 * (for example {@link ComponentType#AND}); this class turns it into an object of the right class
 * (an {@link AndGate}). Adding a new kind of component then only requires a new class, a new
 * constant in {@link ComponentType} and one new line here.
 * <p>
 * Blocks are the exception: they need a {@link BlockDefinition}, so they are created with their constructor.
 * <p>
 * The class only has a static method, so it cannot be instantiated or extended.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public final class ComponentFactory {

    /**
     * Not meant to be instantiated: use {@link #create(ComponentType, String, int, int)}.
     **/
    private ComponentFactory() {
        // utility class: only static methods
    }

    /**
     * Creates a new component of the given kind, with all its pins at 0.
     *
     * @param type  the kind of component to create
     * @param label the label of the new component
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     * @return the new component, of the class that matches the type
     **/
    public static Component create(ComponentType type, String label, int x, int y) {
        switch (type) {
            case SWITCH:
                return new Switch(label, x, y);
            case PUSH_BUTTON:
                return new PushButton(label, x, y);
            case CLOCK:
                return new Clock(label, x, y);
            case LED:
                return new Led(label, x, y);
            case AND:
                return new AndGate(label, x, y);
            case OR:
                return new OrGate(label, x, y);
            case NOT:
                return new NotGate(label, x, y);
            case NAND:
                return new NandGate(label, x, y);
            case NOR:
                return new NorGate(label, x, y);
            case XOR:
                return new XorGate(label, x, y);
            case XNOR:
                return new XnorGate(label, x, y);
            case DISPLAY:
                return new SevenSegmentDisplay(label, x, y);
            case NUMBER_INPUT:
                return new NumberInput(label, x, y);
            case NUMBER_DISPLAY:
                return new NumberDisplay(label, x, y);
            case SPLITTER:
                return new Splitter(label, x, y);
            case JOINER:
                return new Joiner(label, x, y);
            case D_FLIP_FLOP:
                return new DFlipFlop(label, x, y);
            case REGISTER:
                return new Register(label, x, y);
            case COUNTER:
                return new Counter(label, x, y);
            case RAM:
                return new Ram(label, x, y);
            case ROM:
                return new Rom(label, x, y);
            case ADDER:
                return new Adder(label, x, y);
            case MULTIPLEXER:
                return new Multiplexer(label, x, y);
            default:
                throw new IllegalArgumentException("Unknown component type: " + type);
        }
    }
}
