/*
    File: CircuitBuilder.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
    2026-12-24    Darian Coman  Layout tells whether the circuit fits
    2026-12-24    Darian Coman  Uses the settings of the gate
*/

package circuitsim.logic;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import circuitsim.exceptions.CircuitException;
import circuitsim.exceptions.FormulaException;
import circuitsim.model.Circuit;
import circuitsim.model.Component;
import circuitsim.model.ComponentFactory;
import circuitsim.model.ComponentType;
import circuitsim.model.Gate;
import circuitsim.model.Led;
import circuitsim.model.Pin;
import circuitsim.model.Setting;
import circuitsim.model.Switch;

/**
 * Builds the circuit of one or more formulas: a switch for each variable, an LED for each formula and gates between
 * them. Parts that appear more than once are built only once. The places on the board are chosen by {@link Layout}.
 *
 * @author Darian Coman
 * @version 3.0
 **/
public class CircuitBuilder {

    /** The circuit that is being built. **/
    private Circuit circuit;

    /** The output pin that already gives the value of an expression, by the text of the expression. **/
    private final Map<String, Pin> pins = new HashMap<String, Pin>();

    /**
     * Builds the circuit of some formulas.
     *
     * @param formulas the expressions, by the label of the LED
     * @return the new circuit
     * @throws CircuitException if a formula needs no circuit, or if the circuit does not fit on the board
     **/
    public Circuit build(Map<String, Expression> formulas) throws CircuitException {
        circuit = new Circuit();
        pins.clear();
        for (String name : findVariables(formulas.values())) {
            Component input = new Switch(name, 0, 0);
            circuit.addComponent(input);
            pins.put(name, input.getOutputs().get(0));
        }
        for (String name : formulas.keySet()) {
            if (formulas.get(name) instanceof Constant) {
                throw new FormulaException(name + " is always " + formulas.get(name) + ", so it needs no circuit");
            }
            circuit.addComponent(new Led(name, 0, 0));      // before the gates, so that no gate takes the label
        }
        for (String name : formulas.keySet()) {
            Pin result = getPin(formulas.get(name));
            circuit.connect(result, circuit.getComponent(name).getInputs().get(0));
        }
        if (!new Layout(circuit).arrange()) {
            throw new FormulaException("The circuit of this formula does not fit on the board");
        }
        return circuit;
    }

    /**
     * Collects the variables of all the formulas, in alphabetical order like in the truth table.
     *
     * @param expressions the formulas
     * @return the names
     **/
    private List<String> findVariables(Collection<Expression> expressions) {
        Set<String> names = new LinkedHashSet<String>();
        for (Expression expression : expressions) {
            names.addAll(expression.getVariables());
        }
        List<String> sorted = new ArrayList<String>(names);
        Collections.sort(sorted);
        return sorted;
    }

    /**
     * Returns the output pin that gives the value of an expression, after building its gates if needed.
     *
     * @param expression the expression
     * @return the pin
     * @throws CircuitException never, because the wires are always allowed
     **/
    private Pin getPin(Expression expression) throws CircuitException {
        String key = expression.toString();
        if (!pins.containsKey(key)) {
            pins.put(key, createGate(expression));
        }
        return pins.get(key);
    }

    /**
     * Builds the gate of a negation or of an operation.
     *
     * @param expression the expression; not a variable, because the variables have their pins from the start
     * @return the output pin of the gate
     * @throws CircuitException never, because the wires are always allowed
     **/
    private Pin createGate(Expression expression) throws CircuitException {
        boolean inverted = expression instanceof Negation;
        Expression inner = inverted ? ((Negation) expression).getOperand() : expression;
        if (!(inner instanceof Operation)) {
            return addGate(ComponentType.NOT, Collections.singletonList(getPin(inner)));
        }
        Operation operation = (Operation) inner;
        List<Pin> sources = new ArrayList<Pin>();
        for (Expression operand : operation.getOperands()) {
            sources.add(getPin(operand));
        }
        while (sources.size() > Gate.MAX_INPUTS) {          // too many for one gate: join the first ones
            List<Pin> group = sources.subList(0, Gate.MAX_INPUTS);
            Pin joined = addGate(getType(operation.getOperator(), false), new ArrayList<Pin>(group));
            group.clear();                                  // also removes them from the list of sources
            sources.add(joined);
        }
        return addGate(getType(operation.getOperator(), inverted), sources);
    }

    /**
     * Returns the gate for an operation.
     *
     * @param operator the operation
     * @param inverted true for the gate with the opposite output
     * @return the kind of gate
     **/
    private ComponentType getType(Operator operator, boolean inverted) {
        switch (operator) {
            case AND:
                return inverted ? ComponentType.NAND : ComponentType.AND;
            case OR:
                return inverted ? ComponentType.NOR : ComponentType.OR;
            default:
                return inverted ? ComponentType.XNOR : ComponentType.XOR;
        }
    }

    /**
     * Adds a gate and connects its inputs.
     *
     * @param type    the kind of gate
     * @param sources the output pins that feed it
     * @return its output pin
     * @throws CircuitException never, because the wires are always allowed
     **/
    private Pin addGate(ComponentType type, List<Pin> sources) throws CircuitException {
        Gate gate = (Gate) ComponentFactory.create(type, circuit.generateLabel(type), 0, 0);
        circuit.addComponent(gate);
        if (type != ComponentType.NOT) {
            circuit.changeSettings(gate, Collections.singletonMap(Setting.INPUTS, sources.size()));
        }
        for (int i = 0; i < sources.size(); i++) {
            circuit.connect(sources.get(i), gate.getInputs().get(i));
        }
        return gate.getOutputs().get(0);
    }
}
