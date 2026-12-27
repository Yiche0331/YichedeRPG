package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.refine.RefineResult;
import com.yichede.yichederrpg.api.refine.RefineStoneType;
import com.yichede.yichederrpg.item.HerbStorageItem;
import com.yichede.yichederrpg.item.PillFormulaStorageItem;
import com.yichede.yichederrpg.item.RefineStoneItem;
import com.yichede.yichederrpg.item.SpaceRingItem;
import com.yichede.yichederrpg.menu.RefineMasterMenu;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record StartRefinePacket() implements CustomPacketPayload {

    public static final Type<StartRefinePacket> TYPE = new Type<>(ModNetworking.id("start_refine"));

    public static final StreamCodec<FriendlyByteBuf, StartRefinePacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public StartRefinePacket decode(FriendlyByteBuf buf) {
            return new StartRefinePacket();
        }

        @Override
        public void encode(FriendlyByteBuf buf, StartRefinePacket packet) {
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(StartRefinePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }

            if (!(player.containerMenu instanceof RefineMasterMenu menu)) {
                return;
            }

            ItemStack equipment = menu.getEquipmentStack();
            if (isStorageRing(equipment)) {
                handleStorageRingUpgrade(player, menu, equipment);
                return;
            }

            var apiOptional = RPGSystemAPI.getRefineAPI();
            if (apiOptional.isEmpty()) {
                return;
            }

            var api = apiOptional.get();
            if (equipment.isEmpty() || !api.canRefine(equipment)) {
                menu.setLastResult(RefineMasterMenu.RESULT_FAILED, 0);
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.refine_missing"), true);
                return;
            }

            int currentLevel = api.getRefineLevel(equipment);
            int targetLevel = currentLevel + 1;
            if (targetLevel > api.getMaxRefineLevel()) {
                menu.setLastResult(RefineMasterMenu.RESULT_FAILED, currentLevel);
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.refine_max_level"), true);
                return;
            }

            RefineStoneType requiredType = RefineStoneType.getRequiredType(targetLevel);
            ItemStack stoneStack = findRequiredStone(player, requiredType);
            if (stoneStack.isEmpty()) {
                menu.setLastResult(RefineMasterMenu.RESULT_FAILED, currentLevel);
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.refine_missing_stone",
                        stoneName(requiredType)), true);
                return;
            }

            boolean useBlessing = api.isBlessingScroll(menu.getBlessingStack());
            boolean useProtection = api.isProtectionScroll(menu.getProtectionStack());
            boolean blessingCanApply = useBlessing && api.getSuccessRate(equipment, targetLevel) < 100.0;

            RefineResult result = api.refine(player, equipment, stoneStack, useBlessing, useProtection);
            stoneStack.shrink(1);
            player.getInventory().setChanged();

            if (result.success()) {
                menu.consumeScrolls(blessingCanApply, false);
                menu.setLastResult(RefineMasterMenu.RESULT_SUCCESS, result.newLevel());
            } else {
                if (result.resultType() == RefineResult.ResultType.BLESSED) {
                    menu.consumeScrolls(true, false);
                } else if (result.resultType() == RefineResult.ResultType.PROTECTED) {
                    menu.consumeScrolls(false, true);
                }
                menu.setLastResult(RefineMasterMenu.RESULT_FAILED, result.newLevel());
            }
            menu.markEquipmentChanged();

            Component message = result.success()
                    ? Component.translatable("refine.yichederrpg.success")
                    : Component.translatable("refine.yichederrpg.fail");
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, message, true);
            YiCheDeRPG.LOGGER.info("Player {} refined {}: {}", player.getName().getString(), result.resultType(), result.getLevelChange());
        });
    }

    private static void handleStorageRingUpgrade(ServerPlayer player, RefineMasterMenu menu, ItemStack ring) {
        boolean alchemyRing = ring.is(ModItems.ALCHEMY_STORAGE_RING.get());
        boolean spaceRing = ring.is(ModItems.SPACE_RING.get());
        String ringName = ring.getHoverName().getString();
        int tier = spaceRing ? SpaceRingItem.getTier(ring)
                : alchemyRing ? PillFormulaStorageItem.getTier(ring) : HerbStorageItem.getTier(ring);
        int maxTier = spaceRing ? SpaceRingItem.MAX_TIER
                : alchemyRing ? PillFormulaStorageItem.MAX_TIER : HerbStorageItem.MAX_TIER;
        if (tier >= maxTier) {
            menu.setLastResult(RefineMasterMenu.RESULT_FAILED, tier + 1);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal(ringName + "\u5df2\u9054\u6700\u9ad8\u968e\u3002"), true);
            return;
        }

        int cost = spaceRing ? SpaceRingItem.getUpgradeCostForNextTier(tier)
                : alchemyRing ? PillFormulaStorageItem.getUpgradeCostForNextTier(tier)
                : HerbStorageItem.getUpgradeCostForNextTier(tier);
        int owned = countSpaceStones(player);
        if (!player.getAbilities().instabuild && owned < cost) {
            menu.setLastResult(RefineMasterMenu.RESULT_FAILED, tier + 1);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("\u5347\u7d1a\u9700\u8981 " + cost
                    + " \u500b\u7a7a\u9593\u77f3\uff0c\u76ee\u524d\u53ea\u6709 " + owned + " \u500b\u3002"), true);
            return;
        }

        if (!player.getAbilities().instabuild) {
            consumeSpaceStones(player, cost);
            player.getInventory().setChanged();
        }

        int successRate = spaceRing ? SpaceRingItem.getUpgradeSuccessRateForNextTier(tier)
                : alchemyRing ? PillFormulaStorageItem.getUpgradeSuccessRateForNextTier(tier)
                : HerbStorageItem.getUpgradeSuccessRateForNextTier(tier);
        if (player.level().getRandom().nextInt(100) < successRate) {
            int nextTier = tier + 1;
            if (spaceRing) {
                RpgItemDataBridge.set(ring, ModDataComponents.SPACE_RING_TIER, nextTier);
            } else if (alchemyRing) {
                RpgItemDataBridge.set(ring, ModDataComponents.PILL_FORMULA_STORAGE_TIER, nextTier);
            } else {
                RpgItemDataBridge.set(ring, ModDataComponents.HERB_STORAGE_TIER, nextTier);
            }
            menu.setLastResult(RefineMasterMenu.RESULT_SUCCESS, nextTier + 1);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal(ringName + "\u5347\u7d1a\u6210\u529f\u3002"), true);
        } else {
            menu.setLastResult(RefineMasterMenu.RESULT_FAILED, tier + 1);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("\u5347\u7d1a\u5931\u6557\uff0c" + ringName + "\u7dad\u6301\u539f\u6a23\u3002"), true);
        }
        menu.markEquipmentChanged();
    }

    private static boolean isStorageRing(ItemStack stack) {
        return stack.is(ModItems.SPIRIT_HERB_RING.get())
                || stack.is(ModItems.ALCHEMY_STORAGE_RING.get())
                || stack.is(ModItems.SPACE_RING.get());
    }

    private static ItemStack findRequiredStone(ServerPlayer player, RefineStoneType requiredType) {
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.getItem() instanceof RefineStoneItem refineStone && refineStone.getType() == requiredType) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static int countSpaceStones(ServerPlayer player) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(ModItems.SPACE_STONE.get())) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static void consumeSpaceStones(ServerPlayer player, int amount) {
        int remaining = amount;
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.is(ModItems.SPACE_STONE.get())) {
                continue;
            }
            int taken = Math.min(remaining, stack.getCount());
            stack.shrink(taken);
            remaining -= taken;
        }
    }

    private static Component stoneName(RefineStoneType type) {
        return switch (type) {
            case NORMAL -> Component.translatable("item.yichederrpg.refine_stone_normal");
            case ADVANCED -> Component.translatable("item.yichederrpg.refine_stone_advanced");
            case PREMIUM -> Component.translatable("item.yichederrpg.refine_stone_premium");
            case LEGENDARY -> Component.translatable("item.yichederrpg.refine_stone_legendary");
        };
    }
}
