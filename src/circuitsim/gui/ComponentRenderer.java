/*
    File: ComponentRenderer.java

    Date          Author        Changes
    2026-12-22    Darian Coman  Created
    2026-12-22    Darian Coman  New wire and target pins
    2026-12-22    Darian Coman  New look, wires with right angles
    2026-12-23    Darian Coman  Gate symbols, a colour for each gate
    2026-12-24    Darian Coman  XNOR, display, flip-flop and gates with more inputs
    2026-12-24    Darian Coman  Blocks; drawing a whole circuit
    2026-12-24    Darian Coman  Sizes and wire paths moved to Geometry
    2026-12-24    Darian Coman  Buses, number input and display, splitter, joiner
    2026-12-24    Darian Coman  Larger components
    2026-12-24    Darian Coman  Several selected components
*/

package circuitsim.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.geom.QuadCurve2D;
import java.util.Collection;
import java.util.List;

import circuitsim.model.Adder;
import circuitsim.model.BoxComponent;
import circuitsim.model.BusAdapter;
import circuitsim.model.Circuit;
import circuitsim.model.Clock;
import circuitsim.model.ClockedComponent;
import circuitsim.model.Component;
import circuitsim.model.ComponentType;
import circuitsim.model.DFlipFlop;
import circuitsim.model.Gate;
import circuitsim.model.Geometry;
import circuitsim.model.InputComponent;
import circuitsim.model.Led;
import circuitsim.model.NumberDisplay;
import circuitsim.model.NumberInput;
import circuitsim.model.Pin;
import circuitsim.model.PinType;
import circuitsim.model.PushButton;
import circuitsim.model.SevenSegmentDisplay;
import circuitsim.model.SubCircuit;
import circuitsim.model.Switch;
import circuitsim.model.Wire;

/**
 * Knows how every component and wire looks: its size, the position of its pins and how to draw it.
 * <p>
 * The board also uses these sizes and positions to find what is under the mouse, so what the user sees
 * and what the user can click always match.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ComponentRenderer {

    /** Colour of a pin or wire that carries a 1. **/
    private static final Color ON = new Color(30, 160, 60);

    /** Colour of a wire that carries a 0. **/
    private static final Color OFF = new Color(150, 150, 150);

    /** Background of switches, push buttons and clocks. **/
    private static final Color INPUT_FILL = new Color(214, 240, 240);

    /** Diameter of a pin, in pixels. **/
    private static final int PIN_SIZE = 8;

    /** Returned when no bit of an input was clicked. **/
    public static final int NO_BIT = -1;

    /** Colour of a wire with several bits. **/
    private static final Color BUS = new Color(112, 70, 170);

    /** Colour of the grid. **/
    private static final Color GRID_COLOR = new Color(236, 238, 242);

    /** The colour of a lit segment of the display. **/
    private static final Color SEGMENT_ON = new Color(255, 82, 66);

    /** The colour of a dark segment of the display. **/
    private static final Color SEGMENT_OFF = new Color(70, 76, 86);

    /**
     * Which segments are lit for the digits 0 to F, one bit for each: top, middle, bottom, left top, right top,
     * left bottom and right bottom, starting with the lowest bit.
     **/
    private static final int[] SEGMENTS = {
        0b1111101, 0b1010000, 0b0110111, 0b1010111, 0b1011010, 0b1001111, 0b1101111, 0b1010001,
        0b1111111, 0b1011111, 0b1111011, 0b1101110, 0b0101101, 0b1110110, 0b0101111, 0b0101011
    };

    // ---------- where things are ----------

    /**
     * Returns the place a component takes on the board, without its label.
     *
     * @param component the component
     * @return the rectangle of the component, in pixels
     **/
    public Rectangle getBounds(Component component) {
        return Geometry.getBounds(component);
    }

    /**
     * Returns the centre of a pin.
     *
     * @param pin the pin to look for
     * @return the position of the pin on the board
     **/
    public Point getPinLocation(Pin pin) {
        return Geometry.getPinLocation(pin);
    }

    /**
     * Returns the inner part of a switch or push button, the part that operates it when it is clicked.
     *
     * @param component the switch or push button
     * @return the rectangle of the button area
     **/
    public Rectangle getButtonArea(InputComponent component) {
        Rectangle b = getBounds(component);
        if (component instanceof PushButton) {
            return new Rectangle(b.x + 7, b.y + 7, 26, 26);
        }
        return new Rectangle(b.x + 12, b.y + 10, 36, 20);
    }

    /**
     * Finds the bit of an input that the user clicked.
     *
     * @param component a switch, a push button or a number input
     * @param p         the clicked point
     * @return the bit, always 0 for a switch or a push button; {@link #NO_BIT} if the click was next to it
     **/
    public int getBitAt(InputComponent component, Point p) {
        if (component instanceof NumberInput) {
            for (int bit = 0; bit < component.getBits(); bit++) {
                if (Geometry.getBitArea((NumberInput) component, bit).contains(p)) {
                    return bit;
                }
            }
            return NO_BIT;
        }
        return getButtonArea(component).contains(p) ? 0 : NO_BIT;
    }

    /**
     * Returns the points a wire goes through.
     *
     * @param wire the wire
     * @return the points, from the output pin to the input pin
     **/
    public Point[] getWirePath(Wire wire) {
        return Geometry.getWirePath(wire);
    }

    // ---------- drawing ----------

    /**
     * Draws the grid, then the wires of a circuit, then its components, so that the components are on top.
     *
     * @param g        the object to draw with
     * @param circuit  the circuit
     * @param selected the components or the wire with a blue frame; empty if nothing is selected
     * @param size     the size of the place that is covered with the grid
     **/
    public void drawCircuit(Graphics2D g, Circuit circuit, Collection<?> selected, Dimension size) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(GRID_COLOR);
        for (int x = 0; x < size.width; x += CircuitCanvas.GRID_SIZE) {
            g.drawLine(x, 0, x, size.height);
        }
        for (int y = 0; y < size.height; y += CircuitCanvas.GRID_SIZE) {
            g.drawLine(0, y, size.width, y);
        }
        for (Wire wire : circuit.getWires()) {
            drawWire(g, wire, selected.contains(wire));
        }
        for (Component component : circuit.getComponents()) {
            draw(g, component, selected.contains(component));
        }
    }

    /**
     * Draws a wire, green if it carries a 1 and grey if it carries a 0. A bus is thick and violet.
     *
     * @param g        the object to draw with
     * @param wire     the wire to draw
     * @param selected true to draw it in the colour of the selection
     **/
    public void drawWire(Graphics2D g, Wire wire, boolean selected) {
        setLineOf(g, wire.getFrom());
        if (selected) {
            g.setColor(Theme.BLUE);
        }
        Point[] path = getWirePath(wire);
        for (int i = 1; i < path.length; i++) {
            g.drawLine(path[i - 1].x, path[i - 1].y, path[i].x, path[i].y);
        }
    }

    /**
     * Draws a component with its label and its pins.
     *
     * @param g         the object to draw with
     * @param component the component to draw
     * @param selected  true to add the blue frame of the selection
     **/
    public void draw(Graphics2D g, Component component, boolean selected) {
        Rectangle b = getBounds(component);
        g.setFont(Theme.BOLD);
        g.setStroke(new BasicStroke(2));

        if (component instanceof Led) {
            drawLed(g, (Led) component, b);
        } else if (component instanceof Gate) {
            drawGate(g, (Gate) component, b);
        } else {
            g.setColor(getBoxFill(component));
            g.fillRect(b.x, b.y, b.width, b.height);
            g.setColor(Theme.INK);
            g.drawRect(b.x, b.y, b.width, b.height);
        }

        if (component instanceof Clock) {
            drawClock(g, b);
        } else if (component instanceof DFlipFlop) {
            drawFlipFlop(g, b, component.getLabel().isEmpty());
        } else if (component instanceof SevenSegmentDisplay) {
            drawDisplay(g, (SevenSegmentDisplay) component, b);
        } else if (component instanceof BoxComponent) {
            drawBox(g, (BoxComponent) component, b);
        } else if (component instanceof NumberInput) {
            drawBits(g, (NumberInput) component);
        } else if (component instanceof NumberDisplay) {
            drawNumber(g, (NumberDisplay) component, b);
        } else if (component instanceof BusAdapter) {
            drawAdapter(g, component, b);
        } else if (component instanceof InputComponent) {
            drawButton(g, (InputComponent) component);
        }

        g.setColor(Theme.INK);
        if (component instanceof Led) {
            g.drawString(component.getLabel(), b.x + b.width + 6, b.y + b.height / 2 + 5);
        } else {
            drawCentered(g, component.getLabel(), b.x + b.width / 2, b.y - 9);
        }
        drawPins(g, component.getInputs(), !component.getLabel().isEmpty());
        drawPins(g, component.getOutputs(), !component.getLabel().isEmpty());

        if (selected) {
            g.setStroke(new BasicStroke(2));
            g.setColor(Theme.BLUE);
            g.drawRect(b.x - 5, b.y - 5, b.width + 10, b.height + 10);
        }
    }

    /**
     * Draws the wire that the user is drawing: a dashed line from a pin to the mouse.
     *
     * @param g     the object to draw with
     * @param start the pin where the wire starts
     * @param mouse the position of the mouse
     **/
    public void drawNewWire(Graphics2D g, Pin start, Point mouse) {
        Point from = getPinLocation(start);
        g.setColor(Theme.BLUE);
        g.setStroke(new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] {8, 6}, 0));
        g.drawLine(from.x, from.y, mouse.x, mouse.y);
    }

    /**
     * Draws the frame that selects several components.
     *
     * @param g    the object to draw with
     * @param area the place inside the frame
     **/
    public void drawFrame(Graphics2D g, Rectangle area) {
        g.setColor(new Color(Theme.BLUE.getRed(), Theme.BLUE.getGreen(), Theme.BLUE.getBlue(), 30));
        g.fillRect(area.x, area.y, area.width, area.height);
        g.setColor(Theme.BLUE);
        g.setStroke(new BasicStroke(1));
        g.drawRect(area.x, area.y, area.width, area.height);
    }

    /**
     * Draws a ring around a pin, to show that the new wire can end there.
     *
     * @param g   the object to draw with
     * @param pin the pin to highlight
     **/
    public void drawTarget(Graphics2D g, Pin pin) {
        Point p = getPinLocation(pin);
        g.setColor(Theme.BLUE);
        g.setStroke(new BasicStroke(2));
        g.drawOval(p.x - PIN_SIZE, p.y - PIN_SIZE, 2 * PIN_SIZE, 2 * PIN_SIZE);
    }

    /**
     * Draws an LED: a circle, bright green when it is lit.
     *
     * @param g   the object to draw with
     * @param led the LED to draw
     * @param b   the rectangle of the LED
     **/
    private void drawLed(Graphics2D g, Led led, Rectangle b) {
        if (led.isLit()) {
            g.setColor(new Color(90, 230, 90));
        } else {
            g.setColor(new Color(225, 225, 225));
        }
        g.fillOval(b.x + 4, b.y + 4, b.width - 8, b.height - 8);
        g.setColor(Theme.INK);
        g.drawOval(b.x + 4, b.y + 4, b.width - 8, b.height - 8);
    }

    /**
     * Draws a gate with its standard symbol and the short lines between the symbol and the pins.
     *
     * @param g    the object to draw with
     * @param gate the gate to draw
     * @param b    the rectangle of the gate
     **/
    private void drawGate(Graphics2D g, Gate gate, Rectangle b) {
        ComponentType type = gate.getType();
        int middle = b.y + b.height / 2;

        for (Pin pin : gate.getInputs()) {
            Point p = getPinLocation(pin);
            setLineOf(g, pin);
            g.drawLine(p.x, p.y, p.x + 30, p.y);            // the symbol covers the end of the line
        }
        setLineOf(g, gate.getOutputs().get(0));
        g.drawLine(b.x + 70, middle, b.x + b.width, middle);
        g.setStroke(new BasicStroke(2));

        Path2D symbol = getSymbol(gate, b);
        g.setColor(getFill(type));
        g.fill(symbol);
        g.setColor(Theme.INK);
        g.draw(symbol);
        if (type == ComponentType.XOR || type == ComponentType.XNOR) {      // the second curve
            int margin = getSymbolMargin(gate);
            g.draw(new QuadCurve2D.Double(b.x + 6, b.y + margin, b.x + 22, middle, b.x + 6, b.y + b.height - margin));
        }
        if (type == ComponentType.NOT || type == ComponentType.NAND || type == ComponentType.NOR
                || type == ComponentType.XNOR) {
            g.setColor(Color.WHITE);                        // the small circle means "inverted"
            g.fillOval(b.x + 76, middle - 5, 10, 10);
            g.setColor(Theme.INK);
            g.drawOval(b.x + 76, middle - 5, 10, 10);
        }

        if (!gate.getLabel().isEmpty()) {                   // the small pictures in the palette have no text
            g.setFont(Theme.SMALL);
            drawCentered(g, type.getDisplayName(), b.x + (type == ComponentType.NOT ? 40 : 47), middle + 4);
            g.setFont(Theme.BOLD);
        }
    }

    /**
     * Returns the space above and below the symbol of a gate. The pins of a gate with 3 or 4 inputs are further
     * apart, so its symbol is taller.
     *
     * @param gate the gate
     * @return the space, in pixels
     **/
    private int getSymbolMargin(Gate gate) {
        return gate.getInputs().size() > 2 ? 3 : 10;
    }

    /**
     * Returns the outline of the symbol of a gate: round on the right for AND, a triangle for NOT, and pointed
     * with a curved left side for the others. NAND looks like AND.
     *
     * @param gate the gate
     * @param b    the rectangle of the gate
     * @return the outline
     **/
    private Path2D getSymbol(Gate gate, Rectangle b) {
        ComponentType type = gate.getType();
        int top = b.y + getSymbolMargin(gate);
        int middle = b.y + b.height / 2;
        int bottom = b.y + b.height - getSymbolMargin(gate);
        Path2D symbol = new Path2D.Double();
        if (type == ComponentType.AND || type == ComponentType.NAND) {
            symbol.moveTo(b.x + 16, bottom);
            symbol.lineTo(b.x + 16, top);
            symbol.append(new Arc2D.Double(b.x + 16, top, 60, bottom - top, 90, -180, Arc2D.OPEN), true);
        } else if (type == ComponentType.NOT) {
            symbol.moveTo(b.x + 20, top);
            symbol.lineTo(b.x + 76, middle);
            symbol.lineTo(b.x + 20, bottom);
        } else {
            symbol.moveTo(b.x + 14, top);
            symbol.lineTo(b.x + 30, top);
            symbol.quadTo(b.x + 60, top, b.x + 76, middle);
            symbol.quadTo(b.x + 60, bottom, b.x + 30, bottom);
            symbol.lineTo(b.x + 14, bottom);
            symbol.quadTo(b.x + 30, middle, b.x + 14, top);
        }
        symbol.closePath();
        return symbol;
    }

    /**
     * Returns the background colour of a kind of gate. No gate is green, because green means 1.
     *
     * @param type the type of the gate
     * @return the colour
     **/
    private Color getFill(ComponentType type) {
        switch (type) {
            case AND:
                return new Color(176, 212, 255);        // blue
            case OR:
                return new Color(255, 224, 130);        // yellow
            case NOT:
                return new Color(255, 190, 200);        // pink
            case NAND:
                return new Color(140, 170, 245);        // dark blue
            case NOR:
                return new Color(255, 183, 110);        // orange
            case XNOR:
                return new Color(240, 178, 232);        // violet
            default:
                return new Color(214, 190, 250);        // purple, for XOR
        }
    }

    /**
     * Draws the inner part of a switch or push button: a switch has a knob that slides from left (0) to right (1),
     * and a push button is round and becomes smaller while it is held down.
     *
     * @param g         the object to draw with
     * @param component the switch or push button to draw
     **/
    private void drawButton(Graphics2D g, InputComponent component) {
        Rectangle a = getButtonArea(component);
        boolean on = component.getValue();
        g.setStroke(new BasicStroke(1));

        if (component instanceof Switch) {
            g.setColor(colorOf(on));
            g.fillRoundRect(a.x, a.y, a.width, a.height, a.height, a.height);
            g.setColor(Color.WHITE);
            g.fillOval(on ? a.x + a.width - 18 : a.x + 2, a.y + 2, 16, 16);
        } else {
            g.setColor(on ? new Color(200, 236, 205) : new Color(230, 230, 230));
            g.fillOval(a.x, a.y, a.width, a.height);
            g.setColor(Theme.INK);
            g.drawOval(a.x, a.y, a.width, a.height);
            int border = on ? 6 : 4;
            g.setColor(colorOf(on));
            g.fillOval(a.x + border, a.y + border, a.width - 2 * border, a.height - 2 * border);
        }
    }

    /**
     * Returns the background of a component drawn as a box.
     *
     * @param component the component
     * @return its colour
     **/
    private Color getBoxFill(Component component) {
        if (component.getType().getGroup().equals("MEMORY")) {
            return new Color(190, 232, 190);            // green
        }
        if (component instanceof SevenSegmentDisplay || component instanceof NumberDisplay) {
            return new Color(45, 50, 58);               // almost black, like a real display
        }
        if (component instanceof SubCircuit) {
            return new Color(255, 247, 222);            // cream
        }
        if (component.getType().getGroup().equals("BUSES")) {
            return new Color(232, 222, 248);            // light violet, like the wires with several bits
        }
        return INPUT_FILL;
    }

    /**
     * Draws the names of the pins of a flip-flop, and the small triangle that marks the clock input.
     *
     * @param g    where to draw
     * @param b    the place of the flip-flop
     * @param icon true for the small picture in the palette, which has no text
     **/
    private void drawFlipFlop(Graphics2D g, Rectangle b, boolean icon) {
        int y = b.y + b.height * 3 / 4;
        g.drawLine(b.x, y - 8, b.x + 12, y);
        g.drawLine(b.x + 12, y, b.x, y + 8);
        if (!icon) {
            g.setFont(Theme.SMALL);
            g.drawString("D", b.x + 12, b.y + b.height / 4 + 4);
            g.drawString("CLK", b.x + 17, y + 4);
            g.drawString("Q", b.x + b.width - 22, b.y + b.height / 4 + 4);
            g.drawString("NQ", b.x + b.width - 29, y + 4);
            g.setFont(Theme.BOLD);
        }
    }

    /**
     * Draws the title of a block or a larger component in a dark strip at the top, and the names of its pins. The
     * clock input gets the usual small triangle.
     *
     * @param g   where to draw
     * @param box the component
     * @param b   its place
     **/
    private void drawBox(Graphics2D g, BoxComponent box, Rectangle b) {
        g.setColor(Theme.ACCENT);
        g.fillRect(b.x + 1, b.y + 1, b.width - 2, Geometry.BLOCK_HEADER - 1);
        if (box.getLabel().isEmpty()) {                         // the small picture in the palette
            if (!(box instanceof SubCircuit)) {
                g.setColor(Theme.INK);
                g.setFont(Theme.BOLD.deriveFont(b.height * 0.28f));
                String symbol = box.getType().getLabelPrefix();
                drawCentered(g, symbol, b.x + b.width / 2, b.y + Geometry.BLOCK_HEADER / 2 + b.height * 3 / 5);
                g.setFont(Theme.BOLD);
            }
            return;
        }
        g.setFont(Theme.SMALL);
        g.setColor(Color.WHITE);
        drawCentered(g, box.getTitle(), b.x + b.width / 2, b.y + 17);
        g.setColor(Theme.INK);
        for (Pin pin : box.getInputs()) {
            int y = getPinLocation(pin).y;
            boolean isClock = box instanceof ClockedComponent && pin.getIndex() == box.getInputs().size() - 1;
            if (isClock) {
                g.drawLine(b.x, y - 6, b.x + 10, y);
                g.drawLine(b.x + 10, y, b.x, y + 6);
            }
            g.drawString(box.getPinLabel(pin), b.x + (isClock ? 14 : 10), y + 4);
        }
        for (Pin pin : box.getOutputs()) {
            String name = box.getPinLabel(pin);
            g.drawString(name, b.x + b.width - 10 - g.getFontMetrics().stringWidth(name), getPinLocation(pin).y + 4);
        }
        g.setFont(Theme.BOLD);
    }

    /**
     * Draws the bits of a number input next to each other, the highest at the left.
     *
     * @param g     the object to draw with
     * @param input the number input
     **/
    private void drawBits(Graphics2D g, NumberInput input) {
        g.setStroke(new BasicStroke(1));
        g.setFont(Theme.SMALL);
        for (int bit = 0; bit < input.getBits(); bit++) {
            Rectangle a = Geometry.getBitArea(input, bit);
            boolean on = ((input.getNumber() >> bit) & 1) == 1;
            g.setColor(on ? ON : Color.WHITE);
            g.fillRect(a.x, a.y, a.width, a.height);
            g.setColor(Theme.INK);
            g.drawRect(a.x, a.y, a.width, a.height);
            g.setColor(on ? Color.WHITE : Theme.INK);
            drawCentered(g, on ? "1" : "0", a.x + a.width / 2, a.y + 15);
        }
        g.setFont(Theme.BOLD);
    }

    /**
     * Draws the value of a number display: hexadecimal, and decimal under it.
     *
     * @param g       the object to draw with
     * @param display the number display
     * @param b       its rectangle
     **/
    private void drawNumber(Graphics2D g, NumberDisplay display, Rectangle b) {
        Pin input = display.getInputs().get(0);
        g.setColor(SEGMENT_ON);
        drawCentered(g, input.getText(), b.x + b.width / 2, b.y + 18);
        g.setFont(Theme.SMALL);
        g.setColor(Color.WHITE);
        drawCentered(g, "= " + input.getNumber(), b.x + b.width / 2, b.y + 34);
        g.setFont(Theme.BOLD);
    }

    /**
     * Draws the inside of a splitter or joiner: a line from the bus to every part, and the bits of the parts.
     *
     * @param g         the object to draw with
     * @param component the splitter or joiner
     * @param b         its rectangle
     **/
    private void drawAdapter(Graphics2D g, Component component, Rectangle b) {
        boolean isSplitter = component.getType() == ComponentType.SPLITTER;
        List<Pin> parts = isSplitter ? component.getOutputs() : component.getInputs();
        Point bus = getPinLocation((isSplitter ? component.getInputs() : component.getOutputs()).get(0));
        int middle = isSplitter ? b.x + 16 : b.x + b.width - 16;
        int first = getPinLocation(parts.get(0)).y;
        int last = getPinLocation(parts.get(parts.size() - 1)).y;
        g.setColor(BUS);
        g.setStroke(new BasicStroke(4));
        g.drawLine(bus.x, bus.y, middle, bus.y);
        g.drawLine(middle, first, middle, last);
        g.setStroke(new BasicStroke(1));
        g.setFont(Theme.SMALL);
        for (Pin part : parts) {
            Point p = getPinLocation(part);
            g.setColor(BUS);
            g.drawLine(middle, p.y, isSplitter ? middle + 6 : middle - 6, p.y);
            if (!component.getLabel().isEmpty()) {
                String bits = component.getPinLabel(part);
                int width = g.getFontMetrics().stringWidth(bits);
                g.setColor(Theme.INK);
                g.drawString(bits, isSplitter ? b.x + b.width - 6 - width : b.x + 6, p.y + 4);
            }
        }
        g.setFont(Theme.BOLD);
    }

    /**
     * Draws the seven segments of a display; the ones that belong to the digit are lit.
     *
     * @param g       where to draw
     * @param display the display
     * @param b       its place
     **/
    private void drawDisplay(Graphics2D g, SevenSegmentDisplay display, Rectangle b) {
        int lit = SEGMENTS[display.getDigit()];
        int left = b.x + 28;
        int right = b.x + 58;
        int[] rows = {b.y + 12, b.y + 40, b.y + 68};            // the three horizontal segments
        g.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int row = 0; row < 3; row++) {
            g.setColor(isLit(lit, row) ? SEGMENT_ON : SEGMENT_OFF);
            g.drawLine(left + 6, rows[row], right - 6, rows[row]);
        }
        for (int i = 0; i < 4; i++) {                           // left top, right top, left bottom, right bottom
            int x = (i % 2 == 0) ? left : right;
            g.setColor(isLit(lit, 3 + i) ? SEGMENT_ON : SEGMENT_OFF);
            g.drawLine(x, rows[i / 2] + 6, x, rows[i / 2 + 1] - 6);
        }
        g.setStroke(new BasicStroke(2));
    }

    /**
     * Reads one bit of the pattern of a digit.
     *
     * @param pattern the pattern, from {@link #SEGMENTS}
     * @param segment the number of the segment, from 0 to 6
     * @return true if the segment is lit
     **/
    private boolean isLit(int pattern, int segment) {
        return ((pattern >> segment) & 1) == 1;
    }

    /**
     * Draws the square wave inside a clock.
     *
     * @param g the object to draw with
     * @param b the rectangle of the clock
     **/
    private void drawClock(Graphics2D g, Rectangle b) {
        int[] xs = {12, 21, 21, 30, 30, 39, 39, 48};
        int[] ys = {27, 27, 13, 13, 27, 27, 13, 13};
        for (int i = 1; i < xs.length; i++) {
            g.drawLine(b.x + xs[i - 1], b.y + ys[i - 1], b.x + xs[i], b.y + ys[i]);
        }
    }

    /**
     * Draws pins as small circles, green for 1 and white for 0. A pin with several bits is a square, and the value of
     * an output with several bits is written next to it.
     *
     * @param g        the object to draw with
     * @param pins     the pins to draw
     * @param withText false for the small pictures in the palette
     **/
    private void drawPins(Graphics2D g, List<Pin> pins, boolean withText) {
        g.setStroke(new BasicStroke(1));
        for (Pin pin : pins) {
            Point p = getPinLocation(pin);
            boolean isBus = pin.getBits() > 1;
            int arc = isBus ? 0 : PIN_SIZE;                 // a rounded square with these arcs is a circle
            g.setColor(isBus ? BUS : pin.getValue() ? ON : Color.WHITE);
            g.fillRoundRect(p.x - PIN_SIZE / 2, p.y - PIN_SIZE / 2, PIN_SIZE, PIN_SIZE, arc, arc);
            g.setColor(Theme.INK);
            g.drawRoundRect(p.x - PIN_SIZE / 2, p.y - PIN_SIZE / 2, PIN_SIZE, PIN_SIZE, arc, arc);
            if (isBus && withText && pin.getType() == PinType.OUTPUT) {
                g.setFont(Theme.SMALL);
                g.setColor(BUS);
                g.drawString(pin.getText(), p.x + 6, p.y - 5);
                g.setFont(Theme.BOLD);
            }
        }
    }

    /**
     * Draws a text centred horizontally around a point.
     *
     * @param g    the object to draw with
     * @param text the text to draw
     * @param x    the middle of the text
     * @param y    the line the text stands on
     **/
    private void drawCentered(Graphics2D g, String text, int x, int y) {
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, x - metrics.stringWidth(text) / 2, y);
    }

    /**
     * Returns the colour that stands for a value.
     *
     * @param value the value of a pin or wire
     * @return green for 1, grey for 0
     **/
    private Color colorOf(boolean value) {
        return value ? ON : OFF;
    }

    /**
     * Prepares the colour and the thickness of the line at a pin. A bus is thicker than a normal wire and always has
     * the same colour, because it has more than two values.
     *
     * @param g   the object to draw with
     * @param pin the pin
     **/
    private void setLineOf(Graphics2D g, Pin pin) {
        boolean isBus = pin.getBits() > 1;
        g.setColor(isBus ? BUS : colorOf(pin.getValue()));
        g.setStroke(new BasicStroke(isBus ? 4 : 2));
    }
}
