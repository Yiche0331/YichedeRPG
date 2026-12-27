package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.equipment.ElytraFusionHelper;
import com.yichede.yichederrpg.experience.ExperienceBalance;
import com.yichede.yichederrpg.warship.SpiritWarshipEntity;
import com.yichede.yichederrpg.warship.WarshipWeaponMountEntity;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin {

    @Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$keepWarshipPilotMounted(CallbackInfoReturnable<Boolean> cir) {
        Player player = (Player) (Object) this;
        if (player.getVehicle() instanceof SpiritWarshipEntity
                || player.getVehicle() instanceof WarshipWeaponMountEntity) {
            cir.setReturnValue(false);
        }
    }

    @ModifyVariable(method = "onEnchantmentPerformed", at = @At("HEAD"), argsOnly = true)
    private int modifyEnchantmentCost(int cost) {
        if (RPGConfig.INSTANCE.disableEnchantXpCost.get()) {
            return 0;
        }
        return cost;
    }

    @Inject(method = "getXpNeededForNextLevel", at = @At("HEAD"), cancellable = true)
    private void yichederrpg$getCustomXpNeededForNextLevel(CallbackInfoReturnable<Integer> cir) {
        Player player = (Player) (Object) this;
        cir.setReturnValue(ExperienceBalance.getXpNeededForLevel(player, player.experienceLevel));
    }

    @Inject(method = "tryToStartFallFlying", at = @At("RETURN"), cancellable = true)
    private void yichederrpg$tryStartFusedArmorFlight(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) {
            return;
        }

        Player player = (Player) (Object) this;
        if (player.onGround()
                || player.isFallFlying()
                || player.isInWater()
                || player.hasEffect(MobEffects.LEVITATION)) {
            return;
        }

        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (ElytraFusionHelper.canFly(chest)) {
            player.startFallFlying();
            cir.setReturnValue(true);
        }
    }
}
