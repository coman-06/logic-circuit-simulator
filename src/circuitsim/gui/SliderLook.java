/*
    File: SliderLook.java

    Date          Author        Changes
    2026-12-22    Darian Coman  Created
*/

package circuitsim.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JSlider;
import javax.swing.plaf.basic.BasicSliderUI;

/**
 * The look of the speed slider: a thin line with a round knob. The part of the line before the knob is coloured.
 * <p>
 * Only the drawing is changed; moving the knob is inherited from BasicSliderUI.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class SliderLook extends BasicSliderUI {

    /** Diameter of the knob, in pixels. **/
    private static final int KNOB = 18;

    /** Thickness of the line, in pixels. **/
    private static final int THICKNESS = 4;

    /**
     * Creates the look of a slider.
     *
     * @param slider the slider that will use it
     **/
    public SliderLook(JSlider slider) {
        super(slider);
    }

    /**
     * Returns the size of the knob, which is also the area that can be dragged.
     *
     * @return the size, in pixels
     **/
    @Override
    protected Dimension getThumbSize() {
        return new Dimension(KNOB, KNOB);
    }

    /**
     * Draws the line, coloured up to the knob.
     *
     * @param graphics the object to draw with
     **/
    @Override
    public void paintTrack(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int y = trackRect.y + (trackRect.height - THICKNESS) / 2;
        int knobX = thumbRect.x + KNOB / 2;
        g.setColor(Theme.LINE);
        g.fillRoundRect(trackRect.x, y, trackRect.width, THICKNESS, THICKNESS, THICKNESS);
        g.setColor(Theme.ACCENT);
        g.fillRoundRect(trackRect.x, y, knobX - trackRect.x, THICKNESS, THICKNESS, THICKNESS);
    }

    /**
     * Draws the knob.
     *
     * @param graphics the object to draw with
     **/
    @Override
    public void paintThumb(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Theme.ACCENT);
        g.fillOval(thumbRect.x, thumbRect.y, KNOB - 1, KNOB - 1);
        g.setColor(Color.WHITE);
        g.fillOval(thumbRect.x + 3, thumbRect.y + 3, KNOB - 7, KNOB - 7);
    }
}
