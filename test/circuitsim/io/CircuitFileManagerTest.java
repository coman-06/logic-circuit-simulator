/*
    File: CircuitFileManagerTest.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Added usesKnownBlocks
*/

package circuitsim.io;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

import circuitsim.exceptions.CircuitFileException;
import circuitsim.model.BlockDefinition;
import circuitsim.model.Circuit;

/**
 * Unit tests for {@link CircuitFileManager}.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class CircuitFileManagerTest {

    /** The object under test. **/
    private final CircuitFileManager manager = new CircuitFileManager();

    /**
     * Every example can be loaded and saved, and the new file has the same content.
     *
     * @throws Exception if a file cannot be read or written
     **/
    @Test
    public void examplesStayTheSame() throws Exception {
        File copy = File.createTempFile("copy", ".circ");
        for (File example : new File("examples").listFiles()) {
            if (example.getName().equals("blocks.circ")) {
                try (BufferedReader reader = Files.newBufferedReader(example.toPath(), StandardCharsets.UTF_8)) {
                    manager.saveBlocks(manager.loadBlocks(reader), copy);
                }
            } else {
                manager.save(manager.load(example), copy);
            }
            assertEquals(example.getName(), content(example), content(copy));
        }
        copy.delete();
    }

    /**
     * A file with a mistake is refused, and the message names the line and the problem.
     *
     * @throws IOException never, because the text is in memory
     **/
    @Test
    public void mistakesAreExplained() throws IOException {
        refuse("COMPONENT XOR3 g1 20 20", "Line 1: unknown component type XOR3");
        refuse("# comment\nCOMPONENT AND g1 20 20 5", "Line 2: \"Number of inputs\" must be between 2 and 4.");
        refuse("COMPONENT NOT g1 20 20 2", "Line 1: unexpected text 2");
        refuse("COMPONENT LED L1 20 20 2", "Line 1: unexpected text 2");
        refuse("COMPONENT CLOCK C1 20 20 500", "Line 1: \"Ticks between two changes\" must be between 1 and 100.");
        refuse("COMPONENT AND g1 20 20\nWIRE g1.out0 g1.in2", "Line 2: unknown pin g1.in2");
        refuse("COMPONENT BLOCK U1 20 20 X", "Line 1: a BLOCK needs the name of a block defined before");
        refuse("COMPONENT BLOCK U1 20 20", "Line 1: a BLOCK needs the name of a block defined before");
        refuse("DEFINE X\nCOMPONENT LED L1 0 0", "Line 2: END is missing after the block X");
        refuse("DEFINE X\nEND", "Line 2: A block needs at least one LED or number display, which becomes its output.");
        refuse("DEFINE X\nCOMPONENT LED L1 0 0\nCOMPONENT BLOCK U1 0 0 X",
                "Line 3: a BLOCK needs the name of a block defined before");
        refuse("END", "Line 1: unexpected keyword END");
        refuse("DEFINE X\nDEFINE Y", "Line 2: unexpected keyword DEFINE");
        refuse("COMPONENT LED L1 20 20\nCOMPONENT LED L1 20 20", "Line 2: The label L1 is already used.");
    }

    /**
     * A text can use blocks that it does not define, and its own block is stronger than one with the same name.
     *
     * @throws Exception if a correct text is refused
     **/
    @Test
    public void usesKnownBlocks() throws Exception {
        String body = "COMPONENT SWITCH A 0 0\nCOMPONENT LED X 80 0\nWIRE A.out0 X.in0\n";
        String main = "COMPONENT BLOCK b1 0 0 PASS\n";
        Circuit inside = manager.load(new BufferedReader(new StringReader(body)));
        List<BlockDefinition> known = Collections.singletonList(new BlockDefinition("PASS", inside));
        Circuit circuit = manager.load(new BufferedReader(new StringReader(main)), known);
        assertEquals("DEFINE PASS\n" + body + "END\n" + main, manager.toText(circuit));
        String own = "DEFINE PASS\n" + body.replace("X", "Y") + "END\n" + main;
        assertEquals(own, manager.toText(manager.load(new BufferedReader(new StringReader(own)), known)));
        try {
            manager.load(new BufferedReader(new StringReader(main)));
            fail("an unknown block was accepted");
        } catch (CircuitFileException e) {
            assertEquals(1, e.getLineNumber());
        }
    }

    /** Checks that a text is refused with the expected message. **/
    private void refuse(String text, String message) throws IOException {
        try {
            manager.load(new BufferedReader(new StringReader(text)));
            fail("accepted: " + text);
        } catch (CircuitFileException e) {
            assertEquals(message, e.getMessage());
        }
    }

    /** Reads the lines of a file, without comments. **/
    private static List<String> content(File file) throws IOException {
        List<String> lines = new ArrayList<String>();
        for (String line : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
            if (!line.startsWith("#")) {
                lines.add(line);
            }
        }
        return lines;
    }
}
