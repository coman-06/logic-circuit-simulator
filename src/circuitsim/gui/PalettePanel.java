/*
    File: PalettePanel.java

    Date          Author        Changes
    2026-12-22    Darian Coman  Created
    2026-12-22    Darian Coman  New look
    2026-12-23    Darian Coman  Pictures on the buttons
    2026-12-23    Darian Coman  Tooltips
    2026-12-24    Darian Coman  Groups of components
    2026-12-24    Darian Coman  Blocks
    2026-12-24    Darian Coman  Only the allowed gates during a challenge
*/

package circuitsim.gui;

import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Collection;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;

import circuitsim.model.BlockDefinition;
import circuitsim.model.ComponentType;
import circuitsim.model.SubCircuit;

/**
 * The palette at the left side of the window: one button for each kind of component.
 * <p>
 * The panel only reports which button was clicked; placing the component is the job of the board.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class PalettePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    /** The board on which the chosen component is placed. **/
    private final CircuitCanvas canvas;

    /** The window, which can open and remove blocks. **/
    private final MainFrame frame;

    /** The blocks that can be placed. **/
    private transient Collection<BlockDefinition> blocks = new ArrayList<BlockDefinition>();

    /** The kinds that can be placed during a challenge, or null for all of them. **/
    private Collection<ComponentType> allowed;

    /**
     * Creates the palette, with one button for every value of {@link ComponentType}. The blocks come later, with
     * {@link #setBlocks(Collection)}.
     *
     * @param frame  the window with the palette
     * @param canvas the board to tell when a button is clicked
     **/
    public PalettePanel(MainFrame frame, CircuitCanvas canvas) {
        this.frame = frame;
        this.canvas = canvas;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Theme.PANEL);
        setBorder(BorderFactory.createEmptyBorder(4, 14, 14, 14));

        showTiles();
    }

    /**
     * Shows other blocks at the end of the palette.
     *
     * @param blocks the blocks
     **/
    public void setBlocks(Collection<BlockDefinition> blocks) {
        this.blocks = blocks;
        showTiles();
    }

    /**
     * Shows only some kinds of components.
     *
     * @param allowed the kinds to show, or null for all of them
     **/
    public void setAllowed(Collection<ComponentType> allowed) {
        this.allowed = allowed;
        showTiles();
    }

    /**
     * Creates the buttons again.
     **/
    private void showTiles() {
        removeAll();
        String group = "";
        JPanel tiles = null;
        for (ComponentType type : ComponentType.values()) {
            if (allowed != null && !allowed.contains(type)) {
                continue;
            }
            if (!type.getGroup().equals(group)) {           // the first component of a new group
                group = type.getGroup();
                tiles = addGroup(group);
            }
            if (type == ComponentType.BLOCK) {
                addBlocks(tiles);
            } else {
                JButton button = createTile(type.getDisplayName(), new ComponentIcon(type), type.getDescription());
                button.addActionListener(e -> canvas.startPlacing(type));
                tiles.add(button);
            }
        }
        revalidate();
        repaint();
    }

    /**
     * Creates the buttons of the blocks.
     *
     * @param tiles the panel for the buttons
     **/
    private void addBlocks(JPanel tiles) {
        for (BlockDefinition block : blocks) {
            ComponentIcon icon = new ComponentIcon(new SubCircuit(block, "", 0, 0));
            JButton button = createTile(block.getName(), icon, block.getName() + ": right-click for more");
            button.addActionListener(e -> canvas.startPlacing(block));
            JPopupMenu menu = new JPopupMenu();
            menu.add("Open as a circuit").addActionListener(e -> frame.openBlock(block));
            menu.add("Remove from the palette").addActionListener(e -> frame.removeBlock(block));
            button.setComponentPopupMenu(menu);
            tiles.add(button);
        }
    }

    /**
     * Adds a title and an empty place for the buttons under it, in three columns.
     *
     * @param title the title of the group
     * @return the panel for the buttons
     **/
    private JPanel addGroup(String title) {
        JLabel label = new JLabel(title);
        label.setFont(Theme.SMALL);
        label.setForeground(Theme.PANEL_TEXT);
        label.setBorder(BorderFactory.createEmptyBorder(8, 0, 4, 0));
        label.setAlignmentX(LEFT_ALIGNMENT);
        add(label);

        JPanel tiles = new JPanel(new GridLayout(0, 3, 6, 6));      // 6 pixels between the buttons
        tiles.setOpaque(false);
        tiles.setAlignmentX(LEFT_ALIGNMENT);
        add(tiles);
        return tiles;
    }

    /**
     * Creates a button with a small picture above the name.
     *
     * @param name the name
     * @param icon the picture
     * @param tip  the text shown when the mouse stays over the button
     * @return the button
     **/
    private JButton createTile(String name, ComponentIcon icon, String tip) {
        JButton button = new AppButton(name);
        button.setFont(Theme.TILE);
        button.setIcon(icon);
        button.setToolTipText(tip);
        button.setHorizontalTextPosition(JButton.CENTER);
        button.setVerticalTextPosition(JButton.BOTTOM);
        button.setIconTextGap(2);
        button.setBorder(BorderFactory.createEmptyBorder(4, 2, 3, 2));
        button.setPreferredSize(new Dimension(78, 52));
        return button;
    }
}
