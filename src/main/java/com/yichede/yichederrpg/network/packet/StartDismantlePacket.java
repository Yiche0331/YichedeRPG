package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.menu.DismantleMasterMenu;
import com.yichede.yichederrpg.menu.DismantleReward;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.util.PlayerRewardDelivery;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record StartDismantlePacket() implements CustomPacketPayload {

    public static final Type<StartDismantlePacket> TYPE = new Type<>(ModNetworking.id("start_dismantle"));

    public static final StreamCodec<FriendlyByteBuf, StartDismantlePacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public StartDismantlePacket decode(FriendlyByteBuf buf) {
            return new StartDismantlePacket();
        }

        @Override
        public void encode(FriendlyByteBuf buf, StartDismantlePacket packet) {
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(StartDismantlePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!(player.containerMenu instanceof DismantleMasterMenu menu)) {
                return;
            }

            List<ItemStack> equipmentStacks = new ArrayList<>();
            for (int slot = 0; slot < DismantleMasterMenu.SLOT_COUNT; slot++) {
                ItemStack equipment = menu.getDismantleStack(slot);
                if (DismantleMasterMenu.isValidDismantleTarget(equipment)) {
                    equipmentStacks.add(menu.removeDismantleStack(slot));
                }
            }

            if (equipmentStacks.isEmpty()) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dismantle_invalid"), true);
                return;
            }

            int successCount = 0;
            int failureCount = 0;
            for (ItemStack equipment : equipmentStacks) {
                DismantleReward reward = DismantleReward.preview(equipment);
                if (player.getRandom().nextDouble() < reward.failureChance()) {
                    failureCount++;
                    continue;
                }

                successCount++;
                reward.guaranteedRewards().forEach(stack -> PlayerRewardDelivery.giveOrDrop(player, stack));
                for (DismantleReward.ChanceReward chanceReward : reward.chanceRewards()) {
                    if (player.getRandom().nextDouble() < chanceReward.chance()) {
                        PlayerRewardDelivery.giveOrDrop(player, chanceReward.stack());
                    }
                }
            }

            menu.broadcastChanges();
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                    "message.yichederrpg.dismantle_batch_result",
                    successCount,
                    failureCount
            ), true);
        });
    }

}
