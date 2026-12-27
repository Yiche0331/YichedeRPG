package com.yichede.yichederrpg.client;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.client.gui.screen.RPGMenuScreen;
import com.yichede.yichederrpg.client.keybind.ModKeyBindings;
import com.yichede.yichederrpg.equipment.VirtualBowAmmoHelper;
import com.yichede.yichederrpg.firearm.client.FirearmClientState;
import com.yichede.yichederrpg.firearm.item.FirearmItem;
import com.yichede.yichederrpg.firearm.network.FirearmAimPacket;
import com.yichede.yichederrpg.firearm.network.FirearmReloadPacket;
import com.yichede.yichederrpg.firearm.network.FirearmShootPacket;
import com.yichede.yichederrpg.network.packet.RequestSkillTreePacket;
import com.yichede.yichederrpg.network.packet.VirtualBowUsePacket;
import com.yichede.yichederrpg.network.packet.VirtualKineticWeaponUsePacket;
import com.yichede.yichederrpg.network.packet.WeaponAttackVisualPacket;
import com.yichede.yichederrpg.network.packet.quest.TutorialQuestActionPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.quest.TutorialQuestManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public class KeyInputHandler {
    private static final long VIRTUAL_BOW_COMBAT_REFRESH_INTERVAL_TICKS = 40L;
    private static boolean virtualBowCharging;
    private static boolean virtualKineticWeaponUsing;
    private static boolean attackKeyDown;
    private static final com.yichede.yichederrpg.firearm.FirearmTrigger FIREARM_TRIGGER =
            new com.yichede.yichederrpg.firearm.FirearmTrigger();
    private static boolean firearmAiming;
    private static boolean skillHotbarWasActive;
    private static boolean inventoryAccessoryTutorialReported;
    private static long lastVirtualBowCombatRefreshGameTime = Long.MIN_VALUE;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        refreshBowUseCombatInput(mc, false);
        skillHotbarWasActive = SkillHotbarModeClient.isActive();
        SkillHotbarModeClient.tick(mc);
        if (skillHotbarWasActive && !SkillHotbarModeClient.isActive()) {
            clearWeaponSlotCombatVisual(mc);
        }
        handleFirearmControls(mc);
        handleVirtualBowUse(mc);
        handleVirtualKineticWeaponUse(mc);
        handleWeaponSlotAttackVisual(mc);
        handleInventoryAccessoryTutorial(mc);

        while (ModKeyBindings.OPEN_CHARACTER.consumeClick()) {
            if (player != null && !RpgClientBridge.hasScreen()) {
                YiCheDeRPG.LOGGER.info("Open RPG character panel");
                if (mc.getConnection() != null) {
                    RpgNetworkBridge.sendToServer(new TutorialQuestActionPacket(TutorialQuestManager.ACTION_OPEN_CHARACTER));
                }
                RpgClientBridge.setScreen(new RPGMenuScreen());
            }
        }

        while (ModKeyBindings.OPEN_SKILL_TREE.consumeClick()) {
            if (player != null && !RpgClientBridge.hasScreen() && mc.getConnection() != null) {
                RpgNetworkBridge.sendToServer(new RequestSkillTreePacket());
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!shouldReserveRightClickForVirtualBow(event.getEntity())
                && !shouldReserveRightClickForVirtualKineticWeapon(event.getEntity())) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.CONSUME);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!shouldReserveRightClickForVirtualBow(event.getEntity())
                && !shouldReserveRightClickForVirtualKineticWeapon(event.getEntity())) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.CONSUME);
    }

    private static void handleInventoryAccessoryTutorial(Minecraft mc) {
        if (!(RpgClientBridge.screen() instanceof InventoryScreen)) {
            inventoryAccessoryTutorialReported = false;
            return;
        }
        if (inventoryAccessoryTutorialReported || mc.getConnection() == null) {
            return;
        }

        inventoryAccessoryTutorialReported = true;
        RpgNetworkBridge.sendToServer(new TutorialQuestActionPacket(TutorialQuestManager.ACTION_OPEN_ACCESSORY));
    }

    private static void handleVirtualBowUse(Minecraft mc) {
        var player = mc.player;
        if (player == null || mc.getConnection() == null || isUsingFirearm(mc)) {
            virtualBowCharging = false;
            lastVirtualBowCombatRefreshGameTime = Long.MIN_VALUE;
            VirtualBowChargeClient.stop();
            return;
        }

        boolean useDown = mc.options.keyUse.isDown();
        if (virtualBowCharging && (!useDown || RpgClientBridge.hasScreen() || !canUseVirtualBow(mc))) {
            RpgNetworkBridge.sendToServer(new VirtualBowUsePacket(false));
            virtualBowCharging = false;
            lastVirtualBowCombatRefreshGameTime = Long.MIN_VALUE;
            VirtualBowChargeClient.stop();
            return;
        }

        if (!virtualBowCharging && useDown && canUseVirtualBow(mc)) {
            RpgNetworkBridge.sendToServer(new VirtualBowUsePacket(true));
            virtualBowCharging = true;
            VirtualBowChargeClient.start(player);
            refreshBowUseCombatInput(mc, true);
        }
    }

    private static void handleVirtualKineticWeaponUse(Minecraft mc) {
        var player = mc.player;
        if (player == null || mc.getConnection() == null || isUsingFirearm(mc)) {
            virtualKineticWeaponUsing = false;
            return;
        }

        boolean useDown = mc.options.keyUse.isDown();
        if (virtualKineticWeaponUsing && (!useDown || RpgClientBridge.hasScreen() || !canUseVirtualKineticWeapon(mc))) {
            RpgNetworkBridge.sendToServer(new VirtualKineticWeaponUsePacket(false));
            virtualKineticWeaponUsing = false;
            return;
        }

        if (!virtualKineticWeaponUsing && useDown && canUseVirtualKineticWeapon(mc)) {
            RpgNetworkBridge.sendToServer(new VirtualKineticWeaponUsePacket(true));
            virtualKineticWeaponUsing = true;
            SkillHotbarModeClient.refreshCombatInput(mc);
            VisibleWeaponClientData.markWeaponAttack(player.getUUID(), WeaponAttackVisualPacket.DURATION_TICKS);
            RpgNetworkBridge.sendToServer(new WeaponAttackVisualPacket(true, false));
        }
    }

    private static void refreshBowUseCombatInput(Minecraft mc, boolean forceServerSync) {
        var player = mc.player;
        if (player == null || mc.getConnection() == null || !isBowUseActive(mc)) {
            return;
        }
        SkillHotbarModeClient.refreshCombatInput(mc);
        VisibleWeaponClientData.markWeaponAttack(player.getUUID(), WeaponAttackVisualPacket.DURATION_TICKS);

        long gameTime = player.level().getGameTime();
        if (!forceServerSync && gameTime - lastVirtualBowCombatRefreshGameTime < VIRTUAL_BOW_COMBAT_REFRESH_INTERVAL_TICKS) {
            return;
        }
        lastVirtualBowCombatRefreshGameTime = gameTime;
        RpgNetworkBridge.sendToServer(new WeaponAttackVisualPacket(true, false));
    }

    private static boolean isBowUseActive(Minecraft mc) {
        var player = mc.player;
        if (player == null || RpgClientBridge.hasScreen()) {
            return false;
        }
        if (virtualBowCharging || VirtualBowChargeClient.isCharging()) {
            return true;
        }
        return player.isUsingItem() && VirtualBowAmmoHelper.isSupportedWeapon(player.getUseItem());
    }

    private static boolean canUseVirtualBow(Minecraft mc) {
        var player = mc.player;
        if (player == null || RpgClientBridge.hasScreen() || player.isUsingItem()) {
            return false;
        }
        if (!SkillHotbarModeClient.isActive()) {
            return false;
        }
        ItemStack weapon = EquippedWeaponHelper.getEquippedWeapon(player);
        if (!VirtualBowAmmoHelper.isSupportedWeapon(weapon)) {
            return false;
        }
        return VirtualBowAmmoHelper.hasUsableAmmo(player, weapon);
    }

    private static boolean canUseVirtualKineticWeapon(Minecraft mc) {
        var player = mc.player;
        if (player == null || RpgClientBridge.hasScreen() || player.isUsingItem()) {
            return false;
        }
        if (!SkillHotbarModeClient.isActive()) {
            return false;
        }
        ItemStack weapon = EquippedWeaponHelper.getEquippedWeapon(player);
        return !weapon.isEmpty() && weapon.has(DataComponents.KINETIC_WEAPON);
    }

    private static boolean shouldReserveRightClickForVirtualBow(Player player) {
        Minecraft mc = Minecraft.getInstance();
        return player != null && player == mc.player
                && (virtualBowCharging || VirtualBowChargeClient.isCharging() || canUseVirtualBow(mc));
    }

    private static boolean shouldReserveRightClickForVirtualKineticWeapon(Player player) {
        Minecraft mc = Minecraft.getInstance();
        return player != null && player == mc.player
                && (virtualKineticWeaponUsing || canUseVirtualKineticWeapon(mc));
    }

    private static void handleWeaponSlotAttackVisual(Minecraft mc) {
        var player = mc.player;
        if (player == null || mc.getConnection() == null || isUsingFirearm(mc)) {
            attackKeyDown = false;
            return;
        }

        boolean attackDown = mc.options.keyAttack.isDown();
        if (attackDown && VisibleWeaponClientData.isWeaponAttackActive(player) && isHarvestingBlockWithHeldTool(mc)) {
            VisibleWeaponClientData.clearWeaponAttack(player.getUUID());
            RpgNetworkBridge.sendToServer(new WeaponAttackVisualPacket(false));
        }
        if (!attackDown) {
            attackKeyDown = false;
            return;
        }
        if (RpgClientBridge.hasScreen() || player.isUsingItem() || VirtualBowChargeClient.isCharging()) {
            return;
        }
        ItemStack weapon = EquippedWeaponHelper.getEquippedWeapon(player);
        if (weapon.isEmpty() || VirtualBowAmmoHelper.isSupportedWeapon(weapon)) {
            return;
        }
        if (weapon.getItem() instanceof FirearmItem) {
            return;
        }
        if (isMiningBlockWithHeldItem(mc)) {
            return;
        }

        SkillHotbarModeClient.refreshCombatInput(mc);
        if (attackKeyDown) {
            return;
        }
        attackKeyDown = true;
        VisibleWeaponClientData.markWeaponAttack(player.getUUID(), WeaponAttackVisualPacket.DURATION_TICKS);
        RpgNetworkBridge.sendToServer(new WeaponAttackVisualPacket(true));
    }

    private static void handleFirearmControls(Minecraft mc) {
        var player = mc.player;
        if (player == null || mc.getConnection() == null) {
            FIREARM_TRIGGER.reset();
            firearmAiming = false;
            skillHotbarWasActive = false;
            FirearmClientState.setAiming(false);
            return;
        }

        ItemStack firearmStack = currentFirearm(mc);
        if (firearmStack.isEmpty()) {
            if (firearmAiming) {
                RpgNetworkBridge.sendToServer(new FirearmAimPacket(false));
            }
            FIREARM_TRIGGER.reset();
            firearmAiming = false;
            FirearmClientState.setAiming(false);
            clearWeaponSlotCombatVisual(mc);
            return;
        }
        FirearmItem firearm = (FirearmItem) firearmStack.getItem();

        boolean aimDown = mc.options.keyUse.isDown() && !ClientFunctionalBlockHelper.isLookingAtFunctionalBlock(mc);
        boolean attackDown = mc.options.keyAttack.isDown();
        if (aimDown) {
            SkillHotbarModeClient.refreshCombatInput(mc);
        }
        if (aimDown != firearmAiming) {
            firearmAiming = aimDown;
            FirearmClientState.setAiming(aimDown);
            RpgNetworkBridge.sendToServer(new FirearmAimPacket(aimDown));
            if (!aimDown && !attackDown) {
                clearWeaponSlotCombatVisual(mc);
            }
        }

        boolean reloadRequested = false;
        while (ModKeyBindings.FIREARM_RELOAD.consumeClick()) {
            reloadRequested = true;
            SkillHotbarModeClient.refreshCombatInput(mc);
            RpgNetworkBridge.sendToServer(new FirearmReloadPacket());
        }

        boolean requestShot = FIREARM_TRIGGER.request(player, firearm, player.getInventory().getSelectedSlot(),
                player.level().getGameTime(), attackDown, firearm.isAutomatic(), firearm.cooldownTicks(),
                reloadRequested || FirearmClientState.isReloading());
        if (!attackDown) {
            if (!aimDown && !SkillHotbarModeClient.isActive()) {
                clearWeaponSlotCombatVisual(mc);
            }
            return;
        }
        // A block under the reticle is a valid shooting target, not a mining-mode switch.
        SkillHotbarModeClient.refreshCombatInput(mc);
        if (!requestShot) {
            return;
        }
        RpgNetworkBridge.sendToServer(new FirearmShootPacket());
    }

    private static void clearWeaponSlotCombatVisual(Minecraft mc) {
        var player = mc.player;
        if (player == null || mc.getConnection() == null) {
            return;
        }
        if (!VisibleWeaponClientData.isWeaponAttackActive(player)) {
            return;
        }
        VisibleWeaponClientData.clearWeaponAttack(player.getUUID());
        RpgNetworkBridge.sendToServer(new WeaponAttackVisualPacket(false));
    }

    private static boolean isUsingFirearm(Minecraft mc) {
        return !currentFirearm(mc).isEmpty();
    }

    private static ItemStack currentFirearm(Minecraft mc) {
        var player = mc.player;
        if (player == null || !player.isAlive() || player.isSpectator()
                || RpgClientBridge.hasScreen() || player.isUsingItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack weapon = EquippedWeaponHelper.getPrimaryWeapon(player);
        return !weapon.isEmpty() && weapon.getItem() instanceof FirearmItem ? weapon : ItemStack.EMPTY;
    }

    private static boolean isMiningBlockWithHeldItem(Minecraft mc) {
        return mc.player != null
                && !mc.player.getMainHandItem().isEmpty()
                && mc.hitResult != null
                && mc.hitResult.getType() == HitResult.Type.BLOCK;
    }

    private static boolean isHarvestingBlockWithHeldTool(Minecraft mc) {
        if (mc.player == null || mc.level == null || !(mc.hitResult instanceof BlockHitResult hit)) {
            return false;
        }
        ItemStack held = mc.player.getMainHandItem();
        if (held.isEmpty()) {
            return false;
        }
        BlockState state = mc.level.getBlockState(hit.getBlockPos());
        return held.getDestroySpeed(state) > 1.0F;
    }

}
