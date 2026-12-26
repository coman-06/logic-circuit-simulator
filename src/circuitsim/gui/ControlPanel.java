/*
    File: ControlPanel.java

    Date          Author        Changes
    2026-12-22    Darian Coman  Created
    2026-12-22    Darian Coman  New look, speed shown next to the slider
    2026-12-23    Darian Coman  Colours of the texts
    2026-12-23    Darian Coman  Tooltips
    2026-12-24    Darian Coman  Button for the timing diagram
*/

package circuitsim.gui;

import java.awt.Dimension;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;

/**
 * The control bar under the board: the buttons that run the simulation, the speed slider and the tick
 * counter.
 * <p>
 * The bar does not run anything itself: it passes every click on to the main window.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class ControlPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    /** The window that carries out the commands. **/
    private final MainFrame frame;

    /** Starts the simulation; grey while it is running. **/
    private final JButton runButton = new AppButton("Run");

    /** Stops the simulation; grey while it is not running. **/
    private final JButton pauseButton = new AppButton("Pause");

    /** The speed, from 1 to 50 ticks per second; it starts at 10. **/
    private final JSlider speedSlider = new JSlider(1, 50, 10);

    /** Shows how many ticks have passed. **/
    private final JLabel tickLabel = new JLabel();

    /** Shows the speed chosen with the slider. **/
    private final JLabel speedLabel = new JLabel();

    /**
     * Creates the control bar, with the tick counter at 0 and the simulation not running.
     *
     * @param frame the window that carries out the commands
     **/
    public ControlPanel(MainFrame frame) {
        this.frame = frame;
        setLayout(new BoxLayout(this, BoxLayout.X_AXIS));
        setBackground(Theme.PANEL);
        setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE),
                BorderFactory.createEmptyBorder(10, 14, 10, 18)));
        speedSlider.setUI(new SliderLook(speedSlider));
        speedSlider.setOpaque(false);
        speedSlider.setFocusable(false);
        speedSlider.setMaximumSize(new Dimension(220, 30));
        tickLabel.setFont(Theme.BOLD);

        JLabel speedTitle = new JLabel("Speed");
        speedTitle.setForeground(Theme.PANEL_TEXT);
        speedLabel.setForeground(Theme.PANEL_TEXT);
        tickLabel.setForeground(Theme.PANEL_TEXT);

        JButton stepButton = new AppButton("Step");
        JButton resetButton = new AppButton("Reset");
        JButton tableButton = new AppButton("Truth table");
        JButton timingButton = new AppButton("Timing");
        runButton.setToolTipText("Start the simulation (F5)");
        pauseButton.setToolTipText("Stop the simulation (F6)");
        stepButton.setToolTipText("Advance by one tick (F7)");
        resetButton.setToolTipText("Go back to tick 0 (F8)");
        tableButton.setToolTipText("Show the outputs for all the inputs");
        timingButton.setToolTipText("Draw the signals over time (F9)");
        speedSlider.setToolTipText("Ticks per second while the simulation runs");

        runButton.addActionListener(e -> this.frame.run());
        pauseButton.addActionListener(e -> this.frame.pause());
        stepButton.addActionListener(e -> this.frame.step());
        resetButton.addActionListener(e -> this.frame.resetSimulation());
        tableButton.addActionListener(e -> this.frame.showTruthTable());
        timingButton.addActionListener(e -> this.frame.showTimingDiagram());
        speedSlider.addChangeListener(e -> {
            showSpeed();
            this.frame.setSpeed(speedSlider.getValue());
        });

        add(runButton);                         // the struts are the empty space between the parts
        add(Box.createHorizontalStrut(10));
        add(pauseButton);
        add(Box.createHorizontalStrut(10));
        add(stepButton);
        add(Box.createHorizontalStrut(10));
        add(resetButton);
        add(Box.createHorizontalStrut(10));
        add(tableButton);
        add(Box.createHorizontalStrut(10));
        add(timingButton);
        add(Box.createHorizontalStrut(30));
        add(speedTitle);
        add(Box.createHorizontalStrut(10));
        add(speedSlider);
        add(Box.createHorizontalStrut(10));
        add(speedLabel);
        add(Box.createHorizontalGlue());        // pushes the tick counter to the right
        add(tickLabel);

        showSpeed();
        setTick(0);
        setRunning(false);
    }

    /**
     * Shows the number of ticks that have passed.
     *
     * @param tick the tick counter of the simulator
     **/
    public void setTick(long tick) {
        tickLabel.setText("Tick: " + tick);
    }

    /**
     * Makes only the useful button clickable: Pause while the simulation is running, Run otherwise.
     *
     * @param running true if the simulation is running
     **/
    public void setRunning(boolean running) {
        runButton.setEnabled(!running);
        pauseButton.setEnabled(running);
    }

    /**
     * Shows the value of the slider next to it.
     **/
    private void showSpeed() {
        speedLabel.setText(speedSlider.getValue() + " ticks/s");
    }
}
