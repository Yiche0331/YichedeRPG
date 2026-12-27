package com.yichede.yichederrpg.event;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.equipment.EquipmentLevelHelper;
import com.yichede.yichederrpg.item.RepairStoneItem;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.living.ArmorHurtEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public class ItemDurabilityHandler {
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onArmorHurt(ArmorHurtEvent event) {
        event.getArmorMap().forEach((slot, entry) -> {
            ItemStack stack = entry.armorItemStack;
            if (!usesRpgDurability(stack) || entry.newDamage <= 0.0F) {
                return;
            }
            entry.newDamage = (float) Math.max(1, Math.ceil(Math.sqrt(entry.newDamage)));
        });
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        ItemStack heldItem = event.getEntity().getMainHandItem();
        if (!heldItem.isEmpty() && heldItem.isDamageableItem() && heldItem.getDamageValue() >= heldItem.getMaxDamage()) {
            event.setNewSpeed(0.0f);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack heldItem = event.getItemStack();
        if (isBroken(heldItem)) {
            warnBroken(event.getEntity());
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack heldItem = event.getItemStack();
        if (isBroken(heldItem)) {
            warnBroken(event.getEntity());
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        ItemStack heldItem = EquippedWeaponHelper.getPrimaryWeapon(event.getEntity());
        if (isBroken(heldItem)) {
            warnBroken(event.getEntity());
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() || !stack.isDamageableItem()) {
            return;
        }
        int max = stack.getMaxDamage();
        if (max <= 0) {
            return;
        }
        int current = Math.max(0, max - stack.getDamageValue());
        ChatFormatting color = current <= 0
                ? ChatFormatting.RED
                : current <= Math.max(1, max / 5) ? ChatFormatting.YELLOW : ChatFormatting.GRAY;
        int insertIndex = Math.min(1, event.getToolTip().size());
        event.getToolTip().add(insertIndex,
                Component.translatable("tooltip.yichederrpg.durability", current, max).withStyle(color));
        if (RpgItemDataBridge.getOrDefault(stack, ModDataComponents.ELYTRA_FUSED, false)) {
            event.getToolTip().add(Math.min(insertIndex + 1, event.getToolTip().size()),
                    Component.translatable("tooltip.yichederrpg.elytra_fused").withStyle(ChatFormatting.AQUA));
        }
    }

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();

        if (left.isEmpty() || right.isEmpty()) return;
        if (!isRepairStoneRepairInput(left, right)) return;

        int equipLevel = EquipmentLevelHelper.getTotalGrowthLevel(left);
        int stoneCost = calculateRepairStoneCost(equipLevel);
        if (right.getCount() < stoneCost) return;

        ItemStack output = left.copy();
        output.setDamageValue(0);

        event.setOutput(output);
        // Vanilla anvil requires a positive cost to allow taking the output.
        // AnvilMenuRepairStoneMixin skips the actual XP payment for this recipe.
        event.setXpCost(1);
        event.setMaterialCost(stoneCost);
    }

    public static boolean isRepairStoneRepairInput(ItemStack left, ItemStack right) {
        if (left.isEmpty() || right.isEmpty()) {
            return false;
        }
        if (!(right.getItem() instanceof RepairStoneItem)) {
            return false;
        }
        return left.isDamageableItem() && left.getDamageValue() > 0;
    }

    public static boolean isBroken(ItemStack stack) {
        return !stack.isEmpty()
                && stack.isDamageableItem()
                && stack.getMaxDamage() > 0
                && stack.getDamageValue() >= stack.getMaxDamage();
    }

    public static int calculateRepairStoneCost(int equipLevel) {
        return Math.max(1, (equipLevel / 10) + 1);
    }

    private static boolean usesRpgDurability(ItemStack stack) {
        return !stack.isEmpty()
                && stack.isDamageableItem()
                && RpgItemDataBridge.getOrDefault(stack, ModDataComponents.IS_RPG_EQUIPMENT, false);
    }

    private static void warnBroken(net.minecraft.world.entity.player.Player player) {
        if (player.level().isClientSide()) {
            return;
        }
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, 
                Component.translatable("message.yichederrpg.item_broken_repair_first"), true);
    }

}
