/*
    File: Geometry.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Number input and display, splitter, joiner
    2026-12-24    Darian Coman  Larger components
*/

package circuitsim.model;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.List;

/**
 * Knows the size of every component, the position of its pins and the path of every wire. The board draws the circuit
 * with these numbers, and the automatic arrangement uses the same ones, so what it calculates is what the user sees.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public final class Geometry {

    /** The distance between two lines of the grid, in pixels. **/
    public static final int GRID = 20;

    /** Height of the strip with the title of a box, in pixels. **/
    public static final int BLOCK_HEADER = 24;

    /** Width of one bit of a number input, in pixels. **/
    private static final int BIT_WIDTH = 14;

    /** Shortest straight part at the ends of a wire, in pixels. **/
    private static final int WIRE_END = 15;

    /**
     * Not used: all the methods are static.
     **/
    private Geometry() {
    }

    /**
     * Returns the place a component takes on the board, without its label.
     *
     * @param component the component
     * @return the rectangle of the component, in pixels
     **/
    public static Rectangle getBounds(Component component) {
        int width = 60;
        int height = 40;
        if (component instanceof Gate || component instanceof DFlipFlop) {
            width = 100;
            height = 80;
        } else if (component instanceof SevenSegmentDisplay) {
            width = 80;
            height = 80;
        } else if (component instanceof BoxComponent) {
            return getBoxBounds((BoxComponent) component);
        } else if (component instanceof Led || component instanceof PushButton) {
            width = 40;
        } else if (component instanceof NumberInput) {
            width = Math.max(60, roundUp(BIT_WIDTH * ((NumberInput) component).getBits() + 12));
        } else if (component instanceof NumberDisplay) {
            width = 80;
        } else if (component instanceof BusAdapter) {
            height = GRID * Math.max(component.getInputs().size(), component.getOutputs().size());
        }
        return new Rectangle(component.getX(), component.getY(), width, height);
    }

    /**
     * Returns the place of a block or a larger component. Its size depends on the number of pins and on the length
     * of the names.
     *
     * @param box the component
     * @return the smallest rectangle around it, without the label
     **/
    private static Rectangle getBoxBounds(BoxComponent box) {
        int rows = Math.max(1, Math.max(box.getInputs().size(), box.getOutputs().size()));
        int nameWidth = 9 * box.getTitle().length() + 16;
        int letters = getLongestLabel(box, box.getInputs()) + getLongestLabel(box, box.getOutputs());
        int pinWidth = 8 * letters + 50;
        int width = Math.max(100, Math.max(nameWidth, pinWidth));
        int height = BLOCK_HEADER + 26 * rows;
        return new Rectangle(box.getX(), box.getY(), roundUp(width), roundUp(height));
    }

    /**
     * Rounds a length up to the grid.
     *
     * @param length a length in pixels
     * @return the next multiple of {@link #GRID}
     **/
    private static int roundUp(int length) {
        return (length + GRID - 1) / GRID * GRID;
    }

    /**
     * Returns the place of one bit of a number input, where the user can click.
     *
     * @param input the number input
     * @param bit   the bit; bit 0, at the right, is worth 1
     * @return the rectangle of the bit
     **/
    public static Rectangle getBitArea(NumberInput input, int bit) {
        Rectangle b = getBounds(input);
        int left = b.x + (b.width - BIT_WIDTH * input.getBits()) / 2;
        return new Rectangle(left + BIT_WIDTH * (input.getBits() - 1 - bit), b.y + 10, BIT_WIDTH, 20);
    }

    /**
     * Finds the longest name of some pins of a box.
     *
     * @param box the component
     * @param pins its inputs or its outputs
     * @return the number of letters
     **/
    private static int getLongestLabel(BoxComponent box, List<Pin> pins) {
        int longest = 0;
        for (Pin pin : pins) {
            longest = Math.max(longest, box.getPinLabel(pin).length());
        }
        return longest;
    }

    /**
     * Returns the centre of a pin: the output is in the middle of the right side, and each input
     * is in the middle of its part of the left side.
     *
     * @param pin the pin to look for
     * @return the position of the pin on the board
     **/
    public static Point getPinLocation(Pin pin) {
        Rectangle b = getBounds(pin.getOwner());
        boolean isInput = pin.getType() == PinType.INPUT;
        int count = isInput ? pin.getOwner().getInputs().size() : pin.getOwner().getOutputs().size();
        int header = pin.getOwner() instanceof BoxComponent ? BLOCK_HEADER : 0;
        int y = b.y + header + (b.height - header) * (2 * pin.getIndex() + 1) / (2 * count);    // equal distances
        return new Point(isInput ? b.x : b.x + b.width, y);
    }

    /**
     * Returns the points a wire goes through. All its parts are horizontal or vertical. The vertical part has one
     * of six positions, which depends on the height of the output, so wires from different outputs rarely overlap.
     * A wire that goes back to the left (a loop, as in a latch) turns twice more, to go around the components; see
     * {@link #getPassage(Wire)}.
     *
     * @param wire the wire
     * @return the points, from the output pin to the input pin
     **/
    public static Point[] getWirePath(Wire wire) {
        Point from = getPinLocation(wire.getFrom());
        Point to = getPinLocation(wire.getTo());
        int row = from.y / GRID;
        int position = (row + row / 6) % 6;
        int x1 = from.x + WIRE_END + 8 * position;
        if (x1 < to.x) {
            return new Point[] {from, new Point(x1, from.y), new Point(x1, to.y), to};
        }

        int x2 = to.x - WIRE_END - 10 * wire.getTo().getIndex();
        int middle = getPassage(wire);
        return new Point[] {from, new Point(x1, from.y), new Point(x1, middle), new Point(x2, middle),
            new Point(x2, to.y), to};
    }

    /**
     * Returns the height at which a wire goes back to the left. If one of the two components is above the other, the
     * wire passes just below the upper one, otherwise below both. This way it is not hidden behind them.
     *
     * @param wire a wire whose end is to the left of its start
     * @return the y coordinate of the long horizontal part
     **/
    private static int getPassage(Wire wire) {
        Rectangle from = getBounds(wire.getFrom().getOwner());
        Rectangle to = getBounds(wire.getTo().getOwner());
        int bottom = Math.min(from.y + from.height, to.y + to.height);
        if (bottom >= Math.max(from.y, to.y)) {             // side by side: there is no space between them
            bottom = Math.max(from.y + from.height, to.y + to.height);
        }
        return bottom + 8 * (wire.getFrom().getIndex() + 1);
    }
}
