/*
    File: VerilogSimulator.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.verilog;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A small simulator for the part of Verilog that {@link VerilogWriter} uses, so that the tests can run the exported
 * text. It is written from the rules of the language and shares no code with the program. It is strict: signals that
 * are not declared, have two sources or have other sizes than their values are errors. It has no value x.
 *
 * @author Darian Coman
 * @version 3.0
 **/
class VerilogSimulator {

    /** Some words that cannot be names. **/
    private static final Set<String> WORDS = new HashSet<String>(Arrays.asList("module", "endmodule", "input", "output",
            "wire", "reg", "integer", "assign", "always", "initial", "begin", "end", "if", "else", "for", "posedge",
            "and", "or", "not", "xor", "nand", "nor", "xnor", "buf", "case", "default", "table", "time", "event",
            "wait", "real", "signed", "small", "task", "function", "logic", "bit", "byte", "int", "do", "this", "new"));

    /** An expression. **/
    private abstract static class Expression {

        /** Returns the number of bits it has by itself. **/
        abstract int size(Instance at);

        /** Calculates it with at least its own number of bits. **/
        abstract long value(Instance at, int width);
    }

    /** Something that is done: an assignment, or a group, a choice or a loop of them. **/
    private interface Statement {

        /** Does it; the assignments with &lt;= are only collected. **/
        void run(Instance at, List<Runnable> later);
    }

    /** A signal, a variable or an array. **/
    private static final class Signal {

        /** The number of bits. **/
        private int bits;

        /** The words; only one if it is not an array. **/
        private long[] words = new long[1];

        /** True for reg and integer. **/
        private boolean isVariable;

        /** True if it has a source. **/
        private boolean isDriven;
    }

    /** The text of a module, not yet read completely. **/
    private static final class Module {

        /** The name. **/
        private String name;

        /** The position after the name. **/
        private int start;
    }

    /** A copy of a module. **/
    private static final class Instance {

        /** The signals by name. **/
        private final Map<String, Signal> signals = new HashMap<String, Signal>();

        /** The inputs and outputs in order, with true for an input. **/
        private final Map<String, Boolean> ports = new LinkedHashMap<String, Boolean>();

        /** Returns a signal; it is an error if it was not declared before. **/
        private Signal get(String name) {
            Signal signal = signals.get(name);
            if (signal == null) {
                throw new IllegalArgumentException("not declared: " + name);
            }
            return signal;
        }
    }

    /** A block that waits for a clock. **/
    private static final class Always {

        /** The module it belongs to. **/
        private Instance at;

        /** The clock. **/
        private Expression clock;

        /** What happens. **/
        private Statement body;

        /** The last value of the clock. **/
        private long previous;
    }

    /** The pieces of the text. **/
    private final List<String> tokens = new ArrayList<String>();

    /** The modules by name. **/
    private final Map<String, Module> modules = new HashMap<String, Module>();

    /** The permanent assignments of all the copies; each one tells whether something changed. **/
    private final List<BooleanSupplier> assignments = new ArrayList<BooleanSupplier>();

    /** The blocks that wait for a clock, of all the copies. **/
    private final List<Always> clocked = new ArrayList<Always>();

    /** The module on top. **/
    private final Instance top;

    /** The position in the tokens. **/
    private int next;

    /**
     * Reads the text and prepares a simulation of its last module.
     *
     * @param text the Verilog text
     **/
    VerilogSimulator(String text) {
        Matcher matcher = Pattern.compile("//[^\n]*|\\s+|(\\d+'[bh][0-9A-F]+|\\w+|<=|==|\\S)").matcher(text);
        while (matcher.find()) {
            if (matcher.group(1) != null) {
                tokens.add(matcher.group(1));
            }
        }
        Module last = null;
        while (next < tokens.size()) {
            expect("module");
            last = new Module();
            last.name = readName();
            last.start = next;
            check(modules.put(last.name, last) == null, "two modules " + last.name);
            while (!tokens.get(next++).equals("endmodule")) {
                check(next < tokens.size(), "no endmodule");
            }
        }
        top = create(last);
        for (Always always : clocked) {
            always.previous = always.clock.value(always.at, 1);
        }
        settle();
    }

    /** Returns the names of the inputs of the last module, or of its outputs. **/
    List<String> getPorts(boolean isInput) {
        List<String> found = new ArrayList<String>();
        for (String port : top.ports.keySet()) {
            if (top.ports.get(port) == isInput) {
                found.add(port);
            }
        }
        return found;
    }

    /** Returns the value of a signal of the last module. **/
    int get(String name) {
        return (int) top.get(name).words[0];
    }

    /** Changes an input of the last module and calculates everything again. **/
    void set(String name, int value) {
        check(top.ports.get(name), "not an input: " + name);
        top.get(name).words[0] = value;
        settle();
    }

    /** Calculates until nothing changes: first the signals, then what waits for the clocks that went up. **/
    private void settle() {
        for (int round = 0; round < 1000; round++) {
            int passes = 0;
            boolean isChanged = true;
            while (isChanged) {
                isChanged = false;
                for (BooleanSupplier assignment : assignments) {
                    isChanged |= assignment.getAsBoolean();
                }
                check(passes++ < 1000, "the signals never settle");
            }
            List<Runnable> later = new ArrayList<Runnable>();
            for (Always always : clocked) {
                long clock = always.clock.value(always.at, 1);
                if (clock == 1 && always.previous == 0) {
                    always.body.run(always.at, later);
                }
                always.previous = clock;
            }
            if (later.isEmpty()) {
                return;
            }
            for (Runnable change : later) {
                change.run();
            }
        }
        throw new IllegalStateException("the clocks never settle");
    }

    // ---------- reading the modules ----------

    /** Throws an exception with the position if something is wrong. **/
    private void check(boolean isRight, String message) {
        if (!isRight) {
            int from = Math.max(0, Math.min(next, tokens.size()) - 12);
            throw new IllegalArgumentException(message + " near: "
                    + String.join(" ", tokens.subList(from, Math.min(tokens.size(), next + 3))));
        }
    }

    /** Skips a piece of text if it comes next. **/
    private boolean accept(String token) {
        boolean isNext = tokens.get(next).equals(token);
        next += isNext ? 1 : 0;
        return isNext;
    }

    /** Skips a piece of text that must come next. **/
    private void expect(String token) {
        check(accept(token), "expected " + token);
    }

    /** Reads a name. **/
    private String readName() {
        String name = tokens.get(next++);
        check(name.matches("[A-Za-z_]\\w*") && !WORDS.contains(name), "not a name: " + name);
        return name;
    }

    /** Reads the size of a signal; without one it has one bit. **/
    private int readRange() {
        if (!accept("[")) {
            return 1;
        }
        int highest = Integer.parseInt(tokens.get(next++));
        expect(":");
        expect("0");
        expect("]");
        return highest + 1;
    }

    /** Adds a signal to a module. **/
    private Signal declare(Instance at, String name, int bits, boolean isVariable) {
        Signal signal = new Signal();
        signal.bits = bits;
        signal.isVariable = isVariable;
        check(at.signals.put(name, signal) == null, "declared twice: " + name);
        return signal;
    }

    /** Creates a copy of a module, with the modules inside it. **/
    private Instance create(Module module) {
        int back = next;
        next = module.start;
        Instance at = new Instance();
        expect("(");
        while (!accept(")")) {
            boolean isInput = accept("input");
            if (!isInput) {
                expect("output");
            }
            expect("wire");
            int bits = readRange();
            String name = readName();
            declare(at, name, bits, false).isDriven = isInput;
            at.ports.put(name, isInput);
            check(accept(",") || tokens.get(next).equals(")"), "expected , or )");
        }
        expect(";");
        while (!accept("endmodule")) {
            readItem(at);
        }
        for (String name : at.signals.keySet()) {
            Signal signal = at.signals.get(name);
            check(signal.isDriven || signal.isVariable, "without a source: " + name);
        }
        next = back;
        return at;
    }

    /** Reads one item of a module. **/
    private void readItem(Instance at) {
        if (accept("wire")) {
            int bits = readRange();
            declare(at, readName(), bits, false);
            expect(";");
        } else if (accept("reg")) {
            int bits = readRange();
            Signal signal = declare(at, readName(), bits, true);
            if (accept("[")) {
                expect("0");
                expect(":");
                signal.words = new long[Integer.parseInt(tokens.get(next++)) + 1];
                Arrays.fill(signal.words, -1);                  // so a word that was not set is noticed
                expect("]");
            } else {
                expect("=");
                Expression start = readExpression();
                check(start.size(at) == bits, "wrong size");
                signal.words[0] = start.value(at, bits);
            }
            expect(";");
        } else if (accept("integer")) {
            declare(at, readName(), 32, true);
            expect(";");
        } else if (accept("initial")) {
            readStatement().run(at, null);
        } else if (accept("always")) {
            Always always = new Always();
            always.at = at;
            expect("@");
            expect("(");
            expect("posedge");
            always.clock = readExpression();
            check(always.clock.size(at) == 1, "a clock needs one bit");
            expect(")");
            always.body = readStatement();
            clocked.add(always);
        } else if (accept("assign")) {
            readAssign(at);
        } else {
            readInstance(at);
        }
    }

    /** Reads a permanent assignment to a signal or to two joined signals. **/
    private void readAssign(Instance at) {
        List<Signal> targets = new ArrayList<Signal>();
        boolean isJoined = accept("{");
        do {
            targets.add(at.get(readName()));
        } while (isJoined && accept(","));
        if (isJoined) {
            expect("}");
        }
        expect("=");
        int from = next;
        Expression expression = readExpression();
        expect(";");
        int bits = 0;
        for (Signal target : targets) {
            check(!target.isVariable && !target.isDriven, "this signal cannot be assigned, or has two sources");
            target.isDriven = true;
            bits += target.bits;
        }
        boolean isSum = tokens.subList(from, next).contains("+");
        check(expression.size(at) == bits || isSum && expression.size(at) == bits - 1, "sizes " + expression.size(at)
                + " and " + bits);
        int width = bits;
        assignments.add(() -> {
            long value = expression.value(at, width);
            boolean isChanged = false;
            for (int i = targets.size() - 1; i >= 0; i--) {     // the last one has the lowest bits
                isChanged |= store(targets.get(i), 0, value);
                value >>= targets.get(i).bits;
            }
            return isChanged;
        });
    }

    /** Stores a value and tells whether it is different. **/
    private static boolean store(Signal signal, int word, long value) {
        long inside = value & ((1L << signal.bits) - 1);
        boolean isChanged = signal.words[word] != inside;
        signal.words[word] = inside;
        return isChanged;
    }

    /** Reads a copy of another module. **/
    private void readInstance(Instance at) {
        Module module = modules.get(readName());
        check(module != null, "no such module");
        String name = readName();
        declare(at, name, 1, true);                             // the name cannot be used for something else
        expect("(");
        Instance inner = create(module);
        Set<String> connected = new HashSet<String>();
        while (!accept(")")) {
            expect(".");
            String port = readName();
            check(inner.ports.containsKey(port) && connected.add(port), "no such port, or twice: " + port);
            Signal inside = inner.get(port);
            expect("(");
            if (!accept(")")) {
                if (inner.ports.get(port)) {
                    Expression value = readExpression();
                    check(value.size(at) == inside.bits, "wrong size at port " + port);
                    assignments.add(() -> store(inside, 0, value.value(at, inside.bits)));
                } else {
                    Signal outside = at.get(readName());
                    check(outside.bits == inside.bits && !outside.isDriven, "wrong size or two sources at " + port);
                    outside.isDriven = true;
                    assignments.add(() -> store(outside, 0, inside.words[0]));
                }
                expect(")");
            }
            check(accept(",") || tokens.get(next).equals(")"), "expected , or )");
        }
        check(connected.equals(inner.ports.keySet()), "ports not connected");
        expect(";");
    }

    // ---------- reading statements ----------

    /** Reads a statement. **/
    private Statement readStatement() {
        if (accept("begin")) {
            List<Statement> all = new ArrayList<Statement>();
            while (!accept("end")) {
                all.add(readStatement());
            }
            return (at, later) -> all.forEach(one -> one.run(at, later));
        }
        if (accept("if")) {
            expect("(");
            Expression condition = readExpression();
            expect(")");
            Statement yes = readStatement();
            Statement no = accept("else") ? readStatement() : (at, later) -> { };
            return (at, later) -> (condition.value(at, condition.size(at)) != 0 ? yes : no).run(at, later);
        }
        if (accept("for")) {
            expect("(");
            Statement start = readChange();
            expect(";");
            Expression condition = readExpression();
            expect(";");
            Statement step = readChange();
            expect(")");
            Statement body = readStatement();
            return (at, later) -> {
                for (start.run(at, later); condition.value(at, 32) != 0; step.run(at, later)) {
                    body.run(at, later);
                }
            };
        }
        Statement change = readChange();
        expect(";");
        return change;
    }

    /** Reads an assignment to a variable or to a word of an array. **/
    private Statement readChange() {
        String name = readName();
        Expression index = null;
        if (accept("[")) {
            index = readExpression();
            expect("]");
        }
        Expression place = index;
        boolean isLater = accept("<=");
        if (!isLater) {
            expect("=");
        }
        Expression expression = readExpression();
        return (at, later) -> {
            Signal signal = at.get(name);
            check(signal.isVariable && (place == null) == (signal.words.length == 1), "not a variable: " + name);
            int word = place == null ? 0 : (int) place.value(at, place.size(at));
            long value = expression.value(at, Math.max(signal.bits, expression.size(at)));
            if (isLater) {
                later.add(() -> store(signal, word, value));
            } else {
                store(signal, word, value);
            }
        };
    }

    // ---------- reading expressions ----------

    /** Reads an expression, with a possible choice "condition ? yes : no". **/
    private Expression readExpression() {
        Expression condition = readOperation(0);
        if (!accept("?")) {
            return condition;
        }
        Expression yes = readExpression();
        expect(":");
        Expression no = readExpression();
        return new Expression() {
            @Override
            int size(Instance at) {
                check(yes.size(at) == no.size(at), "choices with other sizes");
                return yes.size(at);
            }

            @Override
            long value(Instance at, int width) {
                return (condition.value(at, condition.size(at)) != 0 ? yes : no).value(at, width);
            }
        };
    }

    /** The operators, from the weakest to the strongest. **/
    private static final String[] OPERATORS = {"|", "^", "&", "==", "<", "+"};

    /** Reads operators of a level and of the stronger levels. **/
    private Expression readOperation(int level) {
        if (level == OPERATORS.length) {
            return readValue();
        }
        Expression result = readOperation(level + 1);
        String operator = OPERATORS[level];
        while (accept(operator)) {
            Expression a = result;
            Expression b = readOperation(level + 1);
            result = new Expression() {
                @Override
                int size(Instance at) {
                    boolean isSame = a.size(at) == b.size(at);
                    check(isSame || operator.equals("+") || operator.equals("<"), "sizes at " + operator);
                    return level == 3 || level == 4 ? 1 : Math.max(a.size(at), b.size(at));
                }

                @Override
                long value(Instance at, int width) {
                    int inside = level == 3 || level == 4 ? Math.max(a.size(at), b.size(at)) : width;
                    long x = a.value(at, inside);
                    long y = b.value(at, inside);
                    switch (operator) {
                        case "|":
                            return x | y;
                        case "^":
                            return x ^ y;
                        case "&":
                            return x & y;
                        case "==":
                            return x == y ? 1 : 0;
                        case "<":
                            return x < y ? 1 : 0;
                        default:
                            return (x + y) & ((1L << width) - 1);
                    }
                }
            };
        }
        return result;
    }

    /** Creates an expression that does not depend on the size of its place. **/
    private static Expression simple(ToIntFunction<Instance> size,
            ToLongFunction<Instance> value) {
        return new Expression() {
            @Override
            int size(Instance at) {
                return size.applyAsInt(at);
            }

            @Override
            long value(Instance at, int width) {
                return value.applyAsLong(at);
            }
        };
    }

    /** Reads a number, a signal, or something in brackets. **/
    private Expression readValue() {
        if (accept("~")) {
            Expression inner = readValue();
            return new Expression() {
                @Override
                int size(Instance at) {
                    return inner.size(at);
                }

                @Override
                long value(Instance at, int width) {
                    return ~inner.value(at, width) & ((1L << width) - 1);
                }
            };
        }
        if (accept("(")) {
            Expression inner = readExpression();
            expect(")");
            return inner;
        }
        if (accept("{")) {
            List<Expression> parts = new ArrayList<Expression>();
            do {
                parts.add(readExpression());
            } while (accept(","));
            expect("}");
            return simple(at -> parts.stream().mapToInt(part -> part.size(at)).sum(), at -> {
                long all = 0;
                for (Expression part : parts) {
                    all = all << part.size(at) | part.value(at, part.size(at));
                }
                return all;
            });
        }
        String token = tokens.get(next);
        if (Character.isDigit(token.charAt(0))) {
            next++;
            int mark = token.indexOf('\'');
            int bits = mark < 0 ? 32 : Integer.parseInt(token.substring(0, mark));
            long number = mark < 0 ? Long.parseLong(token)
                    : Long.parseLong(token.substring(mark + 2), token.charAt(mark + 1) == 'b' ? 2 : 16);
            check(number < 1L << bits, "too large: " + token);
            return simple(at -> bits, at -> number);
        }
        return readSignal();
    }

    /** Reads a signal, some bits of it, or a word of an array. **/
    private Expression readSignal() {
        String name = readName();
        if (!accept("[")) {
            return simple(at -> at.get(name).bits, at -> {
                check(at.get(name).words.length == 1, "a whole array: " + name);
                return at.get(name).words[0];
            });
        }
        Expression first = readExpression();
        Expression second = accept(":") ? readExpression() : null;
        expect("]");
        return simple(at -> {
            if (at.get(name).words.length > 1) {
                return at.get(name).bits;
            }
            int highest = (int) first.value(at, 32);
            check(highest < at.get(name).bits, "outside " + name);
            return second == null ? 1 : highest - (int) second.value(at, 32) + 1;
        }, at -> {
            Signal signal = at.get(name);
            int index = (int) first.value(at, first.size(at));
            if (signal.words.length > 1) {
                check(signal.words[index] >= 0, "a word that was never written");
                return signal.words[index];
            }
            int lowest = second == null ? index : (int) second.value(at, 32);
            return signal.words[0] >> lowest & ((1L << (index - lowest + 1)) - 1);
        });
    }
}
