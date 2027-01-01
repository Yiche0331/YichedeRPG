package com.yichede.yichederrpg.client;

import com.mojang.serialization.MapCodec;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.AccessoryEffectHelper;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.attribute.client.AttributeClientData;
import com.yichede.yichederrpg.client.gui.MobTargetOverlay;
import com.yichede.yichederrpg.client.renderer.CondensedChestItemModel;
import com.yichede.yichederrpg.equipment.BowDrawSpeedHelper;
import com.yichede.yichederrpg.monster.client.MonsterClientData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.client.event.RenderHudLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;

public class ClientSetup {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            YiCheDeRPG.LOGGER.info("Client setup initialized");
            AccessoryDynamicLightCompat.register();
            NeoForge.EVENT_BUS.register(VanillaHudHider.class);
        });
    }

    @SubscribeEvent
    public static void registerItemModelProperties(RegisterEvent event) {
        event.register(ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, ClientSetup::registerSpecialModels);
        event.register(ClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, ClientSetup::registerRangeSelectItemModelProperties);
        event.register(ClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, ClientSetup::registerConditionalItemModelProperties);
    }

    public static void registerSpecialModels(
            RegisterEvent.RegisterHelper<MapCodec<? extends SpecialModelRenderer.Unbaked<?>>> registry) {
        registry.register(Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "condensed_chest"), CondensedChestItemModel.MAP_CODEC);
    }

    public static void registerRangeSelectItemModelProperties(
            RegisterEvent.RegisterHelper<MapCodec<? extends RangeSelectItemModelProperty>> registry) {
        registry.register(Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "bow_pull"), RpgBowPullProperty.MAP_CODEC);
        registry.register(Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "crossbow_pull"), RpgCrossbowPullProperty.MAP_CODEC);
    }

    public static void registerConditionalItemModelProperties(
            RegisterEvent.RegisterHelper<MapCodec<? extends ConditionalItemModelProperty>> registry) {
        registry.register(Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "bow_pulling"), RpgBowPullingProperty.MAP_CODEC);
        registry.register(Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "crossbow_pulling"), RpgCrossbowPullingProperty.MAP_CODEC);
    }

    private static float bowPullProgress(ItemStack stack, @Nullable ClientLevel level,
                                         @Nullable LivingEntity entity, int seed) {
        if (entity == null) {
            return 0.0F;
        }
        if (isVirtualBowStack(entity, stack) && entity instanceof LocalPlayer player) {
            double bonus = BowDrawSpeedHelper.clampTotalPercent(AttributeClientData.get(AttributeTypes.BOW_DRAW_SPEED)
                    + AccessoryEffectHelper.getBowDrawSpeedBonusPercent(player));
            return BowDrawSpeedHelper.pullProgress(VirtualBowChargeClient.getUsedTicks(player), bonus);
        }
        if (isVisibleVirtualBowStack(entity, stack) && entity instanceof Player player) {
            return VisibleWeaponClientData.getBowDrawProgress(player);
        }
        if (entity.getUseItem() != stack) {
            return 0.0F;
        }
        int usedTicks = stack.getUseDuration(entity) - entity.getUseItemRemainingTicks();
        if (entity instanceof Player player) {
            double bonus = player == Minecraft.getInstance().player
                    ? BowDrawSpeedHelper.clampTotalPercent(AttributeClientData.get(AttributeTypes.BOW_DRAW_SPEED)
                            + AccessoryEffectHelper.getBowDrawSpeedBonusPercent(player))
                    : BowDrawSpeedHelper.getTotalDrawSpeedBonusPercent(player);
            return BowDrawSpeedHelper.pullProgress(usedTicks, bonus);
        }
        return Math.min(1.0F, usedTicks / (float) BowDrawSpeedHelper.BASE_FULL_DRAW_TICKS);
    }

    private static boolean isBowPulling(ItemStack stack, @Nullable LivingEntity entity) {
        return entity != null
                && ((entity.isUsingItem() && entity.getUseItem() == stack)
                        || isVirtualBowStack(entity, stack)
                        || isVisibleVirtualBowStack(entity, stack));
    }

    private static boolean isVirtualBowStack(LivingEntity entity, ItemStack stack) {
        if (!(entity instanceof LocalPlayer player) || player != Minecraft.getInstance().player) {
            return false;
        }
        if (!VirtualBowChargeClient.isCharging()) {
            return false;
        }
        ItemStack weapon = EquippedWeaponHelper.getEquippedWeapon(player);
        return !weapon.isEmpty() && (weapon == stack || ItemStack.matches(weapon, stack));
    }

    private static boolean isVisibleVirtualBowStack(LivingEntity entity, ItemStack stack) {
        if (!(entity instanceof Player player) || player == Minecraft.getInstance().player) {
            return false;
        }
        if (!VisibleWeaponClientData.isBowCharging(player)) {
            return false;
        }
        ItemStack weapon = VisibleWeaponClientData.getVisibleWeapon(player);
        return !weapon.isEmpty() && (weapon == stack || ItemStack.matches(weapon, stack));
    }

    private static float crossbowPullProgress(ItemStack stack, @Nullable ClientLevel level,
                                              @Nullable LivingEntity entity, int seed) {
        if (entity == null || CrossbowItem.isCharged(stack)) {
            return 0.0F;
        }
        if (isVirtualBowStack(entity, stack) && entity instanceof LocalPlayer player) {
            return Math.min(1.0F, VirtualBowChargeClient.getUsedTicks(player)
                    / (float) Math.max(1, CrossbowItem.getChargeDuration(stack, entity)));
        }
        if (isVisibleVirtualBowStack(entity, stack) && entity instanceof Player player) {
            return VisibleWeaponClientData.getBowDrawProgress(player);
        }
        if (entity.getUseItem() != stack) {
            return 0.0F;
        }
        return (float) (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks())
                / (float) Math.max(1, CrossbowItem.getChargeDuration(stack, entity));
    }

    private static boolean isCrossbowPulling(ItemStack stack, @Nullable LivingEntity entity) {
        return entity != null
                && !CrossbowItem.isCharged(stack)
                && ((entity.isUsingItem() && entity.getUseItem() == stack)
                        || isVirtualBowStack(entity, stack)
                        || isVisibleVirtualBowStack(entity, stack));
    }

    private static final class RpgBowPullProperty implements RangeSelectItemModelProperty {
        private static final MapCodec<RpgBowPullProperty> MAP_CODEC = MapCodec.unit(new RpgBowPullProperty());

        @Override
        public float get(ItemStack itemStack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
            LivingEntity entity = owner == null ? null : owner.asLivingEntity();
            return bowPullProgress(itemStack, level, entity, seed);
        }

        @Override
        public MapCodec<RpgBowPullProperty> type() {
            return MAP_CODEC;
        }
    }

    private static final class RpgCrossbowPullProperty implements RangeSelectItemModelProperty {
        private static final MapCodec<RpgCrossbowPullProperty> MAP_CODEC = MapCodec.unit(new RpgCrossbowPullProperty());

        @Override
        public float get(ItemStack itemStack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
            LivingEntity entity = owner == null ? null : owner.asLivingEntity();
            return crossbowPullProgress(itemStack, level, entity, seed);
        }

        @Override
        public MapCodec<RpgCrossbowPullProperty> type() {
            return MAP_CODEC;
        }
    }

    private static final class RpgBowPullingProperty implements ConditionalItemModelProperty {
        private static final MapCodec<RpgBowPullingProperty> MAP_CODEC = MapCodec.unit(new RpgBowPullingProperty());

        @Override
        public boolean get(ItemStack itemStack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed,
                           ItemDisplayContext displayContext) {
            return isBowPulling(itemStack, owner);
        }

        @Override
        public MapCodec<RpgBowPullingProperty> type() {
            return MAP_CODEC;
        }
    }

    private static final class RpgCrossbowPullingProperty implements ConditionalItemModelProperty {
        private static final MapCodec<RpgCrossbowPullingProperty> MAP_CODEC = MapCodec.unit(new RpgCrossbowPullingProperty());

        @Override
        public boolean get(ItemStack itemStack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed,
                           ItemDisplayContext displayContext) {
            return isCrossbowPulling(itemStack, owner);
        }

        @Override
        public MapCodec<RpgCrossbowPullingProperty> type() {
            return MAP_CODEC;
        }
    }

    public static class VanillaHudHider {

        @SubscribeEvent
        public static void onRenderGuiLayer(RenderHudLayerEvent.Pre event) {
            if (event.getName().equals(VanillaHudLayers.PLAYER_HEALTH)) {
                event.setCanceled(true);
            }
            if (event.getName().equals(VanillaHudLayers.FOOD_LEVEL)) {
                event.setCanceled(true);
            }
            if (event.getName().equals(VanillaHudLayers.ARMOR_LEVEL)) {
                event.setCanceled(true);
            }
            if (event.getName().equals(VanillaHudLayers.AIR_LEVEL)) {
                event.setCanceled(true);
            }
            if (event.getName().equals(VanillaHudLayers.EXPERIENCE_LEVEL)) {
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            com.yichede.yichederrpg.party.client.PartyClientData.clear();
            com.yichede.yichederrpg.progression.LifeProgressionClient.clear();
            com.yichede.yichederrpg.firearm.client.FirearmClientState.reset();
            com.yichede.yichederrpg.chaos.client.ChaosDaoFruitBeamRenderer.clear();
            AccessoryLightClientData.clear();
            VisibleWeaponClientData.clearAll();
            SwordFlightClientData.clear();
            ElementWingClientData.clear();
            MonsterClientData.clear();
            MobTargetOverlay.clearCaches();
        }
    }
}
