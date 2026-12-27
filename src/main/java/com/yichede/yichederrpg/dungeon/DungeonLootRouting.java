package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.dimension.ModDimensions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

import java.util.Collection;
import java.util.UUID;
import java.util.function.Function;

/** Route completed drop rolls only. A full inbox leaves the real drops and mining XP intact. */
final class DungeonLootRouting {
    private DungeonLootRouting() {}

    static boolean store(ServerLevel level, UUID owner, Collection<ItemEntity> drops) {
        return store(DungeonLootSavedData.get(level), owner, drops, ItemEntity::getItem);
    }

    static <T> boolean store(DungeonLootSavedData loot, UUID owner, Collection<T> drops, Function<T, ItemStack> extract) {
        if (loot.isFull(owner)) return false;
        for (T item : drops) {
            ItemStack stack = extract.apply(item);
            if (!stack.isEmpty()) loot.addLoot(owner, stack);
        }
        drops.clear();
        return true;
    }

    static void redirect(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player || event.getDrops().isEmpty()
                || !(entity.level() instanceof ServerLevel level) || !ModDimensions.isDungeon(level)) return;
        ServerPlayer owner = resolveOwner(event, entity, level);
        if (owner != null) store(level, owner.getUUID(), event.getDrops());
    }

    private static ServerPlayer resolveOwner(LivingDropsEvent event, LivingEntity entity, ServerLevel level) {
        if (event.getSource().getEntity() instanceof ServerPlayer sourcePlayer) return sourcePlayer;
        if (entity.getLastHurtByMob() instanceof ServerPlayer lastHurtByPlayer) return lastHurtByPlayer;
        if (entity.getKillCredit() instanceof ServerPlayer killCredit) return killCredit;

        var entityInstance = DungeonManager.findInstanceAt(level, entity.blockPosition()).orElse(null);
        ServerPlayer nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (ServerPlayer player : level.players()) {
            if (entityInstance != null) {
                var playerInstance = DungeonManager.findInstanceAt(level, player.blockPosition()).orElse(null);
                if (playerInstance == null || !playerInstance.uuid().equals(entityInstance.uuid())) continue;
            }
            double distance = player.distanceToSqr(entity);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = player;
            }
        }
        return nearest;
    }
}
