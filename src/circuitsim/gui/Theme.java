/*
    File: Theme.java

    Date          Author        Changes
    2026-12-22    Darian Coman  Created
    2026-12-23    Darian Coman  Colours of the window
    2026-12-23    Darian Coman  Font of the tooltips
    2026-12-24    Darian Coman  Font of the palette
    2026-12-24    Darian Coman  Stars
*/

package circuitsim.gui;

import java.awt.Color;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.UIManager;

/**
 * The look of the application: the fonts and colours shared by all the parts of the window. To change a colour
 * everywhere, it is enough to change it here.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public final class Theme {

    /** Font of the buttons, menus and messages. **/
    public static final Font FONT = new Font("Segoe UI", Font.PLAIN, 14);

    /** Font of the titles and of the texts on the board. **/
    public static final Font BOLD = new Font("Segoe UI", Font.BOLD, 14);

    /** Font of the names inside the gates. **/
    public static final Font SMALL = new Font("Segoe UI", Font.BOLD, 12);

    /** The font of the buttons in the palette. **/
    public static final Font TILE = new Font("Segoe UI", Font.PLAIN, 12);

    /** Colour of texts and of the outlines of the components. **/
    public static final Color INK = new Color(35, 38, 45);

    /** The font of the stars of a challenge. **/
    public static final Font STARS = new Font("Segoe UI Symbol", Font.PLAIN, 18);

    /** The colour of the stars of a challenge. **/
    public static final Color STAR = new Color(225, 150, 0);

    /** Colour of the selection on the board. **/
    public static final Color BLUE = new Color(40, 110, 220);

    /** Colour of the slider and of the outline of the button under the mouse. **/
    public static final Color ACCENT = new Color(0, 128, 128);

    /** Background of the palette and of the control bar. **/
    public static final Color PANEL = new Color(217, 240, 239);

    /** Colour of the texts in the palette and in the control bar. **/
    public static final Color PANEL_TEXT = new Color(35, 38, 45);

    /** Background of the status bar. **/
    public static final Color STATUS = new Color(190, 227, 226);

    /** Colour of the thin lines around the buttons and between the parts of the window. **/
    public static final Color LINE = new Color(150, 200, 199);

    /** Background of a button while the mouse is over it. **/
    public static final Color HOVER = new Color(224, 244, 244);

    /** Background of a button while it is held down. **/
    public static final Color PRESSED = new Color(192, 229, 229);

    /** Colour of a button that cannot be used now. **/
    public static final Color DISABLED = new Color(222, 227, 230);

    /** Utility class: no instances. **/
    private Theme() {
    }

    /**
     * Sets the Windows look and the fonts. Must be called before the window is created, because the parts of
     * the window read these settings in their constructors.
     **/
    public static void install() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // not important: the window then uses the standard Java look
        }
        String[] keys = {"Menu.font", "MenuItem.font", "Label.font", "Button.font", "TextField.font",
            "OptionPane.messageFont", "OptionPane.buttonFont", "ToolTip.font"};
        for (String key : keys) {
            UIManager.put(key, FONT);
        }
        // space at the right of the shortcut keys: without it, the Windows look of Java 8 cuts them off
        UIManager.put("MenuItem.border", BorderFactory.createEmptyBorder(3, 2, 3, 16));
    }
}
