/*
    File: Clock.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created
    2026-12-24    Darian Coman  hasClock
    2026-12-24    Darian Coman  The half-period is a setting
*/

package circuitsim.model;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import circuitsim.exceptions.InvalidValueException;

/**
 * A clock: an input that changes its output by itself every few ticks.
 * <p>
 * The output stays 0 for <i>halfPeriod</i> ticks, then 1 for <i>halfPeriod</i> ticks, and so on,
 * so one full period lasts 2 &times; halfPeriod ticks. The half-period can be changed by the user
 * between {@link #MIN_HALF_PERIOD} and {@link #MAX_HALF_PERIOD}.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class Clock extends Component {

    private static final long serialVersionUID = 1L;

    /** Smallest allowed half-period, in ticks. **/
    public static final int MIN_HALF_PERIOD = 1;

    /** Largest allowed half-period, in ticks. **/
    public static final int MAX_HALF_PERIOD = 100;

    /** Half-period of a new clock, in ticks. **/
    public static final int DEFAULT_HALF_PERIOD = 5;

    /** Number of ticks between two changes of the output. **/
    private int halfPeriod = DEFAULT_HALF_PERIOD;

    /** Ticks counted since the last change of the output. **/
    private int counter = 0;

    /** Current output value of the clock. **/
    private boolean state = false;

    /**
     * Creates a clock with no inputs, one output, output 0 and the default half-period.
     *
     * @param label unique name of the clock
     * @param x     horizontal position on the board
     * @param y     vertical position on the board
     **/
    public Clock(String label, int x, int y) {
        super(label, x, y, 0, 1);
    }

    /**
     * Returns the kind of this component.
     *
     * @return ComponentType.CLOCK
     **/
    @Override
    public ComponentType getType() {
        return ComponentType.CLOCK;
    }

    /**
     * Returns the number of ticks between two changes of the output.
     *
     * @return the half-period, in ticks
     **/
    public int getHalfPeriod() {
        return this.halfPeriod;
    }

    /**
     * Changes the number of ticks between two changes of the output.
     *
     * @param halfPeriod the new half-period, from MIN_HALF_PERIOD to MAX_HALF_PERIOD ticks
     * @throws InvalidValueException if the value is outside the allowed range
     **/
    public void setHalfPeriod(int halfPeriod) throws InvalidValueException {
        if (halfPeriod < MIN_HALF_PERIOD || halfPeriod > MAX_HALF_PERIOD) {
            throw new InvalidValueException("The half-period must be between " + MIN_HALF_PERIOD
                    + " and " + MAX_HALF_PERIOD + " ticks.");
        }
        this.halfPeriod = halfPeriod;
    }

    /**
     * Returns the half-period as a setting.
     *
     * @return one setting
     **/
    @Override
    public List<Setting> getSettings() {
        return Collections.singletonList(new Setting(Setting.PERIOD, "Ticks between two changes", halfPeriod,
                MIN_HALF_PERIOD, MAX_HALF_PERIOD));
    }

    /**
     * Changes the half-period.
     *
     * @param values the new half-period
     * @throws InvalidValueException never, because the limits were checked before
     **/
    @Override
    protected void applySettings(Map<String, Integer> values) throws InvalidValueException {
        setHalfPeriod(values.get(Setting.PERIOD));
    }

    /**
     * Counts one tick; when halfPeriod ticks have passed, inverts the output and starts counting
     * again. The value is prepared for {@link #commit()}.
     **/
    @Override
    public void computeNext() {
        counter++;
        if (counter >= halfPeriod) {
            state = !state;
            counter = 0;
        }
        setNextOutput(0, state);
    }

    /**
     * Resets the pins and starts the clock again from output 0 and an empty counter.
     **/
    @Override
    public void reset() {
        super.reset();
        counter = 0;
        state = false;
    }

    /**
     * Tells that this component works by itself.
     *
     * @return true
     **/
    @Override
    public boolean hasClock() {
        return true;
    }
}
