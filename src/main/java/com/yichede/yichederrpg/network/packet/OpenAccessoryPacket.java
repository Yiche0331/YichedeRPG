package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.AccessoryMenu;
import com.yichede.yichederrpg.quest.TutorialQuestManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OpenAccessoryPacket() implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<OpenAccessoryPacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "open_accessory"));

    public static final StreamCodec<FriendlyByteBuf, OpenAccessoryPacket> STREAM_CODEC =
            StreamCodec.unit(new OpenAccessoryPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenAccessoryPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer serverPlayer) {
                serverPlayer.openMenu(new SimpleMenuProvider(
                        (id, inv, p) -> AccessoryMenu.createServerMenu(id, inv, serverPlayer),
                        Component.translatable("container.yichederrpg.accessory")
                ));
                TutorialQuestManager.recordAccessoryOpened(serverPlayer);
            }
        });
    }
}
