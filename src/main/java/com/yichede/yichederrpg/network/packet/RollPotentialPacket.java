package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.equipment.potential.PotentialCubeType;
import com.yichede.yichederrpg.equipment.potential.PotentialSystem;
import com.yichede.yichederrpg.menu.PotentialCubeMenu;
import com.yichede.yichederrpg.network.ModNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RollPotentialPacket() implements CustomPacketPayload {
    public static final Type<RollPotentialPacket> TYPE = new Type<>(ModNetworking.id("roll_potential"));

    public static final StreamCodec<FriendlyByteBuf, RollPotentialPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public RollPotentialPacket decode(FriendlyByteBuf buf) {
            return new RollPotentialPacket();
        }

        @Override
        public void encode(FriendlyByteBuf buf, RollPotentialPacket packet) {
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RollPotentialPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!(player.containerMenu instanceof PotentialCubeMenu menu)) {
                return;
            }
            ItemStack equipment = menu.getEquipmentStack();
            ItemStack cube = menu.getCubeStack();
            if (!PotentialSystem.isValidEquipment(equipment)) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.potential.invalid_equipment"), true);
                return;
            }
            PotentialCubeType cubeType = PotentialSystem.getCubeType(cube).orElse(null);
            if (cubeType == null) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.potential.invalid_cube"), true);
                return;
            }

            PotentialSystem.RollResult result = PotentialSystem.reroll(equipment, cubeType, player.getRandom());
            cube.shrink(1);
            menu.broadcastChanges();
            if (result.tierUp()) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                        "message.yichederrpg.potential.tier_up",
                        PotentialSystem.tierName(result.newTier())
                ), true);
            } else {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.potential.success"), true);
            }
        });
    }
}
