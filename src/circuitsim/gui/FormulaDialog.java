/*
    File: FormulaDialog.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

import circuitsim.exceptions.CircuitException;
import circuitsim.logic.CircuitBuilder;
import circuitsim.logic.Expression;
import circuitsim.logic.FormulaParser;
import circuitsim.logic.Minimizer;
import circuitsim.model.Circuit;

/**
 * The window where a formula is written and turned into a circuit. It also shows the formulas of the open circuit,
 * which can be changed and built again.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class FormulaDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    /** The formulas. **/
    private final JTextArea textArea = new JTextArea(6, 46);

    /** Whether the formulas are simplified before the circuit is built. **/
    private final JCheckBox simplifyBox = new JCheckBox("Simplify first", true);

    /** Shows what is wrong with the formulas. **/
    private final JLabel errorLabel = new JLabel(" ");

    /** The finished circuit; null until Build works. **/
    private transient Circuit result;

    /**
     * Builds the window. It is not visible until setVisible(true) is called.
     *
     * @param owner the main window
     * @param title the title of the window
     * @param note  what the user sees above the formulas
     * @param text  the formulas shown at the beginning
     **/
    public FormulaDialog(Frame owner, String title, String note, String text) {
        super(owner, title, true);                      // true: the main window waits until this one is closed
        textArea.setText(text);
        textArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 16));
        textArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JPanel notes = new JPanel(new GridLayout(0, 1, 0, 4));
        notes.setBackground(Theme.STATUS);
        notes.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        notes.add(new JLabel(note));
        notes.add(new JLabel("!  NOT        &  AND        ^  XOR        |  OR        ( )  brackets"));

        simplifyBox.setOpaque(false);
        simplifyBox.setFocusable(false);
        simplifyBox.setFont(Theme.FONT);
        errorLabel.setForeground(new Color(190, 40, 40));
        errorLabel.setBorder(BorderFactory.createEmptyBorder(8, 14, 0, 14));
        JButton buildButton = new AppButton("Build circuit");
        JButton closeButton = new AppButton("Close");
        buildButton.addActionListener(e -> build());
        closeButton.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        buttons.setOpaque(false);
        buttons.add(simplifyBox);
        buttons.add(buildButton);
        buttons.add(closeButton);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBackground(Theme.PANEL);
        bottom.add(errorLabel, BorderLayout.NORTH);
        bottom.add(buttons, BorderLayout.SOUTH);

        add(notes, BorderLayout.NORTH);
        add(new JScrollPane(textArea), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);
    }

    /**
     * Builds the circuit and closes the window, or shows what is wrong and leaves it open.
     **/
    private void build() {
        try {
            Map<String, Expression> formulas = new FormulaParser().parse(textArea.getText());
            if (simplifyBox.isSelected()) {
                Map<String, Expression> simple = new LinkedHashMap<String, Expression>();
                for (String name : formulas.keySet()) {
                    simple.put(name, new Minimizer().simplify(formulas.get(name)));
                }
                formulas = simple;
            }
            result = new CircuitBuilder().build(formulas);
            dispose();
        } catch (CircuitException e) {
            errorLabel.setText(e.getMessage());
        }
    }

    /**
     * Returns the circuit that was built.
     *
     * @return the circuit, or null if the window was closed without building one
     **/
    public Circuit getResult() {
        return result;
    }

    /**
     * Returns the formulas in the window.
     *
     * @return the text
     **/
    public String getText() {
        return textArea.getText();
    }
}
