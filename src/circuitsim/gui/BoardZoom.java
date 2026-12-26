/*
    File: BoardZoom.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.gui;

import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;

import javax.swing.JComponent;
import javax.swing.JViewport;

/**
 * Knows how much the board is enlarged. It changes the size of the board inside its scroll pane and translates between
 * the pixels of the screen and the coordinates of the circuit.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class BoardZoom {

    /** The steps, in percent. **/
    private static final int[] LEVELS = {25, 33, 50, 67, 80, 90, 100, 110, 125, 150, 175, 200};

    /** The normal size, in percent. **/
    private static final int NORMAL = 100;

    /** The board, which lies in a scroll pane. **/
    private final JComponent board;

    /** The size of the board without enlargement. **/
    private final Dimension normalSize;

    /** The enlargement at this moment, in percent. **/
    private int percent = NORMAL;

    /**
     * Shows the board in its normal size.
     *
     * @param board      the board
     * @param normalSize its size without enlargement
     **/
    public BoardZoom(JComponent board, Dimension normalSize) {
        this.board = board;
        this.normalSize = normalSize;
        board.setPreferredSize(normalSize);
    }

    /**
     * Returns the enlargement.
     *
     * @return the percentage, from 25 to 200
     **/
    public int getPercent() {
        return percent;
    }

    /**
     * Returns the number by which the coordinates of the circuit are multiplied.
     *
     * @return 1 for the normal size
     **/
    public double getFactor() {
        return percent / 100.0;
    }

    /**
     * Finds the point of the circuit that is under the mouse.
     *
     * @param event the event with the position of the mouse
     * @return the point, in the coordinates of the circuit
     **/
    public Point toCircuit(MouseEvent event) {
        return new Point((int) Math.floor(event.getX() / getFactor()), (int) Math.floor(event.getY() / getFactor()));
    }

    /**
     * Goes to the next larger or smaller step.
     *
     * @param larger true to enlarge
     * @param fixed  the point of the board, in pixels, that stays in its place on the screen; null for the middle
     **/
    public void step(boolean larger, Point fixed) {
        int next = percent;
        for (int level : LEVELS) {
            if (larger && level > percent) {
                next = level;
                break;
            } else if (!larger && level < percent) {
                next = level;
            }
        }
        Rectangle visible = board.getVisibleRect();
        Point point = fixed != null ? fixed
                : new Point(visible.x + visible.width / 2, visible.y + visible.height / 2);
        double x = point.x / getFactor();
        double y = point.y / getFactor();
        resize(next);
        scrollTo((int) Math.round(x * getFactor()) - (point.x - visible.x),
                (int) Math.round(y * getFactor()) - (point.y - visible.y));
    }

    /**
     * Goes back to the normal size. The middle of the visible part stays in the middle.
     **/
    public void showNormal() {
        Rectangle visible = board.getVisibleRect();
        double x = (visible.x + visible.width / 2.0) / getFactor();
        double y = (visible.y + visible.height / 2.0) / getFactor();
        resize(NORMAL);
        scrollTo((int) Math.round(x) - visible.width / 2, (int) Math.round(y) - visible.height / 2);
    }

    /**
     * Chooses the largest step, up to the normal size, at which a part of the board is completely visible, and
     * scrolls to it.
     *
     * @param part the part, in the coordinates of the circuit
     **/
    public void fit(Rectangle part) {
        Dimension space = board.getParent().getSize();
        int best = LEVELS[0];
        for (int level : LEVELS) {
            boolean fits = part.width * level <= space.width * 100 && part.height * level <= space.height * 100;
            if (level <= NORMAL && fits) {
                best = level;
            }
        }
        resize(best);
        scrollTo((int) (part.x * getFactor()), (int) (part.y * getFactor()));
    }

    /**
     * Gives the board the size that belongs to an enlargement.
     *
     * @param newPercent the enlargement, in percent
     **/
    private void resize(int newPercent) {
        percent = newPercent;
        board.setPreferredSize(new Dimension((int) (normalSize.width * getFactor()),
                (int) (normalSize.height * getFactor())));
        board.revalidate();
        if (board.getParent() != null) {
            board.getParent().getParent().validate();       // now, because the scrolling needs the new size
        }
        board.repaint();
    }

    /**
     * Scrolls the board, but not past its ends.
     *
     * @param x the pixel of the board that should be at the left
     * @param y the pixel of the board that should be at the top
     **/
    private void scrollTo(int x, int y) {
        if (board.getParent() instanceof JViewport) {
            JViewport view = (JViewport) board.getParent();
            int right = Math.max(0, board.getWidth() - view.getWidth());
            int bottom = Math.max(0, board.getHeight() - view.getHeight());
            view.setViewPosition(new Point(Math.max(0, Math.min(x, right)), Math.max(0, Math.min(y, bottom))));
        }
    }
}
