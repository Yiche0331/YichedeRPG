package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.config.RPGConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.Container;

@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuMixin {

    @Shadow @org.spongepowered.asm.mixin.Final private Container enchantSlots;

    @Inject(method = "clickMenuButton", at = @At("HEAD"), cancellable = true)
    private void onEnchantClick(Player player, int id, CallbackInfoReturnable<Boolean> cir) {
        if (RPGConfig.INSTANCE.disableEnchantXpCost.get()) {
            // 1. 強制檢查青金石 (確保無青金石無法附魔)
            ItemStack lapisStack = this.enchantSlots.getItem(1);
            int lapisReq = id + 1;
            if (lapisStack.isEmpty() || lapisStack.getCount() < lapisReq) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.enchant_lapis_missing", lapisReq), true);
                cir.setReturnValue(false);
                return;
            }

            // 2. 檢查額外物資 (1階:3鐵, 2階:2金, 3階:1鑽)
            if (!hasTierMaterial(player, id)) {
                String req = getReqName(id);
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.enchant_material_missing", req), true);
                cir.setReturnValue(false);
            }
        }
    }

    @Inject(method = "clickMenuButton", at = @At("RETURN"))
    private void afterEnchantPerformed(Player player, int id, CallbackInfoReturnable<Boolean> cir) {
        // 如果附魔成功執行 (回傳 true)
        if (cir.getReturnValue() && RPGConfig.INSTANCE.disableEnchantXpCost.get()) {
            // 1. 強制扣除青金石 (確保原版消耗生效)
            ItemStack lapisStack = this.enchantSlots.getItem(1);
            if (!lapisStack.isEmpty()) {
                lapisStack.shrink(id + 1);
            }
            
            // 2. 扣除額外金屬物資
            consumeTierMaterial(player, id);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.enchant_success"), true);
        }
    }

    private String getReqName(int id) {
        if (id == 0) return "3個鐵錠";
        if (id == 1) return "2個金錠";
        if (id == 2) return "1顆鑽石";
        return "未知物資";
    }

    private boolean hasTierMaterial(Player player, int tier) {
        if (tier == 0) return countInInventory(player, Items.IRON_INGOT) >= 3;
        if (tier == 1) return countInInventory(player, Items.GOLD_INGOT) >= 2;
        if (tier == 2) return countInInventory(player, Items.DIAMOND) >= 1;
        return true;
    }

    private void consumeTierMaterial(Player player, int tier) {
        if (tier == 0) takeFromInventory(player, Items.IRON_INGOT, 3);
        else if (tier == 1) takeFromInventory(player, Items.GOLD_INGOT, 2);
        else if (tier == 2) takeFromInventory(player, Items.DIAMOND, 1);
    }

    private int countInInventory(Player player, net.minecraft.world.item.Item item) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack != null && !stack.isEmpty() && stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private void takeFromInventory(Player player, net.minecraft.world.item.Item item, int amount) {
        int remaining = amount;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack != null && !stack.isEmpty() && stack.is(item)) {
                int toTake = Math.min(stack.getCount(), remaining);
                stack.shrink(toTake);
                remaining -= toTake;
                if (remaining <= 0) break;
            }
        }
    }
}
