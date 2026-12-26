/*
    File: TimingView.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Signals with several bits
*/

package circuitsim.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

import circuitsim.model.Pin;
import circuitsim.sim.Signal;
import circuitsim.sim.SignalRecorder;

/**
 * Draws the timing diagram: one row for each signal and one column for each tick. A signal is high while it is 1 and
 * low while it is 0. The names at the left and the numbers of the ticks at the top are separate panels, so they stay
 * in place while the diagram is scrolled.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class TimingView extends JPanel {

    private static final long serialVersionUID = 1L;

    /** The height of a row, in pixels. **/
    private static final int ROW_HEIGHT = 40;

    /** The empty space above and below a signal, in pixels. **/
    private static final int MARGIN = 9;

    /** The smallest and the largest width of a tick, in pixels. **/
    private static final int MIN_ZOOM = 2;
    private static final int MAX_ZOOM = 32;

    /** The names of the signals, at the left. **/
    private final JPanel names = new NameColumn();

    /** The numbers of the ticks, at the top. **/
    private final JPanel scale = new TickScale();

    /** The source of the values. **/
    private SignalRecorder recorder;

    /** The signals that are drawn, from top to bottom. **/
    private List<Signal> signals = new ArrayList<Signal>();

    /** The width of a tick, in pixels. **/
    private int zoom = 12;

    /** The sample under the mouse, or -1. **/
    private int cursor = -1;

    /**
     * Creates an empty diagram.
     **/
    public TimingView() {
        setBackground(Color.WHITE);
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                setCursorAt(e.getX() / zoom);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                setCursorAt(-1);
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    /**
     * Shows other signals, or the same ones after a new tick.
     *
     * @param newRecorder the source of the values
     * @param newSignals  the signals to draw, from top to bottom
     **/
    public void show(SignalRecorder newRecorder, List<Signal> newSignals) {
        recorder = newRecorder;
        signals = newSignals;
        if (cursor >= recorder.getSampleCount()) {
            cursor = -1;                                // the marked tick was forgotten by a reset
        }
        updateSize();
    }

    /**
     * Makes the ticks wider or narrower.
     *
     * @param larger true to make them wider
     **/
    public void zoom(boolean larger) {
        zoom = larger ? Math.min(MAX_ZOOM, zoom * 2) : Math.max(MIN_ZOOM, zoom / 2);
        updateSize();
    }

    /**
     * Returns the panel with the names, for the left side of the scroll pane.
     *
     * @return the names
     **/
    public JPanel getNames() {
        return names;
    }

    /**
     * Returns the panel with the numbers of the ticks, for the top of the scroll pane.
     *
     * @return the scale
     **/
    public JPanel getScale() {
        return scale;
    }

    /**
     * Calculates the sizes again after a change and draws everything.
     **/
    private void updateSize() {
        int width = recorder.getSampleCount() * zoom + 20;
        setPreferredSize(new Dimension(width, signals.size() * ROW_HEIGHT));
        scale.setPreferredSize(new Dimension(width, 26));
        int nameWidth = 80;
        for (Signal signal : signals) {
            nameWidth = Math.max(nameWidth, getFontMetrics(Theme.BOLD).stringWidth(signal.getName()) + 70);
        }
        names.setPreferredSize(new Dimension(nameWidth, signals.size() * ROW_HEIGHT));
        for (JPanel panel : new JPanel[] {this, names, scale}) {
            panel.revalidate();
            panel.repaint();
        }
    }

    /**
     * Moves the vertical line that marks a tick.
     *
     * @param sample the sample to mark; -1 for none
     **/
    private void setCursorAt(int sample) {
        cursor = (recorder != null && sample < recorder.getSampleCount()) ? sample : -1;
        repaint();
        names.repaint();
        scale.repaint();
    }

    /**
     * Returns the distance between two numbers on the scale, so that they do not touch each other.
     *
     * @return the number of ticks: 5, 10, 20 or 50
     **/
    private int getStep() {
        for (int step : new int[] {5, 10, 20}) {
            if (step * zoom >= 60) {
                return step;
            }
        }
        return 50;
    }

    /**
     * Draws the grid, the signals and the line at the mouse.
     *
     * @param graphics the object to draw with
     **/
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (recorder == null) {
            return;
        }
        Graphics2D g = (Graphics2D) graphics;
        int count = recorder.getSampleCount();
        g.setColor(Theme.HOVER);
        for (int i = 0; i < count; i++) {
            if (recorder.getTick(i) % getStep() == 0) {
                g.drawLine(i * zoom, 0, i * zoom, getHeight());
            }
        }
        for (int row = 1; row <= signals.size(); row++) {
            g.drawLine(0, row * ROW_HEIGHT - 1, getWidth(), row * ROW_HEIGHT - 1);
        }
        for (int row = 0; row < signals.size(); row++) {
            Signal signal = signals.get(row);
            if (signal.getPin().getBits() > 1) {
                drawBus(g, signal, row * ROW_HEIGHT, count);
            } else {
                drawSignal(g, signal, row * ROW_HEIGHT, count);
            }
        }
        if (cursor >= 0) {
            g.setColor(Theme.BLUE);
            g.drawLine(cursor * zoom + zoom / 2, 0, cursor * zoom + zoom / 2, getHeight());
        }
    }

    /**
     * Draws one signal: a line that is up for 1 and down for 0, with a light colour under every 1.
     *
     * @param g      the object to draw with
     * @param signal the signal
     * @param top    the top of its row
     * @param count  the number of samples
     **/
    private void drawSignal(Graphics2D g, Signal signal, int top, int count) {
        int high = top + MARGIN;
        int low = top + ROW_HEIGHT - MARGIN;
        g.setStroke(new BasicStroke(2));
        Integer previous = null;
        for (int i = 0; i < count; i++) {
            Integer value = signal.getValue(i);
            if (value != null) {
                int x = i * zoom;
                int y = value != 0 ? high : low;
                if (value != 0) {
                    g.setColor(Theme.PANEL);
                    g.fillRect(x, high, zoom, low - high);
                }
                g.setColor(Theme.ACCENT);
                g.drawLine(x, y, x + zoom, y);
                if (previous != null && !previous.equals(value)) {
                    g.drawLine(x, high, x, low);
                }
            }
            previous = value;
        }
        g.setStroke(new BasicStroke(1));
    }

    /**
     * Draws a signal with several bits: a band that is closed every time the value changes, with the value inside if
     * there is enough space.
     *
     * @param g      the object to draw with
     * @param signal the signal
     * @param top    the y coordinate of its row
     * @param count  the number of recorded ticks
     **/
    private void drawBus(Graphics2D g, Signal signal, int top, int count) {
        int high = top + MARGIN;
        int low = top + ROW_HEIGHT - MARGIN;
        g.setFont(Theme.SMALL);
        int start = 0;
        while (start < count) {
            Integer value = signal.getValue(start);
            int end = start + 1;
            while (end < count && Objects.equals(signal.getValue(end), value)) {
                end++;
            }
            if (value != null) {
                int width = (end - start) * zoom;
                g.setColor(Theme.PANEL);
                g.fillRect(start * zoom, high, width, low - high);
                g.setColor(Theme.ACCENT);
                g.drawRect(start * zoom, high, width, low - high);
                String text = Pin.toText(value, signal.getPin().getBits());
                int textWidth = g.getFontMetrics().stringWidth(text);
                if (textWidth + 4 < width) {
                    g.setColor(Theme.INK);
                    g.drawString(text, start * zoom + (width - textWidth) / 2, top + ROW_HEIGHT / 2 + 4);
                }
            }
            start = end;
        }
    }

    /** The names of the signals, with their values at the line of the mouse or after the last tick. **/
    private class NameColumn extends JPanel {

        private static final long serialVersionUID = 1L;

        /** Creates the panel. **/
        NameColumn() {
            setBackground(Theme.PANEL);
            setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.LINE));
        }

        /**
         * Draws the names and the values.
         *
         * @param graphics the object to draw with
         **/
        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics;
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(Theme.BOLD);
            for (int row = 0; row < signals.size(); row++) {
                int y = row * ROW_HEIGHT + ROW_HEIGHT / 2 + 5;
                g.setColor(Theme.INK);
                g.drawString(signals.get(row).getName(), 12, y);
                int sample = cursor >= 0 ? cursor : recorder.getSampleCount() - 1;
                Integer value = sample >= 0 ? signals.get(row).getValue(sample) : null;
                if (value != null) {
                    g.setColor(Theme.ACCENT);
                    String text = Pin.toText(value, signals.get(row).getPin().getBits());
                    g.drawString(text, getWidth() - 10 - g.getFontMetrics().stringWidth(text), y);
                }
            }
        }
    }

    /** The numbers of the ticks. **/
    private class TickScale extends JPanel {

        private static final long serialVersionUID = 1L;

        /** Creates the panel. **/
        TickScale() {
            setBackground(Theme.PANEL);
            setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE));
        }

        /**
         * Draws the numbers, or only the number of the tick under the mouse.
         *
         * @param graphics the object to draw with
         **/
        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (recorder == null) {
                return;
            }
            Graphics2D g = (Graphics2D) graphics;
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(Theme.SMALL);
            for (int i = 0; i < recorder.getSampleCount(); i++) {
                boolean marked = (i == cursor);
                if (marked || (cursor < 0 && recorder.getTick(i) % getStep() == 0)) {
                    g.setColor(marked ? Theme.BLUE : Theme.INK);
                    g.drawString("" + recorder.getTick(i), i * zoom + 3, 17);
                }
            }
        }
    }
}
