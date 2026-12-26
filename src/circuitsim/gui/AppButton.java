/*
    File: AppButton.java

    Date          Author        Changes
    2026-12-22    Darian Coman  Created
    2026-12-23    Darian Coman  Colour of a button that is switched off
*/

package circuitsim.gui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JButton;

/**
 * A button with round corners that changes its colour under the mouse.
 * <p>
 * It behaves like any JButton; only the background is drawn differently.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class AppButton extends JButton {

    private static final long serialVersionUID = 1L;

    /** Size of the round corners, in pixels. **/
    private static final int CORNER = 8;

    /**
     * Creates a button.
     *
     * @param text the text on the button
     **/
    public AppButton(String text) {
        super(text);
        setFont(Theme.FONT);
        setForeground(Theme.INK);
        setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));       // space around the text
        setContentAreaFilled(false);            // the background is drawn in paintComponent
        setFocusable(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    /**
     * Draws the background, whose colour depends on the state of the button, and then lets JButton draw the text.
     *
     * @param graphics the object to draw with
     **/
    @Override
    protected void paintComponent(Graphics graphics) {
        Color background = Color.WHITE;
        Color line = Theme.LINE;
        if (!isEnabled()) {
            background = Theme.DISABLED;
        } else if (getModel().isPressed()) {
            background = Theme.PRESSED;
            line = Theme.ACCENT;
        } else if (getModel().isRollover()) {
            background = Theme.HOVER;
            line = Theme.ACCENT;
        }

        Graphics2D g = (Graphics2D) graphics;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(background);
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, CORNER, CORNER);
        g.setColor(line);
        g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, CORNER, CORNER);
        super.paintComponent(graphics);         // the text
    }
}
