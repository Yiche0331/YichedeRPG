package com.yichede.yichederrpg.dungeon.client;

import com.yichede.yichederrpg.network.packet.dungeon.OpenDungeonSelectorPacket;
import net.minecraft.client.Minecraft;

public class DungeonClientHandlers {
    public static void handleOpenSelector(OpenDungeonSelectorPacket payload) {
        com.yichede.yichederrpg.client.RpgClientBridge.setScreen(new DungeonSelectorScreen());
    }
}
