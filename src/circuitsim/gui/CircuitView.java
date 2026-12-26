/*
    File: CircuitView.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Uses a list of selected components
*/

package circuitsim.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.Collections;

import javax.swing.JPanel;

import circuitsim.model.Circuit;
import circuitsim.model.Component;

/**
 * A drawing of a circuit that can only be looked at. It is as large as the circuit.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class CircuitView extends JPanel {

    private static final long serialVersionUID = 1L;

    /** The circuit that is drawn. **/
    private final transient Circuit circuit;

    /** Draws the circuit. **/
    private final transient ComponentRenderer renderer = new ComponentRenderer();

    /**
     * Creates the drawing.
     *
     * @param circuit the circuit to draw
     **/
    public CircuitView(Circuit circuit) {
        this.circuit = circuit;
        setBackground(Color.WHITE);
        Dimension size = new Dimension(200, 120);
        for (Component component : circuit.getComponents()) {
            Rectangle place = renderer.getBounds(component);
            size.width = Math.max(size.width, place.x + place.width + 80);          // space for the name of an LED
            size.height = Math.max(size.height, place.y + place.height + 40);
        }
        setPreferredSize(size);
    }

    /**
     * Draws the circuit with its present values.
     *
     * @param graphics the object to draw with
     **/
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        renderer.drawCircuit((Graphics2D) graphics, circuit, Collections.emptySet(), getSize());
    }
}
