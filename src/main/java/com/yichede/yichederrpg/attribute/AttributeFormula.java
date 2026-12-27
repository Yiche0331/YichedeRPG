package com.yichede.yichederrpg.attribute;

import com.yichede.yichederrpg.api.attribute.AttributeDefinition;
import java.util.Map;

/** Parse once, but always read the current primary stats and equipment when evaluating. */
final class AttributeFormula {
    private record Term(String attribute, double factor) {}
    private final Term[] terms;

    private AttributeFormula(Term... terms) {
        this.terms = terms;
    }

    static AttributeFormula compile(AttributeDefinition definition) {
        String[] parts = definition.formula().split("\\+");
        Term[] terms = new Term[parts.length];
        try {
            for (int i = 0; i < parts.length; i++) {
                String part = parts[i].trim();
                int star = part.indexOf('*');
                if (star < 0) {
                    terms[i] = new Term(null, Double.parseDouble(part));
                } else {
                    String name = part.substring(0, star).replace("(", "").trim();
                    String factor = part.substring(star + 1).replace(")", "").trim();
                    terms[i] = new Term(name, Double.parseDouble(factor));
                }
            }
            return new AttributeFormula(terms);
        } catch (NumberFormatException invalid) {
            return new AttributeFormula(new Term(null, definition.defaultValue()));
        }
    }

    double evaluate(AttributeContainer container, Map<String, AttributeDefinition> definitions) {
        double sum = 0;
        for (Term term : terms) {
            if (term.attribute == null) {
                sum += term.factor;
            } else {
                AttributeDefinition base = definitions.get(term.attribute);
                double value = base == null ? container.getBaseValue(term.attribute)
                        : container.getValue(term.attribute, base);
                sum += value * term.factor;
            }
        }
        return sum;
    }
}
