/*
    File: FormulaParser.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.logic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import circuitsim.exceptions.FormulaException;

/**
 * Reads formulas such as {@code SUM = A ^ B; CARRY = A & B}. There is one method for each rule of the grammar, and
 * the methods call each other ("recursive descent"):
 * <pre>
 * formulas = formula { (";" or new line) formula }
 * formula  = [ name "=" ] or
 * or       = xor { "|" xor }
 * xor      = and { "^" and }
 * and      = factor { "&amp;" factor }
 * factor   = "!" factor  |  "(" or ")"  |  name  |  "0"  |  "1"
 * </pre>
 * The words OR, XOR, AND and NOT, the signs + and * and the ' after a factor (A' is !A) are understood too. A name
 * that was defined by an earlier formula stands for that formula.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class FormulaParser {

    /** The name of the output when the user gives none. **/
    public static final String DEFAULT_NAME = "OUT";

    /** The largest number of pieces in a formula; more would not fit on the board anyway. **/
    private static final int MAX_TOKENS = 1000;

    /** The words that are operators. **/
    private static final List<String> WORDS = Arrays.asList("AND", "OR", "XOR", "NOT");

    /** A name or number, or any other single character. **/
    private static final Pattern TOKEN = Pattern.compile("[A-Za-z0-9_]+|\\S");

    /** The pieces of the formula that is being read. **/
    private final List<String> tokens = new ArrayList<String>();

    /** The number of pieces that were already used. **/
    private int position;

    /** The formulas read so far. **/
    private final Map<String, Expression> formulas = new LinkedHashMap<String, Expression>();

    /**
     * Tells whether a name cannot be used as a variable.
     *
     * @param name the name
     * @return true for 0, 1 and the words that are operators
     **/
    public static boolean isReserved(String name) {
        return name.equals("0") || name.equals("1") || WORDS.contains(name.toUpperCase(Locale.ROOT));
    }

    /**
     * Reads one or more formulas.
     *
     * @param text the formulas, separated by semicolons or new lines
     * @return the expressions by the name of the output, in the order of the text
     * @throws FormulaException if there is a mistake; the message says what is wrong
     **/
    public Map<String, Expression> parse(String text) throws FormulaException {
        formulas.clear();
        for (String part : text.split("[;\n]")) {
            if (!part.trim().isEmpty()) {
                parseFormula(part);
            }
        }
        if (formulas.isEmpty()) {
            throw new FormulaException("Write a formula first, for example OUT = A & B");
        }
        for (Expression expression : formulas.values()) {
            for (String variable : expression.getVariables()) {
                if (formulas.containsKey(variable)) {
                    throw new FormulaException(variable + " is used as an input before its own formula");
                }
            }
        }
        return new LinkedHashMap<String, Expression>(formulas);
    }

    /**
     * Reads one formula, with or without a name, and remembers it.
     *
     * @param text the formula
     * @throws FormulaException if there is a mistake
     **/
    private void parseFormula(String text) throws FormulaException {
        tokens.clear();
        position = 0;
        Matcher matcher = TOKEN.matcher(text);
        while (matcher.find()) {
            tokens.add(matcher.group());
        }
        if (tokens.size() > MAX_TOKENS) {
            throw new FormulaException("The formula is too long");
        }
        String name = DEFAULT_NAME;
        if (tokens.size() > 1 && tokens.get(1).equals("=")) {
            name = tokens.get(0);
            position = 2;
            if (!isName(name)) {
                throw new FormulaException(name + " cannot be the name of an output");
            }
        }
        if (formulas.containsKey(name)) {
            throw new FormulaException("There are two formulas for " + name);
        }
        Expression expression = parseOr();
        if (position < tokens.size()) {
            throw new FormulaException("Unexpected " + tokens.get(position) + " in " + text.trim());
        }
        formulas.put(name, expression);
    }

    /**
     * Reads expressions with OR between them.
     *
     * @return the expression
     * @throws FormulaException if there is a mistake
     **/
    private Expression parseOr() throws FormulaException {
        List<Expression> parts = new ArrayList<Expression>();
        do {
            parts.add(parseXor());
        } while (accept("|", "+", "OR"));
        return Operation.of(Operator.OR, parts);
    }

    /**
     * Reads expressions with XOR between them.
     *
     * @return the expression
     * @throws FormulaException if there is a mistake
     **/
    private Expression parseXor() throws FormulaException {
        List<Expression> parts = new ArrayList<Expression>();
        do {
            parts.add(parseAnd());
        } while (accept("^", "XOR"));
        return Operation.of(Operator.XOR, parts);
    }

    /**
     * Reads expressions with AND between them.
     *
     * @return the expression
     * @throws FormulaException if there is a mistake
     **/
    private Expression parseAnd() throws FormulaException {
        List<Expression> parts = new ArrayList<Expression>();
        do {
            parts.add(parseFactor());
        } while (accept("&", "*", "AND"));
        return Operation.of(Operator.AND, parts);
    }

    /**
     * Reads a negation, a bracket, a name or a constant.
     *
     * @return the expression
     * @throws FormulaException if there is a mistake
     **/
    private Expression parseFactor() throws FormulaException {
        if (accept("!", "~", "NOT")) {
            return Negation.of(parseFactor());
        }
        Expression result;
        if (accept("(")) {
            result = parseOr();
            if (!accept(")")) {
                throw new FormulaException("A bracket is not closed: ) is missing");
            }
        } else if (accept("0")) {
            result = Constant.ZERO;
        } else if (accept("1")) {
            result = Constant.ONE;
        } else {
            result = parseName();
        }
        while (accept("'")) {
            result = Negation.of(result);
        }
        return result;
    }

    /**
     * Reads the name of a variable or of an earlier formula.
     *
     * @return the variable, or the expression with that name
     * @throws FormulaException if there is something else
     **/
    private Expression parseName() throws FormulaException {
        if (position == tokens.size()) {
            throw new FormulaException("The formula ends too early: a name is missing at the end");
        }
        String name = tokens.get(position);
        if (!isName(name)) {
            throw new FormulaException("There should be a name before " + name);
        }
        position++;
        return formulas.containsKey(name) ? formulas.get(name) : new Variable(name);
    }

    /**
     * Skips the next piece if it is one of the expected ones.
     *
     * @param expected the pieces, with words in capital letters
     * @return true if it was one of them
     **/
    private boolean accept(String... expected) {
        if (position == tokens.size()) {
            return false;
        }
        boolean found = Arrays.asList(expected).contains(tokens.get(position).toUpperCase(Locale.ROOT));
        if (found) {
            position++;
        }
        return found;
    }

    /**
     * Tells whether a piece can be a name.
     *
     * @param token the piece
     * @return true for letters, digits and underscores that have no other meaning
     **/
    private boolean isName(String token) {
        return token.matches("[A-Za-z0-9_]+") && !isReserved(token);
    }
}
