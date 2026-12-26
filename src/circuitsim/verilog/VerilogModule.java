/*
    File: VerilogModule.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.verilog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.ComponentType;
import circuitsim.model.InputComponent;
import circuitsim.model.Memory;
import circuitsim.model.OutputComponent;
import circuitsim.model.Pin;
import circuitsim.model.SevenSegmentDisplay;
import circuitsim.model.SubCircuit;
import circuitsim.model.Words;

/**
 * Describes one circuit as a Verilog module. The switches, buttons, number inputs and clocks are the inputs of the
 * module; the LEDs and displays are its outputs. Every other component becomes one or more statements.
 *
 * @author Darian Coman
 * @version 3.0
 **/
class VerilogModule {

    /** The space at the start of a line inside the module. **/
    private static final String INDENT = "    ";

    /** Finds the modules of the blocks. **/
    private final VerilogWriter writer;

    /** The name of the module. **/
    private final String name;

    /** The names used inside the module. **/
    private final VerilogNames names = new VerilogNames();

    /** The declarations of the inputs and outputs, in order. **/
    private final List<String> ports = new ArrayList<String>();

    /** The name of the input or output that belongs to a component, by the label of the component. **/
    private final Map<String, String> portNames = new HashMap<String, String>();

    /** The names of the inputs for the clocks of the module, including the clocks inside its blocks. **/
    private final List<String> clockPorts = new ArrayList<String>();

    /** The clock inputs of each block, by the label of the block: for each input of its module, the signal here. **/
    private final Map<String, Map<String, String>> innerClocks = new HashMap<String, Map<String, String>>();

    /** The name of the signal at each output pin. **/
    private final Map<Pin, String> signals = new HashMap<Pin, String>();

    /** The lines that declare the signals. **/
    private final StringBuilder declarations = new StringBuilder();

    /** The lines that describe the components. **/
    private final StringBuilder statements = new StringBuilder();

    /**
     * Describes a circuit.
     *
     * @param writer  finds the modules of the blocks
     * @param name    the name of the module
     * @param circuit the circuit
     **/
    VerilogModule(VerilogWriter writer, String name, Circuit circuit) {
        this.writer = writer;
        this.name = name;
        for (Component component : circuit.getComponents()) {
            addPort(component);
        }
        for (Component component : circuit.getComponents()) {
            if (!portNames.containsKey(component.getLabel())) {
                declareSignals(component);
            }
        }
        for (Component component : circuit.getComponents()) {
            describe(component);
        }
    }

    /**
     * Returns the name of the module.
     *
     * @return the name
     **/
    String getName() {
        return name;
    }

    /**
     * Returns the name of an input or output of the module.
     *
     * @param label the label of the switch, LED or other component it belongs to
     * @return the name
     **/
    String getPortName(String label) {
        return portNames.get(label);
    }

    /**
     * Returns the inputs that need a clock.
     *
     * @return the names of the inputs
     **/
    List<String> getClockPorts() {
        return clockPorts;
    }

    // ---------- inputs and outputs of the module ----------

    /**
     * Adds an input or an output of the module, if the component needs one.
     *
     * @param component a component
     **/
    private void addPort(Component component) {
        String label = component.getLabel();
        if (component instanceof InputComponent || component.getType() == ComponentType.CLOCK) {
            Pin pin = component.getOutputs().get(0);
            String port = addPort("input", label, pin.getBits());
            portNames.put(label, port);
            signals.put(pin, port);
            if (component.getType() == ComponentType.CLOCK) {
                clockPorts.add(port);
            }
        } else if (component instanceof OutputComponent) {
            portNames.put(label, addPort("output", label, ((OutputComponent) component).getBits()));
        } else if (component instanceof SevenSegmentDisplay) {
            portNames.put(label, addPort("output", label, component.getInputs().size()));
        } else if (component instanceof SubCircuit) {
            Map<String, String> clocks = new LinkedHashMap<String, String>();
            for (String inner : writer.getModule(((SubCircuit) component).getDefinition()).getClockPorts()) {
                String port = addPort("input", label + "_" + inner, 1);
                clocks.put(inner, port);
                clockPorts.add(port);
            }
            innerClocks.put(label, clocks);
        }
    }

    /**
     * Adds an input or an output.
     *
     * @param direction "input" or "output"
     * @param wanted    the wanted name
     * @param bits      the number of bits
     * @return the name
     **/
    private String addPort(String direction, String wanted, int bits) {
        String port = names.create(wanted);
        ports.add(direction + " wire " + getRange(bits) + port);
        return port;
    }

    // ---------- signals ----------

    /**
     * Declares a signal for every output of a component. The output of a register, a counter or a flip-flop is a
     * variable, because it keeps its value.
     *
     * @param component a component that is not an input or output of the module
     **/
    private void declareSignals(Component component) {
        boolean isSingle = component.getOutputs().size() == 1;
        for (Pin pin : component.getOutputs()) {
            String pinName = component.getPinLabel(pin).replace('-', '_');
            String signal = names.create(component.getLabel() + (isSingle ? "" : "_" + pinName));
            signals.put(pin, signal);
            declarations.append(INDENT).append(isStored(pin) ? "reg  " : "wire ").append(getRange(pin.getBits()))
                    .append(signal).append(isStored(pin) ? " = " + getNumber(0, pin.getBits()) : "").append(";\n");
        }
    }

    /**
     * Tells whether an output keeps its value until the next clock.
     *
     * @param pin an output pin
     * @return true for the output Q of a flip-flop, register or counter
     **/
    private static boolean isStored(Pin pin) {
        ComponentType type = pin.getOwner().getType();
        return pin.getIndex() == 0 && (type == ComponentType.D_FLIP_FLOP || type == ComponentType.REGISTER
                || type == ComponentType.COUNTER);
    }

    /**
     * Writes the size of a signal.
     *
     * @param bits the number of bits
     * @return for example "[7:0] "; nothing for one bit
     **/
    private static String getRange(int bits) {
        return bits == 1 ? "" : "[" + (bits - 1) + ":0] ";
    }

    /**
     * Writes a number with its size.
     *
     * @param number the number
     * @param bits   the number of bits
     * @return for example "8'h0F"
     **/
    private static String getNumber(int number, int bits) {
        return bits == 1 ? "1'b" + number : bits + "'h" + Pin.toText(number, bits);
    }

    /**
     * Finds the value that arrives at an input pin.
     *
     * @param component the component
     * @param index     the position of the input
     * @return the name of a signal, or a number if the input has no wire
     **/
    private String read(Component component, int index) {
        Pin pin = component.getInputs().get(index);
        return pin.isConnected() ? signals.get(pin.getWire().getFrom()) : getNumber(pin.getIdleNumber(), pin.getBits());
    }

    /**
     * Joins the values at all the inputs of a component.
     *
     * @param component the component
     * @param separator the text between two values
     * @return the joined text
     **/
    private String readAll(Component component, String separator) {
        List<String> values = new ArrayList<String>();
        for (int i = 0; i < component.getInputs().size(); i++) {
            values.add(read(component, i));
        }
        return String.join(separator, values);
    }

    // ---------- statements ----------

    /**
     * Writes the statements for a component.
     *
     * @param component the component
     **/
    private void describe(Component component) {
        String output = component.getOutputs().isEmpty() ? null : signals.get(component.getOutputs().get(0));
        switch (component.getType()) {
            case SWITCH:
            case PUSH_BUTTON:
            case NUMBER_INPUT:
            case CLOCK:
                break;                                      // they are inputs of the module
            case LED:
            case NUMBER_DISPLAY:
                assign(portNames.get(component.getLabel()), read(component, 0));
                break;
            case DISPLAY:
                assign(portNames.get(component.getLabel()), "{" + readAll(component, ", ") + "}");
                break;
            case AND:
                assign(output, readAll(component, " & "));
                break;
            case OR:
                assign(output, readAll(component, " | "));
                break;
            case XOR:
                assign(output, readAll(component, " ^ "));
                break;
            case NOT:
                assign(output, "~" + read(component, 0));
                break;
            case NAND:
                assign(output, "~(" + readAll(component, " & ") + ")");
                break;
            case NOR:
                assign(output, "~(" + readAll(component, " | ") + ")");
                break;
            case XNOR:
                assign(output, "~(" + readAll(component, " ^ ") + ")");
                break;
            case JOINER:
                assign(output, "{" + readAll(component, ", ") + "}");
                break;
            case SPLITTER:
                describeSplitter(component);
                break;
            case ADDER:
                assign("{" + signals.get(component.getOutputs().get(1)) + ", " + output + "}",
                        readAll(component, " + "));
                break;
            case MULTIPLEXER:
                describeMultiplexer(component, output);
                break;
            case D_FLIP_FLOP:
                atClock(component, 1, output + " <= " + read(component, 0) + ";");
                assign(signals.get(component.getOutputs().get(1)), "~" + output);
                break;
            case REGISTER:
                describeCounting(component, 1, output, read(component, 0));
                break;
            case COUNTER:
                describeCounting(component, 0, output, output + " + 1'b1");
                int bits = component.getOutputs().get(0).getBits();
                assign(signals.get(component.getOutputs().get(1)), read(component, 0) + " & (" + output + " == "
                        + getNumber((1 << bits) - 1, bits) + ")");
                break;
            case RAM:
            case ROM:
                describeMemory(component, output);
                break;
            case BLOCK:
                describeBlock((SubCircuit) component);
                break;
            default:
                throw new IllegalStateException("No Verilog for " + component.getType());
        }
    }

    /**
     * Writes a line inside the module.
     *
     * @param text the line
     **/
    private void write(String text) {
        statements.append(INDENT).append(text).append("\n");
    }

    /**
     * Writes that a signal always has the value of an expression.
     *
     * @param signal     the signal
     * @param expression the expression
     **/
    private void assign(String signal, String expression) {
        write("assign " + signal + " = " + expression + ";");
    }

    /**
     * Writes what happens when the clock of a component changes from 0 to 1.
     *
     * @param component  the component
     * @param clock      the position of its clock input
     * @param statements what happens, one line each
     **/
    private void atClock(Component component, int clock, String... statements) {
        if (!component.getInputs().get(clock).isConnected()) {
            write("// " + component.getLabel() + " has no clock, so it never changes");
            return;
        }
        write("always @(posedge " + read(component, clock) + ")");
        for (String statement : statements) {
            write(INDENT + statement);
        }
    }

    /**
     * Writes a splitter: each output is a part of the input. The first output has the highest bits.
     *
     * @param splitter the splitter
     **/
    private void describeSplitter(Component splitter) {
        Pin input = splitter.getInputs().get(0);
        int highest = input.getBits() - 1;
        for (Pin part : splitter.getOutputs()) {
            int lowest = highest - part.getBits() + 1;
            String place = lowest == highest ? "[" + lowest + "]" : "[" + highest + ":" + lowest + "]";
            assign(signals.get(part), input.isConnected() ? read(splitter, 0) + place : getNumber(0, part.getBits()));
            highest = lowest - 1;
        }
    }

    /**
     * Writes a multiplexer: the last input chooses one of the others.
     *
     * @param multiplexer the multiplexer
     * @param output      the name of its output
     **/
    private void describeMultiplexer(Component multiplexer, String output) {
        int last = multiplexer.getInputs().size() - 1;
        int selectBits = multiplexer.getInputs().get(last).getBits();
        write("assign " + output + " =");
        for (int i = 0; i < last - 1; i++) {
            write(INDENT + "(" + read(multiplexer, last) + " == " + getNumber(i, selectBits) + ") ? "
                    + read(multiplexer, i) + " :");
        }
        write(INDENT + read(multiplexer, last - 1) + ";");
    }

    /**
     * Writes a register or a counter, which have the inputs EN, CLR and CLK next to each other.
     *
     * @param component the component
     * @param enable    the position of EN
     * @param output    the name of the output Q
     * @param next      the value after the clock, if EN is 1 and CLR is 0
     **/
    private void describeCounting(Component component, int enable, String output, String next) {
        int bits = component.getOutputs().get(0).getBits();
        atClock(component, enable + 2,
                "if (" + read(component, enable + 1) + ") " + output + " <= " + getNumber(0, bits) + ";",
                "else if (" + read(component, enable) + ") " + output + " <= " + next + ";");
    }

    /**
     * Writes a RAM or a ROM.
     *
     * @param memory the component
     * @param output the name of its output
     **/
    private void describeMemory(Component memory, String output) {
        Words words = ((Memory) memory).getWords();
        String array = names.create(memory.getLabel() + "_words");
        declarations.append(INDENT).append("reg  ").append(getRange(words.getBits())).append(array).append(" [0:")
                .append(words.getCount() - 1).append("];\n");
        if (memory.getType() == ComponentType.ROM) {
            write("initial begin");
            for (int i = 0; i < words.getCount(); i++) {
                write(INDENT + array + "[" + i + "] = " + getNumber(words.get(i), words.getBits()) + ";");
            }
            write("end");
        } else {
            String counter = names.create(memory.getLabel() + "_i");
            declarations.append(INDENT).append("integer ").append(counter).append(";\n");
            write("initial");
            write(INDENT + "for (" + counter + " = 0; " + counter + " < " + words.getCount() + "; " + counter + " = "
                    + counter + " + 1) " + array + "[" + counter + "] = " + getNumber(0, words.getBits()) + ";");
            atClock(memory, 3, "if (" + read(memory, 2) + ") " + array + "[" + read(memory, 0) + "] <= "
                    + read(memory, 1) + ";");
        }
        assign(output, array + "[" + read(memory, 0) + "]");
    }

    /**
     * Writes a block: a copy of the module of its definition, with the signals at its pins.
     *
     * @param block the block
     **/
    private void describeBlock(SubCircuit block) {
        VerilogModule module = writer.getModule(block.getDefinition());
        List<String> connections = new ArrayList<String>();
        for (Pin pin : block.getInputs()) {
            connections.add(connect(module.getPortName(block.getPinLabel(pin)), read(block, pin.getIndex())));
        }
        Map<String, String> clocks = innerClocks.get(block.getLabel());
        for (String port : clocks.keySet()) {
            connections.add(connect(port, clocks.get(port)));
        }
        for (Pin pin : block.getOutputs()) {
            connections.add(connect(module.getPortName(block.getPinLabel(pin)), signals.get(pin)));
        }
        for (Component display : block.getDefinition().getCircuit().getComponents()) {
            if (display instanceof SevenSegmentDisplay) {           // a block has no output for it
                connections.add(connect(module.getPortName(display.getLabel()), ""));
            }
        }
        write(module.getName() + " " + names.create(block.getLabel() + "_block") + " (" + String.join(", ", connections)
                + ");");
    }

    /**
     * Writes the connection of a port of a block.
     *
     * @param port   the name of the port
     * @param signal the signal, or nothing
     * @return for example ".A(S1)"
     **/
    private static String connect(String port, String signal) {
        return "." + port + "(" + signal + ")";
    }

    /**
     * Returns the complete module.
     *
     * @return the text, from "module" to "endmodule"
     **/
    @Override
    public String toString() {
        String list = ports.isEmpty() ? "" : "\n" + INDENT + String.join(",\n" + INDENT, ports) + "\n";
        String space = declarations.length() == 0 ? "" : "\n";
        return "module " + name + " (" + list + ");\n" + declarations + space + statements + "endmodule\n";
    }
}
