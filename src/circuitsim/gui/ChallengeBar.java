/*
    File: ChallengeBar.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

import circuitsim.challenge.Challenge;

/**
 * The strip above the board while a challenge is solved: what to build, the number of gates used and the buttons.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ChallengeBar extends JPanel {

    private static final long serialVersionUID = 1L;

    /** The name of the challenge. **/
    private final JLabel titleLabel = new JLabel();

    /** What must be built. **/
    private final JLabel taskLabel = new JLabel();

    /** The number of gates used and the number needed for three stars. **/
    private final JLabel countLabel = new JLabel();

    /**
     * Creates the strip. It is hidden until a challenge starts.
     *
     * @param frame the main window, which does the work
     **/
    public ChallengeBar(MainFrame frame) {
        setLayout(new BorderLayout());
        setBackground(Theme.STATUS);
        setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.LINE),
                BorderFactory.createEmptyBorder(4, 14, 8, 4)));
        titleLabel.setFont(Theme.BOLD);
        taskLabel.setFont(Theme.FONT);
        countLabel.setFont(Theme.FONT);

        JButton checkButton = new AppButton("Check");
        JButton leaveButton = new AppButton("Leave");
        checkButton.addActionListener(e -> frame.checkChallenge());
        leaveButton.addActionListener(e -> frame.leaveChallenge());
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        right.setOpaque(false);
        right.add(countLabel);
        right.add(checkButton);
        right.add(leaveButton);

        add(titleLabel, BorderLayout.CENTER);
        add(right, BorderLayout.EAST);
        add(taskLabel, BorderLayout.SOUTH);
        setVisible(false);
    }

    /**
     * Shows a challenge.
     *
     * @param challenge the challenge, or null to hide the strip
     **/
    public void setChallenge(Challenge challenge) {
        if (challenge != null) {
            titleLabel.setText("Challenge: " + challenge.getTitle());
            taskLabel.setText(challenge.getTask());
        }
        setVisible(challenge != null);
    }

    /**
     * Shows how many gates are used.
     *
     * @param count the number of gates on the board
     * @param best  the number of gates for three stars
     **/
    public void setGateCount(int count, int best) {
        countLabel.setText("Gates: " + count + "  (3 stars: " + best + ")");
    }
}
