package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.dimension.HubIslandGenerator;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.loot.LootFilterManager;
import com.yichede.yichederrpg.menu.LootChestMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public class LootChestInteractionHandler {

    @SubscribeEvent
    public static void onLootBarrelInteract(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        ServerLevel level = (ServerLevel) event.getLevel();
        BlockPos pos = event.getPos();
        if (ModDimensions.isRPGHub(level) && level.getBlockState(pos).is(Blocks.DYED_SHULKER_BOX.pick(DyeColor.BROWN)) && isLootBarrel(pos)) {
            event.setCanceled(true);
            openLootGui(player, level);
            return;
        }

        if (ModDimensions.isRPGHub(level) && level.getBlockState(pos).is(Blocks.CAULDRON) && isTrashCan(pos)) {
            event.setCanceled(true);
            openTrashCanGui(player);
        }
    }

    @SubscribeEvent
    public static void onProtectedLootBlockBreak(net.neoforged.neoforge.event.level.block.BreakBlockEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !ModDimensions.isRPGHub(level)) {
            return;
        }

        BlockPos pos = event.getPos();
        if (isLootBarrel(pos) || isLootSign(pos) || isTrashCan(pos) || isTrashCanSign(pos)) {
            event.setCanceled(true);
            if (event.getPlayer() instanceof ServerPlayer player) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.loot_chest_protected"), true);
            }
        }
    }

    private static boolean isLootBarrel(BlockPos pos) {
        return pos.equals(HubIslandGenerator.getLootBarrelPos());
    }

    private static boolean isLootSign(BlockPos pos) {
        return pos.equals(HubIslandGenerator.getLootSignPos());
    }

    private static boolean isTrashCan(BlockPos pos) {
        return pos.equals(HubIslandGenerator.getTrashCanPos());
    }

    private static boolean isTrashCanSign(BlockPos pos) {
        return pos.equals(HubIslandGenerator.getTrashCanSignPos());
    }

    private static void openTrashCanGui(ServerPlayer player) {
        TrashCanContainer container = new TrashCanContainer();
        player.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> ChestMenu.threeRows(id, inv, container),
                Component.translatable("container.yichederrpg.trash_can")
        ));
    }

    public static void openLootGui(ServerPlayer player, ServerLevel level) {
        DungeonLootSavedData lootData = DungeonLootSavedData.get(level);
        lootData.claimExperience(player);
        List<ItemStack> items = lootData.getLoot(player.getUUID());

        if (items.isEmpty()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.loot_chest_empty"), true);
            return;
        }

        PersistedLootContainer container = new PersistedLootContainer(lootData, player);

        player.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> new LootChestMenu(id, inv, container),
                Component.translatable("container.yichederrpg.loot_chest")
        ));
    }

    private static final class PersistedLootContainer extends SimpleContainer implements LootChestMenu.PagedLootContainer {
        private final DungeonLootSavedData lootData;
        private final ServerPlayer player;
        private boolean loading = true;
        private boolean pageDirty;
        private int currentPage = 0;
        private List<ItemStack> snapshot = new ArrayList<>();

        private PersistedLootContainer(DungeonLootSavedData lootData, ServerPlayer player) {
            super(DungeonLootSavedData.PAGE_SIZE);
            this.lootData = lootData;
            this.player = player;
            loadPage();
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return false;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (!loading && lootData != null && snapshot != null) {
                pageDirty = true;
                commitCurrentPage();
            }
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            super.setItem(slot, stack);
            if (!loading) {
                pageDirty = true;
            }
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack removed = super.removeItem(slot, amount);
            if (!loading && !removed.isEmpty()) {
                pageDirty = true;
            }
            return removed;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            ItemStack removed = super.removeItemNoUpdate(slot);
            if (!loading && !removed.isEmpty()) {
                pageDirty = true;
            }
            return removed;
        }

        @Override
        public void clearContent() {
            super.clearContent();
        }

        public void stopOpen(ContainerUser containerUser) {
            commitCurrentPage();
            super.stopOpen(containerUser);
        }

        @Override
        public int getCurrentPage() {
            return currentPage;
        }

        @Override
        public int getTotalPages() {
            return lootData.getTotalPages(player.getUUID());
        }

        @Override
        public void changePage(int delta) {
            commitCurrentPage();
            currentPage = Math.max(0, Math.min(getTotalPages() - 1, currentPage + delta));
            loadPage();
        }

        @Override
        public void claimAll(ServerPlayer player) {
            commitCurrentPage();
            List<ItemStack> remaining = new ArrayList<>();
            int filteredCount = 0;
            for (ItemStack stack : lootData.getLoot(player.getUUID())) {
                if (!LootFilterManager.shouldKeepForPlayer(player, stack)) {
                    remaining.add(stack.copy());
                    filteredCount += stack.getCount();
                    continue;
                }
                ItemStack copy = stack.copy();
                player.getInventory().add(copy);
                if (!copy.isEmpty()) {
                    remaining.add(copy.copy());
                }
            }
            lootData.replaceLoot(player.getUUID(), remaining);
            player.getInventory().setChanged();
            if (filteredCount > 0) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                        "message.yichederrpg.loot_filter.loot_chest_skipped",
                        filteredCount
                ), true);
            }
            currentPage = 0;
            loadPage();
        }

        private void loadPage() {
            loading = true;
            for (int i = 0; i < getContainerSize(); i++) {
                super.setItem(i, ItemStack.EMPTY);
            }

            List<ItemStack> items = lootData.getLoot(player.getUUID());
            currentPage = Math.max(0, Math.min(getTotalPages() - 1, currentPage));
            int start = currentPage * DungeonLootSavedData.PAGE_SIZE;
            int end = Math.min(start + DungeonLootSavedData.PAGE_SIZE, items.size());
            for (int i = start; i < end; i++) {
                super.setItem(i - start, items.get(i).copy());
            }
            loading = false;
            pageDirty = false;
            snapshot = new ArrayList<>();
            for (int i = 0; i < getContainerSize(); i++) if (!getItem(i).isEmpty()) snapshot.add(getItem(i).copy());
        }

        private void commitCurrentPage() {
            if (loading || !pageDirty) {
                return;
            }
            List<ItemStack> pageItems = new ArrayList<>();
            for (int i = 0; i < getContainerSize(); i++) {
                ItemStack stack = getItem(i);
                if (!stack.isEmpty()) {
                    pageItems.add(stack.copy());
                }
            }
            lootData.withdrawPage(player.getUUID(), snapshot, pageItems);
            snapshot = pageItems.stream().map(ItemStack::copy).toList();
            currentPage = Math.max(0, Math.min(getTotalPages() - 1, currentPage));
            pageDirty = false;
        }
    }

    private static final class TrashCanContainer extends SimpleContainer {
        private TrashCanContainer() {
            super(27);
        }

        public void stopOpen(ContainerUser containerUser) {
            super.stopOpen(containerUser);
            clearContent();
        }
    }
}
