package com.yichede.yichederrpg.firearm.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.List;
import java.util.function.Consumer;

@SuppressWarnings({"null", "MissingNullability"})
public class FirearmAmmoItem extends Item {
    private final float damageBonus;
    private final float velocityMultiplier;
    private final int pierceBonus;
    private final float splashRadius;
    private final float splashDamageMultiplier;
    private final boolean safeSplash;

    public FirearmAmmoItem(float damageBonus, float velocityMultiplier, int pierceBonus, Properties properties) {
        this(damageBonus, velocityMultiplier, pierceBonus, 0.0F, 0.0F, false, properties);
    }

    public FirearmAmmoItem(float damageBonus, float velocityMultiplier, int pierceBonus,
                           float splashRadius, float splashDamageMultiplier, boolean safeSplash,
                           Properties properties) {
        super(properties);
        this.damageBonus = damageBonus;
        this.velocityMultiplier = velocityMultiplier;
        this.pierceBonus = pierceBonus;
        this.splashRadius = Math.max(0.0F, splashRadius);
        this.splashDamageMultiplier = Math.max(0.0F, splashDamageMultiplier);
        this.safeSplash = safeSplash;
    }

    public float damageBonus() {
        return damageBonus;
    }

    public float velocityMultiplier() {
        return velocityMultiplier;
    }

    public int pierceBonus() {
        return pierceBonus;
    }

    public float splashRadius() {
        return splashRadius;
    }

    public float splashDamageMultiplier() {
        return splashDamageMultiplier;
    }

    public boolean safeSplash() {
        return safeSplash;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.yichederrpg.firearm_ammo.core").withStyle(ChatFormatting.AQUA));
        if (damageBonus > 0.0F) {
            tooltip.accept(Component.translatable("tooltip.yichederrpg.firearm_ammo.damage_bonus", damageBonus)
                    .withStyle(ChatFormatting.GRAY));
        }
        if (pierceBonus > 0) {
            tooltip.accept(Component.translatable("tooltip.yichederrpg.firearm_ammo.pierce_bonus", pierceBonus)
                    .withStyle(ChatFormatting.GRAY));
        }
        if (splashRadius > 0.0F && splashDamageMultiplier > 0.0F) {
            tooltip.accept(Component.translatable("tooltip.yichederrpg.firearm_ammo.splash",
                            splashRadius, Math.round(splashDamageMultiplier * 100.0F))
                    .withStyle(ChatFormatting.GOLD));
            if (safeSplash) {
                tooltip.accept(Component.translatable("tooltip.yichederrpg.firearm_ammo.safe_splash")
                        .withStyle(ChatFormatting.DARK_GREEN));
            }
        }
    }
}
