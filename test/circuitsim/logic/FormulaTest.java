/*
    File: FormulaTest.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.logic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.Test;

import circuitsim.exceptions.CircuitException;
import circuitsim.exceptions.FormulaException;
import circuitsim.gui.ComponentRenderer;
import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.Gate;
import circuitsim.model.Wire;
import circuitsim.sim.TruthTable;
import circuitsim.sim.TruthTableGenerator;

/**
 * Unit tests for the formulas: reading, writing, simplifying and building them.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class FormulaTest {

    /** The names used in the random formulas. **/
    private static final String[] NAMES = {"A", "B", "C", "D", "E"};

    /**
     * The operators have the right order, and only the needed brackets are written.
     *
     * @throws FormulaException if a formula is refused
     **/
    @Test
    public void readsAndWritesFormulas() throws FormulaException {
        assertEquals("A | B ^ C & !D", read("A|B^C&!D"));
        assertEquals("(A | B) & C", read("((A + B)) * C"));
        assertEquals("A & !B | !(C ^ D)", read("a_ and not B or (C xor D)'").replace("a_", "A"));
        assertEquals("A & B & C & D", read("A & (B & C) & D"));
        assertEquals("!(A & B)", read("!!!(A & B)"));
        assertEquals("constants", "A | !B", read("A & 1 | 0 | B ^ 1"));
        assertEquals("0", read("A & !1"));
        assertEquals("repeated operands", "A", read("A & A | A"));
        assertEquals("B", read("A ^ B ^ A"));
    }

    /**
     * Several formulas can be written, and a formula can use an earlier one.
     *
     * @throws FormulaException if a formula is refused
     **/
    @Test
    public void readsSeveralFormulas() throws FormulaException {
        Map<String, Expression> formulas = new FormulaParser().parse("X = A ^ B; S = X ^ C\n\nT=X&C | A&B;");
        assertEquals("{X=A ^ B, S=A ^ B ^ C, T=(A ^ B) & C | A & B}", formulas.toString());
    }

    /** Every mistake is explained. **/
    @Test
    public void explainsMistakes() {
        refuse("", "Write a formula first, for example OUT = A & B");
        refuse("A &", "The formula ends too early: a name is missing at the end");
        refuse("A & | B", "There should be a name before |");
        refuse("(A | B", "A bracket is not closed: ) is missing");
        refuse("A B", "Unexpected B in A B");
        refuse("A)", "Unexpected ) in A)");
        refuse("X = A; X = B", "There are two formulas for X");
        refuse("X = Y & A; Y = A", "Y is used as an input before its own formula");
        refuse("A = A & B", "A is used as an input before its own formula");
        refuse("AND = A", "AND cannot be the name of an output");
        refuse("X = A # B", "Unexpected # in X = A # B");
        refuse("X = A = B", "Unexpected = in X = A = B");
        refuse(String.join("", Collections.nCopies(5000, "(")) + "A", "The formula is too long");
    }

    /**
     * Known functions get their usual short formulas.
     *
     * @throws FormulaException if a formula is refused
     **/
    @Test
    public void simplifiesKnownFunctions() throws FormulaException {
        assertEquals("A", simplify("A & B | A & !B"));
        assertEquals("A | B", simplify("A | !A & B"));
        assertEquals("A ^ B", simplify("A & !B | !A & B"));
        assertEquals("!(A ^ B)", simplify("A & B | !A & !B"));
        assertEquals("!(A & B)", simplify("!A | !B"));
        assertEquals("!(A | B)", simplify("!A & !B"));
        assertEquals("the multiplexer", "S & B | !S & A", simplify("S & B | !S & A | A & B"));
        assertEquals("the majority", "A & B | A & C | B & C",
                simplify("A & B & C | A & B & !C | A & !B & C | !A & B & C"));
        assertEquals("already shorter", "(A ^ B) & C | A & B", simplify("(A ^ B) & C | A & B"));
        assertEquals("A ^ B ^ C ^ D", simplify("(A ^ B) & !(C ^ D) | !(A ^ B) & (C ^ D)"));
        assertEquals("1", simplify("A | !A"));
        assertEquals("0", simplify("A & (B & !A)"));
    }

    /**
     * Random truth tables, from 1 to 8 inputs: the found formula has exactly the same results.
     **/
    @Test
    public void minimizedFormulasAreCorrect() {
        Random random = new Random(1);
        for (int i = 0; i < 400; i++) {
            int count = i < 380 ? 1 + i % 5 : 6 + i % 3;
            List<String> names = Arrays.asList("A", "B", "C", "D", "E", "F", "G", "H").subList(0, count);
            boolean[] results = new boolean[1 << count];
            double ones = random.nextDouble();
            for (int row = 0; row < results.length; row++) {
                results[row] = random.nextDouble() < ones;
            }
            Expression expression = new Minimizer().minimize(names, results);
            for (int row = 0; row < results.length; row++) {
                assertEquals(expression + " row " + row, results[row], expression.evaluate(values(names, row)));
            }
        }
    }

    /**
     * Random formulas become circuits with the right truth table, and the formula found for the circuit is equivalent.
     * On the board nothing overlaps and no wire is hidden behind a component.
     *
     * @throws CircuitException if a circuit cannot be built
     **/
    @Test
    public void builtCircuitsAreCorrect() throws CircuitException {
        Random random = new Random(2);
        int built = 0;
        while (built < 200) {
            Map<String, Expression> formulas = new HashMap<String, Expression>();
            formulas.put("X", random(random, 4));
            formulas.put("Y", random(random, 3));
            int size = formulas.get("X").getSize() + formulas.get("Y").getSize();
            if (formulas.get("X") instanceof Constant || formulas.get("Y") instanceof Constant || size > 30) {
                continue;
            }
            built++;
            Expression readAgain = new FormulaParser().parse(formulas.get("X").toString()).get("OUT");
            assertEquals(formulas.get("X").toString(), readAgain.toString());

            Circuit circuit = new CircuitBuilder().build(formulas);
            Map<String, Expression> found = new FormulaFinder().find(circuit);
            TruthTable table = new TruthTableGenerator().generate(circuit);
            List<String> names = table.getColumnNames().subList(0, table.getInputCount());
            for (int row = 0; row < table.getRowCount(); row++) {
                Map<String, Boolean> values = values(names, row);
                for (int output = 0; output < 2; output++) {
                    String name = output == 0 ? "X" : "Y";
                    boolean expected = formulas.get(name).evaluate(values);
                    String shown = table.getValue(row, names.size() + output);
                    assertEquals(name + " in " + formulas, expected ? "1" : "0", shown);
                    assertEquals("found " + found, expected, found.get(name).evaluate(values));
                }
            }
            checkLayout(circuit);
        }
    }

    /**
     * Operations with many operands use several gates, equal parts are shared, and too large circuits are refused.
     *
     * @throws CircuitException if a circuit cannot be built
     **/
    @Test
    public void usesFewGates() throws CircuitException {
        assertEquals(3, countGates("A & B & C & D & E & F & G & H & I"));
        assertEquals(1, countGates("!(A | B | C | D)"));
        assertEquals("A ^ B is built once", 2, countGates("X = A ^ B; Y = C & (A ^ B)"));
        assertEquals("no gate", 0, countGates("X = A; Y = A"));
        try {
            countGates("X = A ^ A");
            fail("a constant was accepted");
        } catch (FormulaException e) {
            assertEquals("X is always 0, so it needs no circuit", e.getMessage());
        }
        StringBuilder large = new StringBuilder("A0");
        for (int i = 1; i < 40; i++) {
            large.append(i % 2 == 0 ? " & (A" : " | (A").append(i);
        }
        large.append(String.join("", Collections.nCopies(39, ")")));
        try {
            countGates(large.toString());
            fail("a circuit with 40 columns was accepted");
        } catch (FormulaException e) {
            assertEquals("The circuit of this formula does not fit on the board", e.getMessage());
        }
    }

    /** Builds formulas and counts the gates. **/
    private int countGates(String text) throws CircuitException {
        int count = 0;
        for (Component component : new CircuitBuilder().build(new FormulaParser().parse(text)).getComponents()) {
            count += component instanceof Gate ? 1 : 0;
        }
        return count;
    }

    /** Checks the places of the components and the paths of the wires. **/
    private void checkLayout(Circuit circuit) {
        ComponentRenderer renderer = new ComponentRenderer();
        List<Component> all = new ArrayList<Component>(circuit.getComponents());
        for (Component component : all) {
            Rectangle place = renderer.getBounds(component);
            assertTrue("on the board", new Rectangle(0, 0, 2000, 1400).contains(place));
            for (Component other : all) {
                assertFalse("overlap", component != other && place.intersects(renderer.getBounds(other)));
            }
        }
        for (Wire wire : circuit.getWires()) {
            Point[] path = renderer.getWirePath(wire);
            for (int i = 1; i < path.length; i++) {
                Rectangle part = new Rectangle(path[i - 1]);
                part.add(path[i]);
                part.grow(1, 1);
                for (Component other : all) {
                    boolean ownEnd = other == wire.getFrom().getOwner() || other == wire.getTo().getOwner();
                    assertFalse(wire + " behind " + other, !ownEnd && part.intersects(renderer.getBounds(other)));
                }
            }
        }
    }

    /** Makes a random formula. **/
    private Expression random(Random random, int depth) {
        if (depth == 0 || random.nextInt(5) == 0) {
            return new Variable(NAMES[random.nextInt(NAMES.length)]);
        }
        if (random.nextInt(4) == 0) {
            return Negation.of(random(random, depth - 1));
        }
        List<Expression> parts = new ArrayList<Expression>();
        for (int i = random.nextInt(2); i < 3; i++) {
            parts.add(random(random, depth - 1));
        }
        return Operation.of(Operator.values()[random.nextInt(3)], parts);
    }

    /** Gives every name its value in a row. **/
    private Map<String, Boolean> values(List<String> names, int row) {
        Map<String, Boolean> values = new HashMap<String, Boolean>();
        for (int i = 0; i < names.size(); i++) {
            values.put(names.get(i), ((row >> (names.size() - 1 - i)) & 1) == 1);
        }
        return values;
    }

    /** Reads one formula and writes it again. **/
    private String read(String text) throws FormulaException {
        return new FormulaParser().parse(text).get("OUT").toString();
    }

    /** Reads one formula and writes its simplified form. **/
    private String simplify(String text) throws FormulaException {
        return new Minimizer().simplify(new FormulaParser().parse(text).get("OUT")).toString();
    }

    /** Checks that a text is refused with the expected message. **/
    private void refuse(String text, String message) {
        try {
            new FormulaParser().parse(text);
            fail("accepted: " + text);
        } catch (FormulaException e) {
            assertEquals(message, e.getMessage());
        }
    }
}
