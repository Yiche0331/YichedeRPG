package com.yichede.yichederrpg.npc;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.job.ClassQuestManager;
import com.yichede.yichederrpg.menu.DismantleMasterMenu;
import com.yichede.yichederrpg.menu.RefineMasterMenu;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.network.packet.OpenClassInstructorOptionsPacket;
import com.yichede.yichederrpg.network.packet.OpenQuestManagerOptionsPacket;
import com.yichede.yichederrpg.network.packet.OpenSupplyManagerPacket;
import com.yichede.yichederrpg.network.packet.dungeon.OpenDungeonSelectorPacket;
import com.yichede.yichederrpg.network.packet.party.OpenPartyManagerPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.quest.QuestNpcMarkerManager;
import com.yichede.yichederrpg.quest.SpiritVeinMainQuestManager;
import com.yichede.yichederrpg.quest.TutorialQuestManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public class NPCInteractionHandler {

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getTarget() instanceof ArmorStand armorStand
                && (armorStand.getPersistentData().getBooleanOr("yichederrpg:guard_display", false)
                || QuestNpcMarkerManager.isQuestMarker(armorStand))) {
            event.setCanceled(true);
            return;
        }

        if (!(event.getTarget() instanceof Villager villager)) {
            return;
        }

        Player player = event.getEntity();
        String npcType = villager.getPersistentData().getStringOr("yichederrpg:npc_type", "");
        if (npcType.isEmpty()) {
            return;
        }

        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND || npcType.equals("guard")) {
            return;
        }
        switch (npcType) {
            case "quest_master" -> handleQuestMaster(player);
            case "forge_master" -> handleForgeMaster(player);
            case "dismantle_master" -> handleDismantleMaster(player);
            case "party_manager" -> handlePartyManager(player);
            case "nether_teleporter" -> handleDungeonManager(player);
            case "spirit_main_guide" -> handleSpiritMainGuide(player);
            case SupplyManagerAccess.NPC_TYPE -> handleSupplyManager(player);
            case "spirit_vein_warden" -> handleSpiritVeinWarden(player, villager);
            case ClassQuestManager.SKILL_INSTRUCTOR_NPC_TYPE -> handleSkillInstructor(player);
            default -> com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.npc_no_function", villager.getName()), false);
        }
    }

    private static void handleQuestMaster(Player player) {
        if (player.level().isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        RpgNetworkBridge.sendToPlayer(serverPlayer, new OpenQuestManagerOptionsPacket());
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.npc_quest_master"), false);
    }

    private static void handleForgeMaster(Player player) {
        if (player.level().isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        serverPlayer.openMenu(new SimpleMenuProvider(
                (id, inventory, containerPlayer) -> new RefineMasterMenu(id, inventory),
                Component.translatable("container.yichederrpg.refine_master")
        ));
        TutorialQuestManager.recordForgeMaster(serverPlayer);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.npc_refine_master"), false);
    }

    private static void handleDismantleMaster(Player player) {
        if (player.level().isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        serverPlayer.openMenu(new SimpleMenuProvider(
                (id, inventory, containerPlayer) -> new DismantleMasterMenu(id, inventory),
                Component.translatable("container.yichederrpg.dismantle_master")
        ));
        TutorialQuestManager.recordDismantleMaster(serverPlayer);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.npc_dismantle_master"), false);
    }

    private static void handlePartyManager(Player player) {
        if (player.level().isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        com.yichede.yichederrpg.party.PartyService.sync(serverPlayer);
        RpgNetworkBridge.sendToPlayer(serverPlayer, new OpenPartyManagerPacket());
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.npc_party_manager"), false);
    }

    private static void handleDungeonManager(Player player) {
        if (player.level().isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        RpgNetworkBridge.sendToPlayer(serverPlayer, new OpenDungeonSelectorPacket());
        TutorialQuestManager.recordDungeonManager(serverPlayer);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.npc_dungeon_manager"), false);
    }

    private static void handleSpiritMainGuide(Player player) {
        if (player.level().isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        SpiritVeinMainQuestManager.handleGuideInteract(serverPlayer);
    }

    private static void handleSupplyManager(Player player) {
        if (player.level().isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        RpgNetworkBridge.sendToPlayer(serverPlayer, new OpenSupplyManagerPacket());
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(
                player,
                Component.translatable("message.yichederrpg.npc_supply_manager"),
                false
        );
    }

    private static void handleSpiritVeinWarden(Player player, Villager villager) {
        if (player.level().isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        SpiritVeinMainQuestManager.handleWardenInteract(serverPlayer, villager);
    }

    private static void handleSkillInstructor(Player player) {
        if (player.level().isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        TutorialQuestManager.recordClassInstructor(serverPlayer);
        RpgNetworkBridge.sendToPlayer(serverPlayer, new OpenClassInstructorOptionsPacket(ClassQuestManager.SKILL_INSTRUCTOR_NPC_TYPE));
    }
}
