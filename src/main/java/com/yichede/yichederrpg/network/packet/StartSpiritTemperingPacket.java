package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.equipment.SpiritTemperingAffixHelper;
import com.yichede.yichederrpg.menu.SpiritTemperingMenu;
import com.yichede.yichederrpg.network.ModNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record StartSpiritTemperingPacket(int containerId) implements CustomPacketPayload {
    public static final Type<StartSpiritTemperingPacket> TYPE = new Type<>(ModNetworking.id("start_spirit_tempering"));

    public static final StreamCodec<FriendlyByteBuf, StartSpiritTemperingPacket> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public StartSpiritTemperingPacket decode(FriendlyByteBuf buf) {
            return new StartSpiritTemperingPacket(buf.readVarInt());
        }

        @Override
        public void encode(FriendlyByteBuf buf, StartSpiritTemperingPacket packet) {
            buf.writeVarInt(packet.containerId());
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(StartSpiritTemperingPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!(player.containerMenu instanceof SpiritTemperingMenu menu)
                    || menu.containerId != packet.containerId() || !menu.stillValid(player)) {
                return;
            }
            var equipmentApi = RPGSystemAPI.getEquipmentAPI();
            if (equipmentApi.isEmpty()) {
                return;
            }

            SpiritTemperingAffixHelper.Result result = SpiritTemperingAffixHelper.temperWeapon(
                    equipmentApi.get(),
                    player,
                    menu.getWeaponStack(),
                    menu.getCostStack()
            );
            menu.markTemperingChanged();
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, result.message(), true);

            if (result.success() && player.level() instanceof ServerLevel serverLevel) {
                double x = player.getX();
                double y = player.getY() + 1.0D;
                double z = player.getZ();
                SpiritTemperingAffixHelper.playSuccessEffects(serverLevel, x, y, z);
                serverLevel.sendParticles(ParticleTypes.ENCHANT, x, y, z, 36, 0.45D, 0.35D, 0.45D, 0.16D);
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y + 0.1D, z, 18, 0.3D, 0.25D, 0.3D, 0.06D);
            }
        });
    }
}
