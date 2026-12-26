/*
    File: PasteCommandTest.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.edit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

import circuitsim.exceptions.CircuitException;
import circuitsim.exceptions.InvalidValueException;
import circuitsim.io.CircuitFileManager;
import circuitsim.model.BlockDefinition;
import circuitsim.model.Circuit;
import circuitsim.model.Component;

/**
 * Unit tests for copy and paste: {@link PartCopier}, {@link PasteCommand} and {@link GroupCommand}.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class PasteCommandTest {

    /** A small circuit: a switch, a gate and an LED. **/
    private static final String SMALL = "COMPONENT SWITCH DATA 20 40\nCOMPONENT AND g1 200 40 inputs=3 bits=1\n"
            + "COMPONENT LED L1 380 40\nWIRE DATA.out0 g1.in0\nWIRE DATA.out0 g1.in2\nWIRE g1.out0 L1.in0\n";

    /** Reads and writes the text of a circuit. **/
    private final CircuitFileManager fileManager = new CircuitFileManager();

    /** Copies components. **/
    private final PartCopier copier = new PartCopier();

    /**
     * Only the wires between two copied components are copied, and used labels get another number.
     *
     * @throws Exception if the circuit is refused
     **/
    @Test
    public void copiesGetNewLabelsAndKeepTheirWires() throws Exception {
        Circuit circuit = read(SMALL);
        String before = fileManager.toText(circuit);
        PasteCommand command = paste(circuit, "DATA", "g1");
        assertEquals("paste 2 parts", command.getName());
        command.execute();
        assertEquals(5, circuit.getComponents().size());
        assertEquals("the wire to L1 is not copied", 5, circuit.getWires().size());
        Component gate = circuit.getComponent("g2");
        assertEquals(3, gate.getInputs().size());
        assertEquals("DATA2", gate.getInputs().get(2).getWire().getFrom().getOwner().getLabel());
        assertNull(gate.getInputs().get(1).getWire());
        assertEquals(240, gate.getX());
        assertEquals(100, gate.getY());
        String after = fileManager.toText(circuit);
        command.undo();
        assertEquals(before, fileManager.toText(circuit));
        command.execute();
        assertEquals(after, fileManager.toText(circuit));
    }

    /**
     * A copy of every example, pasted into an empty circuit, is the same circuit again.
     *
     * @throws Exception if an example is refused
     **/
    @Test
    public void everyExampleCanBeCopied() throws Exception {
        for (String name : Arrays.asList("full_adder", "counter", "4_bit_adder", "alu", "accumulator", "light_show")) {
            Circuit circuit;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                    getClass().getResourceAsStream("/" + name + ".circ"), StandardCharsets.UTF_8))) {
                circuit = fileManager.load(reader);
            }
            Circuit other = new Circuit();
            Circuit parts = copier.read(copier.toText(circuit, circuit.getComponents()),
                    Collections.<BlockDefinition>emptyList());
            new PasteCommand(other, parts, 0, 0).execute();
            assertEquals(name, fileManager.toText(circuit), fileManager.toText(other));
        }
    }

    /**
     * Two windows can have different blocks with the same name. After a paste the file still has both.
     *
     * @throws Exception if a circuit is refused
     **/
    @Test
    public void blocksWithTheSameNameStayDifferent() throws Exception {
        String block = "DEFINE B\nCOMPONENT SWITCH A 20 40\nCOMPONENT %s g1 200 40\nCOMPONENT LED Q 380 40\n"
                + "WIRE A.out0 g1.in0\nWIRE g1.out0 Q.in0\nEND\nCOMPONENT BLOCK U1 20 40 B\n";
        Circuit circuit = read(String.format(block, "NOT"));
        Circuit parts = read(String.format(block, "OR"));
        new PasteCommand(circuit, parts, 0, 100).execute();
        Circuit again = read(fileManager.toText(circuit));
        String text = fileManager.toText(again);
        assertNotNull(again.getComponent("U2"));
        assertTrue(text, text.contains(" NOT ") && text.contains(" OR "));
    }

    /**
     * Text that is not a circuit is refused with a message.
     *
     * @throws CircuitException never
     **/
    @Test
    public void otherTextIsRefused() throws CircuitException {
        for (String text : Arrays.asList("", "Hello, how are you?", "COMPONENT AND",
                CircuitFileManager.FORMAT_HEADER)) {
            try {
                copier.read(text, Collections.<BlockDefinition>emptyList());
                fail("accepted: " + text);
            } catch (CircuitException e) {
                assertTrue(e.getMessage(), e.getMessage().length() > 5);
            }
        }
    }

    /**
     * If one change of a group is refused, the changes before it are taken back.
     *
     * @throws Exception if the circuit is refused
     **/
    @Test
    public void aRefusedGroupChangesNothing() throws Exception {
        Circuit circuit = read(SMALL);
        String before = fileManager.toText(circuit);
        GroupCommand group = new GroupCommand("test");
        group.add(new RemoveComponentCommand(circuit, circuit.getComponent("g1")));
        group.add(new RenameCommand(circuit, circuit.getComponent("DATA"), "L1"));
        try {
            group.execute();
            fail("L1 is already used");
        } catch (InvalidValueException e) {
            assertEquals(before, sortWires(fileManager.toText(circuit), before));
        }
    }

    /** Returns the expected text if both texts have the same lines, because undo may change the order of them. **/
    private static String sortWires(String text, String expected) {
        String[] a = text.split("\n");
        String[] b = expected.split("\n");
        Arrays.sort(a);
        Arrays.sort(b);
        return Arrays.equals(a, b) ? expected : text;
    }

    /** Reads a circuit from its text. **/
    private Circuit read(String text) throws IOException, CircuitException {
        String file = text.startsWith("#") ? text : CircuitFileManager.FORMAT_HEADER + "\n" + text;
        return fileManager.load(new BufferedReader(new StringReader(file)));
    }

    /** Copies some components of a circuit and prepares to paste them into the same circuit. **/
    private PasteCommand paste(Circuit circuit, String... labels) throws CircuitException {
        List<Component> parts = new ArrayList<Component>();
        for (String label : labels) {
            parts.add(circuit.getComponent(label));
        }
        return new PasteCommand(circuit, copier.read(copier.toText(circuit, parts),
                Collections.<BlockDefinition>emptyList()), 40, 60);
    }
}
