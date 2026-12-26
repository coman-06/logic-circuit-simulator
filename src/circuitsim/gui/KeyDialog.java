/*
    File: KeyDialog.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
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
import javax.swing.JPasswordField;

/**
 * Asks for the key of the assistant. The key is shown as dots and is only given to the caller: it is never written in
 * a file.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class KeyDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    /** The lines above the text box. **/
    private static final String[] NOTES = {
        "The assistant uses Claude, an AI service of Anthropic. It needs an API key.",
        "You can make a key at platform.claude.com. Every question is paid from its credit.",
        "The key is kept only until you close the program. It is never saved."};

    /** Where the key is written. **/
    private final JPasswordField keyField = new JPasswordField(40);

    /** The key; null until the user accepts. **/
    private transient String key;

    /**
     * Builds the window. It is not visible until setVisible(true) is called.
     *
     * @param owner the main window
     **/
    public KeyDialog(Frame owner) {
        super(owner, "Key of the assistant", true);         // true: the main window waits until this one is closed
        JPanel notes = new JPanel(new GridLayout(0, 1, 0, 4));
        notes.setBackground(Theme.STATUS);
        notes.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        for (String note : NOTES) {
            JLabel label = new JLabel(note);
            label.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 12));      // the end is never cut off
            notes.add(label);
        }

        JPanel middle = new JPanel(new BorderLayout(10, 0));
        middle.setBackground(Theme.PANEL);
        middle.setBorder(BorderFactory.createEmptyBorder(14, 14, 4, 14));
        middle.add(new JLabel("Key:"), BorderLayout.WEST);
        middle.add(keyField, BorderLayout.CENTER);

        JButton useButton = new AppButton("Use this key");
        JButton cancelButton = new AppButton("Cancel");
        useButton.addActionListener(e -> accept());
        cancelButton.addActionListener(e -> dispose());
        keyField.addActionListener(e -> accept());          // Enter
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        buttons.setBackground(Theme.PANEL);
        buttons.add(useButton);
        buttons.add(cancelButton);

        add(notes, BorderLayout.NORTH);
        add(middle, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(owner);
    }

    /**
     * Takes the key and closes the window. An empty text box does nothing.
     **/
    private void accept() {
        String text = new String(keyField.getPassword()).trim();
        if (!text.isEmpty()) {
            key = text;
            keyField.setText("");
            dispose();
        }
    }

    /**
     * Returns the key.
     *
     * @return the key, or null if the user gave none
     **/
    public String getKey() {
        return key;
    }
}
