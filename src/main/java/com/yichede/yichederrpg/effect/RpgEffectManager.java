package com.yichede.yichederrpg.effect;

import com.yichede.yichederrpg.network.packet.RpgEffectPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class RpgEffectManager {
    public static final String SLASH_LIGHT = "slash_light";
    public static final String SLASH_LINE = "slash_line";
    public static final String ICE_BURST = "ice_burst";
    public static final String RIFT_BEAM = "rift_beam";
    public static final String FIREBALL_CAST = "fireball_cast";
    public static final String FIREBALL_FIZZLE = "fireball_fizzle";
    public static final String FIREBALL_EXPLODE = "fireball_explode";
    public static final String METEOR_CAST = "meteor_cast";
    public static final String METEOR_ENTRY = "meteor_entry";
    public static final String METEOR_STEAM = "meteor_steam";
    public static final String METEOR_IMPACT = "meteor_impact";
    public static final String BLIZZARD_CAST = "blizzard_cast";
    public static final String BLIZZARD_FIELD = "blizzard_field";
    public static final String BLIZZARD_CHILL = "blizzard_chill";
    public static final String FIRE_PROJECTILE = "fire_projectile";
    public static final String FROST_PROJECTILE = "frost_projectile";
    public static final String LIGHTNING_BURST = "lightning_burst";
    public static final String LIGHTNING_LINE = "lightning_line";
    public static final String LIGHTNING_FIELD = "lightning_field";
    public static final String EARTH_RUPTURE = "earth_rupture";
    public static final String EARTH_LINE = "earth_line";
    public static final String SMOKE_CLOUD = "smoke_cloud";
    public static final String HEAL_BLOOM = "heal_bloom";
    public static final String GUARD_AURA = "guard_aura";
    public static final String SOUL_BURST = "soul_burst";
    public static final String SHADOW_BURST = "shadow_burst";
    public static final String WIND_SWIRL = "wind_swirl";
    public static final String WIND_LINE = "wind_line";
    public static final String POISON_BURST = "poison_burst";
    public static final String MANA_TRAIL = "mana_trail";
    public static final String SPIRIT_BULLET_LINE = "spirit_bullet_line";
    public static final String SPIRIT_FALLING_ROUND = "spirit_falling_round";
    public static final String MANA_BURST = "mana_burst";
    public static final String ARCANE_BURST = "arcane_burst";
    public static final String ICE_SHELL = "ice_shell";
    public static final String ELEMENT_WINGS_WIND = "element_wings_wind";
    public static final String ELEMENT_WINGS_SPIRIT = "element_wings_spirit";
    public static final String ELEMENT_WINGS_SHADOW = "element_wings_shadow";
    public static final String ELEMENT_WINGS_THUNDER = "element_wings_thunder";
    public static final String BINDING_CAGE_BURST = "binding_cage_burst";
    public static final String BINDING_CAGE_SUSTAIN = "binding_cage_sustain";
    public static final String BINDING_CAGE_BREAK = "binding_cage_break";
    public static final String RED_CARPET_CIRCLE = "red_carpet_circle";
    public static final String RED_CARPET_LINE = "red_carpet_line";
    public static final String RED_CARPET_CONE = "red_carpet_cone";
    public static final String RED_CARPET_RING = "red_carpet_ring";
    public static final String RED_CARPET_CROSS = "red_carpet_cross";
    public static final String RED_CARPET_CIRCLE_IMPACT = "red_carpet_circle_impact";
    public static final String RED_CARPET_LINE_IMPACT = "red_carpet_line_impact";
    public static final String RED_CARPET_CONE_IMPACT = "red_carpet_cone_impact";
    public static final String RED_CARPET_RING_IMPACT = "red_carpet_ring_impact";
    public static final String RED_CARPET_CROSS_IMPACT = "red_carpet_cross_impact";

    private static final double DEFAULT_RANGE = 96.0D;
    private static final List<String> TEST_EFFECTS = List.of(
            SLASH_LIGHT,
            SLASH_LINE,
            ICE_BURST,
            RIFT_BEAM,
            FIREBALL_CAST,
            FIREBALL_FIZZLE,
            FIREBALL_EXPLODE,
            METEOR_CAST,
            METEOR_ENTRY,
            METEOR_STEAM,
            METEOR_IMPACT,
            BLIZZARD_CAST,
            BLIZZARD_FIELD,
            BLIZZARD_CHILL,
            FIRE_PROJECTILE,
            FROST_PROJECTILE,
            LIGHTNING_BURST,
            LIGHTNING_LINE,
            LIGHTNING_FIELD,
            EARTH_RUPTURE,
            EARTH_LINE,
            SMOKE_CLOUD,
            HEAL_BLOOM,
            GUARD_AURA,
            SOUL_BURST,
            SHADOW_BURST,
            WIND_SWIRL,
            WIND_LINE,
            POISON_BURST,
            MANA_TRAIL,
            SPIRIT_BULLET_LINE,
            SPIRIT_FALLING_ROUND,
            MANA_BURST,
            ARCANE_BURST,
            ICE_SHELL,
            ELEMENT_WINGS_WIND,
            ELEMENT_WINGS_SPIRIT,
            ELEMENT_WINGS_SHADOW,
            ELEMENT_WINGS_THUNDER,
            BINDING_CAGE_BURST,
            BINDING_CAGE_SUSTAIN,
            BINDING_CAGE_BREAK,
            RED_CARPET_CIRCLE,
            RED_CARPET_LINE,
            RED_CARPET_CONE,
            RED_CARPET_RING,
            RED_CARPET_CROSS,
            RED_CARPET_CIRCLE_IMPACT,
            RED_CARPET_LINE_IMPACT,
            RED_CARPET_CONE_IMPACT,
            RED_CARPET_RING_IMPACT,
            RED_CARPET_CROSS_IMPACT
    );

    private RpgEffectManager() {
    }

    public static List<String> testEffectIds() {
        return TEST_EFFECTS;
    }

    public static void play(ServerLevel level, String effectId, Vec3 pos, double radius) {
        play(level, effectId, pos, Vec3.ZERO, radius, 1.0F, 0);
    }

    public static void play(ServerLevel level, String effectId, Vec3 pos, Vec3 target,
                            double radius, float scale, int durationTicks) {
        double range = Math.max(DEFAULT_RANGE, Math.max(16.0D, radius * 16.0D));
        play(level, effectId, pos, target, radius, scale, durationTicks, range);
    }

    private static void play(ServerLevel level, String effectId, Vec3 pos, Vec3 target,
                             double radius, float scale, int durationTicks, double range) {
        RpgEffectPacket packet = new RpgEffectPacket(
                effectId,
                pos.x,
                pos.y,
                pos.z,
                target.x,
                target.y,
                target.z,
                (float) radius,
                scale,
                durationTicks,
                level.getRandom().nextLong(), "", level.dimension().identifier().toString(),
                durationTicks > 0 ? level.getGameTime() + durationTicks : 0, -1
        );
        RpgNetworkBridge.sendToNearby(level, pos, range, packet);
    }

    public static void playRedCarpetCircle(ServerLevel level, Vec3 center, double radius, int durationTicks) {
        play(level, RED_CARPET_CIRCLE, center, Vec3.ZERO, radius, 0.0F, durationTicks, redCarpetRange(radius));
    }

    public static void playRedCarpetLine(ServerLevel level, Vec3 origin, Vec3 direction,
                                         double length, double width, int durationTicks) {
        Vec3 end = origin.add(horizontal(direction).scale(Math.max(0.1D, length)));
        play(level, RED_CARPET_LINE, origin, end, width, (float) length, durationTicks, redCarpetRange(length));
    }

    public static void playRedCarpetCone(ServerLevel level, Vec3 origin, Vec3 direction,
                                         double length, double angleCos, int durationTicks) {
        Vec3 end = origin.add(horizontal(direction).scale(Math.max(0.1D, length)));
        double angleDegrees = Math.toDegrees(Math.acos(clamp(angleCos, -1.0D, 1.0D)));
        play(level, RED_CARPET_CONE, origin, end, angleDegrees, (float) length, durationTicks, redCarpetRange(length));
    }

    public static void playRedCarpetRing(ServerLevel level, Vec3 center, double innerRadius,
                                         double outerRadius, int durationTicks) {
        play(level, RED_CARPET_RING, center, Vec3.ZERO, outerRadius, (float) innerRadius, durationTicks, redCarpetRange(outerRadius));
    }

    public static void playRedCarpetCross(ServerLevel level, Vec3 center, Vec3 direction,
                                          double length, double width, int durationTicks) {
        Vec3 end = center.add(horizontal(direction).scale(Math.max(0.1D, length)));
        play(level, RED_CARPET_CROSS, center, end, width, (float) length, durationTicks, redCarpetRange(length));
    }

    public static void playRedCarpetCircleImpact(ServerLevel level, Vec3 center, double radius) {
        play(level, RED_CARPET_CIRCLE_IMPACT, center, Vec3.ZERO, radius, 0.0F, 0, redCarpetRange(radius));
    }

    public static void playRedCarpetLineImpact(ServerLevel level, Vec3 origin, Vec3 direction,
                                               double length, double width) {
        Vec3 end = origin.add(horizontal(direction).scale(Math.max(0.1D, length)));
        play(level, RED_CARPET_LINE_IMPACT, origin, end, width, (float) length, 0, redCarpetRange(length));
    }

    public static void playRedCarpetConeImpact(ServerLevel level, Vec3 origin, Vec3 direction,
                                               double length, double angleCos) {
        Vec3 end = origin.add(horizontal(direction).scale(Math.max(0.1D, length)));
        double angleDegrees = Math.toDegrees(Math.acos(clamp(angleCos, -1.0D, 1.0D)));
        play(level, RED_CARPET_CONE_IMPACT, origin, end, angleDegrees, (float) length, 0, redCarpetRange(length));
    }

    public static void playRedCarpetRingImpact(ServerLevel level, Vec3 center, double innerRadius, double outerRadius) {
        play(level, RED_CARPET_RING_IMPACT, center, Vec3.ZERO, outerRadius, (float) innerRadius, 0, redCarpetRange(outerRadius));
    }

    public static void playRedCarpetCrossImpact(ServerLevel level, Vec3 center, Vec3 direction,
                                                double length, double width) {
        Vec3 end = center.add(horizontal(direction).scale(Math.max(0.1D, length)));
        play(level, RED_CARPET_CROSS_IMPACT, center, end, width, (float) length, 0, redCarpetRange(length));
    }

    private static Vec3 horizontal(Vec3 direction) {
        Vec3 horizontal = new Vec3(direction.x, 0.0D, direction.z);
        if (horizontal.lengthSqr() < 0.001D) {
            return new Vec3(0.0D, 0.0D, 1.0D);
        }
        return horizontal.normalize();
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double redCarpetRange(double size) {
        return Math.max(DEFAULT_RANGE, Math.max(16.0D, size + 48.0D));
    }
}
