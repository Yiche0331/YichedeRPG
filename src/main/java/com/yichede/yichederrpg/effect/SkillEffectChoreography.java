package com.yichede.yichederrpg.effect;

import com.yichede.yichederrpg.network.packet.SkillVisualEffectPacket;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;
import static com.yichede.yichederrpg.skill.SkillVisualEffects.*;

/** Client-independent visual recipes. Positions are server-provided, never gameplay hit tests. */
public final class SkillEffectChoreography {
    public static final int MAX_ACTIVE = 64;
    public static final int MAX_SAMPLES = 96;
    public enum Ink { FIRE, SMOKE, ICE, SNOW, ARROW, BULLET, STONE, MANA, BLOOD, HEAL, HOLY,
        BARRIER, METAL, RUNE, SHADOW, SOUL, POISON, THUNDER, SHOCK, SWORD }
    public enum Form { FIRE_TRACE, ICE_TRACE, ARROW_TRACE, BULLET_TRACE, STONE_TRACE, MANA_TRACE,
        DRAIN, FIRE_HIT, ICE_HIT, STONE_HIT, BULLET_HIT, ARROW_HIT, FIZZLE, RAIN,
        BLEED, VENOM, REGEN, HEAL, HOLY_HIT, ABSORB, ARMOR_BREAK, MARK, EXECUTION,
        CHARGE, FOCUS, CRY, FIRE_WARNING, ICE_WARNING, THUNDER_WARNING, EARTH_WARNING,
        THUNDER_TRACE, THUNDER_HIT, MANA_HIT, CRIT_HIT, DAMAGE_HIT }
    public record Sample(Ink ink, Vec3 position, Vec3 velocity) {}
    private SkillEffectChoreography() {}

    public static boolean valid(SkillVisualEffectPacket p) {
        return p != null && p.effectType() >= FIREBALL_CAST && p.effectType() <= RIFT_WEAPON_SIGNATURE
                && finite(p.x()) && finite(p.y()) && finite(p.z())
                && finite(p.targetX()) && finite(p.targetY()) && finite(p.targetZ())
                && Float.isFinite(p.radius()) && p.radius() >= 0 && p.radius() <= 256
                && Float.isFinite(p.scale()) && p.scale() >= 0 && p.scale() <= 256
                && p.durationTicks() >= 0 && p.durationTicks() <= 2400;
    }
    private static boolean finite(double n) { return Double.isFinite(n) && Math.abs(n) <= 3.2e7; }

    public static Form form(int id) {
        return switch (id) {
            case FIREBALL_CAST -> Form.FIRE_TRACE;
            case FROST_CAST -> Form.ICE_TRACE;
            case HUNTER_CHARGED_SHOT_TRAIL, TRACKING_SHOT_TRAIL -> Form.ARROW_TRACE;
            case SPIRIT_GUNNER_BULLET_TRAIL, SPIRIT_GUNNER_RICOCHET_TRAIL -> Form.BULLET_TRACE;
            case NOVICE_STONE_THROW_TRAIL -> Form.STONE_TRACE;
            case MANA_BOLT_TRAIL -> Form.MANA_TRACE;
            case LIGHTNING_CAST, THUNDER_CAST, LIGHTNING_ARC, THUNDER_CHAIN_ARC -> Form.THUNDER_TRACE;
            case LIGHTNING_STRIKE, THUNDER_HIT, THUNDER_CHAIN_HIT -> Form.THUNDER_HIT;
            case MANA_BOLT_HIT -> Form.MANA_HIT;
            case GENERIC_CRIT_HIT -> Form.CRIT_HIT;
            case GENERIC_DAMAGE_HIT -> Form.DAMAGE_HIT;
            case LIFE_STEAL_DRAIN -> Form.DRAIN;
            case FIREBALL_EXPLODE, SPIRIT_GUNNER_GRENADE_BLAST -> Form.FIRE_HIT;
            case FROST_HIT, FROZEN_BREAK -> Form.ICE_HIT;
            case NOVICE_STONE_THROW_HIT -> Form.STONE_HIT;
            case SPIRIT_GUNNER_BULLET_HIT -> Form.BULLET_HIT;
            case HUNTER_CHARGED_SHOT_HIT -> Form.ARROW_HIT;
            case FIREBALL_FIZZLE, FROST_FIZZLE -> Form.FIZZLE;
            case HUNTER_ARROW_RAIN -> Form.RAIN;
            case BLEEDING_CUT_WOUND -> Form.BLEED;
            case POISON_TOUCH_VENOM -> Form.VENOM;
            case HEALTH_REGEN_TICK -> Form.REGEN;
            case GENERIC_HEAL, HEAL_PULSE, GENERIC_TOTEM_SELF -> Form.HEAL;
            case GENERIC_HOLY_HIT -> Form.HOLY_HIT;
            case MANA_SHIELD_ABSORB -> Form.ABSORB;
            case ARMOR_BREAK, SUNDER_HIT -> Form.ARMOR_BREAK;
            case ASSASSIN_MARK, TRACKING_SHOT_LOCK -> Form.MARK;
            case EXECUTION_MARK -> Form.EXECUTION;
            case HUNTER_CHARGED_SHOT_CHARGE, OVERCHARGED_SHOT_READY -> Form.CHARGE;
            case BATTLE_FOCUS_STACK, COMBO_MASTER_STACK, PRECISION_SHOT_TRIGGER,
                 STEADY_GRIP_STABILIZE, SPIRIT_ROUND_EMPOWER, FALCON_FOCUS -> Form.FOCUS;
            case BATTLE_CRY -> Form.CRY;
            case METEOR_WARNING -> Form.FIRE_WARNING;
            case BLIZZARD_WARNING -> Form.ICE_WARNING;
            case LIGHTNING_WARNING, THUNDER_WARNING -> Form.THUNDER_WARNING;
            case EARTH_WARNING -> Form.EARTH_WARNING;
            default -> null;
        };
    }

    public static int lifetime(Form form) {
        return switch (form) {
            case FIRE_HIT, ICE_HIT, ABSORB, CRY, HEAL, RAIN -> 7;
            default -> 1;
        };
    }

    public static List<Sample> samples(SkillVisualEffectPacket p, int age) {
        List<Sample> out = new ArrayList<>();
        if (!valid(p)) return out;
        Form f = form(p.effectType());
        if (f == null || age < 0 || age >= lifetime(f)) return out;
        Vec3 a = new Vec3(p.x(), p.y(), p.z()), b = new Vec3(p.targetX(), p.targetY(), p.targetZ());
        double r = Math.max(.15, Math.min(12, p.radius()));
        // A modest variation in the existing palette conveys roles; geometry conveys the action.
        switch (f) {
            case FIRE_TRACE, ICE_TRACE, ARROW_TRACE, BULLET_TRACE, STONE_TRACE, MANA_TRACE, DRAIN -> {
                Ink ink = switch (f) {
                    case FIRE_TRACE -> Ink.FIRE; case ICE_TRACE -> Ink.ICE; case ARROW_TRACE -> Ink.ARROW;
                    case BULLET_TRACE -> Ink.BULLET; case STONE_TRACE -> Ink.STONE;
                    case DRAIN -> Ink.SOUL; default -> Ink.MANA;
                };
                trace(out, ink, a, b, f == Form.DRAIN);
            }
            case FIRE_HIT -> {
                if (age == 0) { ring(out, Ink.SHOCK, a, r, 32, .07); spray(out, Ink.FIRE, a, .32, 18, .15); }
                if (age == 2) spray(out, Ink.FIRE, a, r * .4, 10, .06);
                if (age == 5) spray(out, Ink.SMOKE, a, r * .35, 6, .02);
            }
            case ICE_HIT -> {
                if (age == 0) spray(out, Ink.ICE, a, .25, 24, .12);
                if (age == 3) ring(out, Ink.SNOW, a, r * .65, 16, .015);
            }
            case STONE_HIT -> { spray(out, Ink.STONE, a, .2, 18, .10); ring(out, Ink.SHOCK, a, r * .5, 12, .04); }
            case BULLET_HIT -> spray(out, Ink.BULLET, a, .09, 9, .11);
            case THUNDER_TRACE -> lightning(out, a, b);
            case THUNDER_HIT -> {
                // Only the actual strike draws a descending bolt; chained contact is a compact spark.
                if (p.effectType() == LIGHTNING_STRIKE) lightning(out, a.add(0, 2.8, 0), a);
                spray(out, Ink.THUNDER, a, .15, 16, .10);
            }
            case MANA_HIT -> { spray(out, Ink.MANA, a, .12, 12, .06); ring(out, Ink.RUNE, a, .3, 8, .018); }
            case CRIT_HIT -> {
                for (int i = -4; i <= 4; i++) {
                    add(out, Ink.SWORD, a.add(i * .075, i * .08, 0), new Vec3(i * .012, i * .012, 0));
                    add(out, Ink.METAL, a.add(0, i * .08, i * .075), new Vec3(0, i * .012, i * .012));
                }
            }
            case DAMAGE_HIT -> spray(out, Ink.METAL, a, .06, 6, .045);
            case ARROW_HIT -> { spray(out, Ink.ARROW, a, .16, 14, .09); spray(out, Ink.THUNDER, a, .12, 5, .035); }
            case FIZZLE -> spray(out, p.effectType() == FROST_FIZZLE ? Ink.SNOW : Ink.SMOKE, a, .2, 8, .02);
            case RAIN -> {
                if (age % 3 == 0) for (int i = 0; i < 5; i++) {
                    double theta = i * 2.39996 + age * .7;
                    Vec3 top = a.add(Math.cos(theta) * r * .7, 2.5 + i * .22, Math.sin(theta) * r * .7);
                    for (int j = 0; j < 3; j++) add(out, Ink.ARROW, top.add(0, -j * .24, 0), new Vec3(0, -.28, 0));
                }
            }
            case BLEED -> {
                for (int i = 0; i < 9; i++) add(out, Ink.BLOOD, a.add((i - 4) * .045, (i - 4) * .06, 0), new Vec3(0, -.035, 0));
            }
            case VENOM -> spray(out, Ink.POISON, a, .22, 12, .012);
            case REGEN -> {
                for (int i = 0; i < 6; i++) {
                    double t = i * Math.PI / 3;
                    add(out, Ink.HEAL, a.add(Math.cos(t) * .45, -.4, Math.sin(t) * .45), new Vec3(0, .04, 0));
                }
            }
            case HEAL -> {
                if (age % 3 == 0) for (int i = 0; i < 12; i++) {
                    double t = i * Math.PI / 6 + age * .3;
                    add(out, Ink.HEAL, a.add(Math.cos(t) * r * .65, -.4 + age * .08, Math.sin(t) * r * .65), new Vec3(0, .035, 0));
                }
            }
            case HOLY_HIT -> {
                for (int i = -4; i <= 4; i++) {
                    add(out, Ink.HOLY, a.add(i * .09, 0, 0), Vec3.ZERO);
                    add(out, Ink.HOLY, a.add(0, i * .11, 0), new Vec3(0, .015, 0));
                }
            }
            case ABSORB -> {
                if (age == 0 || age == 3) for (int band = 0; band < 3; band++) for (int i = 0; i < 12; i++) {
                    double t = i * Math.PI / 6, y = (band - 1) * .45;
                    Vec3 offset = new Vec3(Math.cos(t) * r * .8, y, Math.sin(t) * r * .8);
                    add(out, Ink.BARRIER, a.add(offset), offset.scale(age == 0 ? -.025 : .035));
                }
            }
            case ARMOR_BREAK -> {
                for (int i = 0; i < 6; i++) {
                    double t = i * Math.PI / 3;
                    Vec3 offset = new Vec3(Math.cos(t), .4, Math.sin(t));
                    for (int j = 0; j < 3; j++) add(out, Ink.METAL, a.add(offset.scale(.25)).add(0, j * .12, 0), offset.scale(.09));
                }
            }
            case MARK, EXECUTION -> {
                Ink ink = f == Form.EXECUTION ? Ink.SOUL : p.effectType() == TRACKING_SHOT_LOCK ? Ink.RUNE : Ink.SHADOW;
                double height = Math.min(2.5, p.scale() * .5) + .35;
                for (int i = -4; i <= 4; i++) {
                    add(out, ink, a.add(i * .055, height + Math.abs(i) * .07, 0), Vec3.ZERO);
                    if (f == Form.EXECUTION) add(out, ink, a.add(0, height + Math.abs(i) * .07, i * .055), Vec3.ZERO);
                }
            }
            case CHARGE -> {
                // CHARGED_SHOT target is a direction, NOT a world position.
                Vec3 forward = b.lengthSqr() > 1e-8 ? b.normalize() : new Vec3(0, 0, 1);
                Vec3 side = side(forward), up = forward.cross(side).normalize();
                for (int i = 0; i < 20; i++) {
                    double t = i * Math.PI / 10;
                    Vec3 offset = side.scale(Math.cos(t) * .42).add(up.scale(Math.sin(t) * .42));
                    add(out, Ink.MANA, a.add(offset), offset.scale(-.10));
                }
            }
            case FOCUS -> {
                for (int i = 0; i < 8; i++) {
                    double t = i * Math.PI / 4;
                    add(out, Ink.RUNE, a.add(Math.cos(t) * .4, -.25, Math.sin(t) * .4), new Vec3(0, .016, 0));
                }
            }
            case CRY -> {
                if (age % 3 == 0) ring(out, Ink.SHOCK, a.add(0, -.4, 0), r * (.35 + age * .1), 24, .045);
            }
            case FIRE_WARNING, ICE_WARNING, THUNDER_WARNING, EARTH_WARNING -> {
                Ink ink = switch (f) { case FIRE_WARNING -> Ink.FIRE; case ICE_WARNING -> Ink.SNOW;
                    case THUNDER_WARNING -> Ink.THUNDER; default -> Ink.STONE; };
                // Player ground cues only. Boss authoritative warning geometry is a separate renderer.
                ring(out, ink, a.add(0, .06, 0), p.radius(), 48, 0);
            }
        }
        return out;
    }

    private static void trace(List<Sample> out, Ink ink, Vec3 a, Vec3 b, boolean drain) {
        // These profiles have an explicit endpoint; world origin is a legitimate endpoint.
        Vec3 delta = b.subtract(a);
        double length = delta.length();
        if (length < 1e-6) { add(out, ink, a, Vec3.ZERO); return; }
        Vec3 forward = delta.scale(1 / length), side = side(forward);
        int count = Math.max(2, Math.min(64, (int) Math.ceil(length / .28) + 1));
        for (int i = 0; i < count; i++) {
            double t = i / (double) (count - 1);
            Vec3 point = a.lerp(b, t);
            if (drain) point = point.add(side.scale(Math.sin(t * Math.PI * 2) * .15));
            add(out, ink, point, forward.scale(drain ? .10 : .018));
        }
    }
    private static Vec3 side(Vec3 forward) {
        Vec3 axis = Math.abs(forward.y) > .95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        return forward.cross(axis).normalize();
    }
    private static void lightning(List<Sample> out, Vec3 a, Vec3 b) {
        Vec3 delta = b.subtract(a);
        if (delta.lengthSqr() < 1e-8) { add(out, Ink.THUNDER, a, Vec3.ZERO); return; }
        Vec3 lateral = side(delta.normalize());
        int joints = Math.max(3, Math.min(16, (int) Math.ceil(delta.length() / .65)));
        Vec3 previous = a;
        add(out, Ink.THUNDER, a, Vec3.ZERO);
        for (int i = 1; i <= joints; i++) {
            Vec3 next = a.lerp(b, i / (double) joints);
            if (i < joints) next = next.add(lateral.scale((i % 2 == 0 ? 1 : -1) * .17));
            for (int j = 1; j <= 3; j++) add(out, Ink.THUNDER, previous.lerp(next, j / 3.0), Vec3.ZERO);
            previous = next;
        }
    }
    private static void ring(List<Sample> out, Ink ink, Vec3 a, double radius, int count, double speed) {
        for (int i = 0; i < count; i++) {
            double theta = i * Math.PI * 2 / count;
            Vec3 d = new Vec3(Math.cos(theta), 0, Math.sin(theta));
            add(out, ink, a.add(d.scale(radius)), d.scale(speed));
        }
    }
    private static void spray(List<Sample> out, Ink ink, Vec3 a, double radius, int count, double speed) {
        for (int i = 0; i < count; i++) {
            double t = i * 2.39996, y = .1 + (i % 5) * .15;
            Vec3 d = new Vec3(Math.cos(t), y, Math.sin(t));
            add(out, ink, a.add(d.scale(radius)), d.scale(speed));
        }
    }
    private static void add(List<Sample> out, Ink ink, Vec3 pos, Vec3 velocity) {
        if (out.size() < MAX_SAMPLES) out.add(new Sample(ink, pos, velocity));
    }
}
