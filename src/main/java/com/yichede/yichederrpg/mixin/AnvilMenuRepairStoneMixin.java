package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.event.ItemDurabilityHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AnvilMenu.class)
public abstract class AnvilMenuRepairStoneMixin {

    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$allowRepairStoneWithoutXp(Player player, boolean hasStack, CallbackInfoReturnable<Boolean> cir) {
        if (isRepairStoneRepair()) {
            cir.setReturnValue(true);
        }
    }

    @Redirect(
            method = "onTake",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;giveExperienceLevels(I)V")
    )
    private void yichederrpg$skipRepairStoneXpCost(Player player, int levels) {
        if (!isRepairStoneRepair()) {
            player.giveExperienceLevels(levels);
        }
    }

    private boolean isRepairStoneRepair() {
        var inputSlots = ((ItemCombinerMenuAccessor) this).yichederrpg$getInputSlots();
        return ItemDurabilityHandler.isRepairStoneRepairInput(inputSlots.getItem(0), inputSlots.getItem(1));
    }
}
