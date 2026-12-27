package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.compat.EnchantingInfuserCompat;
import com.yichede.yichederrpg.compat.EnchantingInfuserMenuBridge;
import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.equipment.EquipmentLevelHelper;
import com.yichede.yichederrpg.event.ItemDurabilityHandler;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "fuzs.enchantinginfuser.common.world.inventory.InfuserMenu", remap = false)
public abstract class EnchantingInfuserMenuMixin implements EnchantingInfuserMenuBridge {

    @Unique
    private int yichederrpg$pendingInfuserCostLevel;

    @Unique
    private int yichederrpg$pendingInfuserAddedLevels;

    @Unique
    private boolean yichederrpg$pendingInfuserSingleLevel;

    @Unique
    private int yichederrpg$pendingRepairStoneCost;

    @Shadow
    public abstract int getEnchantingCost();

    @Shadow
    public abstract int getRepairCost();

    @Shadow
    public abstract ItemEnchantments getItemEnchantments();

    @Shadow
    public abstract ItemStack getEnchantableStack();

    @Shadow
    private boolean markedDirty;

    @Shadow
    private ItemEnchantments getOriginalEnchantments() {
        throw new AssertionError();
    }

    @Inject(method = "clickMenuButton", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$checkInfuserMaterials(Player player, int id, CallbackInfoReturnable<Boolean> cir) {
        if (!RPGConfig.INSTANCE.disableEnchantXpCost.get()) {
            return;
        }
        if (id == 1) {
            yichederrpg$checkInfuserRepairStones(player, cir);
            return;
        }
        if (id != 0) {
            return;
        }
        EnchantingInfuserCompat.CostBasis basis = yichederrpg$getCostBasis();
        EnchantingInfuserCompat.MaterialCost cost = EnchantingInfuserCompat.costFor(basis);
        if (!EnchantingInfuserCompat.hasMaterials(player, cost)) {
            this.yichederrpg$pendingInfuserCostLevel = 0;
            this.yichederrpg$pendingInfuserAddedLevels = 0;
            this.yichederrpg$pendingInfuserSingleLevel = false;
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                    "message.yichederrpg.enchant_material_missing",
                    EnchantingInfuserCompat.describeCost(cost)
            ), true);
            cir.setReturnValue(false);
            return;
        }
        this.yichederrpg$pendingInfuserCostLevel = basis.materialTier();
        this.yichederrpg$pendingInfuserAddedLevels = basis.addedLevels();
        this.yichederrpg$pendingInfuserSingleLevel = basis.hasSingleLevelAdded();
    }

    @Inject(method = "canRepair", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$allowInfuserRepairWithRepairStones(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!RPGConfig.INSTANCE.disableEnchantXpCost.get()) {
            return;
        }
        int stoneCost = yichederrpg$repairStoneCost(getEnchantableStack());
        boolean hasEnoughStones = player.getAbilities().instabuild || yichederrpg$countRepairStones(player) >= stoneCost;
        cir.setReturnValue(getRepairCost() > 0 && stoneCost > 0 && hasEnoughStones);
    }

    @Inject(method = "canEnchant", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$allowInfuserEnchantWithoutExperienceLevels(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (RPGConfig.INSTANCE.disableEnchantXpCost.get()) {
            cir.setReturnValue(!getEnchantableStack().isEmpty() && this.markedDirty);
        }
    }

    @Inject(method = "calculateRepairCost", at = @At("RETURN"), cancellable = true)
    private void yichederrpg$showRepairStoneCost(CallbackInfoReturnable<Integer> cir) {
        if (!RPGConfig.INSTANCE.disableEnchantXpCost.get() || cir.getReturnValue() <= 0) {
            return;
        }
        int stoneCost = yichederrpg$repairStoneCost(getEnchantableStack());
        if (stoneCost > 0) {
            cir.setReturnValue(stoneCost);
        }
    }

    @Inject(method = "clickMenuButton", at = @At("RETURN"))
    private void yichederrpg$consumeInfuserMaterials(Player player, int id, CallbackInfoReturnable<Boolean> cir) {
        if (!RPGConfig.INSTANCE.disableEnchantXpCost.get()) {
            return;
        }
        if (id == 1) {
            yichederrpg$consumeInfuserRepairStones(player, cir.getReturnValue());
            return;
        }
        if (id != 0 || !cir.getReturnValue()) {
            return;
        }
        int addedLevels = Math.max(1, this.yichederrpg$pendingInfuserAddedLevels);
        int materialTier = Math.max(1, this.yichederrpg$pendingInfuserCostLevel);
        EnchantingInfuserCompat.consumeMaterials(player, EnchantingInfuserCompat.costFor(materialTier, addedLevels));
        this.yichederrpg$pendingInfuserCostLevel = 0;
        this.yichederrpg$pendingInfuserAddedLevels = 0;
        this.yichederrpg$pendingInfuserSingleLevel = false;
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.enchant_success"), true);
    }

    @ModifyArg(
            method = "processEnchantingCost",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;giveExperienceLevels(I)V",
                    remap = true
            ),
            index = 0
    )
    private int yichederrpg$preventInfuserLevelDeduction(int levels) {
        if (RPGConfig.INSTANCE.disableEnchantXpCost.get()) {
            return 0;
        }
        return levels;
    }

    @ModifyArg(
            method = "lambda$clickRepairButton$0",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;giveExperienceLevels(I)V",
                    remap = true
            ),
            index = 0
    )
    private int yichederrpg$preventInfuserRepairLevelDeduction(int levels) {
        if (RPGConfig.INSTANCE.disableEnchantXpCost.get()) {
            return 0;
        }
        return levels;
    }

    @Unique
    private EnchantingInfuserCompat.CostBasis yichederrpg$getCostBasis() {
        return EnchantingInfuserCompat.costBasis(getItemEnchantments(), getOriginalEnchantments());
    }

    @Override
    @Unique
    public ItemStack yichederrpg$getEnchantableStack() {
        return getEnchantableStack();
    }

    @Override
    @Unique
    public ItemEnchantments yichederrpg$getItemEnchantments() {
        return getItemEnchantments();
    }

    @Override
    @Unique
    public ItemEnchantments yichederrpg$getOriginalEnchantments() {
        return getOriginalEnchantments();
    }

    @Unique
    private void yichederrpg$checkInfuserRepairStones(Player player, CallbackInfoReturnable<Boolean> cir) {
        this.yichederrpg$pendingRepairStoneCost = 0;
        int stoneCost = yichederrpg$repairStoneCost(getEnchantableStack());
        if (stoneCost <= 0 || getRepairCost() <= 0) {
            return;
        }
        if (!player.getAbilities().instabuild && yichederrpg$countRepairStones(player) < stoneCost) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable(
                    "message.yichederrpg.enchant_material_missing",
                    Component.translatable("tooltip.yichederrpg.repair_stone.required", stoneCost)
            ), true);
            cir.setReturnValue(false);
            return;
        }
        this.yichederrpg$pendingRepairStoneCost = stoneCost;
    }

    @Unique
    private void yichederrpg$consumeInfuserRepairStones(Player player, boolean repaired) {
        int stoneCost = this.yichederrpg$pendingRepairStoneCost;
        this.yichederrpg$pendingRepairStoneCost = 0;
        if (!repaired || stoneCost <= 0 || player.getAbilities().instabuild) {
            return;
        }
        yichederrpg$takeRepairStones(player, stoneCost);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player,
                Component.literal("\u4fee\u5fa9\u5b8c\u6210\uff0c\u5df2\u6d88\u8017\u4fee\u5fa9\u77f3 x" + stoneCost), true);
    }

    @Unique
    private int yichederrpg$repairStoneCost(ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamageableItem() || stack.getDamageValue() <= 0) {
            return 0;
        }
        return ItemDurabilityHandler.calculateRepairStoneCost(EquipmentLevelHelper.getTotalGrowthLevel(stack));
    }

    @Unique
    private int yichederrpg$countRepairStones(Player player) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.is(ModItems.REPAIR_STONE.get())) {
                count += stack.getCount();
            }
        }
        return count;
    }

    @Unique
    private void yichederrpg$takeRepairStones(Player player, int amount) {
        int remaining = amount;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty() || !stack.is(ModItems.REPAIR_STONE.get())) {
                continue;
            }
            int taken = Math.min(stack.getCount(), remaining);
            stack.shrink(taken);
            remaining -= taken;
            if (remaining <= 0) {
                break;
            }
        }
        player.getInventory().setChanged();
    }
}
