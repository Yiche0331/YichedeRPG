package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.entity.MeteorEntity;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillCastContext;
import com.yichede.yichederrpg.skill.SpellAnimationScheduler;
import com.yichede.yichederrpg.skill.SpellTargeting;
import com.yichede.yichederrpg.skill.StaffSpellWindup;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.UUID;

public class MeteorSpellSkill extends ActiveSkill {

    private static final int MAX_LEVEL = 10;
    private static final int UNDERGROUND_SCAN_HEIGHT = 16;

    public MeteorSpellSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "meteor_spell"),
                Component.translatable("skill.yichederrpg.meteor_spell"),
                Rarity.LEGENDARY,
                MAX_LEVEL,
                260,
                55,
                34.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 70 + level * 6;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(220, 340 - level * 9);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.meteor_spell",
                meteorCount(level),
                flatDamage(level),
                format(radius(level)),
                burnSeconds(level),
                format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        var context = SkillCastContext.create(player, level);
        if (context.isEmpty()) {
            return SkillCastResult.success();
        }

        SkillCastContext ctx = context.get();
        ServerLevel serverLevel = ctx.level();
        SpellTargeting.SpellHit hit = ctx.lookHit(castRange);
        Vec3 impact = castCenter(serverLevel, hit);
        float damage = ctx.magicDamage(flatDamage(level), 0.40D);
        float areaRadius = (float) radius(level);
        int burnTicks = burnSeconds(level) * 20;
        int count = meteorCount(level);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        Vec3 view = ctx.viewVector();
        ResourceKey<Level> dimension = serverLevel.dimension();
        UUID casterId = player.getUUID();

        renderCast(serverLevel, player, impact, areaRadius);
        for (int i = 0; i < count; i++) {
            Vec3 targetImpact = meteorImpact(serverLevel, impact, i, level, hit.entity() == null);
            if (i > 0) {
                renderWarning(serverLevel, targetImpact, areaRadius);
            }
            int meteorIndex = i;
            int delayTicks = i * 5;
            if (delayTicks <= 0) {
                spawnMeteor(serverLevel, player, view, targetImpact, level, meteorIndex, damage, areaRadius, burnTicks);
                continue;
            }
            SpellAnimationScheduler.schedule(serverLevel.getServer(), delayTicks, server -> {
                ServerLevel levelRef = server.getLevel(dimension);
                Player caster = server.getPlayerList().getPlayer(casterId);
                if (levelRef == null || caster == null) {
                    return;
                }
                spawnMeteor(levelRef, caster, view, targetImpact, level, meteorIndex, damage, areaRadius, burnTicks);
            });
        }
        if (runeLevel > 0) {
            for (int ember = 0; ember < runeLevel; ember++) {
                int meteorIndex = count + ember;
                Vec3 targetImpact = meteorImpact(serverLevel, impact, meteorIndex, level + runeLevel, hit.entity() == null);
                renderWarning(serverLevel, targetImpact, areaRadius * 0.65F);
                SpellAnimationScheduler.schedule(serverLevel.getServer(), count * 5 + ember * 4 + 3, server -> {
                    ServerLevel levelRef = server.getLevel(dimension);
                    Player caster = server.getPlayerList().getPlayer(casterId);
                    if (levelRef == null || caster == null) {
                        return;
                    }
                    spawnMeteor(levelRef, caster, view, targetImpact, level, meteorIndex,
                            damage * (0.36F + runeLevel * 0.04F), areaRadius * 0.68F, Math.max(20, burnTicks / 2));
                });
            }
        }

        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.95F, 0.48F);
        serverLevel.playSound(null, impact.x, impact.y, impact.z,
                SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.65F, 0.72F);
        return SkillCastResult.success();
    }

    private static Vec3 castCenter(ServerLevel level, SpellTargeting.SpellHit hit) {
        Entity entity = hit.entity();
        if (entity != null && entity.isAlive()) {
            return entity.position();
        }
        return snapDownToGround(level, hit.location());
    }

    private static void spawnMeteor(ServerLevel level, Player caster, Vec3 view, Vec3 impact, int skillLevel,
                                    int meteorIndex, float damage, float radius, int burnTicks) {
        boolean skyAccess = hasSkyAccess(level, impact);
        Vec3 start = skyAccess
                ? skyMeteorStart(view, impact, skillLevel, meteorIndex)
                : undergroundMeteorStart(level, view, impact, skillLevel, meteorIndex);
        Vec3 aim = impact.add(0.0D, 0.35D, 0.0D);
        Vec3 velocity = aim.subtract(start).normalize().scale(1.28D + skillLevel * 0.025D);

        MeteorEntity meteor = new MeteorEntity(level, caster, damage, radius, burnTicks);
        meteor.setPos(start.x, start.y, start.z);
        meteor.setDeltaMovement(velocity);
        level.addFreshEntity(meteor);
        renderMeteorEntry(level, start, velocity, skillLevel);
        if (!skyAccess) {
            renderUndergroundRift(level, start);
        }

        if (meteorIndex > 0) {
            level.playSound(null, impact.x, impact.y, impact.z,
                    SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.42F, 0.56F + meteorIndex * 0.04F);
        }
    }

    private static Vec3 snapDownToGround(ServerLevel level, Vec3 pos) {
        BlockPos.MutableBlockPos cursor = BlockPos.containing(pos).mutable();
        int minY = level.getMinY();
        int maxY = level.getMaxY() - 1;
        cursor.setY(Math.max(minY, Math.min(maxY, cursor.getY())));

        for (int i = 0; i < 36 && cursor.getY() >= minY; i++) {
            if (isSolid(level, cursor)) {
                return new Vec3(pos.x, cursor.getY() + 1.0D, pos.z);
            }
            cursor.move(Direction.DOWN);
        }
        return pos;
    }

    private static boolean isSolid(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && !state.getCollisionShape(level, pos).isEmpty();
    }

    private static Vec3 meteorImpact(ServerLevel level, Vec3 center, int index, int skillLevel, boolean snapToGround) {
        if (index == 0) {
            return center;
        }
        double angle = index * 2.399963D + skillLevel * 0.37D;
        double distance = Math.min(2.9D, 1.15D + index * 0.48D);
        Vec3 pos = center.add(Math.cos(angle) * distance, 0.0D, Math.sin(angle) * distance);
        return snapToGround ? snapDownToGround(level, pos) : pos;
    }

    private static Vec3 skyMeteorStart(Vec3 view, Vec3 impact, int level, int index) {
        Vec3 offset = meteorLaneOffset(view, index, 6.0D + index * 0.75D, index * 0.72D);
        return impact.add(offset.x, 24.0D + level * 0.35D + index * 0.75D, offset.z);
    }

    private static Vec3 undergroundMeteorStart(ServerLevel level, Vec3 view, Vec3 impact, int skillLevel, int index) {
        Vec3 offset = meteorLaneOffset(view, index, 2.0D + index * 0.25D, index * 0.28D);
        double startX = impact.x + offset.x;
        double startZ = impact.z + offset.z;
        double desiredY = impact.y + Math.min(UNDERGROUND_SCAN_HEIGHT, 8.0D + skillLevel * 0.45D + index * 0.55D);
        int firstSolidY = firstSolidAbove(level, startX, startZ, (int) Math.floor(impact.y) + 2);
        double startY = firstSolidY == Integer.MIN_VALUE
                ? desiredY
                : Math.min(desiredY, firstSolidY - 0.75D);
        startY = Math.max(startY, impact.y + 1.35D);
        return new Vec3(startX, clampY(level, startY), startZ);
    }

    private static Vec3 meteorLaneOffset(Vec3 view, int index, double forwardDistance, double sideDistance) {
        Vec3 horizontal = new Vec3(view.x, 0.0D, view.z);
        if (horizontal.lengthSqr() < 0.001D) {
            horizontal = new Vec3(0.0D, 0.0D, 1.0D);
        }
        Vec3 forward = horizontal.normalize();
        Vec3 side = new Vec3(-forward.z, 0.0D, forward.x);
        double lane = (index % 2 == 0 ? 1.0D : -1.0D) * sideDistance;
        return forward.scale(-forwardDistance).add(side.scale(lane));
    }

    private static boolean hasSkyAccess(ServerLevel level, Vec3 impact) {
        return level.canSeeSky(BlockPos.containing(impact.x, impact.y + 1.0D, impact.z));
    }

    private static int firstSolidAbove(ServerLevel level, double x, double z, int startY) {
        int minY = level.getMinY();
        int maxY = Math.min(level.getMaxY() - 1, startY + UNDERGROUND_SCAN_HEIGHT);
        BlockPos.MutableBlockPos cursor = BlockPos.containing(x, Math.max(minY, startY), z).mutable();
        for (int y = cursor.getY(); y <= maxY; y++) {
            cursor.setY(y);
            if (isSolid(level, cursor)) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    private static double clampY(ServerLevel level, double y) {
        return Math.max(level.getMinY() + 1.0D, Math.min(level.getMaxY() - 2.0D, y));
    }

    private static void renderCast(ServerLevel level, Player player, Vec3 impact, double radius) {
        Vec3 origin = StaffSpellWindup.currentOrMagicCirclePose(player).center();
        SkillVisualEffects.play(level, SkillVisualEffects.METEOR_CAST,
                origin,
                impact.add(0.0D, 0.5D, 0.0D),
                radius,
                1.0F,
                0);
    }

    private static void renderWarning(ServerLevel level, Vec3 center, double radius) {
        SkillVisualEffects.play(level, SkillVisualEffects.METEOR_WARNING, center, radius);
    }

    private static void renderUndergroundRift(ServerLevel level, Vec3 center) {
        SkillVisualEffects.play(level, SkillVisualEffects.METEOR_RIFT, center, 1.0D);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.38F, 1.35F);
    }

    private static void renderMeteorEntry(ServerLevel level, Vec3 start, Vec3 velocity, int skillLevel) {
        SkillVisualEffects.play(level, SkillVisualEffects.METEOR_ENTRY, start, velocity, skillLevel, 1.0F, 0);
    }

    private static int flatDamage(int level) {
        return 24 + level * 13;
    }

    private static int meteorCount(int level) {
        return Math.min(3, 1 + level / 4);
    }

    private static double radius(int level) {
        return 2.8D + level * 0.12D;
    }

    private static int burnSeconds(int level) {
        return 2 + level / 4;
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
