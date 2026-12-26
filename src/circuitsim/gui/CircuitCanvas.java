/*
    File: CircuitCanvas.java

    Date          Author        Changes
    2026-12-22    Darian Coman  Created
    2026-12-22    Darian Coman  Editing with the mouse, right-click menu
    2026-12-22    Darian Coman  Operating switches and push buttons
    2026-12-22    Darian Coman  New look
    2026-12-24    Darian Coman  Every change is a command that can be undone; number of inputs
    2026-12-24    Darian Coman  Blocks
    2026-12-24    Darian Coman  Takes the keyboard back from the assistant
    2026-12-24    Darian Coman  Settings, number inputs and buses
    2026-12-24    Darian Coman  Contents of the memories
    2026-12-24    Darian Coman  Zoom, several selected components, copy and paste
*/

package circuitsim.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.swing.AbstractAction;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import circuitsim.edit.AddComponentCommand;
import circuitsim.edit.ConnectCommand;
import circuitsim.edit.DisconnectCommand;
import circuitsim.edit.GroupCommand;
import circuitsim.edit.MoveCommand;
import circuitsim.edit.PartCopier;
import circuitsim.edit.PasteCommand;
import circuitsim.edit.RemoveComponentCommand;
import circuitsim.edit.RenameCommand;
import circuitsim.edit.SettingsCommand;
import circuitsim.exceptions.CircuitException;
import circuitsim.model.BlockDefinition;
import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.ComponentFactory;
import circuitsim.model.ComponentType;
import circuitsim.model.Geometry;
import circuitsim.model.InputComponent;
import circuitsim.model.Interactive;
import circuitsim.model.Memory;
import circuitsim.model.NumberInput;
import circuitsim.model.Pin;
import circuitsim.model.PinType;
import circuitsim.model.SubCircuit;
import circuitsim.model.Wire;

/**
 * The board: draws the grid and the circuit, and lets the user edit and operate the circuit with the mouse.
 * <p>
 * How each component looks and where its pins are is decided by the {@link ComponentRenderer}. The rules
 * for labels and wires are checked by the {@link Circuit}; the board only shows the message of the exception.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class CircuitCanvas extends JPanel {

    private static final long serialVersionUID = 1L;

    /** Distance between two lines of the grid, in pixels. **/
    public static final int GRID_SIZE = Geometry.GRID;

    /** How close to a pin a click must be, in pixels. **/
    private static final int PIN_REACH = 6;

    /** How close to a wire a click must be, in pixels. **/
    private static final int WIRE_REACH = 4;

    /** The window, which shows the status messages. **/
    private final MainFrame frame;

    /** Draws the components and the wires. **/
    private final ComponentRenderer renderer = new ComponentRenderer();

    /** The circuit shown on the board. **/
    private Circuit circuit = new Circuit();

    /** The size of the board, without enlargement, in pixels. **/
    private static final Dimension BOARD = new Dimension(2000, 1400);

    /** How far a copy is from the original, in pixels. **/
    private static final int COPY_DISTANCE = 2 * GRID_SIZE;

    /** What is selected. **/
    private final Selection selection = new Selection();

    /** How much the board is enlarged. **/
    private final BoardZoom zoom = new BoardZoom(this, BOARD);

    /** Turns parts of the circuit into text and back. **/
    private final PartCopier copier = new PartCopier();

    /** Where copied parts are kept; other programs can read them too. **/
    private Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();

    /** Reacts to the mouse. **/
    private final MouseHandler mouseHandler = new MouseHandler();

    /** The kind chosen in the palette and not placed yet, or null. **/
    private ComponentType placingType;

    /** The definition of the block that is being placed; only used if placingType is BLOCK. **/
    private BlockDefinition placingBlock;

    /** While components are moved: the one under the mouse; otherwise null. **/
    private Component dragged;

    /** While components are moved: the distance from the corner of {@link #dragged} to the mouse. **/
    private Point dragOffset;

    /** Where the moved components were before the drag. **/
    private final Map<Component, Point> dragStarts = new LinkedHashMap<Component, Point>();

    /** While a selection frame is drawn: the corner where it starts; otherwise null. **/
    private Point frameStart;

    /** While a wire is drawn: the pin where it starts; otherwise null. **/
    private Pin wireStart;

    /** While a wire or a selection frame is drawn: the position of the mouse. **/
    private Point dragPoint;

    /** The switch or push button that is held down with the mouse, or null. **/
    private Interactive pressed;

    /**
     * Creates a white board with an empty circuit. The board is larger than the window, so it is scrolled.
     *
     * @param frame the window that contains the board
     **/
    public CircuitCanvas(MainFrame frame) {
        this.frame = frame;
        setBackground(new Color(238, 240, 241));    // around the board, if it is smaller than the window
        addMouseListener(mouseHandler);             // press and release
        addMouseMotionListener(mouseHandler);       // drag
        addMouseWheelListener(mouseHandler);        // zoom
        addKey("ESCAPE", () -> cancel());
        addKey("ctrl EQUALS", () -> zoom(true));    // the key of + on many keyboards, and the number keys
        addKey("ctrl ADD", () -> zoom(true));
        addKey("ctrl SUBTRACT", () -> zoom(false));
    }

    /**
     * Shows another circuit. Nothing is selected in it, and an action started in the old circuit is cancelled.
     *
     * @param circuit the circuit to show
     **/
    public void setCircuit(Circuit circuit) {
        this.circuit = circuit;
        this.selection.clear();
        this.placingType = null;
        this.dragged = null;
        this.frameStart = null;
        this.wireStart = null;
        this.pressed = null;
        repaint();
    }

    /**
     * Called when a button of the palette is clicked: the next click on the board places the component.
     *
     * @param type the kind of component to place
     **/
    public void startPlacing(ComponentType type) {
        frame.showStatus("Click on the board to place: " + type.getDisplayName());
        this.placingType = type;
    }

    /**
     * Called when a block is clicked in the palette: the next click on the board places it.
     *
     * @param block the definition of the block
     **/
    public void startPlacing(BlockDefinition block) {
        frame.showStatus("Click on the board to place: " + block.getName());
        this.placingType = ComponentType.BLOCK;
        this.placingBlock = block;
    }

    /**
     * Draws the grid, then the wires, then the components, so that the components are on top. While a wire
     * is drawn, it also shows the dashed line and the pins that can be connected.
     * Called by Swing whenever the board must be drawn.
     *
     * @param graphics the object to draw with
     **/
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);         // clears everything
        Graphics2D g = (Graphics2D) graphics.create();
        g.scale(zoom.getFactor(), zoom.getFactor());
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, BOARD.width, BOARD.height);
        renderer.drawCircuit(g, circuit, selection.getAll(), BOARD);

        if (wireStart != null) {
            for (Pin pin : getAllPins()) {
                if (canConnect(wireStart, pin)) {
                    renderer.drawTarget(g, pin);
                }
            }
            renderer.drawNewWire(g, wireStart, dragPoint);
        }
        if (frameStart != null) {
            renderer.drawFrame(g, getFrame());
        }
        g.dispose();
    }

    /**
     * Returns the selection frame that is being drawn.
     *
     * @return the rectangle between its start and the mouse
     **/
    private Rectangle getFrame() {
        Rectangle area = new Rectangle(frameStart);
        area.add(dragPoint);
        return area;
    }

    /**
     * Adds a key that works while the board is used.
     *
     * @param key    the key, for example "ESCAPE" or "ctrl EQUALS"
     * @param action what it does
     **/
    private void addKey(String key, Runnable action) {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
        getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                action.run();
            }
        });
    }

    /**
     * Forgets the component that was chosen in the palette, a drag that has not ended, and the selection.
     **/
    private void cancel() {
        placingType = null;
        stopActions();
        frame.showStatus("Ready");
    }

    /**
     * Places the component chosen in the palette, with a generated label, and selects it.
     *
     * @param p the point that was clicked
     **/
    private void placeComponent(Point p) {
        String label = circuit.generateLabel(placingType);
        int x = snap(p.x, BOARD.width);
        int y = snap(p.y, BOARD.height);
        Component component = placingType == ComponentType.BLOCK ? new SubCircuit(placingBlock, label, x, y)
                : ComponentFactory.create(placingType, label, x, y);
        placingType = null;
        try {
            frame.perform(new AddComponentCommand(circuit, component));
            selection.select(component);
            frame.showStatus("Placed " + label);
        } catch (CircuitException e) {
            frame.showError(e);
        }
    }

    /**
     * Moves a coordinate to the closest line of the grid, but never outside the board.
     *
     * @param value     the horizontal or vertical coordinate, in pixels
     * @param boardSize the width or the height of the board, in pixels
     * @return the closest allowed multiple of GRID_SIZE
     **/
    private int snap(int value, int boardSize) {
        int inside = Math.max(GRID_SIZE, Math.min(value, boardSize - 100));     // never outside the board
        return (int) Math.round((double) inside / GRID_SIZE) * GRID_SIZE;
    }

    /**
     * Finds the component under a point. If several overlap, it is the one on top, which was added last.
     *
     * @param p the point to look at
     * @return the component, or null if there is none
     **/
    private Component componentAt(Point p) {
        Component found = null;
        for (Component component : circuit.getComponents()) {
            if (renderer.getBounds(component).contains(p)) {
                found = component;
            }
        }
        return found;
    }

    /**
     * Returns the pins of all the components of the circuit.
     *
     * @return the input and output pins
     **/
    private List<Pin> getAllPins() {
        List<Pin> pins = new ArrayList<Pin>();
        for (Component component : circuit.getComponents()) {
            pins.addAll(component.getInputs());
            pins.addAll(component.getOutputs());
        }
        return pins;
    }

    /**
     * Finds the pin at most PIN_REACH pixels away from a point.
     *
     * @param p the point to look at
     * @return the pin, or null if there is none
     **/
    private Pin pinAt(Point p) {
        Pin found = null;
        for (Pin pin : getAllPins()) {
            if (p.distance(renderer.getPinLocation(pin)) <= PIN_REACH) {
                found = pin;
            }
        }
        return found;
    }

    /**
     * Tells whether two pins can be connected, to highlight the possible targets of a new wire. The real
     * check is made by {@link Circuit#connect(Pin, Pin)}.
     *
     * @param a the first pin
     * @param b the second pin
     * @return true if one is an output, the other is an input without a wire, and they have as many bits
     **/
    private boolean canConnect(Pin a, Pin b) {
        if (a.getType() == b.getType()) {
            return false;
        }
        Pin input = (a.getType() == PinType.INPUT) ? a : b;
        return !input.isConnected() && a.getBits() == b.getBits();
    }

    /**
     * Connects two pins, given in any order. If the connection is not allowed, the status bar says why.
     *
     * @param a the pin where the user started
     * @param b the pin where the user stopped
     **/
    private void connect(Pin a, Pin b) {
        try {
            frame.perform(new ConnectCommand(circuit, a, b));
            Wire wire = (a.getType() == PinType.INPUT ? a : b).getWire();
            frame.showStatus("Connected " + wire);
        } catch (CircuitException e) {
            frame.showStatus(e.getMessage());
        }
    }

    /**
     * Finds the wire at most WIRE_REACH pixels away from a point.
     *
     * @param p the point to look at
     * @return the wire, or null if there is none
     **/
    private Wire wireAt(Point p) {
        Wire found = null;
        for (Wire wire : circuit.getWires()) {
            Point[] path = renderer.getWirePath(wire);
            for (int i = 1; i < path.length; i++) {
                if (distance(p, path[i - 1], path[i]) <= WIRE_REACH) {
                    found = wire;
                }
            }
        }
        return found;
    }

    /**
     * Calculates the distance from a point to a line segment: finds the point of the segment that is closest
     * to p and measures the distance to it.
     *
     * @param p the point
     * @param a one end of the segment
     * @param b the other end of the segment
     * @return the distance, in pixels
     **/
    private static double distance(Point p, Point a, Point b) {
        double dx = b.x - a.x;
        double dy = b.y - a.y;
        double lengthSquared = dx * dx + dy * dy;
        if (lengthSquared == 0) {
            return p.distance(a);                   // a and b are the same point
        }

        double t = ((p.x - a.x) * dx + (p.y - a.y) * dy) / lengthSquared;
        t = Math.max(0, Math.min(1, t));            // never past the ends of the line
        return p.distance(a.x + t * dx, a.y + t * dy);
    }

    /**
     * Deletes the selected wire, or the selected components together with their wires.
     **/
    public void deleteSelection() {
        try {
            if (selection.getWire() != null) {
                Wire wire = selection.getWire();
                frame.perform(new DisconnectCommand(circuit, wire));
                frame.showStatus("Deleted the wire " + wire);
            } else if (!selection.getComponents().isEmpty()) {
                removeComponents("delete ");
                frame.showStatus("Deleted " + PasteCommand.describe(selection.getComponents()));
            } else {
                frame.showStatus("Nothing is selected");
            }
        } catch (CircuitException e) {
            frame.showError(e);
        }
        stopActions();
    }

    /**
     * Removes the selected components with their wires, as one change.
     *
     * @param action the start of the name for the Edit menu, "delete " or "cut "
     * @throws CircuitException never, because every component can be removed
     **/
    private void removeComponents(String action) throws CircuitException {
        GroupCommand command = new GroupCommand(action + PasteCommand.describe(selection.getComponents()));
        for (Component component : selection.getComponents()) {
            command.add(new RemoveComponentCommand(circuit, component));
        }
        frame.perform(command);
    }

    /**
     * Forgets the selection and stops a drag that has not ended yet. Called after a deletion, an undo or a redo,
     * because the selected components may no longer exist.
     **/
    public void stopActions() {
        if (dragged != null) {
            for (Component component : dragStarts.keySet()) {
                circuit.moveComponent(component, dragStarts.get(component).x, dragStarts.get(component).y);
            }
        }
        selection.clear();
        dragged = null;
        wireStart = null;
        frameStart = null;
        repaint();
    }

    // ---------- several components: select, copy, paste ----------

    /**
     * Selects all the components.
     **/
    public void selectAll() {
        selection.select(circuit.getComponents());
        frame.showStatus("Selected " + PasteCommand.describe(selection.getComponents()));
        repaint();
    }

    /**
     * Copies the selected components and the wires between them to the clipboard.
     *
     * @return true if it worked
     **/
    public boolean copySelection() {
        if (selection.getComponents().isEmpty()) {
            frame.showStatus("Select the components to copy first");
            return false;
        }
        try {
            clipboard.setContents(new StringSelection(copier.toText(circuit, selection.getComponents())), null);
        } catch (IllegalStateException e) {
            frame.showStatus("Another program is using the clipboard. Try again");
            return false;
        }
        frame.showStatus("Copied " + PasteCommand.describe(selection.getComponents()));
        return true;
    }

    /**
     * Copies the selected components to the clipboard and removes them.
     **/
    public void cutSelection() {
        if (copySelection()) {
            try {
                String parts = PasteCommand.describe(selection.getComponents());
                removeComponents("cut ");
                frame.showStatus("Cut " + parts);
            } catch (CircuitException e) {
                frame.showError(e);
            }
            stopActions();
        }
    }

    /**
     * Adds the components from the clipboard to the circuit.
     *
     * @param corner where their top left corner should be, or null for a place next to the original
     **/
    public void paste(Point corner) {
        String text;
        try {
            text = (String) clipboard.getData(DataFlavor.stringFlavor);
        } catch (UnsupportedFlavorException | IOException | IllegalStateException e) {
            frame.showStatus("There is nothing to paste");
            return;
        }
        addCopies(text, corner);
    }

    /**
     * Adds a copy of the selected components next to them. The clipboard is not used.
     **/
    public void duplicateSelection() {
        if (selection.getComponents().isEmpty()) {
            frame.showStatus("Select the components to duplicate first");
        } else {
            addCopies(copier.toText(circuit, selection.getComponents()), null);
        }
    }

    /**
     * Adds the components that a text describes, as one change, and selects them.
     *
     * @param text   the text, as in a circuit file
     * @param corner where their top left corner should be, or null for a place next to the original
     **/
    private void addCopies(String text, Point corner) {
        try {
            Circuit parts = copier.read(text, frame.getBlocks());
            Point shift = corner == null ? findFreeShift(parts) : findShift(parts, corner);
            PasteCommand command = new PasteCommand(circuit, parts, shift.x, shift.y);
            stopActions();
            frame.perform(command);
            frame.showNewBlocks();
            selection.select(command.getComponents());
            frame.showStatus("Added " + PasteCommand.describe(command.getComponents()));
            Rectangle place = getPlace(command.getComponents());
            double factor = zoom.getFactor();
            scrollRectToVisible(new Rectangle((int) (place.x * factor), (int) (place.y * factor),
                    (int) (place.width * factor), (int) (place.height * factor)));
        } catch (CircuitException e) {
            frame.showStatus("The clipboard has no parts of a circuit. " + e.getMessage());
        }
    }

    /**
     * Finds how far copies have to be moved so that none of them lies exactly on a component of the circuit.
     *
     * @param parts the copies
     * @return the distance to the right and down
     **/
    private Point findFreeShift(Circuit parts) {
        Set<Point> taken = new HashSet<Point>();
        for (Component component : circuit.getComponents()) {
            taken.add(new Point(component.getX(), component.getY()));
        }
        int distance = 0;
        boolean isFree = false;
        while (!isFree) {
            isFree = true;
            for (Component component : parts.getComponents()) {
                isFree &= !taken.contains(new Point(component.getX() + distance, component.getY() + distance));
            }
            if (!isFree) {
                distance += COPY_DISTANCE;
            }
        }
        return keepInside(parts.getComponents(), distance, distance);
    }

    /**
     * Finds how far copies have to be moved so that they start at a point.
     *
     * @param parts  the copies
     * @param corner where the top left corner should be
     * @return the distance to the right and down
     **/
    private Point findShift(Circuit parts, Point corner) {
        Rectangle place = getPlace(parts.getComponents());
        return keepInside(parts.getComponents(), snap(corner.x, BOARD.width) - place.x,
                snap(corner.y, BOARD.height) - place.y);
    }

    /**
     * Shortens a movement so that no component leaves the board.
     *
     * @param components the components that move together
     * @param dx         the wanted distance to the right
     * @param dy         the wanted distance down
     * @return the allowed distance
     **/
    private Point keepInside(Collection<Component> components, int dx, int dy) {
        int left = Integer.MAX_VALUE;
        int top = Integer.MAX_VALUE;
        int right = 0;
        int bottom = 0;
        for (Component component : components) {
            left = Math.min(left, component.getX());
            top = Math.min(top, component.getY());
            right = Math.max(right, component.getX());
            bottom = Math.max(bottom, component.getY());
        }
        return new Point(Math.max(GRID_SIZE - left, Math.min(dx, BOARD.width - 100 - right)),
                Math.max(GRID_SIZE - top, Math.min(dy, BOARD.height - 100 - bottom)));
    }

    /**
     * Returns the smallest rectangle around some components.
     *
     * @param components the components, at least one
     * @return the rectangle, without the labels
     **/
    private Rectangle getPlace(Collection<Component> components) {
        Rectangle place = null;
        for (Component component : components) {
            Rectangle bounds = renderer.getBounds(component);
            place = place == null ? bounds : place.union(bounds);
        }
        return place;
    }

    // ---------- zoom ----------

    /**
     * Enlarges the board or makes it smaller.
     *
     * @param larger true to enlarge
     **/
    public void zoom(boolean larger) {
        zoom.step(larger, null);
        frame.showZoom(zoom.getPercent());
    }

    /**
     * Shows the board in its normal size.
     **/
    public void zoomNormal() {
        zoom.showNormal();
        frame.showZoom(zoom.getPercent());
    }

    /**
     * Makes the whole circuit visible.
     **/
    public void zoomToFit() {
        if (circuit.getComponents().isEmpty()) {
            zoomNormal();
            return;
        }
        Rectangle place = getPlace(circuit.getComponents());
        place.grow(COPY_DISTANCE, COPY_DISTANCE);                   // space for the labels
        place.width += COPY_DISTANCE;                               // the label of an LED is at its right
        zoom.fit(place);
        frame.showZoom(zoom.getPercent());
    }

    // ---------- one component: rename, settings, contents ----------

    /**
     * Asks for a new label for the selected component. After a label that is not allowed, it shows the problem
     * and asks again, until the label is good or the user clicks Cancel.
     **/
    public void renameSelection() {
        Component component = selection.getSingle();
        if (component == null) {
            frame.showStatus("Select a component first");
            return;
        }
        String label = JOptionPane.showInputDialog(frame, "New label:", component.getLabel());
        while (label != null) {                     // null: the user clicked Cancel
            try {
                frame.perform(new RenameCommand(circuit, component, label));
                frame.showStatus("Renamed to " + label);
                return;
            } catch (CircuitException e) {
                label = JOptionPane.showInputDialog(frame, e.getMessage() + "\nNew label:", label);
            }
        }
    }

    /**
     * Asks for the settings of the selected component, for example its number of bits. An invalid value is explained
     * and the window opens again.
     **/
    public void changeSettings() {
        Component component = selection.getSingle();
        if (component == null || component.getSettings().isEmpty()) {
            frame.showStatus("Select a component with settings first, for example a gate or a clock");
            return;
        }
        SettingsPanel panel = new SettingsPanel(component.getSettings());
        while (JOptionPane.showConfirmDialog(frame, panel, "Settings of " + component.getLabel(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                Map<String, Integer> values = panel.getValues();
                if (values.equals(component.completeSettings(new HashMap<String, Integer>()))) {
                    return;                         // nothing to change
                }
                SettingsCommand command = new SettingsCommand(circuit, component, values);
                frame.perform(command);
                int deleted = command.getDeletedWireCount();
                frame.showStatus("Changed the settings of " + component.getLabel()
                        + (deleted == 0 ? "" : ". Wires that no longer fit were deleted: " + deleted));
                return;
            } catch (CircuitException e) {
                frame.showError(e);
            }
        }
    }

    /**
     * Asks for the value of the selected number input. Like a click on a switch, this is not a change of the circuit,
     * so it cannot be undone.
     **/
    public void changeValue() {
        if (!(selection.getSingle() instanceof NumberInput)) {
            frame.showStatus("Select a number input first");
            return;
        }
        NumberInput input = (NumberInput) selection.getSingle();
        int largest = (1 << input.getBits()) - 1;
        String question = "Value of " + input.getLabel() + ", from 0 to " + largest + " (or hexadecimal, for example 0x"
                + Pin.toText(largest, input.getBits()) + "):";
        String text = JOptionPane.showInputDialog(frame, question, input.getNumber());
        while (text != null) {
            try {
                input.setNumber(NumberInput.parse(text, input.getBits()));
                repaint();
                return;
            } catch (CircuitException e) {
                text = JOptionPane.showInputDialog(frame, e.getMessage() + "\n" + question, text);
            }
        }
    }

    /**
     * Opens a window with the circuit inside the selected block, or with the words of the selected memory.
     **/
    public void lookInside() {
        Component component = selection.getSingle();
        if (component instanceof SubCircuit || component instanceof Memory) {
            frame.lookInside(component, component);
        } else {
            frame.showStatus("Select a block, a RAM or a ROM first");
        }
    }

    /**
     * Shows the right-click menu, with the commands that fit the selection.
     *
     * @param event the click
     **/
    private void showContextMenu(MouseEvent event) {
        JPopupMenu menu = new JPopupMenu();
        Component single = selection.getSingle();
        if (single != null) {
            menu.add("Rename...").addActionListener(e -> renameSelection());
        }
        if (single != null && !single.getSettings().isEmpty()) {
            menu.add("Settings...").addActionListener(e -> changeSettings());
        }
        if (single instanceof NumberInput) {
            menu.add("Value...").addActionListener(e -> changeValue());
        }
        if (single instanceof SubCircuit) {
            menu.add("Look inside").addActionListener(e -> lookInside());
        }
        if (single instanceof Memory) {
            menu.add("Contents...").addActionListener(e -> lookInside());
        }
        if (!selection.getComponents().isEmpty()) {
            menu.add("Cut").addActionListener(e -> cutSelection());
            menu.add("Copy").addActionListener(e -> copySelection());
            menu.add("Duplicate").addActionListener(e -> duplicateSelection());
        }
        if (selection.getAll().isEmpty()) {
            Point corner = zoom.toCircuit(event);
            menu.add("Paste here").addActionListener(e -> paste(corner));
            menu.add("Select all").addActionListener(e -> selectAll());
        } else {
            menu.add("Delete").addActionListener(e -> deleteSelection());
        }
        menu.show(this, event.getX(), event.getY());
    }

    /**
     * Turns a finished drag into one command, so that Undo takes the components back to where the drag started.
     **/
    private void finishMove() {
        GroupCommand command = new GroupCommand("move " + PasteCommand.describe(dragStarts.keySet()));
        boolean hasMoved = false;
        for (Component component : dragStarts.keySet()) {
            Point end = new Point(component.getX(), component.getY());
            command.add(new MoveCommand(circuit, component, dragStarts.get(component), end));
            hasMoved |= !end.equals(dragStarts.get(component));
        }
        if (!hasMoved) {
            frame.updateSavedState();               // dragged away and back: nothing changed
            return;
        }
        try {
            frame.perform(command);
        } catch (CircuitException e) {
            frame.showError(e);
        }
    }

    /**
     * Reacts to the mouse. An inner class, because it works with the private fields of the board.
     **/
    private class MouseHandler extends MouseAdapter {

        /**
         * Starts an action, depending on what is under the mouse: first a pin, then a component, then a wire.
         * The inner part of a switch or push button operates it; the rest of the component moves it.
         *
         * @param event the position and the button of the mouse
         **/
        @Override
        public void mousePressed(MouseEvent event) {
            requestFocusInWindow();                 // so Delete works after writing to the assistant
            Point p = zoom.toCircuit(event);
            Component component = componentAt(p);
            if (SwingUtilities.isRightMouseButton(event)) {
                if (component == null) {
                    selection.select(wireAt(p));
                } else if (!selection.contains(component)) {
                    selection.select(component);
                }
                repaint();
                showContextMenu(event);
                return;
            }

            if (placingType != null) {
                placeComponent(p);
                return;
            }

            dragPoint = p;
            if (event.isShiftDown() && component != null) {
                selection.toggle(component);        // Shift: only the selection changes
                repaint();
                return;
            }
            wireStart = event.isShiftDown() ? null : pinAt(p);
            if (wireStart != null) {
                repaint();
                return;                             // a wire starts here
            }

            if (component != null) {
                if (!selection.contains(component)) {
                    selection.select(component);
                }
                int bit = component instanceof InputComponent
                        ? renderer.getBitAt((InputComponent) component, p) : ComponentRenderer.NO_BIT;
                if (bit != ComponentRenderer.NO_BIT) {
                    pressed = (InputComponent) component;
                    pressed.press(bit);
                } else {
                    dragged = component;
                    dragOffset = new Point(p.x - component.getX(), p.y - component.getY());
                    dragStarts.clear();
                    for (Component moved : selection.getComponents()) {
                        dragStarts.put(moved, new Point(moved.getX(), moved.getY()));
                    }
                }
            } else {
                Wire wire = wireAt(p);
                if (wire != null || !event.isShiftDown()) {
                    selection.select(wire);         // null if there is nothing here
                }
                if (wire == null) {
                    frameStart = p;                 // a selection frame starts here
                }
            }
            repaint();
        }

        /**
         * Opens a block or a memory that is double-clicked.
         *
         * @param event the position of the mouse and the number of clicks
         **/
        @Override
        public void mouseClicked(MouseEvent event) {
            Component clicked = componentAt(zoom.toCircuit(event));
            if (event.getClickCount() == 2 && (clicked instanceof SubCircuit || clicked instanceof Memory)) {
                selection.select(clicked);
                lookInside();
            }
        }

        /**
         * Continues the action: the new wire, the selection frame or the selected components follow the mouse.
         *
         * @param event the position of the mouse
         **/
        @Override
        public void mouseDragged(MouseEvent event) {
            Point p = zoom.toCircuit(event);
            if (wireStart != null || frameStart != null) {
                dragPoint = p;
                repaint();
                return;
            }

            if (dragged != null) {
                int dx = snap(p.x - dragOffset.x, BOARD.width) - dragged.getX();
                int dy = snap(p.y - dragOffset.y, BOARD.height) - dragged.getY();
                Point shift = dragStarts.size() == 1 ? new Point(dx, dy) : keepInside(dragStarts.keySet(), dx, dy);
                if (shift.x != 0 || shift.y != 0) {
                    for (Component component : dragStarts.keySet()) {
                        circuit.moveComponent(component, component.getX() + shift.x, component.getY() + shift.y);
                    }
                }
            }
        }

        /**
         * Ends the action: a new wire is connected if it was released on another pin, the components touched by the
         * selection frame are selected, and a push button is let go, wherever the mouse is.
         *
         * @param event the position of the mouse
         **/
        @Override
        public void mouseReleased(MouseEvent event) {
            if (wireStart != null) {
                Pin target = pinAt(zoom.toCircuit(event));
                if (target != null && target != wireStart) {
                    connect(wireStart, target);
                }
                wireStart = null;
            }
            if (pressed != null) {
                pressed.release();
                pressed = null;
            }
            if (dragged != null) {
                boolean stayed = dragStarts.get(dragged).equals(new Point(dragged.getX(), dragged.getY()));
                if (stayed && dragStarts.size() > 1) {
                    selection.select(dragged);      // a click on one of several selected components
                }
                finishMove();
                dragged = null;
            }
            if (frameStart != null) {
                Rectangle area = getFrame();
                List<Component> touched = new ArrayList<Component>();
                for (Component component : circuit.getComponents()) {
                    if (area.intersects(renderer.getBounds(component))) {
                        touched.add(component);
                    }
                }
                selection.add(touched);
                if (!touched.isEmpty()) {
                    frame.showStatus("Selected " + PasteCommand.describe(selection.getComponents()));
                }
                frameStart = null;
            }
            repaint();
        }

        /**
         * Changes the size of the board if Ctrl is held; the point under the mouse stays in its place. Without Ctrl
         * the wheel scrolls, as everywhere.
         *
         * @param event the movement of the wheel
         **/
        @Override
        public void mouseWheelMoved(MouseWheelEvent event) {
            if (event.isControlDown()) {
                zoom.step(event.getWheelRotation() < 0, event.getPoint());
                frame.showZoom(zoom.getPercent());
            } else {
                getParent().dispatchEvent(SwingUtilities.convertMouseEvent(CircuitCanvas.this, event, getParent()));
            }
        }
    }
}
