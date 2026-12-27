package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.equipment.EquipmentProgression;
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

public record StartRefineTransferPacket() implements CustomPacketPayload {
    private static final double RETAIN_RATE = 0.60D;

    public static final Type<StartRefineTransferPacket> TYPE = new Type<>(ModNetworking.id("start_refine_transfer"));

    public static final StreamCodec<FriendlyByteBuf, StartRefineTransferPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public StartRefineTransferPacket decode(FriendlyByteBuf buf) {
            return new StartRefineTransferPacket();
        }

        @Override
        public void encode(FriendlyByteBuf buf, StartRefineTransferPacket packet) {
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(StartRefineTransferPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!(player.containerMenu instanceof RefineMasterMenu menu)) {
                return;
            }

            var apiOptional = RPGSystemAPI.getRefineAPI();
            if (apiOptional.isEmpty()) {
                return;
            }
            var api = apiOptional.get();
            ItemStack source = menu.getTransferSourceStack();
            ItemStack target = menu.getTransferTargetStack();
            ItemStack scroll = menu.getTransferScrollStack();

            if (source.isEmpty() || !api.canRefine(source)) {
                fail(menu, player, "message.yichederrpg.refine_transfer_missing_source", 0);
                return;
            }
            if (target.isEmpty() || !api.canRefine(target)) {
                fail(menu, player, "message.yichederrpg.refine_transfer_missing_target", 0);
                return;
            }
            if (isClassStarterReward(source) || isClassStarterReward(target)) {
                fail(menu, player, "message.yichederrpg.refine_transfer_class_starter_blocked", 0);
                return;
            }
            if (scroll.isEmpty() || !scroll.is(ModItems.REFINE_TRANSFER_SCROLL.get())) {
                fail(menu, player, "message.yichederrpg.refine_transfer_missing_scroll", 0);
                return;
            }

            int sourceLevel = api.getRefineLevel(source);
            int targetLevel = api.getRefineLevel(target);
            int transferredLevel = transferResultLevel(sourceLevel, api.getMaxRefineLevel());
            if (sourceLevel <= 0 || transferredLevel <= 0) {
                fail(menu, player, "message.yichederrpg.refine_transfer_source_too_low", sourceLevel);
                return;
            }
            if (targetLevel >= transferredLevel) {
                fail(menu, player, "message.yichederrpg.refine_transfer_target_not_lower", transferredLevel);
                return;
            }

            menu.consumeTransferScroll();
            api.setRefineLevel(source, 0);
            api.setRefineLevel(target, transferredLevel);
            menu.setLastResult(RefineMasterMenu.RESULT_SUCCESS, transferredLevel);
            menu.markTransferChanged();
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                    "message.yichederrpg.refine_transfer_success",
                    sourceLevel,
                    transferredLevel
            ), true);
            YiCheDeRPG.LOGGER.info("Player {} transferred refine +{} -> +{}",
                    player.getName().getString(), sourceLevel, transferredLevel);
        });
    }

    private static int transferResultLevel(int sourceLevel, int maxLevel) {
        return Math.max(0, Math.min(maxLevel, (int) Math.floor(sourceLevel * RETAIN_RATE)));
    }

    private static boolean isClassStarterReward(ItemStack stack) {
        String setId = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.SET_ID, "");
        return EquipmentProgression.isFirstJobStarterSetId(setId);
    }

    private static void fail(RefineMasterMenu menu, ServerPlayer player, String translationKey, int level) {
        menu.setLastResult(RefineMasterMenu.RESULT_FAILED, level);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(translationKey), true);
    }
}
