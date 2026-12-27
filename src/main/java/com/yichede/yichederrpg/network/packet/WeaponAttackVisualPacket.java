package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record WeaponAttackVisualPacket(boolean active, boolean playAnimation) implements CustomPacketPayload {
    public static final int DURATION_TICKS = 200;
    public static final Type<WeaponAttackVisualPacket> TYPE = new Type<>(ModNetworking.id("weapon_attack_visual"));
    public static final StreamCodec<ByteBuf, WeaponAttackVisualPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL,
            WeaponAttackVisualPacket::active,
            ByteBufCodecs.BOOL,
            WeaponAttackVisualPacket::playAnimation,
            WeaponAttackVisualPacket::new
    );

    public WeaponAttackVisualPacket() {
        this(true, true);
    }

    public WeaponAttackVisualPacket(boolean active) {
        this(active, active);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(WeaponAttackVisualPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!packet.active()) {
                RpgNetworkBridge.sendToTrackingAndSelf(
                        player,
                        new SyncWeaponAttackVisualPacket(player.getUUID(), 0, false));
                return;
            }
            syncActive(player, packet.playAnimation());
        });
    }

    public static void syncActive(ServerPlayer player) {
        syncActive(player, true);
    }

    public static void refreshActive(ServerPlayer player) {
        syncActive(player, false);
    }

    public static void syncActive(ServerPlayer player, boolean playAnimation) {
        if (player == null) {
            return;
        }
        ItemStack weapon = EquippedWeaponHelper.getEquippedWeapon(player);
        if (weapon.isEmpty()) {
            return;
        }
        SyncVisibleWeaponPacket.syncTrackingAndSelf(player);
        RpgNetworkBridge.sendToTrackingAndSelf(
                player,
                new SyncWeaponAttackVisualPacket(player.getUUID(), DURATION_TICKS, playAnimation));
    }
}
