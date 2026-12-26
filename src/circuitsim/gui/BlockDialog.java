/*
    File: BlockDialog.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Uses CircuitView
    2026-12-24    Darian Coman  Based on InsideDialog; opens memories too
*/

package circuitsim.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JScrollPane;

import circuitsim.model.Component;
import circuitsim.model.Geometry;
import circuitsim.model.SubCircuit;

/**
 * A window that shows the circuit inside a block while it works. Nothing can be changed in it. A block inside the
 * block can be opened with a double click.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class BlockDialog extends InsideDialog {

    private static final long serialVersionUID = 1L;

    /** The main window. **/
    private final MainFrame frame;

    /** The block that is shown. **/
    private final transient SubCircuit block;

    /**
     * Builds the window. It is not visible until setVisible(true) is called.
     *
     * @param frame the main window
     * @param block the block to show
     * @param root  the block on the board that contains it, or the same block
     **/
    public BlockDialog(MainFrame frame, SubCircuit block, Component root) {
        super(frame, block.getLabel() + " - " + block.getTitle(), block, root);
        this.frame = frame;
        this.block = block;

        JLabel note = new JLabel("The inside of the block, as it works now. It cannot be changed here.");
        note.setOpaque(true);
        note.setBackground(Theme.STATUS);
        note.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        add(note, BorderLayout.NORTH);

        CircuitView view = new CircuitView(block.getInner());
        Dimension size = view.getPreferredSize();
        view.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2) {
                    openBlockAt(event.getPoint());
                }
            }
        });
        JScrollPane scroll = new JScrollPane(view);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setPreferredSize(new Dimension(Math.min(size.width, 1000) + 20, Math.min(size.height, 600) + 20));
        add(scroll, BorderLayout.CENTER);
        pack();
        setLocationRelativeTo(frame);
    }

    /**
     * Opens the block or the memory that is under the mouse, if there is one.
     *
     * @param point the position of the mouse
     **/
    private void openBlockAt(Point point) {
        for (Component component : block.getInner().getComponents()) {
            if (Geometry.getBounds(component).contains(point)) {
                frame.lookInside(component, getRoot());
            }
        }
    }
}
