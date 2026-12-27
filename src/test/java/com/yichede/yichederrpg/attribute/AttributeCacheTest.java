package com.yichede.yichederrpg.attribute;

import com.yichede.yichederrpg.api.attribute.AttributeDefinition;
import com.yichede.yichederrpg.api.attribute.AttributeModifier;
import java.util.Map;
import net.minecraft.resources.Identifier;

public final class AttributeCacheTest {
    public static void main(String[] args) {
        var c = new AttributeContainer();
        for (int bonus : new int[]{8, 6}) {
            var def = new AttributeDefinition(bonus == 8 ? "physical_reduction" : "magic_reduction", null, 0, 0, 90, false, "0");
            double on = DefenseUtils.calcDiminishingReduction(240 + bonus, 90);
            eq(c.getValueWithBase(def.id(), 45, def), 45);
            c.markClean();
            eq(c.getValueWithBase(def.id(), on, def), on);
            eq(c.getValueWithBase(def.id(), 45, def), 45);
            eq(c.getValueWithBase(def.id(), 120, def), 90);
        }
        var vit = AttributeDefinition.primary("vitality", null, 1);
        var hp = AttributeDefinition.derived("max_health", null, 20, "20 + (vitality * 3)");
        var defs = Map.of("vitality", vit, "max_health", hp);
        var formula = AttributeFormula.compile(hp);
        c.setBaseValue("vitality", 10);
        eq(c.getValueWithBase(hp.id(), formula.evaluate(c, defs), hp), 50);
        c.markClean();
        c.setBaseValue("vitality", 20);
        require(c.takeApplication() && !c.takeApplication() && c.isDirty());
        c.markClean();
        eq(c.getValueWithBase(hp.id(), formula.evaluate(c, defs), hp), 80);
        var id = Identifier.fromNamespaceAndPath("test", "gear");
        c.addModifier(vit.id(), AttributeModifier.additive(id, 3));
        c.addModifier(hp.id(), AttributeModifier.multiplyBase(id, 0.5));
        eq(c.getValueWithBase(hp.id(), formula.evaluate(c, defs), hp), 133.5);
        // Unknown custom inputs retained the raw-base fallback before formula precompilation.
        eq(formula.evaluate(c, Map.of()), 80);
        c.removeModifier(vit.id(), id);
        c.clearModifiers(hp.id());
        eq(c.getValueWithBase(hp.id(), formula.evaluate(c, defs), hp), 80);
        c.observeDefense(20, 0);
        c.markClean();
        c.observeDefense(20, 0);
        require(!c.isDirty());
        c.observeDefense(20, 1);
        require(c.isDirty());
        c.markClean();
        c.observeDefense(20, 0);
        require(c.isDirty());
        c.markClean();
        c.observeDefense(21, 0);
        require(c.isDirty());
        eq(AttributeFormula.compile(AttributeDefinition.derived("bad", null, 7, "1 + (foo * x)")).evaluate(c, defs), 7);
        System.out.println("Combat attributes: resistance, gear, formula and sync independence passed");
    }
    private static void require(boolean ok) { if (!ok) throw new AssertionError(); }
    private static void eq(double got, double expected) {
        if (Double.compare(got, expected) != 0) throw new AssertionError(got + " != " + expected);
    }
}
