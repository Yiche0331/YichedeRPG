package com.yichede.yichederrpg.chaos;

import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.network.packet.SyncChaosDaoFruitMarkerPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@SuppressWarnings({"null", "MissingNullability"})
public class ChaosDaoFruitDropHighlighter {
    private static final String HIGHLIGHT_TAG = "yichederrpg:chaos_dao_fruit_drop_highlight";
    private static final String LANDED_TAG = "yichederrpg:chaos_dao_fruit_drop_landed";

    public static void dropMarkedFruit(ServerLevel level, BlockPos pos) {
        ItemStack stack = new ItemStack(ModItems.CHAOS_DAO_FRUIT.get());
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.2D, pos.getZ() + 0.5D, stack);
        item.setDefaultPickUpDelay();
        item.getPersistentData().putBoolean(HIGHLIGHT_TAG, true);
        level.addFreshEntity(item);
    }

    @SubscribeEvent
    public void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof ItemEntity item) || !(item.level() instanceof ServerLevel level)) {
            return;
        }

        CompoundTag tag = item.getPersistentData();
        if (!tag.getBooleanOr(HIGHLIGHT_TAG, false)) {
            return;
        }
        if (!item.getItem().is(ModItems.CHAOS_DAO_FRUIT.get())) {
            if (tag.getBooleanOr(LANDED_TAG, false)) {
                broadcastMarker(level, item, false);
            }
            tag.remove(HIGHLIGHT_TAG);
            tag.remove(LANDED_TAG);
            return;
        }

        if (!tag.getBooleanOr(LANDED_TAG, false)) {
            if (!hasSettled(item)) {
                return;
            }
            tag.putBoolean(LANDED_TAG, true);
            announceLanding(level, item.blockPosition());
            level.playSound(null, item.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.45F, 1.55F);
            broadcastMarker(level, item, true);
        }
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer
                && event.getTarget() instanceof ItemEntity item
                && isMarkedLandedFruit(item)) {
            RpgNetworkBridge.sendToPlayer(viewer, SyncChaosDaoFruitMarkerPacket.active(item));
        }
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncExistingMarkers(player);
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncExistingMarkers(player);
        }
    }

    @SubscribeEvent
    public void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level
                && event.getEntity() instanceof ItemEntity item
                && isMarkedLandedDrop(item)) {
            broadcastMarker(level, item, false);
        }
    }

    private static boolean hasSettled(ItemEntity item) {
        return item.onGround() || item.tickCount > 20 && item.getDeltaMovement().lengthSqr() < 0.0025D;
    }

    private static void announceLanding(ServerLevel level, BlockPos pos) {
        level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable(
                "message.yichederrpg.chaos_dao_fruit.dropped",
                level.dimension().identifier().toString(), pos.getX(), pos.getY(), pos.getZ()
        ).withStyle(ChatFormatting.RED), false);
    }

    private static boolean isMarkedLandedFruit(ItemEntity item) {
        return isMarkedLandedDrop(item)
                && item.getItem().is(ModItems.CHAOS_DAO_FRUIT.get());
    }

    private static boolean isMarkedLandedDrop(ItemEntity item) {
        CompoundTag tag = item.getPersistentData();
        return tag.getBooleanOr(HIGHLIGHT_TAG, false)
                && tag.getBooleanOr(LANDED_TAG, false);
    }

    private static void syncExistingMarkers(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof ItemEntity item && isMarkedLandedFruit(item)) {
                RpgNetworkBridge.sendToPlayer(player, SyncChaosDaoFruitMarkerPacket.active(item));
            }
        }
    }

    private static void broadcastMarker(ServerLevel level, ItemEntity item, boolean active) {
        SyncChaosDaoFruitMarkerPacket packet = active
                ? SyncChaosDaoFruitMarkerPacket.active(item)
                : SyncChaosDaoFruitMarkerPacket.inactive(item);
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            RpgNetworkBridge.sendToPlayer(player, packet);
        }
    }
}
