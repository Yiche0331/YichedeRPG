package com.yichede.yichederrpg.client;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.AccessoryContainer;
import com.yichede.yichederrpg.client.gui.PartyManagerScreen;
import com.yichede.yichederrpg.client.gui.screen.AdventureHandbookScreen;
import com.yichede.yichederrpg.client.gui.screen.ClassInstructorOptionsScreen;
import com.yichede.yichederrpg.client.gui.screen.HubServiceUnsealScreen;
import com.yichede.yichederrpg.client.gui.screen.HubGuardRecruitmentScreen;
import com.yichede.yichederrpg.client.gui.screen.HubRaidRepairScreen;
import com.yichede.yichederrpg.client.gui.screen.LootFilterScreen;
import com.yichede.yichederrpg.client.gui.screen.PsynergyTeleportScreen;
import com.yichede.yichederrpg.client.gui.screen.QuestBoardScreen;
import com.yichede.yichederrpg.client.gui.screen.QuestManagerOptionsScreen;
import com.yichede.yichederrpg.client.gui.screen.SkillForgetSelectionScreen;
import com.yichede.yichederrpg.client.gui.screen.SkillBookSelectionScreen;
import com.yichede.yichederrpg.client.gui.screen.SkillPageExchangeScreen;
import com.yichede.yichederrpg.client.gui.screen.SkillTreeScreen;
import com.yichede.yichederrpg.client.gui.screen.SpiritVeinRecordBookScreen;
import com.yichede.yichederrpg.client.gui.screen.SupplyManagerScreen;
import com.yichede.yichederrpg.client.playeranimation.RpgPlayerAnimationClientData;
import com.yichede.yichederrpg.chaos.client.ChaosDaoFruitBeamRenderer;
import com.yichede.yichederrpg.network.packet.OpenAdventureHandbookPacket;
import com.yichede.yichederrpg.network.packet.OpenClassQuestOfferPacket;
import com.yichede.yichederrpg.network.packet.OpenClassInstructorOptionsPacket;
import com.yichede.yichederrpg.network.packet.OpenHubServiceUnsealScreenPacket;
import com.yichede.yichederrpg.network.packet.OpenHubGuardRecruitmentScreenPacket;
import com.yichede.yichederrpg.network.packet.OpenHubRaidRepairScreenPacket;
import com.yichede.yichederrpg.network.packet.OpenLootFilterPacket;
import com.yichede.yichederrpg.network.packet.OpenPsynergyTeleportScreenPacket;
import com.yichede.yichederrpg.network.packet.OpenQuestManagerOptionsPacket;
import com.yichede.yichederrpg.network.packet.OpenSupplyManagerPacket;
import com.yichede.yichederrpg.network.packet.OpenSkillPageExchangePacket;
import com.yichede.yichederrpg.network.packet.OpenSpiritVeinRecordBookPacket;
import com.yichede.yichederrpg.network.packet.OpenSkillForgetSelectionPacket;
import com.yichede.yichederrpg.network.packet.OpenSkillBookSelectionPacket;
import com.yichede.yichederrpg.network.packet.SkillVisualEffectPacket;
import com.yichede.yichederrpg.network.packet.RpgEffectPacket;
import com.yichede.yichederrpg.network.packet.SyncAccessoryLightPacket;
import com.yichede.yichederrpg.network.packet.SyncAccessoriesPacket;
import com.yichede.yichederrpg.network.packet.SyncChaosDaoFruitMarkerPacket;
import com.yichede.yichederrpg.network.packet.SyncNestRiftMarkersPacket;
import com.yichede.yichederrpg.network.packet.SyncPlayerClassAuraPacket;
import com.yichede.yichederrpg.network.packet.SyncPlayerAnimationPacket;
import com.yichede.yichederrpg.network.packet.SyncSkillTreePacket;
import com.yichede.yichederrpg.network.packet.SyncElementWingFlightPacket;
import com.yichede.yichederrpg.network.packet.SyncSwordFlightPacket;
import com.yichede.yichederrpg.network.packet.SyncVisibleBowChargePacket;
import com.yichede.yichederrpg.network.packet.SyncVisibleWeaponPacket;
import com.yichede.yichederrpg.network.packet.SyncWeaponAttackVisualPacket;
import com.yichede.yichederrpg.playeranimation.RpgPlayerAnimationIds;
import com.yichede.yichederrpg.skill.SkillWeaponRequirementHelper;
import com.yichede.yichederrpg.network.packet.dungeon.OpenDungeonSelectorPacket;
import com.yichede.yichederrpg.network.packet.dungeon.SyncDungeonEventMarkersPacket;
import com.yichede.yichederrpg.network.packet.party.OpenPartyManagerPacket;
import com.yichede.yichederrpg.network.packet.quest.OpenQuestBoardPacket;
import com.yichede.yichederrpg.dungeon.client.DungeonClientHandlers;
import com.yichede.yichederrpg.dungeon.client.DungeonEventBeamRenderer;
import com.yichede.yichederrpg.nest.client.NestRiftBeamRenderer;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.skilltree.client.SkillTreeClientData;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public final class NetworkClientHandlers {
    private NetworkClientHandlers() {
    }

    public static void handleOpenPartyManager(OpenPartyManagerPacket payload) {
        PartyManagerScreen.open();
    }

    public static void handleOpenQuestBoard(OpenQuestBoardPacket payload) {
        RpgClientBridge.setScreen(new QuestBoardScreen());
    }

    public static void handleOpenQuestManagerOptions(OpenQuestManagerOptionsPacket payload) {
        RpgClientBridge.setScreen(new QuestManagerOptionsScreen());
    }

    public static void handleOpenSupplyManager(OpenSupplyManagerPacket payload) {
        RpgClientBridge.setScreen(new SupplyManagerScreen());
    }

    public static void handleOpenHubRaidRepairScreen(OpenHubRaidRepairScreenPacket payload) {
        RpgClientBridge.setScreen(new HubRaidRepairScreen(payload));
    }

    public static void handleOpenHubGuardRecruitmentScreen(OpenHubGuardRecruitmentScreenPacket payload) {
        RpgClientBridge.setScreen(new HubGuardRecruitmentScreen(payload));
    }

    public static void handleOpenHubServiceUnsealScreen(OpenHubServiceUnsealScreenPacket payload) {
        RpgClientBridge.setScreen(new HubServiceUnsealScreen(payload));
    }

    public static void handleOpenPsynergyTeleportScreen(OpenPsynergyTeleportScreenPacket payload) {
        RpgClientBridge.setScreen(new PsynergyTeleportScreen(payload));
    }

    public static void handleOpenAdventureHandbook(OpenAdventureHandbookPacket payload) {
        RpgClientBridge.setScreen(new AdventureHandbookScreen());
    }

    public static void handleOpenLootFilter(OpenLootFilterPacket payload) {
        RpgClientBridge.setScreen(new LootFilterScreen(payload));
    }

    public static void handleOpenSkillBookSelection(OpenSkillBookSelectionPacket payload) {
        RpgClientBridge.setScreen(new SkillBookSelectionScreen());
    }

    public static void handleOpenSkillPageExchange(OpenSkillPageExchangePacket payload) {
        RpgClientBridge.setScreen(new SkillPageExchangeScreen(payload.instructorClassId()));
    }

    public static void handleOpenClassInstructorOptions(OpenClassInstructorOptionsPacket payload) {
        RpgClientBridge.setScreen(new ClassInstructorOptionsScreen(payload.instructorClassId()));
    }

    public static void handleOpenSkillForgetSelection(OpenSkillForgetSelectionPacket payload) {
        RpgClientBridge.setScreen(new SkillForgetSelectionScreen());
    }

    /** Preserve the old payload ID without reopening the retired promotion UI. */
    public static void handleOpenClassQuestOffer(OpenClassQuestOfferPacket payload) {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player != null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player,
                    net.minecraft.network.chat.Component.translatable("life_growth.yichederrpg.instructor"), false);
        }
    }

    public static void handleOpenSpiritVeinRecordBook(OpenSpiritVeinRecordBookPacket payload) {
        RpgClientBridge.setScreen(new SpiritVeinRecordBookScreen(payload));
    }

    public static void handleOpenDungeonSelector(OpenDungeonSelectorPacket payload) {
        DungeonClientHandlers.handleOpenSelector(payload);
    }

    public static void handleSyncSkillTree(SyncSkillTreePacket payload) {
        SkillTreeClientData.update(payload.nodeRanks(), payload.totalPoints(), payload.spentPoints(),
                payload.advancementStageId(), payload.classLevel());
        Minecraft minecraft = Minecraft.getInstance();
        if (payload.openScreen()) {
            RpgClientBridge.setScreen(new SkillTreeScreen());
        } else if (RpgClientBridge.screen() instanceof SkillTreeScreen screen) {
            RpgClientBridge.setScreen(new SkillTreeScreen(screen.selectedSkillId(), screen.filterModeId()));
        }
    }

    public static void handleSyncDungeonEventMarkers(SyncDungeonEventMarkersPacket payload) {
        DungeonEventBeamRenderer.updateMarkers(payload);
    }

    public static void handleSyncChaosDaoFruitMarker(SyncChaosDaoFruitMarkerPacket payload) {
        ChaosDaoFruitBeamRenderer.updateMarker(payload);
    }

    public static void handleSyncNestRiftMarkers(SyncNestRiftMarkersPacket payload) {
        NestRiftBeamRenderer.updateMarkers(payload);
    }

    public static void handleSyncAccessories(SyncAccessoriesPacket payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }

        AccessoryContainer container = RpgPlayerBridge.accessories(minecraft.player);
        for (int i = 0; i < AccessoryContainer.SLOT_COUNT; i++) {
            ItemStack stack = i < payload.items().size() ? payload.items().get(i).copy() : ItemStack.EMPTY;
            container.setItem(i, stack);
        }

        if (YiCheDeRPG.LOGGER.isDebugEnabled()) {
            // localized log message removed
        }
    }

    public static void handleSyncAccessoryLight(SyncAccessoryLightPacket payload) {
        AccessoryLightClientData.update(payload.playerId(), payload.luminance());
    }

    public static void handleSyncPlayerClassAura(SyncPlayerClassAuraPacket payload) {
        // Retired state-only payload: decoding it must never start a celebration or persistent aura.
    }

    public static void handleSyncVisibleWeapon(SyncVisibleWeaponPacket payload) {
        VisibleWeaponClientData.update(payload.playerId(), payload.weapon());
    }

    public static void handleSyncVisibleBowCharge(SyncVisibleBowChargePacket payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.getUUID().equals(payload.playerId())) {
            if (payload.charging()) {
                if (!VirtualBowChargeClient.isCharging()) {
                    VirtualBowChargeClient.start(minecraft.player);
                }
            } else {
                VirtualBowChargeClient.stop();
            }
        }
        VisibleWeaponClientData.updateBowCharge(payload.playerId(), payload.charging(), payload.drawSpeedBonus());
    }

    public static void handleSyncSwordFlight(SyncSwordFlightPacket payload) {
        SwordFlightClientData.update(payload.playerId(), payload.active());
    }

    public static void handleSyncElementWingFlight(SyncElementWingFlightPacket payload) {
        ElementWingClientData.update(payload.playerId(), payload.wingType());
    }

    public static void handleSyncWeaponAttackVisual(SyncWeaponAttackVisualPacket payload) {
        VisibleWeaponClientData.markWeaponAttack(payload.playerId(), payload.durationTicks());
        if (payload.durationTicks() > 0 && payload.playAnimation()) {
            String animationId = weaponAttackAnimationId(payload.playerId());
            int durationTicks = RpgPlayerAnimationIds.DAGGER_SLASH.equals(animationId) ? 10 : 12;
            RpgPlayerAnimationClientData.play(payload.playerId(), animationId, durationTicks, 5);
        } else {
            RpgPlayerAnimationClientData.clear(payload.playerId(), RpgPlayerAnimationIds.WEAPON_SLASH);
            RpgPlayerAnimationClientData.clear(payload.playerId(), RpgPlayerAnimationIds.FIREARM_SHOOT);
            RpgPlayerAnimationClientData.clear(payload.playerId(), RpgPlayerAnimationIds.DAGGER_SLASH);
        }
    }

    private static String weaponAttackAnimationId(UUID playerId) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return RpgPlayerAnimationIds.WEAPON_SLASH;
        }
        Player player = minecraft.level.getPlayerByUUID(playerId);
        if (player == null && minecraft.player != null && minecraft.player.getUUID().equals(playerId)) {
            player = minecraft.player;
        }
        ItemStack weapon = VisibleWeaponClientData.getVisibleWeapon(player);
        if (SkillWeaponRequirementHelper.isFirearm(weapon)) {
            return RpgPlayerAnimationIds.FIREARM_SHOOT;
        }
        return SkillWeaponRequirementHelper.isDagger(weapon)
                ? RpgPlayerAnimationIds.DAGGER_SLASH
                : RpgPlayerAnimationIds.WEAPON_SLASH;
    }

    public static void handleSyncPlayerAnimation(SyncPlayerAnimationPacket payload) {
        RpgPlayerAnimationClientData.play(
                payload.playerId(),
                payload.animationId(),
                payload.durationTicks(),
                payload.priority()
        );
    }

    public static void handleCombatVisuals(com.yichede.yichederrpg.network.packet.CombatVisualBatchPacket batch) {
        com.yichede.yichederrpg.client.effect.ClientCombatVisuals.play(batch);
    }

    public static void handleSkillVisualEffect(SkillVisualEffectPacket payload) {
        ClientSkillVisualEffects.handle(payload);
    }

    public static void handleRpgEffect(RpgEffectPacket payload) {
        com.yichede.yichederrpg.client.effect.ClientRpgEffects.handle(payload);
    }
}
