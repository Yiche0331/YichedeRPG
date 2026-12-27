package com.yichede.yichederrpg.firearm.item;

import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.equipment.EquipmentProgression;
import com.yichede.yichederrpg.firearm.registry.FirearmDataComponents;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

@SuppressWarnings({"null", "MissingNullability"})
public class FirearmItem extends Item {
    private final int magazineSize;
    private final float baseDamage;
    private final float velocity;
    private final float hipSpread;
    private final float aimSpread;
    private final int cooldownTicks;
    private final float recoilPitch;
    private final float recoilYaw;
    private final float gravity;
    private final int maxLifeTicks;
    private final boolean automatic;
    private final int reloadTicks;
    private final int pelletCount;
    private final float pelletSpreadMultiplier;
    private final int basePierce;
    private final float explosionRadius;
    private final float aimFovMultiplier;
    private final float headshotMultiplier;
    private final float soundVolume;
    private final float soundPitch;
    private final Supplier<SoundEvent> shotSound;

    public FirearmItem(int magazineSize, float baseDamage, float velocity, float hipSpread, float aimSpread,
                       int cooldownTicks, float recoilPitch, float recoilYaw, float gravity, int maxLifeTicks,
                       boolean automatic, int reloadTicks, int pelletCount, float pelletSpreadMultiplier,
                       int basePierce, float explosionRadius, float aimFovMultiplier, float headshotMultiplier,
                       float soundVolume, float soundPitch, Supplier<SoundEvent> shotSound, Properties properties) {
        super(properties);
        this.magazineSize = magazineSize;
        this.baseDamage = baseDamage;
        this.velocity = velocity;
        this.hipSpread = hipSpread;
        this.aimSpread = aimSpread;
        this.cooldownTicks = cooldownTicks;
        this.recoilPitch = recoilPitch;
        this.recoilYaw = recoilYaw;
        this.gravity = gravity;
        this.maxLifeTicks = maxLifeTicks;
        this.automatic = automatic;
        this.reloadTicks = reloadTicks;
        this.pelletCount = Math.max(1, pelletCount);
        this.pelletSpreadMultiplier = Math.max(1.0F, pelletSpreadMultiplier);
        this.basePierce = Math.max(0, basePierce);
        this.explosionRadius = Math.max(0.0F, explosionRadius);
        this.aimFovMultiplier = Math.clamp(aimFovMultiplier, 0.18F, 1.0F);
        this.headshotMultiplier = Math.max(1.0F, headshotMultiplier);
        this.soundVolume = Math.max(0.05F, soundVolume);
        this.soundPitch = Math.max(0.05F, soundPitch);
        this.shotSound = shotSound;
    }

    public int magazineSize() {
        return magazineSize;
    }

    public float baseDamage() {
        return baseDamage;
    }

    public float velocity() {
        return velocity;
    }

    public float spread(boolean aiming) {
        return aiming ? aimSpread : hipSpread;
    }

    public int cooldownTicks() {
        return cooldownTicks;
    }

    public float recoilPitch() {
        return recoilPitch;
    }

    public float recoilYaw() {
        return recoilYaw;
    }

    public float gravity() {
        return gravity;
    }

    public int maxLifeTicks() {
        return maxLifeTicks;
    }

    public boolean isAutomatic() {
        return automatic;
    }

    public int reloadTicks() {
        return reloadTicks;
    }

    public int pelletCount() {
        return pelletCount;
    }

    public float pelletSpreadMultiplier() {
        return pelletSpreadMultiplier;
    }

    public int basePierce() {
        return basePierce;
    }

    public float explosionRadius() {
        return explosionRadius;
    }

    public float aimFovMultiplier() {
        return aimFovMultiplier;
    }

    public float headshotMultiplier() {
        return headshotMultiplier;
    }

    public float soundVolume() {
        return soundVolume;
    }

    public float soundPitch() {
        return soundPitch;
    }

    public Supplier<SoundEvent> shotSound() {
        return shotSound;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
        ensureDefaultComponents(stack);
        super.inventoryTick(stack, level, entity, slot);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        ensureDefaultComponents(stack);
        int loaded = stack.getOrDefault(FirearmDataComponents.LOADED_AMMO.get(), 0);
        tooltip.accept(Component.translatable("tooltip.yichederrpg.firearm.magazine", loaded, magazineSize)
                .withStyle(ChatFormatting.AQUA));
        tooltip.accept(Component.translatable(automatic
                        ? "tooltip.yichederrpg.firearm.mode_auto"
                        : "tooltip.yichederrpg.firearm.mode_semi")
                .withStyle(ChatFormatting.YELLOW));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.firearm.reload_time",
                        String.format(java.util.Locale.ROOT, "%.1f", reloadTicks / 20.0D))
                .withStyle(ChatFormatting.GRAY));
        if (pelletCount > 1) {
            tooltip.accept(Component.translatable("tooltip.yichederrpg.firearm.pellets", pelletCount)
                    .withStyle(ChatFormatting.GRAY));
        }
        if (basePierce > 0) {
            tooltip.accept(Component.translatable("tooltip.yichederrpg.firearm.base_pierce", basePierce)
                    .withStyle(ChatFormatting.GRAY));
        }
        if (explosionRadius > 0.0F) {
            tooltip.accept(Component.translatable("tooltip.yichederrpg.firearm.explosion_radius",
                            String.format(java.util.Locale.ROOT, "%.1f", explosionRadius))
                    .withStyle(ChatFormatting.GRAY));
        }
        if (aimFovMultiplier < 0.65F) {
            tooltip.accept(Component.translatable("tooltip.yichederrpg.firearm.scope_zoom",
                            String.format(java.util.Locale.ROOT, "%.1f", 1.0F / aimFovMultiplier))
                    .withStyle(ChatFormatting.DARK_AQUA));
        }
        if (headshotMultiplier > 1.0F) {
            tooltip.accept(Component.translatable("tooltip.yichederrpg.firearm.headshot_multiplier",
                            String.format(java.util.Locale.ROOT, "%.2f", headshotMultiplier))
                    .withStyle(ChatFormatting.GOLD));
        }
        tooltip.accept(Component.translatable("tooltip.yichederrpg.firearm.controls").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.firearm.spirit_gunner_only").withStyle(ChatFormatting.DARK_PURPLE));
    }

    public static void ensureDefaultComponents(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof FirearmItem)) {
            return;
        }
        if (!stack.has(FirearmDataComponents.LOADED_AMMO.get())) {
            stack.set(FirearmDataComponents.LOADED_AMMO.get(), 0);
        }
        if (!stack.has(FirearmDataComponents.LOADED_AMMO_ID.get())) {
            stack.set(FirearmDataComponents.LOADED_AMMO_ID.get(), "");
        }
        if (!RpgItemDataBridge.getOrDefault(stack, ModDataComponents.IS_RPG_EQUIPMENT, false)) {
            RpgItemDataBridge.set(stack, ModDataComponents.IS_RPG_EQUIPMENT, true);
        }
        if (!RpgItemDataBridge.has(stack, ModDataComponents.RARITY)) {
            RpgItemDataBridge.set(stack, ModDataComponents.RARITY, Rarity.UNCOMMON.ordinal());
        }
        if (!RpgItemDataBridge.has(stack, ModDataComponents.EQUIPMENT_LEVEL)) {
            RpgItemDataBridge.set(stack, ModDataComponents.EQUIPMENT_LEVEL, 1);
        }
        if (!RpgItemDataBridge.has(stack, ModDataComponents.REFINE_LEVEL)) {
            RpgItemDataBridge.set(stack, ModDataComponents.REFINE_LEVEL, 0);
        }
        // Explicit tier 0 is used by early-game drops and must not be promoted on pickup or tooltip creation.
        if (!RpgItemDataBridge.has(stack, ModDataComponents.EQUIPMENT_TIER)) {
            EquipmentProgression.setTier(stack, EquipmentProgression.FIRST_JOB_TIER);
        }
    }
}
