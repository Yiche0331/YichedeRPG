package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.network.ModNetworking;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.UUID;

public record SyncWeaponAttackVisualPacket(UUID playerId, int durationTicks, boolean playAnimation) implements CustomPacketPayload {
    public static final Type<SyncWeaponAttackVisualPacket> TYPE = new Type<>(ModNetworking.id("sync_weapon_attack_visual"));

    public static final StreamCodec<ByteBuf, SyncWeaponAttackVisualPacket> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, SyncWeaponAttackVisualPacket::playerId,
            ByteBufCodecs.VAR_INT, SyncWeaponAttackVisualPacket::durationTicks,
            ByteBufCodecs.BOOL, SyncWeaponAttackVisualPacket::playAnimation,
            SyncWeaponAttackVisualPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
