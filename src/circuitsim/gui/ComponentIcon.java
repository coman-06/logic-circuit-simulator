/*
    File: ComponentIcon.java

    Date          Author        Changes
    2026-12-23    Darian Coman  Created
    2026-12-24    Darian Coman  Pictures of blocks
*/

package circuitsim.gui;

import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

import javax.swing.Icon;

import circuitsim.model.ComponentFactory;
import circuitsim.model.ComponentType;

/**
 * A small picture of a component, for the buttons of the palette.
 * <p>
 * The picture is drawn by ComponentRenderer, so a component looks the same in the palette and on the board.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ComponentIcon implements Icon {

    /** Width of the picture, in pixels. **/
    private static final int WIDTH = 38;

    /** Height of the picture, in pixels. **/
    private static final int HEIGHT = 28;

    /** Draws the component. **/
    private final ComponentRenderer renderer = new ComponentRenderer();

    /** The component in the picture; it does not belong to any circuit. **/
    private final circuitsim.model.Component component;

    /**
     * Creates the picture of a kind of component.
     *
     * @param type the kind of component
     **/
    public ComponentIcon(ComponentType type) {
        this(ComponentFactory.create(type, "", 0, 0));
    }

    /**
     * Creates the picture of a component, for example of a block.
     *
     * @param component a component that does not belong to any circuit, with an empty label
     **/
    public ComponentIcon(circuitsim.model.Component component) {
        this.component = component;
    }

    /**
     * Returns the width of the picture.
     *
     * @return the width, in pixels
     **/
    @Override
    public int getIconWidth() {
        return WIDTH;
    }

    /**
     * Returns the height of the picture.
     *
     * @return the height, in pixels
     **/
    @Override
    public int getIconHeight() {
        return HEIGHT;
    }

    /**
     * Draws the picture, in the middle of its place.
     *
     * @param button   the button that shows the picture (not used)
     * @param graphics the object to draw with
     * @param x        the left side of the place
     * @param y        the top of the place
     **/
    @Override
    public void paintIcon(Component button, Graphics graphics, int x, int y) {
        Rectangle b = renderer.getBounds(component);
        double scale = Math.min(0.55, Math.min(WIDTH / (b.width + 10.0), HEIGHT / (b.height + 2.0)));
        Graphics2D g = (Graphics2D) graphics.create();      // a copy, so the button is not scaled too
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate(x + (WIDTH - b.width * scale) / 2, y + (HEIGHT - b.height * scale) / 2);
        g.scale(scale, scale);
        renderer.draw(g, component, false);
        g.dispose();
    }
}
