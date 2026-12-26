/*
    File: PreviewDialog.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import circuitsim.exceptions.TruthTableException;
import circuitsim.model.Circuit;
import circuitsim.sim.TruthTable;
import circuitsim.sim.TruthTableGenerator;

/**
 * Shows the circuit made by the assistant before it is put on the board. The truth table next to it is calculated here
 * by the program, so the user does not have to believe what the assistant says.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class PreviewDialog extends JDialog {

    /** What the user can decide. **/
    public enum Decision {

        /** Put the circuit on the board. **/
        APPLY,

        /** Throw it away. **/
        DISCARD,

        /** The window was closed: decide another time. **/
        LATER
    }

    private static final long serialVersionUID = 1L;

    /** The largest size of the drawing. **/
    private static final Dimension LARGEST = new Dimension(820, 500);

    /** What the user decided. **/
    private Decision decision = Decision.LATER;

    /**
     * Builds the window. It is not visible until setVisible(true) is called.
     *
     * @param owner        the main window
     * @param circuit      the circuit made by the assistant
     * @param boardChanged whether the user changed the board after the question
     **/
    public PreviewDialog(Frame owner, Circuit circuit, boolean boardChanged) {
        super(owner, "Circuit from the assistant", true);   // true: the main window waits until this one is closed
        JPanel notes = new JPanel(new GridLayout(0, 1, 0, 4));
        notes.setBackground(Theme.STATUS);
        notes.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        notes.add(new JLabel("This circuit will replace the one on the board. Undo brings the old one back."));
        if (boardChanged) {
            JLabel warning = new JLabel("You changed the board after your question. Those changes are not in this "
                    + "circuit.");
            warning.setFont(Theme.BOLD);
            notes.add(warning);
        }
        try {
            TruthTable table = new TruthTableGenerator().generate(circuit);
            if (table.dependsOnState()) {
                notes.add(new JLabel("The circuit has a memory: the table may depend on its previous state."));
            }
            if (table.hasUnstableRow()) {
                notes.add(new JLabel("~ means that the circuit oscillates for these inputs."));
            }
            JScrollPane tableScroll = new JScrollPane(new TruthTableView(table, 60, 200));
            tableScroll.getViewport().setBackground(Color.WHITE);
            Dimension size = tableScroll.getPreferredSize();
            tableScroll.setPreferredSize(new Dimension(Math.min(size.width, 420) + 20, size.height));
            add(tableScroll, BorderLayout.EAST);
        } catch (TruthTableException e) {
            notes.add(new JLabel("No truth table: " + e.getMessage()));
        }

        CircuitView view = new CircuitView(circuit);
        JScrollPane scroll = new JScrollPane(view);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        Dimension size = view.getPreferredSize();
        scroll.setPreferredSize(new Dimension(Math.min(size.width, LARGEST.width) + 20,
                Math.min(size.height, LARGEST.height) + 20));

        JButton applyButton = new AppButton("Apply");
        JButton discardButton = new AppButton("Discard");
        applyButton.addActionListener(e -> close(Decision.APPLY));
        discardButton.addActionListener(e -> close(Decision.DISCARD));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        buttons.setBackground(Theme.PANEL);
        buttons.add(applyButton);
        buttons.add(discardButton);

        add(notes, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);
    }

    /**
     * Remembers the decision and closes the window.
     *
     * @param chosen the decision
     **/
    private void close(Decision chosen) {
        decision = chosen;
        dispose();
    }

    /**
     * Returns what the user decided.
     *
     * @return the decision
     **/
    public Decision getDecision() {
        return decision;
    }
}
