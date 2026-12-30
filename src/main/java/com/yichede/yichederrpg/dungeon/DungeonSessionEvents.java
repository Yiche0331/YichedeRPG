package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.registry.ModParticles;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import java.util.List;
import java.util.UUID;

public final class DungeonSessionEvents {
    @SubscribeEvent
    public static void untracked(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof EnderDragon dragon
                && event.getLevel() instanceof ServerLevel level && DragonBattle.nest(level))
            DragonBattle.untracked(dragon);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void joined(EntityJoinLevelEvent event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel level) || !ModDimensions.isDungeon(level)) return;
        Entity entity = event.getEntity();
        if (entity instanceof ServerPlayer) return;
        if (!DragonBattle.admit(level, entity)) { event.setCanceled(true); return; }
        Entity summoner = entity instanceof Projectile projectile ? projectile.getOwner()
                : entity instanceof net.minecraft.world.entity.OwnableEntity owned ? owned.getOwner() : null;
        UUID inherited = summoner == null ? null : DungeonSessions.owner(summoner);
        if (entity instanceof EnderDragon
                || entity instanceof net.minecraft.world.entity.boss.enderdragon.EndCrystal)
            inherited = DungeonSessions.owner(entity);
        var info = inherited == null ? DungeonManager.findInstanceAt(level, entity.blockPosition()).orElse(null)
                : DungeonSavedData.get(level).getInstances().get(inherited);
        if (info != null) {
            bind(entity, level, info);
            // Restoring an entity after chunk unload must restore its lightweight guardian registration too.
            if (entity instanceof Mob mob && RiftGuardianCombatRules.isRiftGuardian(mob))
                RiftGuardianTelegraphManager.registerGuardian(level, mob);
        }
    }
    public static void bind(Entity entity, ServerLevel level, DungeonSavedData.InstanceInfo info) {
        entity.getPersistentData().putString(DungeonSessions.INSTANCE_TAG, info.uuid().toString());
        if (!(entity instanceof Mob mob) || entity.getPersistentData().getBooleanOr("dungeon_scaled", false)) return;
        if (!com.yichede.yichederrpg.api.RPGSystemAPI.getMonsterAPI().map(api -> api.isRPGMonster(mob)).orElse(false)) return;
        var data = DungeonSessionData.get(level); var s = data.session(info.uuid()); if (s == null) return;
        entity.getPersistentData().putBoolean("dungeon_scaled", true);
        entity.getPersistentData().putInt("yichederrpg:boss_combatant_count", s.getIntOr("size", 1));
        if (!"end".equals(info.typeId()) && (com.yichede.yichederrpg.boss.BossEncounterRules.managed(mob)
                || mob.getPersistentData().getBooleanOr(DungeonSessions.MAIN_BOSS, false)
                || mob.getPersistentData().getBooleanOr(DungeonEventHandler.RIFT_GUARDIAN_TAG, false)
                || mob.getPersistentData().getBooleanOr(HerbRealmDungeon.GATEKEEPER_TAG, false))) {
            s.putString("boss", mob.getUUID().toString()); data.setDirty();
        }
        var attr = mob.getAttribute(Attributes.MAX_HEALTH);
        if (attr != null) {
            float ratio = mob.getHealth() / Math.max(1, mob.getMaxHealth());
            attr.setBaseValue(attr.getBaseValue() * DungeonRules.healthScale(s.getIntOr("size", 1), data.difficulty(info.uuid()).ordinal()));
            mob.setHealth(mob.getMaxHealth() * ratio);
        }
    }
    private static Entity damageSource(LivingIncomingDamageEvent event) {
        Entity source = event.getSource().getEntity();
        if (source == null && event.getSource().getDirectEntity() instanceof Projectile projectile) source = projectile.getOwner();
        return source;
    }

    // Reject invalid hits before skill and equipment handlers spend cooldowns or grant stacks.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void guardDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level) || !ModDimensions.isDungeon(level)) return;
        Entity source = damageSource(event);
        UUID victim = DungeonSessions.owner(event.getEntity()), attacker = source == null ? null : DungeonSessions.owner(source);
        var session = victim == null ? null : DungeonSessionData.get(level).session(victim);
        if (session != null && java.util.Set.of("PREPARING", "READY", "ENTERING").contains(session.getStringOr("state", ""))) { event.setCanceled(true); return; }
        if (session != null && session.getLongOr("retryAt", 0L) > System.currentTimeMillis()) { event.setCanceled(true); return; }
        if (source != null && !java.util.Objects.equals(victim, attacker)
                || event.getEntity() instanceof ServerPlayer p && DungeonSessions.waiting(p)
                || source instanceof ServerPlayer p && DungeonSessions.waiting(p)) event.setCanceled(true);
    }

    // Apply difficulty after normal modifiers but before the final world-boss equipment pass.
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void damage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !ModDimensions.isDungeon(player.level())
                || !(damageSource(event) instanceof Mob mob)) return;
        ServerLevel level = (ServerLevel) player.level();
        UUID attacker = DungeonSessions.owner(mob);
        if (attacker != null)
            event.setAmount((float) (event.getAmount() * DungeonRules.damageScale(DungeonSessionData.get(level).difficulty(attacker).ordinal())));
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void teleport(net.neoforged.neoforge.event.entity.EntityTeleportEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && !DungeonBoundary.allow(player, event.getTargetLevel(), event.getTargetX(), event.getTargetY(), event.getTargetZ())) {
            event.setCanceled(true);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player,
                    net.minecraft.network.chat.Component.translatable("message.yichederrpg.dungeon_boundary"), true);
        }
    }

    static boolean nestCrystal(ResourceKey<Level> dimension, ItemStack held) {
        return dimension.equals(ModDimensions.DUNGEON_END_LEVEL) && held.is(Items.END_CRYSTAL);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void interact(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getLevel() == player.level()
                && !DungeonBoundary.edit(player, event.getPos())) {
            event.setCanceled(true);
            return;
        }
        // EndCrystalItem shrinks the stack even if the unowned entity is rejected at join.
        // Stop prediction and server use on valid supports only, preserving other block interactions.
        if (!nestCrystal(event.getLevel().dimension(), event.getItemStack())) return;
        var support = event.getLevel().getBlockState(event.getPos());
        if (!support.is(Blocks.OBSIDIAN) && !support.is(Blocks.BEDROCK)) return;
        event.setCancellationResult(InteractionResult.FAIL);
        event.setCanceled(true);
        if (event.getLevel().isClientSide())
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(event.getEntity(),
                    net.minecraft.network.chat.Component.translatable("message.yichederrpg.dungeon_crystal_placement"), true);
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void breakBlock(net.neoforged.neoforge.event.level.block.BreakBlockEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && event.getLevel() == player.level()
                && (!DungeonBoundary.edit(player, event.getPos())
                    || event.getState().is(net.minecraft.world.level.block.Blocks.BARRIER)
                        && !DungeonBoundary.mayBreakBarrier(player)))
            event.setCanceled(true);
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void placeBlock(net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent event) {
        // Warship refits place blocks in their own shadow level. The ship checks their projected
        // world bounds; a shadow block's integer coordinates are not a dungeon destination.
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getLevel() != player.level()
                || !ModDimensions.isDungeon(player.level())) return;
        if (!DungeonBoundary.edit(player, event.getPos())
                || event instanceof net.neoforged.neoforge.event.level.BlockEvent.EntityMultiPlaceEvent multi
                && multi.getReplacedBlockSnapshots().stream().anyMatch(s -> !DungeonBoundary.edit(player, s.getPos())))
            event.setCanceled(true);
    }
    @SubscribeEvent
    public static void target(net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent event) {
        if (event.getEntity().level() instanceof ServerLevel level && ModDimensions.isDungeon(level) && event.getNewAboutToBeSetTarget() != null
                && (!java.util.Objects.equals(DungeonSessions.owner(event.getEntity()), DungeonSessions.owner(event.getNewAboutToBeSetTarget()))
                || event.getNewAboutToBeSetTarget() instanceof ServerPlayer p && DungeonSessions.waiting(p))) event.setCanceled(true);
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void pickup(net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent.Pre event) {
        if (event.getPlayer() instanceof ServerPlayer player && ModDimensions.isDungeon(player.level())) {
            UUID item = DungeonSessions.owner(event.getItemEntity()), member = DungeonSessions.owner(player);
            if (member == null || !member.equals(item) || DungeonSessions.waiting(player)) event.setCanPickup(net.minecraft.util.TriState.FALSE);
        }
    }
    /** Difficulty adds a dodgeable ground warning, not unavoidable party-size damage inflation. */
    public static void bossMechanic(ServerLevel level, DungeonSavedData.InstanceInfo info, CompoundTag s, List<ServerPlayer> players) {
        int difficulty = DungeonSessionData.get(level).difficulty(info.uuid()).ordinal();
        if (players.isEmpty()) return;
        Entity entity;
        try { entity = level.getEntity(UUID.fromString(s.getStringOr("boss", ""))); } catch (IllegalArgumentException ignored) { return; }
        if (!(entity instanceof Mob mob) || !mob.isAlive()) return;
        if (mob.getPersistentData().getBooleanOr(DungeonSessions.MAIN_BOSS, false) && DungeonTailBossMechanics.supported(info.typeId())) {
            DungeonTailBossMechanics.tick(level, info.typeId(), mob, s, players, difficulty);
            return;
        }
        if (difficulty == 0) return;
        long tick = level.getGameTime(), due = s.getLongOr("pulseDue", 0L);
        if (due == 0L && tick % (difficulty == 2 ? 100 : 160) < 20) {
            ServerPlayer target = players.stream().filter(p -> !DungeonSessions.waiting(p)).findFirst().orElse(null);
            if (target == null) return;
            s.putDouble("pulseX", target.getX()); s.putDouble("pulseY", target.getY()); s.putDouble("pulseZ", target.getZ());
            s.putLong("pulseDue", tick + 40); due = tick + 40;
        }
        if (due == 0L) return;
        double x = s.getDoubleOr("pulseX", 0), y = s.getDoubleOr("pulseY", 0), z = s.getDoubleOr("pulseZ", 0);
        for (int i = 0; i < 20; i++) {
            double a = i * Math.PI / 10;
            level.sendParticles(ModParticles.RPG_SPIRIT_VEIN.get(), x + Math.cos(a) * 3, y + .1, z + Math.sin(a) * 3, 1, 0, 0, 0, 0);
        }
        if (tick >= due) {
            for (ServerPlayer player : players) if (!DungeonSessions.waiting(player) && player.distanceToSqr(x, y, z) <= 9)
                RpgDamageBridge.hurt(player, RpgDamageBridge.mobAttack(mob), (float) Math.max(1,
                        (mob.getAttribute(Attributes.ATTACK_DAMAGE) == null ? com.yichede.yichederrpg.boss.BossBalance.attack(com.yichede.yichederrpg.boss.BossBalance.Profile.CAVE, info.targetLevel())
                                : mob.getAttributeValue(Attributes.ATTACK_DAMAGE)) * .65));
            s.remove("pulseDue");
        }
    }
}
