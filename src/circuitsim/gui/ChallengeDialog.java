/*
    File: ChallengeDialog.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;

import circuitsim.challenge.Challenge;
import circuitsim.challenge.ChallengeList;
import circuitsim.challenge.ChallengeProgress;

/**
 * The window with the list of challenges and the stars won so far.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ChallengeDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    /** The challenges. **/
    private final JList<Challenge> list = new JList<Challenge>(ChallengeList.getAll().toArray(new Challenge[0]));

    /** The best results. **/
    private final transient ChallengeProgress progress;

    /** The chosen challenge; null until Start is clicked. **/
    private transient Challenge result;

    /**
     * Builds the window. It is not visible until setVisible(true) is called.
     *
     * @param owner    the main window
     * @param progress the best results
     **/
    public ChallengeDialog(Frame owner, ChallengeProgress progress) {
        super(owner, "Challenges", true);               // true: the main window waits until this one is closed
        this.progress = progress;

        int total = 0;
        for (Challenge challenge : ChallengeList.getAll()) {
            total += progress.getStars(challenge);
        }
        JLabel note = new JLabel("Build the circuit with the gates you get. Fewer gates give more stars.   "
                + total + " of " + Challenge.MAX_STARS * ChallengeList.getAll().size() + " stars");
        note.setOpaque(true);
        note.setBackground(Theme.STATUS);
        note.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new RowRenderer());
        list.setSelectedIndex(findFirstUnsolved());
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2) {
                    start();
                }
            }
        });
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setPreferredSize(new Dimension(620, 400));

        JButton startButton = new AppButton("Start");
        JButton closeButton = new AppButton("Close");
        startButton.addActionListener(e -> start());
        closeButton.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        buttons.setBackground(Theme.PANEL);
        buttons.add(startButton);
        buttons.add(closeButton);

        add(note, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(startButton);
        pack();
        setLocationRelativeTo(owner);
        list.ensureIndexIsVisible(list.getSelectedIndex());
    }

    /**
     * Finds the challenge to propose.
     *
     * @return the place in the list of the first one without stars, or 0 if all are solved
     **/
    private int findFirstUnsolved() {
        for (int i = 0; i < ChallengeList.getAll().size(); i++) {
            if (progress.getStars(ChallengeList.getAll().get(i)) == 0) {
                return i;
            }
        }
        return 0;
    }

    /**
     * Remembers the chosen challenge and closes the window.
     **/
    private void start() {
        result = list.getSelectedValue();
        dispose();
    }

    /**
     * Returns the chosen challenge.
     *
     * @return the challenge, or null if the window was closed without choosing one
     **/
    public Challenge getResult() {
        return result;
    }

    /**
     * Writes stars as text.
     *
     * @param stars the number of full stars
     * @return three characters, full or empty stars
     **/
    static String toText(int stars) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < Challenge.MAX_STARS; i++) {
            text.append(i < stars ? '\u2605' : '\u2606');
        }
        return text.toString();
    }

    /** Draws one challenge of the list: its number, name and stars, and under them the task. **/
    private class RowRenderer extends DefaultListCellRenderer {

        private static final long serialVersionUID = 1L;

        /**
         * Prepares the drawing of a row.
         *
         * @param jList      the list
         * @param value      the challenge
         * @param index      its place in the list
         * @param isSelected whether it is selected
         * @param hasFocus   whether it has the keyboard focus
         * @return the component that draws the row
         **/
        @Override
        public Component getListCellRendererComponent(JList<?> jList, Object value, int index, boolean isSelected,
                boolean hasFocus) {
            Challenge challenge = (Challenge) value;
            JPanel row = new JPanel(new BorderLayout(10, 2));
            row.setBackground(isSelected ? Theme.PRESSED : jList.getBackground());
            row.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
            JLabel title = new JLabel((index + 1) + ".  " + challenge.getTitle());
            title.setFont(Theme.BOLD);
            JLabel stars = new JLabel(toText(progress.getStars(challenge)));
            stars.setForeground(Theme.STAR);
            stars.setFont(Theme.STARS);
            JLabel task = new JLabel(challenge.getTask());
            task.setFont(Theme.FONT);
            row.add(title, BorderLayout.CENTER);
            row.add(stars, BorderLayout.EAST);
            row.add(task, BorderLayout.SOUTH);
            return row;
        }
    }
}
