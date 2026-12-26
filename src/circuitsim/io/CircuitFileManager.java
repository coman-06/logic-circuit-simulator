/*
    File: CircuitFileManager.java

    Date          Author        Changes
    2026-12-22    Darian Coman  Created
    2026-12-24    Darian Coman  Gates with more than 2 inputs
    2026-12-24    Darian Coman  Blocks
    2026-12-24    Darian Coman  Circuits can use blocks that are not in the text
    2026-12-24    Darian Coman  Settings of the components
    2026-12-24    Darian Coman  Contents of a ROM
*/

package circuitsim.io;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import circuitsim.exceptions.CircuitFileException;
import circuitsim.exceptions.InvalidConnectionException;
import circuitsim.exceptions.InvalidValueException;
import circuitsim.model.BlockDefinition;
import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.ComponentFactory;
import circuitsim.model.ComponentType;
import circuitsim.model.Gate;
import circuitsim.model.Pin;
import circuitsim.model.Setting;
import circuitsim.model.SubCircuit;
import circuitsim.model.Wire;

/**
 * Saves circuits to text files (.circ) and loads them back.
 * <p>
 * The file has one line for every component and one for every wire:
 * <pre>
 * COMPONENT type label x y [half-period of a clock, or number of inputs of a gate] [setting=number ...]
 * WIRE label.out0 label.in0
 * </pre>
 * The blocks used by the circuit are written before it. A block is a circuit between two more lines, and it is used
 * with the type BLOCK and its name:
 * <pre>
 * DEFINE name
 * ...
 * END
 * COMPONENT BLOCK label x y name
 * </pre>
 * Empty lines and lines that start with # are skipped. A file is read into a new circuit, so a file
 * with a mistake never changes the circuit that is open.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class CircuitFileManager {

    /** The start of the word with the contents of a ROM. **/
    private static final String DATA = "data=";

    /** First line of every saved file. **/
    public static final String FORMAT_HEADER = "# Logic Circuit Simulator v3";

    /**
     * Writes a circuit to a file, together with the blocks it uses. An existing file is replaced.
     *
     * @param circuit the circuit to save
     * @param file    the file to write
     * @throws IOException if the file cannot be written
     **/
    public void save(Circuit circuit, File file) throws IOException {
        write(toText(circuit), file);
    }

    /**
     * Writes only blocks to a file. An existing file is replaced.
     *
     * @param blocks the blocks to save
     * @param file   the file to write
     * @throws IOException if the file cannot be written
     **/
    public void saveBlocks(Collection<BlockDefinition> blocks, File file) throws IOException {
        Map<String, String> bodies = new LinkedHashMap<String, String>();
        for (BlockDefinition block : blocks) {
            define(block, bodies);
        }
        write(writeBlocks(bodies), file);
    }

    /**
     * Writes a circuit as text, as in a file but without the first line. Two circuits are the same if their texts are.
     *
     * @param circuit the circuit
     * @return the text
     **/
    public String toText(Circuit circuit) {
        Map<String, String> bodies = new LinkedHashMap<String, String>();
        String body = describe(circuit, bodies);
        return writeBlocks(bodies) + body;
    }

    /**
     * Writes a text to a file, after the line that names the format.
     *
     * @param text the text
     * @param file the file to write
     * @throws IOException if the file cannot be written
     **/
    private void write(String text, File file) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            for (String line : (FORMAT_HEADER + "\n" + text).split("\n")) {
                writer.write(line);
                writer.newLine();
            }
        }
    }

    /**
     * Writes the blocks, each between DEFINE and END.
     *
     * @param bodies the content of each block, by name
     * @return the text
     **/
    private String writeBlocks(Map<String, String> bodies) {
        StringBuilder text = new StringBuilder();
        for (String name : bodies.keySet()) {
            text.append("DEFINE ").append(name).append("\n").append(bodies.get(name)).append("END\n");
        }
        return text.toString();
    }

    /**
     * Writes the lines of the components and wires of a circuit.
     *
     * @param circuit the circuit
     * @param bodies  receives the content of the blocks that the circuit uses, by name
     * @return the lines
     **/
    private String describe(Circuit circuit, Map<String, String> bodies) {
        StringBuilder text = new StringBuilder();
        for (Component component : circuit.getComponents()) {
            text.append("COMPONENT ").append(component.getType().getFileName()).append(" ").append(component.getLabel())
                    .append(" ").append(component.getX()).append(" ").append(component.getY());
            if (component instanceof SubCircuit) {
                text.append(" ").append(define(((SubCircuit) component).getDefinition(), bodies));
            } else {
                text.append(describeSettings(component));
            }
            text.append("\n");
        }
        for (Wire wire : circuit.getWires()) {
            text.append("WIRE ").append(wire.getFrom().getName()).append(" ").append(wire.getTo().getName())
                    .append("\n");
        }
        return text.toString();
    }

    /**
     * Adds a block and the blocks inside it to the ones that must be written. If another block has the same name, a
     * number is added to the name.
     *
     * @param block  the block
     * @param bodies the content of the blocks so far, by name; a block comes after the ones it contains
     * @return the name of the block in the file
     **/
    private String define(BlockDefinition block, Map<String, String> bodies) {
        String body = describe(block.getCircuit(), bodies);
        String name = block.getName();
        for (int number = 2; bodies.containsKey(name) && !bodies.get(name).equals(body); number++) {
            name = block.getName() + "_" + number;
        }
        bodies.put(name, body);
        return name;
    }

    /**
     * Reads a circuit from a file.
     *
     * @param file the file to read
     * @return the circuit described by the file
     * @throws IOException          if the file cannot be read
     * @throws CircuitFileException if the content of the file is wrong
     **/
    public Circuit load(File file) throws IOException, CircuitFileException {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            return load(reader);
        }
    }

    /**
     * Reads a circuit from any source of text.
     *
     * @param reader the source of the text; it is not closed
     * @return the circuit described by the text
     * @throws IOException          if the text cannot be read
     * @throws CircuitFileException if the text is wrong; the exception knows the line
     **/
    public Circuit load(BufferedReader reader) throws IOException, CircuitFileException {
        return load(reader, new ArrayList<BlockDefinition>());
    }

    /**
     * Reads a circuit that may also use blocks which the text does not define. If the text defines a block with the
     * same name, that one is used.
     *
     * @param reader the source of the text; it is not closed
     * @param known  the other blocks that may be used
     * @return the circuit described by the text
     * @throws IOException          if the text cannot be read
     * @throws CircuitFileException if the text is wrong; the exception knows the line
     **/
    public Circuit load(BufferedReader reader, Collection<BlockDefinition> known)
            throws IOException, CircuitFileException {
        return read(reader, new LinkedHashMap<String, BlockDefinition>(), known);
    }

    /**
     * Reads only the blocks from any source of text.
     *
     * @param reader the source of the text; it is not closed
     * @return the blocks, in the order of the text
     * @throws IOException          if the text cannot be read
     * @throws CircuitFileException if the text is wrong; the exception knows the line
     **/
    public Collection<BlockDefinition> loadBlocks(BufferedReader reader) throws IOException, CircuitFileException {
        Map<String, BlockDefinition> blocks = new LinkedHashMap<String, BlockDefinition>();
        read(reader, blocks, new ArrayList<BlockDefinition>());
        return blocks.values();
    }

    /**
     * Reads the blocks and the circuit of a text.
     *
     * @param reader the source of the text
     * @param blocks receives the blocks defined in the text, by name
     * @param known  other blocks that may be used
     * @return the circuit
     * @throws IOException          if the text cannot be read
     * @throws CircuitFileException if the text is wrong; the exception knows the line
     **/
    private Circuit read(BufferedReader reader, Map<String, BlockDefinition> blocks, Collection<BlockDefinition> known)
            throws IOException, CircuitFileException {
        Map<String, BlockDefinition> usable = new LinkedHashMap<String, BlockDefinition>();
        for (BlockDefinition block : known) {
            usable.put(block.getName(), block);
        }
        Circuit main = new Circuit();
        Circuit current = main;                // the lines between DEFINE and END go to another circuit
        String blockName = null;
        int line = 0;
        String text = reader.readLine();
        while (text != null) {                 // null means: end of the file
            line++;
            text = text.trim();
            if (!text.isEmpty() && !text.startsWith("#")) {
                String[] tokens = text.split("\\s+");
                if (tokens[0].equals("COMPONENT")) {
                    parseComponent(tokens, current, usable, line);
                } else if (tokens[0].equals("WIRE")) {
                    parseWire(tokens, current, line);
                } else if (tokens[0].equals("DEFINE") && blockName == null) {
                    if (tokens.length != 2 || blocks.containsKey(tokens[1])) {
                        throw new CircuitFileException("a block needs one name, different from the others", line);
                    }
                    blockName = tokens[1];
                    current = new Circuit();
                } else if (tokens[0].equals("END") && blockName != null) {
                    blocks.put(blockName, createBlock(blockName, current, line));
                    usable.put(blockName, blocks.get(blockName));
                    blockName = null;
                    current = main;
                } else {
                    throw new CircuitFileException("unexpected keyword " + tokens[0], line);
                }
            }
            text = reader.readLine();
        }
        if (blockName != null) {
            throw new CircuitFileException("END is missing after the block " + blockName, line);
        }
        return main;
    }

    /**
     * Finishes a block at its END line.
     *
     * @param name    the name of the block
     * @param circuit the circuit between DEFINE and END
     * @param line    the number of the line, for error messages
     * @return the block
     * @throws CircuitFileException if the circuit cannot be a block
     **/
    private BlockDefinition createBlock(String name, Circuit circuit, int line) throws CircuitFileException {
        try {
            return new BlockDefinition(name, circuit);
        } catch (InvalidValueException e) {
            throw new CircuitFileException(e.getMessage(), line);
        }
    }

    /**
     * Writes the settings of a component. The number of inputs of a gate and the period of a clock are written without
     * their name, as in the files from before version 3.0; a gate with two inputs or one bit does not mention them.
     *
     * @param component a component that is not a block
     * @return the text after the position, for example " 3", " bits=8" or nothing
     **/
    private String describeSettings(Component component) {
        StringBuilder text = new StringBuilder();
        for (Setting setting : component.getSettings()) {
            if (component instanceof Gate && setting.getValue() == setting.getMin()) {
                continue;                       // 2 inputs or 1 bit: a normal gate
            }
            text.append(" ").append(hasShortForm(setting) ? "" : setting.getName() + "=").append(setting.getValue());
        }
        if (!component.getData().isEmpty()) {
            text.append(" ").append(DATA).append(component.getData());
        }
        return text.toString();
    }

    /**
     * Tells whether a setting can be written as a number without its name.
     *
     * @param setting the setting
     * @return true for the number of inputs of a gate and the period of a clock
     **/
    private boolean hasShortForm(Setting setting) {
        return setting.getName().equals(Setting.INPUTS) || setting.getName().equals(Setting.PERIOD);
    }

    /**
     * Reads the settings from the end of a COMPONENT line.
     *
     * @param tokens    the words of the line; the settings start at the sixth
     * @param component the component of the line
     * @param line      the number of the line, for the error messages
     * @return the names and the values
     * @throws CircuitFileException if a word is not a setting or a setting appears twice
     **/
    private Map<String, Integer> parseSettings(String[] tokens, Component component, int line)
            throws CircuitFileException {
        Map<String, Integer> values = new LinkedHashMap<String, Integer>();
        List<Setting> settings = component.getSettings();
        for (int i = 5; i < tokens.length; i++) {
            if (tokens[i].startsWith(DATA)) {
                continue;                       // not a number; it is read after the size is known
            }
            int equals = tokens[i].indexOf('=');
            String name = equals > 0 ? tokens[i].substring(0, equals) : null;
            if (equals < 0 && i == 5 && !settings.isEmpty() && hasShortForm(settings.get(0))) {
                name = settings.get(0).getName();
            }
            if (name == null || settings.isEmpty()) {
                throw new CircuitFileException("unexpected text " + tokens[i], line);
            }
            if (values.put(name, parseNumber(tokens[i].substring(equals + 1), line)) != null) {
                throw new CircuitFileException(name + " appears twice", line);
            }
        }
        return values;
    }

    /**
     * Finds the contents of a ROM at the end of a COMPONENT line.
     *
     * @param tokens the words of the line
     * @param line   the number of the line, for the error messages
     * @return the text after "data=", or null if there is none
     * @throws CircuitFileException if there are two
     **/
    private String findData(String[] tokens, int line) throws CircuitFileException {
        String data = null;
        for (int i = 5; i < tokens.length; i++) {
            if (tokens[i].startsWith(DATA)) {
                if (data != null) {
                    throw new CircuitFileException("data appears twice", line);
                }
                data = tokens[i].substring(DATA.length());
            }
        }
        return data;
    }

    /**
     * Creates the component described by a COMPONENT line and adds it to the circuit.
     *
     * @param tokens  the words of the line
     * @param circuit the circuit that is being read
     * @param blocks  the blocks that can be used, by name
     * @param line    the number of the line, for error messages
     * @throws CircuitFileException if the line is wrong
     **/
    private void parseComponent(String[] tokens, Circuit circuit, Map<String, BlockDefinition> blocks, int line)
            throws CircuitFileException {
        if (tokens.length < 5) {
            throw new CircuitFileException("a component needs a type, a label, x and y", line);
        }
        ComponentType type = ComponentType.fromFileName(tokens[1]);
        if (type == null) {
            throw new CircuitFileException("unknown component type " + tokens[1], line);
        }
        if (type == ComponentType.BLOCK && tokens.length > 6) {
            throw new CircuitFileException("unexpected text " + tokens[6], line);
        }

        int x = parseNumber(tokens[3], line);
        int y = parseNumber(tokens[4], line);
        Component component;
        if (type == ComponentType.BLOCK) {
            if (tokens.length < 6 || !blocks.containsKey(tokens[5])) {
                throw new CircuitFileException("a BLOCK needs the name of a block defined before", line);
            }
            component = new SubCircuit(blocks.get(tokens[5]), tokens[2], x, y);
        } else {
            component = ComponentFactory.create(type, tokens[2], x, y);
        }
        try {
            circuit.addComponent(component);
            if (tokens.length > 5 && type != ComponentType.BLOCK) {
                circuit.changeSettings(component, parseSettings(tokens, component, line));
                String data = findData(tokens, line);
                if (data != null) {
                    circuit.changeData(component, data);
                }
            }
        } catch (InvalidValueException e) {
            throw new CircuitFileException(e.getMessage(), line);
        }
    }

    /**
     * Connects the two pins named by a WIRE line.
     *
     * @param tokens  the words of the line
     * @param circuit the circuit that is being read
     * @param line    the number of the line, for error messages
     * @throws CircuitFileException if the line is wrong or the connection is not allowed
     **/
    private void parseWire(String[] tokens, Circuit circuit, int line) throws CircuitFileException {
        if (tokens.length != 3) {
            throw new CircuitFileException("a wire needs exactly two pins", line);
        }
        Pin from = findPin(tokens[1], circuit, line);
        Pin to = findPin(tokens[2], circuit, line);
        try {
            circuit.connect(from, to);
        } catch (InvalidConnectionException e) {
            throw new CircuitFileException(e.getMessage(), line);
        }
    }

    /**
     * Finds a pin by its name.
     *
     * @param name    the name of the pin, for example "x1.in0"
     * @param circuit the circuit that is being read
     * @param line    the number of the line, for error messages
     * @return the pin with this name
     * @throws CircuitFileException if the circuit has no such pin
     **/
    private Pin findPin(String name, Circuit circuit, int line) throws CircuitFileException {
        for (Component component : circuit.getComponents()) {
            for (Pin pin : component.getInputs()) {
                if (pin.getName().equals(name)) {
                    return pin;
                }
            }
            for (Pin pin : component.getOutputs()) {
                if (pin.getName().equals(name)) {
                    return pin;
                }
            }
        }
        throw new CircuitFileException("unknown pin " + name, line);
    }

    /**
     * Turns a word into a number.
     *
     * @param text the word
     * @param line the number of the line, for error messages
     * @return the number, at least 0
     * @throws CircuitFileException if the word is not a whole number of at least 0
     **/
    private int parseNumber(String text, int line) throws CircuitFileException {
        int number;
        try {
            number = Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new CircuitFileException(text + " is not a whole number", line);
        }
        if (number < 0) {
            throw new CircuitFileException(text + " is negative", line);
        }
        return number;
    }
}
