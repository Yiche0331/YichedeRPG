package com.yichede.yichederrpg.platform;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class RpgPayloadBridge {
    private RpgPayloadBridge() {
    }

    public static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String path) {
        return new CustomPacketPayload.Type<>(RpgPlatform.id(path));
    }
}
