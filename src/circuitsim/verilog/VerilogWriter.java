/*
    File: VerilogWriter.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.verilog;

import java.util.LinkedHashMap;
import java.util.Map;

import circuitsim.io.CircuitFileManager;
import circuitsim.model.BlockDefinition;
import circuitsim.model.Circuit;

/**
 * Translates a circuit to Verilog, the language used to describe real chips. The result can be simulated or put on an
 * FPGA board with other programs. Each kind of block becomes a module of its own.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class VerilogWriter {

    /** Compares blocks: two blocks are the same if their texts are. **/
    private final CircuitFileManager fileManager = new CircuitFileManager();

    /** The names of the modules. **/
    private final VerilogNames names = new VerilogNames();

    /** The modules of the blocks, by the name and the text of the block. A block comes after the ones inside it. **/
    private final Map<String, VerilogModule> modules = new LinkedHashMap<String, VerilogModule>();

    /**
     * Used only by {@link #toVerilog(Circuit, String)}, because every translation starts without modules.
     **/
    private VerilogWriter() {
    }

    /**
     * Translates a circuit. The circuit is not changed, and its present values do not matter: in Verilog everything
     * starts at 0.
     *
     * @param circuit the circuit
     * @param name    the wanted name of the module
     * @return the content of a file with the modules; the last module is the circuit
     **/
    public static String toVerilog(Circuit circuit, String name) {
        VerilogWriter writer = new VerilogWriter();
        String cleanName = name.replaceAll("[^A-Za-z0-9_]", "_");
        VerilogModule top = new VerilogModule(writer, writer.names.create(cleanName.isEmpty() ? "circuit" : cleanName),
                circuit);
        StringBuilder text = new StringBuilder("// Made with Logic Circuit Simulator. The module of the circuit is ")
                .append(top.getName()).append(".\n");
        if (!top.getClockPorts().isEmpty()) {
            text.append("// These inputs need a clock: ").append(String.join(", ", top.getClockPorts())).append("\n");
        }
        for (VerilogModule module : writer.modules.values()) {
            text.append("\n").append(module);
        }
        return text.append("\n").append(top).toString();
    }

    /**
     * Returns the module of a block. It is written when it is needed for the first time.
     *
     * @param block the definition of the block
     * @return its module
     **/
    VerilogModule getModule(BlockDefinition block) {
        String key = block.getName() + "\n" + fileManager.toText(block.getCircuit());
        VerilogModule module = modules.get(key);
        if (module == null) {
            module = new VerilogModule(this, names.create(block.getName()), block.getCircuit());
            modules.put(key, module);
        }
        return module;
    }
}
