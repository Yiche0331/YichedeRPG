package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.dimension.ModDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import com.yichede.yichederrpg.platform.RpgBlockTags;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class DungeonMiningLootHandler {
    private DungeonMiningLootHandler() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDungeonMineralDrops(BlockDropsEvent event) {
        if (event.isCanceled()
                || !(event.getBreaker() instanceof ServerPlayer player)
                || player.isCreative()
                || player.isSpectator()
                || !isDungeonMineral(event.getState())
                || !isActiveDungeonMining(event.getLevel(), player, event.getPos())) {
            return;
        }

        DungeonLootSavedData loot = DungeonLootSavedData.get(event.getLevel());
        if (loot.isFull(player.getUUID())) return; // Leave the original world drops intact.
        for (ItemEntity itemEntity : event.getDrops()) {
            ItemStack stack = itemEntity.getItem();
            if (!stack.isEmpty()) {
                loot.addLoot(player.getUUID(), stack.copy());
            }
        }
        event.getDrops().clear();

        int experience = event.getDroppedExperience();
        if (experience > 0) {
            com.yichede.yichederrpg.experience.ExperienceBalance.grantExperienceAndGetActual(player, experience);
            event.setDroppedExperience(0);
        }
    }

    public static boolean redirectBonusDrop(ServerLevel level, ServerPlayer player, BlockPos sourcePos, ItemStack stack) {
        if (stack.isEmpty() || !isActiveDungeonMining(level, player, sourcePos)) {
            return false;
        }
        if (DungeonLootSavedData.get(level).isFull(player.getUUID())) return false;
        DungeonLootSavedData.get(level).addLoot(player.getUUID(), stack.copy());
        return true;
    }

    private static boolean isActiveDungeonMining(ServerLevel level, ServerPlayer player, BlockPos pos) {
        if (!ModDimensions.isDungeon(level)) {
            return false;
        }
        DungeonSavedData.InstanceInfo blockInstance = DungeonManager.findInstanceAt(level, pos).orElse(null);
        if (blockInstance == null) {
            return false;
        }
        return DungeonManager.findInstanceAt(level, player.blockPosition())
                .filter(playerInstance -> playerInstance.uuid().equals(blockInstance.uuid()))
                .isPresent();
    }

    private static boolean isDungeonMineral(BlockState state) {
        return RpgBlockTags.isOre(state)
                || state.is(RpgBlockTags.CLUSTERS)
                || state.is(Blocks.SULFUR)
                || state.is(Blocks.POTENT_SULFUR)
                || state.is(Blocks.SULFUR_SPIKE)
                || state.is(Blocks.CINNABAR)
                || state.is(Blocks.GILDED_BLACKSTONE)
                || state.is(Blocks.RAW_COPPER_BLOCK)
                || state.is(Blocks.RAW_IRON_BLOCK)
                || state.is(Blocks.RAW_GOLD_BLOCK);
    }
}
