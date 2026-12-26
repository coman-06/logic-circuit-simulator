/*
    File: PinType.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
*/

package circuitsim.model;

/**
 * The direction of a pin: a component reads its input pins and writes its output pins.
 * A wire always goes from an OUTPUT pin to an INPUT pin.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public enum PinType {
    /** A pin the component reads; it can receive at most one wire. **/
    INPUT,
    /** A pin the component writes; it can feed any number of wires. **/
    OUTPUT
}
