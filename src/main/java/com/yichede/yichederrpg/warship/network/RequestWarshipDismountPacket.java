package com.yichede.yichederrpg.warship.network;

import com.yichede.yichederrpg.warship.SpiritWarshipEntity;
import com.yichede.yichederrpg.warship.WarshipWeaponMountEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RequestWarshipDismountPacket() implements CustomPacketPayload {
    public static final Type<RequestWarshipDismountPacket> TYPE =
            new Type<>(WarshipNetworking.id("request_warship_dismount"));
    public static final StreamCodec<ByteBuf, RequestWarshipDismountPacket> STREAM_CODEC =
            StreamCodec.unit(new RequestWarshipDismountPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RequestWarshipDismountPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player
                    && (player.getVehicle() instanceof SpiritWarshipEntity
                    || player.getVehicle() instanceof WarshipWeaponMountEntity)) {
                SpiritWarshipEntity ship = player.getVehicle() instanceof SpiritWarshipEntity direct ? direct
                        : ((WarshipWeaponMountEntity) player.getVehicle()).parentShip();
                var safe = ship == null ? java.util.Optional.<net.minecraft.world.phys.Vec3>empty()
                        : com.yichede.yichederrpg.warship.WarshipCrewRecovery.safeSpot(ship, ship.worldToLocal(player.position()), player);
                player.stopRiding();
                safe.ifPresent(pos -> {
                    player.teleportTo((net.minecraft.server.level.ServerLevel) ship.level(), pos.x, pos.y, pos.z,
                            java.util.Set.of(), player.getYRot(), player.getXRot(), false);
                    player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO); player.fallDistance = 0;
                });
            }
        });
    }
}
