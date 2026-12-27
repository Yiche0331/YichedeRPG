package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.menu.RefineMasterMenu;
import com.yichede.yichederrpg.quest.TutorialQuestManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record OpenRefinePacket() implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<OpenRefinePacket> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "open_refine"));

    public static final StreamCodec<FriendlyByteBuf, OpenRefinePacket> STREAM_CODEC =
            StreamCodec.unit(new OpenRefinePacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenRefinePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer serverPlayer) {
                serverPlayer.openMenu(new SimpleMenuProvider(
                        (id, inventory, containerPlayer) -> new RefineMasterMenu(id, inventory),
                        Component.translatable("screen.yichederrpg.refine_master")
                ));
                TutorialQuestManager.recordForgeMaster(serverPlayer);
            }
        });
    }
}
