package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.blockentity.SpiritTalismanAltarBlockEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class SpellTargeting {

    private SpellTargeting() {
    }

    public static SpellHit findLookHit(Player player, double range) {
        Level level = player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 view = player.getViewVector(1.0F);
        Vec3 end = eye.add(view.scale(range));

        BlockHitResult blockHit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 limit = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getLocation() : end;
        double maxDistance = eye.distanceToSqr(limit);

        Entity blockTarget = talismanTargetFromBlockHit(level, blockHit);
        if (blockTarget != null) {
            return new SpellHit(blockHit.getLocation(), blockTarget);
        }

        EntityHitResult entityHit = findEntityHit(player, eye, end, view, maxDistance);
        if (entityHit != null) {
            return new SpellHit(entityHit.getLocation(), entityHit.getEntity());
        }
        return new SpellHit(limit, null);
    }

    public static boolean isValidTarget(LivingEntity entity, Player caster) {
        if (entity instanceof ArmorStand && SpiritTalismanAltarBlockEntity.isImprintTarget(entity)) {
            return entity.isAlive() && entity != caster;
        }
        return entity.isAlive()
                && entity != caster
                && !(entity instanceof ArmorStand)
                && !(entity instanceof AbstractVillager);
    }

    private static Entity talismanTargetFromBlockHit(Level level, BlockHitResult blockHit) {
        if (blockHit.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        if (level.getBlockEntity(blockHit.getBlockPos()) instanceof SpiritTalismanAltarBlockEntity altar) {
            return altar.getImprintTargetEntity();
        }
        return null;
    }

    private static EntityHitResult findEntityHit(Player player, Vec3 eye, Vec3 end, Vec3 view, double maxDistance) {
        AABB searchBox = player.getBoundingBox().expandTowards(view.scale(eye.distanceTo(end))).inflate(1.0D);
        Entity bestEntity = null;
        Vec3 bestLocation = null;
        double bestDistance = maxDistance;

        for (Entity entity : player.level().getEntities(player, searchBox,
                entity -> entity.isPickable() || SpellEntityHelper.isEndCrystal(entity))) {
            if (entity instanceof EnderDragonPart part) {
                if (!isValidTarget(part.parentMob, player)) {
                    continue;
                }
            } else if (entity instanceof LivingEntity living) {
                if (!isValidTarget(living, player)) {
                    continue;
                }
            } else if (!SpellEntityHelper.isEndCrystal(entity)) {
                continue;
            }

            AABB box = entity.getBoundingBox().inflate(0.35D);
            Vec3 hit = box.clip(eye, end).orElse(null);
            if (box.contains(eye)) {
                hit = eye;
            }
            if (hit == null) {
                continue;
            }

            double distance = eye.distanceToSqr(hit);
            if (distance < bestDistance) {
                bestDistance = distance;
                bestEntity = entity;
                bestLocation = hit;
            }
        }

        return bestEntity == null ? null : new EntityHitResult(bestEntity, bestLocation);
    }

    public record SpellHit(Vec3 location, Entity entity) {
        public LivingEntity target() {
            if (entity instanceof EnderDragonPart part) {
                return part.parentMob;
            }
            return entity instanceof LivingEntity living ? living : null;
        }
    }
}
