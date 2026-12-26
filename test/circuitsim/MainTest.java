/*
    File: MainTest.java

    Date          Author        Changes
    2026-12-20    Darian Coman  Created (Phase 0 - checks that JUnit 4 works)
*/

package circuitsim;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * Unit tests for {@link Main}. In Phase 0 this only proves that JUnit 4 is set up.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class MainTest {

    /** The title must be the application name followed by the version. **/
    @Test
    public void titleContainsNameAndVersion() {
        assertEquals("Logic Circuit Simulator v3.0", Main.getTitle());
    }
}
