/*
    File: TimingDialog.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;

import circuitsim.model.Component;
import circuitsim.model.Gate;
import circuitsim.model.Pin;
import circuitsim.model.SubCircuit;
import circuitsim.sim.Signal;
import circuitsim.sim.SignalRecorder;

/**
 * The window with the timing diagram. The signals are chosen with check boxes at the left. The main window can be
 * used while this one is open, and the diagram grows with every tick.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class TimingDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    /** The drawing. **/
    private final TimingView view = new TimingView();

    /** Makes the drawing scroll. **/
    private final JScrollPane scroll = new JScrollPane(view);

    /** The check boxes. **/
    private final JPanel choices = new JPanel();

    /** The signals that the user showed or hid; the others follow {@link #isShownAtFirst(Pin)}. **/
    private final Map<Pin, Boolean> choiceOf = new HashMap<Pin, Boolean>();

    /** The names on the check boxes, to find out when they must be made again. **/
    private List<String> shownNames = new ArrayList<String>();

    /** The source of the values. **/
    private SignalRecorder recorder;

    /**
     * Builds the window. It is not visible until setVisible(true) is called.
     *
     * @param owner    the main window
     * @param recorder the source of the values
     **/
    public TimingDialog(Frame owner, SignalRecorder recorder) {
        super(owner, "Timing diagram", false);          // false: the main window can still be used
        choices.setLayout(new BoxLayout(choices, BoxLayout.Y_AXIS));
        choices.setBackground(Theme.PANEL);
        choices.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        JScrollPane choiceScroll = new JScrollPane(choices);
        choiceScroll.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.LINE));
        choiceScroll.setPreferredSize(new Dimension(130, 100));
        choiceScroll.getVerticalScrollBar().setUnitIncrement(16);

        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setRowHeaderView(view.getNames());
        scroll.setColumnHeaderView(view.getScale());
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getHorizontalScrollBar().setUnitIncrement(24);

        JButton smaller = new AppButton("Zoom out");
        JButton larger = new AppButton("Zoom in");
        JButton close = new AppButton("Close");
        smaller.addActionListener(e -> view.zoom(false));
        larger.addActionListener(e -> view.zoom(true));
        close.addActionListener(e -> setVisible(false));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        buttons.setBackground(Theme.PANEL);
        buttons.add(smaller);
        buttons.add(larger);
        buttons.add(close);

        add(choiceScroll, BorderLayout.WEST);
        add(scroll, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        setSize(860, 420);
        setMinimumSize(new Dimension(480, 260));
        setLocationRelativeTo(owner);
        setRecorder(recorder);
    }

    /**
     * Shows the signals of another circuit.
     *
     * @param newRecorder the source of the values
     **/
    public final void setRecorder(SignalRecorder newRecorder) {
        recorder = newRecorder;
        choiceOf.clear();
        update();
        scrollToEnd();
    }

    /**
     * Draws everything again after a tick or a change of the circuit. If the end of the diagram was visible, it stays
     * visible.
     **/
    public final void update() {
        List<Signal> all = recorder.getSignals();
        List<String> names = new ArrayList<String>();
        for (Signal signal : all) {
            names.add(signal.getName() + "#" + System.identityHashCode(signal.getPin()));
        }
        if (!names.equals(shownNames)) {
            shownNames = names;
            createChoices(all);
        }
        List<Signal> chosen = new ArrayList<Signal>();
        for (Signal signal : all) {
            if (isShown(signal.getPin())) {
                chosen.add(signal);
            }
        }
        JScrollBar bar = scroll.getHorizontalScrollBar();
        boolean atEnd = bar.getValue() + bar.getVisibleAmount() >= bar.getMaximum() - 40;
        view.show(recorder, chosen);
        if (atEnd) {
            scrollToEnd();
        }
    }

    /**
     * Shows the newest ticks.
     **/
    public final void scrollToEnd() {
        validate();                                     // the scroll bar must know the new width first
        scroll.getHorizontalScrollBar().setValue(scroll.getHorizontalScrollBar().getMaximum());
    }

    /**
     * Makes one check box for each signal.
     *
     * @param signals the signals
     **/
    private void createChoices(List<Signal> signals) {
        choices.removeAll();
        JLabel title = new JLabel("SIGNALS");
        title.setFont(Theme.SMALL);
        title.setBorder(BorderFactory.createEmptyBorder(0, 4, 4, 0));
        choices.add(title);
        for (Signal signal : signals) {
            Pin pin = signal.getPin();
            JCheckBox box = new JCheckBox(signal.getName(), isShown(pin));
            box.setFont(Theme.FONT);
            box.setOpaque(false);
            box.setFocusable(false);
            box.addActionListener(e -> {
                choiceOf.put(pin, box.isSelected());
                update();
            });
            choices.add(box);
        }
        choices.revalidate();
        choices.repaint();
    }

    /**
     * Tells whether a signal is drawn.
     *
     * @param pin the pin of the signal
     * @return the choice of the user, if there is one
     **/
    private boolean isShown(Pin pin) {
        Boolean choice = choiceOf.get(pin);
        return choice != null ? choice : isShownAtFirst(pin);
    }

    /**
     * Tells whether a signal is drawn before the user chooses: the inputs, the clocks, the LEDs and the output Q of
     * the flip-flops, but not the gates and blocks.
     *
     * @param pin the pin of the signal
     * @return true if it is drawn
     **/
    private boolean isShownAtFirst(Pin pin) {
        Component owner = pin.getOwner();
        return !(owner instanceof Gate) && !(owner instanceof SubCircuit) && pin.getIndex() == 0;
    }
}
