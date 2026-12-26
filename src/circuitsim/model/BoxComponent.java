/*
    File: BoxComponent.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.model;

/**
 * A component drawn as a box with a title at the top and the names of its pins inside: a block, or one of the larger
 * ready-made components.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public abstract class BoxComponent extends Component {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the component and its pins.
     *
     * @param label       unique name of the component
     * @param x           horizontal position on the board
     * @param y           vertical position on the board
     * @param inputCount  number of input pins
     * @param outputCount number of output pins
     **/
    protected BoxComponent(String label, int x, int y, int inputCount, int outputCount) {
        super(label, x, y, inputCount, outputCount);
    }

    /**
     * Returns the text at the top of the box.
     *
     * @return the title, for example "REGISTER" or the name of a block
     **/
    public abstract String getTitle();
}
