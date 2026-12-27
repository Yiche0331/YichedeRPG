package com.yichede.yichederrpg.network.packet;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.quest.IQuestAPI;
import com.yichede.yichederrpg.hubraid.HubRaidGuardRecruitmentManager;
import com.yichede.yichederrpg.hubraid.HubRaidRepairManager;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.network.packet.quest.OpenQuestBoardPacket;
import com.yichede.yichederrpg.network.packet.quest.SyncQuestsPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.quest.QuestModule;
import com.yichede.yichederrpg.quest.TutorialQuestManager;
import com.yichede.yichederrpg.registry.ModItems;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SelectQuestManagerActionPacket(String action) implements CustomPacketPayload {
    public static final String ACTION_DAILY = "daily";
    public static final String ACTION_HANDBOOK = "handbook";
    public static final String ACTION_HUB_REPAIR = "hub_repair";
    public static final String ACTION_HUB_GUARD_RECRUIT = "hub_guard_recruit";
    public static final Type<SelectQuestManagerActionPacket> TYPE =
            new Type<>(ModNetworking.id("select_quest_manager_action"));

    public static final StreamCodec<ByteBuf, SelectQuestManagerActionPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, SelectQuestManagerActionPacket::action,
            SelectQuestManagerActionPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SelectQuestManagerActionPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!isNearQuestManager(player)) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.quest_manager_too_far"), true);
                return;
            }

            switch (packet.action()) {
                case ACTION_DAILY -> openDailyQuests(player);
                case ACTION_HANDBOOK -> giveAdventureHandbook(player);
                case ACTION_HUB_REPAIR -> HubRaidRepairManager.openScreen(player);
                case ACTION_HUB_GUARD_RECRUIT -> HubRaidGuardRecruitmentManager.openScreen(player);
                default -> com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                        "message.yichederrpg.quest_manager_option_invalid"), true);
            }
        });
    }

    private static void openDailyQuests(ServerPlayer player) {
        IQuestAPI api = YiCheDeRPG.getInstance().getModuleManager()
                .getModule("quests")
                .map(module -> ((QuestModule) module).getAPI())
                .orElse(RPGSystemAPI.getQuestAPI().orElse(null));

        if (api == null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.quest_system_unavailable"), false);
            return;
        }

        api.getDailyQuests(player);
        SyncQuestsPacket.sync(player);
        RpgNetworkBridge.sendToPlayer(player, new OpenQuestBoardPacket());
        TutorialQuestManager.recordQuestBoard(player);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.npc_quest_master"), false);
    }

    private static void giveAdventureHandbook(ServerPlayer player) {
        if (hasAdventureHandbook(player)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                    "message.yichederrpg.adventure_handbook_already_owned"), true);
            return;
        }

        ItemStack handbook = new ItemStack(ModItems.ADVENTURE_HANDBOOK.get());
        if (!player.getInventory().add(handbook)) {
            player.drop(handbook, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                "message.yichederrpg.adventure_handbook_received"), false);
    }

    private static boolean hasAdventureHandbook(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.is(ModItems.ADVENTURE_HANDBOOK.get())) {
                return true;
            }
        }
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            if (player.getItemBySlot(slot).is(ModItems.ADVENTURE_HANDBOOK.get())) {
                return true;
            }
        }
        for (ItemStack stack : java.util.List.of(player.getOffhandItem())) {
            if (stack.is(ModItems.ADVENTURE_HANDBOOK.get())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isNearQuestManager(ServerPlayer player) {
        return !player.level().getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(8.0D),
                villager -> "quest_master".equals(villager.getPersistentData().getStringOr("yichederrpg:npc_type", ""))
        ).isEmpty();
    }
}
