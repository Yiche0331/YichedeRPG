package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.entity.BindingTrapEntity;
import com.yichede.yichederrpg.skill.ActiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class BindingTrapSkill extends ActiveSkill {
    public BindingTrapSkill() {
        super(
                Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "binding_trap"),
                Component.translatable("skill.yichederrpg.binding_trap"),
                Rarity.RARE,
                10,
                190,
                0,
                24.0F
        );
    }

    @Override
    public int getManaCost(int level) {
        return 0;
    }

    @Override
    public int getStaminaCost(int level) {
        return 22 + level * 2;
    }

    @Override
    public int getCooldown(int level) {
        return Math.max(120, 200 - level * 8);
    }

    @Override
    public Component getDescription(int level) {
        return Component.translatable(
                "skill_desc.yichederrpg.binding_trap",
                HunterSkillHelper.format(radius(level)),
                HunterSkillHelper.format(durationTicks(level) / 20.0D),
                HunterSkillHelper.format(getCooldown(level) / 20.0D)
        );
    }

    @Override
    public boolean canCast(Player player, int level) {
        return HunterSkillHelper.hasUsableRangedWeapon(player);
    }

    @Override
    public SkillCastResult cast(Player player, int level) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return SkillCastResult.success();
        }

        Vec3 center = findPlacement(player);
        if (center == null) {
            return SkillCastResult.fail(SkillCastResult.FailReason.OUT_OF_RANGE);
        }

        double radius = radius(level);
        int runeLevel = SkillRuneHooks.variantLevel(player, getStringId());
        BindingTrapEntity.spawn(serverLevel, center, player, level, radius, durationTicks(level), lifetimeTicks(level));
        if (runeLevel > 0) {
            Vec3 forward = HunterSkillHelper.horizontalLook(player);
            Vec3 side = new Vec3(-forward.z, 0.0D, forward.x);
            double offset = 0.9D + runeLevel * 0.18D;
            BindingTrapEntity.spawn(serverLevel, center.add(side.scale(offset)).add(forward.scale(0.35D)), player,
                    level, radius * 0.72D, durationTicks(level) + runeLevel * 8, lifetimeTicks(level));
            if (runeLevel >= 2) {
                BindingTrapEntity.spawn(serverLevel, center.add(side.scale(-offset)).add(forward.scale(0.35D)), player,
                        level, radius * 0.72D, durationTicks(level) + runeLevel * 8, lifetimeTicks(level));
            }
        }

        SkillVisualEffects.play(serverLevel, SkillVisualEffects.HUNTER_BINDING_TRAP, center.add(0.0D, 0.12D, 0.0D),
                Math.max(0.85D, radius * 0.3D + Math.max(0, runeLevel) * 0.08D), 0.65F, 0);
        serverLevel.playSound(null, center.x, center.y, center.z,
                SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.PLAYERS, 0.65F, 1.25F);
        return SkillCastResult.success();
    }

    private static Vec3 findPlacement(Player player) {
        Level level = player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(24.0D));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }

        BlockPos floor = hit.getDirection() == Direction.UP
                ? hit.getBlockPos()
                : findFloorBelow(level, hit.getLocation());
        if (floor == null) {
            return null;
        }

        return new Vec3(hit.getLocation().x, floor.getY() + 1.025D, hit.getLocation().z);
    }

    private static BlockPos findFloorBelow(Level level, Vec3 hitLocation) {
        BlockPos start = BlockPos.containing(hitLocation.x, hitLocation.y, hitLocation.z);
        for (int i = 0; i <= 4; i++) {
            BlockPos floor = start.below(i);
            BlockState floorState = level.getBlockState(floor);
            if (!floorState.isFaceSturdy(level, floor, Direction.UP)) {
                continue;
            }
            BlockPos space = floor.above();
            if (level.getBlockState(space).getCollisionShape(level, space).isEmpty()) {
                return floor;
            }
        }
        return null;
    }

    private static double radius(int level) {
        return 3.0D + level * 0.15D;
    }

    private static int durationTicks(int level) {
        return 50 + level * 5;
    }

    private static int lifetimeTicks(int level) {
        return 220 + level * 10;
    }
}
