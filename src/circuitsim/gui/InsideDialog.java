/*
    File: InsideDialog.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.gui;

import javax.swing.JDialog;

import circuitsim.model.Component;

/**
 * A window that shows the inside of a component while the simulation works. The main window repaints it after every
 * change and closes it when the component is deleted.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public abstract class InsideDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    /** The component that is shown. **/
    private final transient Component shown;

    /** The component on the board that contains it; the same one if it is on the board itself. **/
    private final transient Component root;

    /**
     * Prepares an empty window that does not block the main one.
     *
     * @param frame the main window
     * @param title the title
     * @param shown the component to show
     * @param root  the component on the board that contains it, or the same one
     **/
    protected InsideDialog(MainFrame frame, String title, Component shown, Component root) {
        super(frame, title, false);                         // false: not modal
        this.shown = shown;
        this.root = root;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
    }

    /**
     * Returns the component that is shown.
     *
     * @return the component
     **/
    public Component getShown() {
        return shown;
    }

    /**
     * Returns the component on the board that contains the one that is shown.
     *
     * @return the component on the board
     **/
    public Component getRoot() {
        return root;
    }

    /**
     * Shows the present values. A subclass may have more to do than to draw itself again.
     **/
    public void update() {
        repaint();
    }
}
