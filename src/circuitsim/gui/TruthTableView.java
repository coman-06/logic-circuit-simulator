/*
    File: TruthTableView.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;

import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import circuitsim.sim.TruthTable;

/**
 * A truth table as it is drawn: the inputs in white, the outputs in light teal, everything centred.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class TruthTableView extends JTable {

    private static final long serialVersionUID = 1L;

    /** The height of a row, in pixels. **/
    private static final int ROW = 26;

    /**
     * Creates the table.
     *
     * @param table       the values
     * @param columnWidth the usual width of a column, in pixels
     * @param minimum     the smallest width of the whole table
     **/
    public TruthTableView(TruthTable table, int columnWidth, int minimum) {
        super(createModel(table));
        setFont(Theme.FONT);
        getTableHeader().setFont(Theme.BOLD);
        getTableHeader().setReorderingAllowed(false);
        ((DefaultTableCellRenderer) getTableHeader().getDefaultRenderer()).setHorizontalAlignment(JLabel.CENTER);
        setRowHeight(ROW);
        setGridColor(Theme.LINE);
        setFocusable(false);
        setRowSelectionAllowed(false);
        FontMetrics letters = getFontMetrics(Theme.BOLD);
        int total = 0;
        for (int column = 0; column < getColumnCount(); column++) {
            boolean isInput = column < table.getInputCount();
            DefaultTableCellRenderer cells = new DefaultTableCellRenderer();
            cells.setHorizontalAlignment(JLabel.CENTER);
            cells.setBackground(isInput ? Color.WHITE : Theme.HOVER);       // the outputs are light teal
            getColumnModel().getColumn(column).setCellRenderer(cells);
            int columnSize = Math.max(columnWidth, letters.stringWidth(getColumnName(column)) + 16);   // a long name
            getColumnModel().getColumn(column).setPreferredWidth(columnSize);
            total += columnSize;
        }
        int width = Math.min(900, Math.max(minimum, total));
        int height = ROW * Math.min(16, getRowCount());                     // more than 16 rows: a scroll bar
        setPreferredScrollableViewportSize(new Dimension(width, height));
    }

    /**
     * Copies the names and the values.
     *
     * @param table the truth table
     * @return the content of the drawn table, which cannot be edited
     **/
    private static DefaultTableModel createModel(TruthTable table) {
        DefaultTableModel model = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (String name : table.getColumnNames()) {
            model.addColumn(name);
        }
        for (int row = 0; row < table.getRowCount(); row++) {
            String[] values = new String[model.getColumnCount()];
            for (int col = 0; col < model.getColumnCount(); col++) {
                values[col] = table.getValue(row, col);
            }
            model.addRow(values);
        }
        return model;
    }
}
