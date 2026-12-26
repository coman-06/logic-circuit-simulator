/*
    File: TruthTableDialog.java

    Date          Author        Changes
    2026-12-23    Darian Coman  Created
    2026-12-24    Darian Coman  Note for circuits with a memory
    2026-12-24    Darian Coman  The table is a class of its own
    2026-12-24    Darian Coman  Explains numbers with several bits
*/

package circuitsim.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import circuitsim.sim.TruthTable;

/**
 * The window that shows a truth table, with the inputs in white and the outputs in light teal.
 * <p>
 * Above the table there is a note if the circuit has a feedback loop, and one that explains the sign ~ if it
 * appears. The main window waits until this one is closed, so the circuit cannot change in the meantime.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class TruthTableDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    /** The table that is shown. **/
    private final TruthTable table;

    /**
     * Builds the window. It is not visible until setVisible(true) is called.
     *
     * @param owner the main window
     * @param table the table to show
     **/
    public TruthTableDialog(Frame owner, TruthTable table) {
        super(owner, "Truth table", true);              // true: the main window waits until this one is closed
        this.table = table;

        JButton closeButton = new AppButton("Close");
        closeButton.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        buttons.setBackground(Theme.PANEL);
        buttons.add(closeButton);

        add(createNotes(), BorderLayout.NORTH);
        add(new JScrollPane(new TruthTableView(table, 80, 360)), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);                   // in the middle of the main window
    }

    /**
     * Creates the notes above the table.
     *
     * @return a panel with up to two notes; without notes it takes up no space
     **/
    private JPanel createNotes() {
        JPanel notes = new JPanel(new GridLayout(0, 1, 0, 4));      // one column, as many rows as needed
        notes.setBackground(Theme.STATUS);
        if (table.dependsOnState()) {
            notes.add(new JLabel("The circuit has a memory: the results may depend on its previous state."));
        }
        if (table.hasUnstableRow()) {
            notes.add(new JLabel("~ means that the circuit oscillates for these inputs."));
        }
        if (table.hasNumbers()) {
            notes.add(new JLabel("The values with several bits are written in hexadecimal."));
        }
        if (notes.getComponentCount() > 0) {
            notes.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        }
        return notes;
    }
}
