package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.equipment.ClassStarterEquipment;
import com.yichede.yichederrpg.job.ClassQuestManager;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SelectClassInstructorActionPacket(String instructorClassId, String action) implements CustomPacketPayload {
    public static final String ACTION_TASK = "task";
    public static final String ACTION_SHOP = "shop";
    public static final String ACTION_GUIDE = "guide";
    public static final String ACTION_SUPPLY_PREFIX = "supply_";
    public static final Type<SelectClassInstructorActionPacket> TYPE =
            new Type<>(ModNetworking.id("select_class_instructor_action"));

    public static final StreamCodec<ByteBuf, SelectClassInstructorActionPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SelectClassInstructorActionPacket::instructorClassId,
            ByteBufCodecs.STRING_UTF8, SelectClassInstructorActionPacket::action,
            SelectClassInstructorActionPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SelectClassInstructorActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }

            if (!ClassQuestManager.isNearSkillInstructor(player)) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_page_shop_too_far"), true);
                return;
            }

            switch (packet.action()) {
                case ACTION_TASK -> handleTask(player);
                case ACTION_SHOP -> openShop(player);
                case ACTION_GUIDE -> showGuide(player);
                default -> {
                    if (packet.action() != null && packet.action().startsWith(ACTION_SUPPLY_PREFIX)) {
                        grantSupply(player, packet.action().substring(ACTION_SUPPLY_PREFIX.length()));
                    } else {
                        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                                "message.yichederrpg.class_instructor_option_invalid"), true);
                    }
                }
            }
        });
    }

    private static void handleTask(ServerPlayer player) {
        if (!ClassQuestManager.handleInstructorInteract(player, ClassQuestManager.SKILL_INSTRUCTOR_NPC_TYPE)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                    "message.yichederrpg.class_instructor_no_task"
            ), true);
        }
    }

    private static void openShop(ServerPlayer player) {
        RpgNetworkBridge.sendToPlayer(player, new OpenSkillPageExchangePacket(ClassQuestManager.SKILL_INSTRUCTOR_NPC_TYPE));
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                "message.yichederrpg.class_instructor_shop_opened"
        ), true);
    }

    private static void showGuide(ServerPlayer player) {
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_instructor_guide.1"), false);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_instructor_guide.2"), false);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_instructor_guide.3"), false);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_instructor_guide.4"), false);
    }

    private static void grantSupply(ServerPlayer player, String flowId) {
        ClassStarterEquipment.StarterFlow flow = ClassStarterEquipment.StarterFlow.fromId(flowId);
        if (flow == null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                    "message.yichederrpg.class_starter_equipment_flow_failed"
            ), true);
            return;
        }
        ClassQuestManager.claimCurrentStageStarterEquipment(player, flow);
    }
}
