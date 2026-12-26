/*
    File: Layout.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Loops, blocks and pins without a wire are allowed
    2026-12-24    Darian Coman  Every kind of output in the last column
*/

package circuitsim.logic;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.Geometry;
import circuitsim.model.OutputComponent;
import circuitsim.model.Pin;
import circuitsim.model.Wire;

/**
 * Arranges a circuit on the board, in columns from left to right: first the switches, then every component to the
 * right of all the components that feed it, and at the end the LEDs. In a loop this is not possible for all the wires,
 * so the ones that close a loop go back to the left and are not used to choose the columns.
 * <p>
 * The columns are filled from right to left, so the place of a component is already known when the components that
 * feed it are placed: each one goes as close as possible to the pins it feeds. A long wire is horizontal at the height
 * of its input pin, so in the columns it crosses no component may be at that height.
 * <p>
 * The height of a wire that goes back is known only at the end. If a component hides a wire, other orders of the
 * components are tried, and the best arrangement is kept.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Layout {

    /** The size of the board, and the space left at its sides. **/
    private static final int BOARD_WIDTH = 2000;
    private static final int BOARD_HEIGHT = 1400;
    private static final int MARGIN = 40;

    /** The space between two columns, where the wires go up and down. **/
    private static final int COLUMN_SPACE = 80;

    /** The space above a component, where its label is. **/
    private static final int LABEL_SPACE = 40;

    /** How many orders of the components are tried when a wire is hidden. **/
    private static final int ATTEMPTS = 100;

    /** The circuit to arrange. **/
    private final Circuit circuit;

    /** The components, in the order in which they are placed. **/
    private final List<Component> order;

    /** The column of each component. **/
    private final Map<Component, Integer> columns = new HashMap<Component, Integer>();

    /** The wires that close a loop. **/
    private final Set<Wire> returning = new HashSet<Wire>();

    /** The chosen height of the top of each component that was placed. **/
    private final Map<Component, Integer> tops = new HashMap<Component, Integer>();

    /** For each column, the heights of the wires that cross it. **/
    private final Map<Integer, List<Integer>> crossings = new HashMap<Integer, List<Integer>>();

    /** Whether no component may hide a wire. **/
    private boolean avoidWires;

    /**
     * Prepares the arrangement of a circuit.
     *
     * @param circuit the circuit
     **/
    public Layout(Circuit circuit) {
        this.circuit = circuit;
        this.order = new ArrayList<Component>(circuit.getComponents());
    }

    /**
     * Moves every component to its place.
     *
     * @return false if the circuit does not fit on the board; the components are then where they were
     **/
    public boolean arrange() {
        if (order.isEmpty()) {
            return true;
        }
        Map<Component, Point> best = getPlaces();
        int fewest = Integer.MAX_VALUE;                     // hidden wires in the best arrangement
        Random random = new Random(1);                      // the same circuit always gets the same arrangement
        for (int attempt = 0; attempt < ATTEMPTS && fewest > 0; attempt++) {
            if (attempt > 0) {
                Collections.shuffle(order, random);
            }
            if (tryOrder()) {
                int hidden = countHiddenWires();
                if (hidden < fewest) {
                    fewest = hidden;
                    best = getPlaces();
                }
            }
        }
        for (Component component : best.keySet()) {
            component.moveTo(best.get(component).x, best.get(component).y);
        }
        return fewest < Integer.MAX_VALUE;
    }

    /**
     * Remembers where the components are now.
     *
     * @return the place of each component
     **/
    private Map<Component, Point> getPlaces() {
        Map<Component, Point> places = new HashMap<Component, Point>();
        for (Component component : order) {
            places.put(component, new Point(component.getX(), component.getY()));
        }
        return places;
    }

    /**
     * Arranges the components in the present order.
     *
     * @return false if they do not fit on the board
     **/
    private boolean tryOrder() {
        columns.clear();
        returning.clear();
        int last = 0;
        for (Component component : order) {
            last = Math.max(last, findColumn(component, new HashSet<Component>()));
        }
        for (Component component : order) {
            if (component instanceof OutputComponent) {
                columns.put(component, last);               // all the LEDs under each other
            }
        }
        avoidWires = true;
        placeAll(last);
        if (getTotalHeight() > BOARD_HEIGHT) {
            avoidWires = false;                             // closer together, but some wires are hidden
            placeAll(last);
        }
        return getTotalHeight() <= BOARD_HEIGHT && moveAll(last) <= BOARD_WIDTH;
    }

    /**
     * Chooses the height of every component, column by column from right to left.
     *
     * @param last the last column
     **/
    private void placeAll(int last) {
        tops.clear();
        crossings.clear();
        for (int column = last; column >= 0; column--) {
            for (Component component : order) {
                if (columns.get(component) == column) {
                    place(component, column);
                }
            }
        }
    }

    /**
     * Finds the column of a component: one more than the largest column of the components that feed it. A wire that
     * comes from a component whose column is still being searched closes a loop.
     *
     * @param component the component
     * @param searched  the components whose columns are being searched
     * @return its column, 0 for a component without wires at its inputs
     **/
    private int findColumn(Component component, Set<Component> searched) {
        if (!columns.containsKey(component)) {
            searched.add(component);
            int column = 0;
            for (Pin input : component.getInputs()) {
                if (input.isConnected() && searched.contains(input.getWire().getFrom().getOwner())) {
                    returning.add(input.getWire());
                } else if (input.isConnected()) {
                    column = Math.max(column, findColumn(input.getWire().getFrom().getOwner(), searched) + 1);
                }
            }
            searched.remove(component);
            columns.put(component, column);
        }
        return columns.get(component);
    }

    /**
     * Chooses the height of a component and remembers which columns its wires will cross.
     *
     * @param component the component
     * @param column    its column
     **/
    private void place(Component component, int column) {
        int wanted = findWantedTop(component);
        int distance = 0;
        while (!isFree(component, column, wanted - distance) && !isFree(component, column, wanted + distance)) {
            distance += Geometry.GRID;
        }
        int top = isFree(component, column, wanted - distance) ? wanted - distance : wanted + distance;
        tops.put(component, top);
        for (Pin input : component.getInputs()) {
            if (input.isConnected() && !returning.contains(input.getWire())) {
                int from = columns.get(input.getWire().getFrom().getOwner());
                for (int crossed = from + 1; crossed < column; crossed++) {
                    crossings.computeIfAbsent(crossed, key -> new ArrayList<Integer>()).add(top + getOffset(input));
                }
            }
        }
    }

    /**
     * Calculates the best height: the outputs at the average height of the pins they feed.
     *
     * @param component the component
     * @return the top of the component, on the grid
     **/
    private int findWantedTop(Component component) {
        int heights = 0;
        int offsets = 0;
        int count = 0;
        for (Wire wire : circuit.getWires()) {
            Component fed = wire.getTo().getOwner();
            if (wire.getFrom().getOwner() == component && tops.containsKey(fed)) {
                heights += tops.get(fed) + getOffset(wire.getTo());
                offsets += getOffset(wire.getFrom());
                count++;
            }
        }
        int top = count == 0 ? -getHeight(component) / 2 : heights / count - offsets / count;
        return Math.floorDiv(top + Geometry.GRID / 2, Geometry.GRID) * Geometry.GRID;
    }

    /**
     * Tells whether a component can be placed at a height.
     *
     * @param component the component
     * @param column    its column
     * @param top       the height of its top
     * @return false if it would touch another component of the column or hide a wire
     **/
    private boolean isFree(Component component, int column, int top) {
        int bottom = top + getHeight(component);
        for (Component other : tops.keySet()) {
            if (columns.get(other) == column && top < tops.get(other) + getHeight(other) + LABEL_SPACE
                    && tops.get(other) < bottom + LABEL_SPACE) {
                return false;
            }
        }
        for (int height : crossings.getOrDefault(column, new ArrayList<Integer>())) {
            if (avoidWires && height > top - LABEL_SPACE / 2 && height < bottom + Geometry.GRID / 2) {
                return false;
            }
        }
        return true;
    }

    /**
     * Calculates the height of the whole circuit, with the space above and below it.
     *
     * @return the height, in pixels
     **/
    private int getTotalHeight() {
        int lowest = Integer.MIN_VALUE;
        for (Component component : tops.keySet()) {
            lowest = Math.max(lowest, tops.get(component) + getHeight(component));
        }
        return lowest - Collections.min(tops.values()) + 2 * MARGIN;
    }

    /**
     * Gives the components their real coordinates, with the highest one at the top of the board. A column is as wide
     * as its widest component, and all its components end at the same line, so no wire goes down through one of them.
     *
     * @param last the last column
     * @return the width of the whole circuit, in pixels
     **/
    private int moveAll(int last) {
        int highest = Collections.min(tops.values());
        int left = MARGIN;
        for (int column = 0; column <= last; column++) {
            int width = 0;
            for (Component component : order) {
                if (columns.get(component) == column) {
                    width = Math.max(width, Geometry.getBounds(component).width);
                }
            }
            for (Component component : order) {
                if (columns.get(component) == column) {
                    int x = left + width - Geometry.getBounds(component).width;
                    component.moveTo(x, tops.get(component) - highest + MARGIN);
                }
            }
            left += width + COLUMN_SPACE;
        }
        return left - COLUMN_SPACE + MARGIN;
    }

    /**
     * Counts the wires that pass behind a component, with the components where they are now.
     *
     * @return the number of hidden wires
     **/
    private int countHiddenWires() {
        int count = 0;
        for (Wire wire : circuit.getWires()) {
            if (isHidden(wire)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Tells whether a wire passes behind a component that it does not touch.
     *
     * @param wire the wire
     * @return true if a part of it cannot be seen
     **/
    private boolean isHidden(Wire wire) {
        Point[] path = Geometry.getWirePath(wire);
        for (int i = 1; i < path.length; i++) {
            Rectangle part = new Rectangle(path[i - 1]);
            part.add(path[i]);
            part.grow(1, 1);                                // a line has no area, so it would intersect nothing
            for (Component component : order) {
                if (!wire.isAttachedTo(component) && part.intersects(Geometry.getBounds(component))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Returns the height of a component on the board.
     *
     * @param component the component
     * @return the height, in pixels
     **/
    private int getHeight(Component component) {
        return Geometry.getBounds(component).height;
    }

    /**
     * Returns how far a pin is below the top of its component.
     *
     * @param pin the pin
     * @return the distance, in pixels
     **/
    private int getOffset(Pin pin) {
        return Geometry.getPinLocation(pin).y - pin.getOwner().getY();
    }
}
