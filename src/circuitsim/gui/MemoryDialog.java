/*
    File: MemoryDialog.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import circuitsim.edit.DataCommand;
import circuitsim.exceptions.CircuitException;
import circuitsim.model.Memory;
import circuitsim.model.Pin;
import circuitsim.model.Rom;
import circuitsim.model.Words;

/**
 * The window with the words of a memory, in hexadecimal. The word at the present address is marked. The words of a ROM
 * on the board can be changed, one by one or all together; a RAM and a ROM inside a block are only shown.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class MemoryDialog extends InsideDialog {

    private static final long serialVersionUID = 1L;

    /** The largest number of words in a row. **/
    private static final int WORDS_IN_ROW = 16;

    /** The height of a row, in pixels. **/
    private static final int ROW = 26;

    /** The main window, which does the changes. **/
    private final MainFrame frame;

    /** The words that are shown. **/
    private final transient Words words;

    /** Whether the words can be changed here. **/
    private final boolean isEditable;

    /** The content of the table. **/
    private final WordTable model = new WordTable();

    /** The table with the words. **/
    private final JTable table = new JTable(model);

    /** The field with all the words of a ROM. **/
    private final JTextField allWords = new JTextField();

    /** The number of words and of bits when the table was built; another size needs another table. **/
    private String shownSize = "";

    /** The words that {@link #allWords} received last. **/
    private String shownData;

    /**
     * Builds the window. It is not visible until setVisible(true) is called.
     *
     * @param frame  the main window
     * @param memory the RAM or ROM to show
     * @param root   the component on the board that contains it, or the same one
     **/
    public MemoryDialog(MainFrame frame, circuitsim.model.Component memory, circuitsim.model.Component root) {
        super(frame, "Contents of " + memory.getLabel(), memory, root);
        this.frame = frame;
        this.words = ((Memory) memory).getWords();
        this.isEditable = memory instanceof Rom && memory == root;

        JLabel note = new JLabel(isEditable ? "Double-click a word to change it. All the numbers are hexadecimal."
                : "The words at this moment, in hexadecimal. They cannot be changed here.");
        note.setOpaque(true);
        note.setBackground(Theme.STATUS);
        note.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        add(note, BorderLayout.NORTH);

        table.setFont(Theme.FONT);
        table.getTableHeader().setFont(Theme.BOLD);
        table.getTableHeader().setReorderingAllowed(false);
        ((DefaultTableCellRenderer) table.getTableHeader().getDefaultRenderer()).setHorizontalAlignment(JLabel.CENTER);
        table.setRowHeight(ROW);
        table.setGridColor(Theme.LINE);
        table.setCellSelectionEnabled(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setDefaultRenderer(Object.class, new WordRenderer());
        table.putClientProperty("terminateEditOnFocusLost", true);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(scroll, BorderLayout.CENTER);
        if (isEditable) {
            add(createEditor(), BorderLayout.SOUTH);
        }
        update();
        setLocationRelativeTo(frame);
    }

    /**
     * Creates the part under the table, where all the words can be written or pasted at once.
     *
     * @return the panel
     **/
    private JPanel createEditor() {
        JButton write = new JButton("Write all");
        write.addActionListener(e -> write(allWords.getText()));
        allWords.addActionListener(e -> write(allWords.getText()));
        JPanel editor = new JPanel(new BorderLayout(10, 6));
        editor.setBackground(Theme.PANEL);
        editor.setBorder(BorderFactory.createEmptyBorder(10, 14, 12, 14));
        editor.add(new JLabel("All the words, separated by commas or spaces:"), BorderLayout.NORTH);
        editor.add(allWords, BorderLayout.CENTER);
        editor.add(write, BorderLayout.EAST);
        return editor;
    }

    /**
     * Changes the words of the ROM, as one change that can be undone.
     *
     * @param data all the words
     **/
    private void write(String data) {
        try {
            frame.perform(new DataCommand(frame.getCircuit(), getShown(), data));
            frame.showStatus("Changed the contents of " + getShown().getLabel());
        } catch (CircuitException e) {
            frame.showError(e);
        }
    }

    /**
     * Shows the present words. The table is built again if the memory has another size.
     **/
    @Override
    public void update() {
        setTitle("Contents of " + getShown().getLabel());
        String size = words.getCount() + " x " + words.getBits();
        if (!size.equals(shownSize)) {
            shownSize = size;
            table.removeEditor();
            model.fireTableStructureChanged();
            int width = 60 * model.getColumnCount();
            int height = ROW * Math.min(WORDS_IN_ROW, model.getRowCount());
            table.setPreferredScrollableViewportSize(new Dimension(width, height));
            pack();
        }
        String data = getShown().getData();
        if (isEditable && !data.equals(shownData)) {
            shownData = data;
            allWords.setText(data);
            allWords.setCaretPosition(0);
        }
        repaint();
    }

    /**
     * The content of the table: the address of the first word of every row, then the words. An inner class, because it
     * works with the words of the window.
     **/
    private class WordTable extends AbstractTableModel {

        private static final long serialVersionUID = 1L;

        /**
         * Returns the number of rows.
         *
         * @return enough rows for all the words
         **/
        @Override
        public int getRowCount() {
            return words == null ? 0 : words.getCount() / (getColumnCount() - 1);
        }

        /**
         * Returns the number of columns.
         *
         * @return the words of a row, and one column for the address
         **/
        @Override
        public int getColumnCount() {
            return 1 + (words == null ? 1 : Math.min(WORDS_IN_ROW, words.getCount()));
        }

        /**
         * Returns the title of a column.
         *
         * @param column the column
         * @return the last digit of the addresses in this column
         **/
        @Override
        public String getColumnName(int column) {
            return column == 0 ? "" : Integer.toHexString(column - 1).toUpperCase();
        }

        /**
         * Returns the text of a cell.
         *
         * @param row    the row
         * @param column the column
         * @return an address or a word, in hexadecimal
         **/
        @Override
        public Object getValueAt(int row, int column) {
            int address = getAddress(row, column);
            return column == 0 ? Pin.toText(address + 1, words.getAddressBits())
                    : Pin.toText(words.get(address), words.getBits());
        }

        /**
         * Tells whether a cell can be changed.
         *
         * @param row    the row
         * @param column the column
         * @return true for the words of a ROM on the board
         **/
        @Override
        public boolean isCellEditable(int row, int column) {
            return isEditable && column > 0;
        }

        /**
         * Changes a word after the user wrote in its cell.
         *
         * @param value  the text
         * @param row    the row
         * @param column the column
         **/
        @Override
        public void setValueAt(Object value, int row, int column) {
            try {
                int address = getAddress(row, column);
                int word = Words.parseWord(value.toString().trim(), words.getBits());
                if (word != words.get(address)) {
                    write(words.toText(address, word));
                }
            } catch (CircuitException e) {
                frame.showError(e);
            }
        }
    }

    /**
     * Finds the address of a cell.
     *
     * @param row    the row
     * @param column the column, from 1
     * @return the address of the word in this cell
     **/
    private int getAddress(int row, int column) {
        return row * (model.getColumnCount() - 1) + column - 1;
    }

    /**
     * Draws the cells: the addresses on a teal background, and the word at the present address marked.
     **/
    private class WordRenderer extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        /**
         * Prepares the drawing of a cell.
         *
         * @param owner      the table
         * @param value      the text of the cell
         * @param isSelected true if the cell is selected
         * @param hasFocus   true if the cell receives the keys
         * @param row        the row
         * @param column     the column
         * @return the label that draws the cell
         **/
        @Override
        public Component getTableCellRendererComponent(JTable owner, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(owner, value, isSelected, hasFocus, row, column);
            boolean isMarked = column > 0 && getAddress(row, column) == ((Memory) getShown()).getAddress();
            setHorizontalAlignment(CENTER);
            setFont(column == 0 || isMarked ? Theme.BOLD : Theme.FONT);
            if (column == 0) {
                setBackground(Theme.PANEL);
            } else if (isMarked) {
                setBackground(new Color(190, 232, 190));
            } else if (!isSelected) {
                setBackground(Color.WHITE);
            }
            setForeground(Theme.INK);
            return this;
        }
    }
}
