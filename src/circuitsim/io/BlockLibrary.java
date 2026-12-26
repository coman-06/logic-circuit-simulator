/*
    File: BlockLibrary.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.io;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import circuitsim.exceptions.CircuitFileException;
import circuitsim.exceptions.InvalidValueException;
import circuitsim.model.BlockDefinition;
import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.SubCircuit;

/**
 * The blocks shown in the palette: the ones that come with the program, the ones the user made, which are kept in a
 * file, and the ones found in the circuits opened since the program was started.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class BlockLibrary {

    /** The file of the user's blocks. **/
    public static final File OWN_BLOCKS_FILE =
            new File(System.getProperty("user.home"), "logic-circuit-simulator-blocks.circ");

    /** Reads and writes the blocks. **/
    private final CircuitFileManager fileManager = new CircuitFileManager();

    /** All the blocks, by name. **/
    private final Map<String, BlockDefinition> blocks = new LinkedHashMap<String, BlockDefinition>();

    /** The names of the user's blocks. **/
    private final List<String> ownNames = new ArrayList<String>();

    /** Where the user's blocks are kept. **/
    private final File file;

    /**
     * Creates a library with the blocks that come with the program.
     *
     * @param file where the user's blocks are kept; it may not exist yet
     **/
    public BlockLibrary(File file) {
        this.file = file;
        try (InputStream input = BlockLibrary.class.getResourceAsStream("/blocks.circ")) {
            if (input != null) {                            // null: the examples folder is not on the class path
                for (BlockDefinition block : fileManager.loadBlocks(open(input))) {
                    blocks.put(block.getName(), block);
                }
            }
        } catch (IOException | CircuitFileException e) {
            throw new IllegalStateException("The built-in blocks cannot be read", e);
        }
    }

    /**
     * Reads the user's blocks. If the file is damaged, it is kept under another name, so nothing is lost when new
     * blocks are saved.
     *
     * @throws IOException          if the file cannot be read
     * @throws CircuitFileException if the content of the file is wrong
     **/
    public void loadOwnBlocks() throws IOException, CircuitFileException {
        if (!file.exists()) {
            return;
        }
        try (InputStream input = new FileInputStream(file)) {
            for (BlockDefinition block : fileManager.loadBlocks(open(input))) {
                if (!blocks.containsKey(block.getName())) {
                    blocks.put(block.getName(), block);
                    ownNames.add(block.getName());
                }
            }
        } catch (CircuitFileException e) {
            File backup = new File(file.getPath() + ".bak");
            Files.copy(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
            throw e;
        }
    }

    /**
     * Prepares a source of text.
     *
     * @param input the source of bytes
     * @return the reader
     **/
    private BufferedReader open(InputStream input) {
        return new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8));
    }

    /**
     * Returns all the blocks.
     *
     * @return the blocks, in the order of the palette
     **/
    public Collection<BlockDefinition> getBlocks() {
        return new ArrayList<BlockDefinition>(blocks.values());
    }

    /**
     * Tells whether there is a block with a name.
     *
     * @param name the name
     * @return true if the name is used
     **/
    public boolean contains(String name) {
        return blocks.containsKey(name);
    }

    /**
     * Tells whether a block was made by the user, so it can be replaced or removed.
     *
     * @param name the name of the block
     * @return true for a block kept in the user's file
     **/
    public boolean isOwn(String name) {
        return ownNames.contains(name);
    }

    /**
     * Adds a block made by the user and saves the file. A block with the same name is replaced; the blocks already
     * placed on the board keep their old circuit.
     *
     * @param block the new block
     * @throws IOException if the file cannot be written; the block can still be used until the program is closed
     **/
    public void add(BlockDefinition block) throws IOException {
        blocks.put(block.getName(), block);
        if (!isOwn(block.getName())) {
            ownNames.add(block.getName());
        }
        saveOwnBlocks();
    }

    /**
     * Removes a block made by the user and saves the file.
     *
     * @param name the name of the block
     * @throws IOException if the file cannot be written
     **/
    public void remove(String name) throws IOException {
        blocks.remove(name);
        ownNames.remove(name);
        saveOwnBlocks();
    }

    /**
     * Adds the blocks used by a circuit that was opened, so that more of them can be placed. They are not saved in the
     * file. If another block has the same name, a number is added to the name.
     *
     * @param circuit the circuit
     **/
    public void addBlocksOf(Circuit circuit) {
        for (Component component : circuit.getComponents()) {
            if (component instanceof SubCircuit) {
                BlockDefinition block = ((SubCircuit) component).getDefinition();
                addBlocksOf(block.getCircuit());                        // first the blocks inside it
                addFound(block);
            }
        }
    }

    /**
     * Adds a block found in a circuit, unless the library already has it.
     *
     * @param block the block
     **/
    private void addFound(BlockDefinition block) {
        String content = fileManager.toText(block.getCircuit());
        String name = block.getName();
        for (int number = 2; blocks.containsKey(name); number++) {
            if (fileManager.toText(blocks.get(name).getCircuit()).equals(content)) {
                return;
            }
            name = block.getName() + "_" + number;
        }
        try {
            blocks.put(name, new BlockDefinition(name, block.getCircuit()));
        } catch (InvalidValueException e) {
            throw new IllegalStateException(e);                         // the circuit was already a block
        }
    }

    /**
     * Writes the user's blocks to their file.
     *
     * @throws IOException if the file cannot be written
     **/
    private void saveOwnBlocks() throws IOException {
        List<BlockDefinition> own = new ArrayList<BlockDefinition>();
        for (String name : ownNames) {
            own.add(blocks.get(name));
        }
        fileManager.saveBlocks(own, file);
    }
}
