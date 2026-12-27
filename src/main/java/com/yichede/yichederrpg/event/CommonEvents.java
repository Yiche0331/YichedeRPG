package com.yichede.yichederrpg.event;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.LightCharmHelper;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.network.packet.SyncAccessoryLightPacket;
import com.yichede.yichederrpg.network.packet.SyncAccessoriesPacket;
import com.yichede.yichederrpg.network.packet.SyncSkillsPacket;
import com.yichede.yichederrpg.network.packet.SyncSwordFlightPacket;
import com.yichede.yichederrpg.network.packet.SyncVisibleBowChargePacket;
import com.yichede.yichederrpg.network.packet.SyncVisibleWeaponPacket;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.skill.skills.ElementWingFlightSkill;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;

public class CommonEvents {

    private static final String STARTER_SET_GIVEN_TAG = "yichederrpg:starter_set_given";
    private static final String STARTER_SET_ID = "starter_vitality";
    
    @SubscribeEvent
    public void onServerAboutToStart(ServerAboutToStartEvent event) {
        // 此處不執行世界相關操作，避免 Overworld 尚未加載造成的 NPE
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SyncSkillsPacket.sync(player);
            SyncAccessoriesPacket.sync(player);
            SyncAccessoryLightPacket.sync(player);
            SyncVisibleWeaponPacket.syncTrackingAndSelf(player);
            SyncVisibleBowChargePacket.syncTrackingAndSelf(player);
            SyncSwordFlightPacket.syncTrackingAndSelf(player);
            ElementWingFlightSkill.syncTrackingAndSelf(player);
            syncSwordFlightsTo(player);
            syncElementWingFlightsTo(player);
            giveStarterSetIfNeeded(player);
            unlockModCraftingRecipes(player);
            YiCheDeRPG.LOGGER.debug("玩家 {} 登入，已同步技能與飾品數據。", player.getName().getString());
        }
    }

    @SubscribeEvent
    public void onPlayerStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer target) {
            SyncAccessoryLightPacket.syncTo(viewer, target);
            SyncVisibleWeaponPacket.syncTo(viewer, target);
            SyncVisibleBowChargePacket.syncTo(viewer, target);
            SyncSwordFlightPacket.syncTo(viewer, target);
            ElementWingFlightSkill.syncTo(viewer, target);
        }
    }

    @SubscribeEvent
    public void onPlayerStopTracking(PlayerEvent.StopTracking event) {
        if (event.getEntity() instanceof ServerPlayer viewer && event.getTarget() instanceof ServerPlayer target) {
            SyncAccessoryLightPacket.clearFor(viewer, target.getUUID());
            SyncVisibleWeaponPacket.clearFor(viewer, target.getUUID());
            SyncVisibleBowChargePacket.clearFor(viewer, target.getUUID());
            SyncSwordFlightPacket.clearFor(viewer, target.getUUID());
            ElementWingFlightSkill.clearFor(viewer, target.getUUID());
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SyncAccessoriesPacket.sync(player);
            SyncAccessoryLightPacket.sync(player);
            SyncSwordFlightPacket.syncTrackingAndSelf(player);
            ElementWingFlightSkill.syncTrackingAndSelf(player);
            syncSwordFlightsTo(player);
            syncElementWingFlightsTo(player);
        }
    }

    @SubscribeEvent
    public void onPlayerContainerOpen(net.neoforged.neoforge.event.entity.player.PlayerContainerEvent.Open event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SyncAccessoriesPacket.sync(player);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            LightCharmHelper.tickLanternSlot(player);
        }
    }

    @SubscribeEvent
    public void onPlayerVoidDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || event.getHealthDamage() <= 0.0F
                || !event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return;
        }

        if (player.getRandom().nextDouble() >= 0.0001D) {
            return;
        }

        addOrDrop(player, new ItemStack(ModItems.CHAOS_ALCHEMY_FURNACE.get()));
        addOrDrop(player, new ItemStack(ModItems.NINE_TURN_REVIVAL_PILL_FORMULA.get()));
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.chaos_alchemy_furnace.void_reward")
                .withStyle(ChatFormatting.LIGHT_PURPLE), false);
    }


    private static void unlockModCraftingRecipes(ServerPlayer player) {
        List<RecipeHolder<?>> recipes = new ArrayList<>();
        for (RecipeHolder<?> holder : player.level().getServer().getRecipeManager().getRecipes()) {
            if (YiCheDeRPG.MOD_ID.equals(holder.id().identifier().getNamespace())
                    && holder.value().getType() == RecipeType.CRAFTING) {
                recipes.add(holder);
            }
        }
        player.awardRecipes(recipes);
    }

    private void giveStarterSetIfNeeded(ServerPlayer player) {
        StarterPackSavedData starterPacks = StarterPackSavedData.get(player.level().getServer());
        if (starterPacks.hasClaimed(player.getUUID()) || player.getPersistentData().getBooleanOr(STARTER_SET_GIVEN_TAG, false)) {
            starterPacks.markClaimed(player.getUUID());
            return;
        }

        addOrDrop(player, starterPiece(new ItemStack(Items.LEATHER_HELMET), "item.yichederrpg.starter_leather_helmet"));
        addOrDrop(player, starterPiece(new ItemStack(Items.LEATHER_CHESTPLATE), "item.yichederrpg.starter_leather_chestplate"));
        addOrDrop(player, starterPiece(new ItemStack(Items.LEATHER_LEGGINGS), "item.yichederrpg.starter_leather_leggings"));
        addOrDrop(player, starterPiece(new ItemStack(Items.LEATHER_BOOTS), "item.yichederrpg.starter_leather_boots"));
        addOrDrop(player, starterPiece(new ItemStack(Items.WOODEN_SWORD), "item.yichederrpg.starter_wooden_sword"));
        addOrDrop(player, new ItemStack(Items.BREAD, 3));
        player.getPersistentData().putBoolean(STARTER_SET_GIVEN_TAG, true);
        starterPacks.markClaimed(player.getUUID());
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.starter_pack_received"), false);
    }

    private ItemStack starterPiece(ItemStack stack, String translationKey) {
        stack.set(DataComponents.CUSTOM_NAME, Component.translatable(translationKey)
                .withStyle(net.minecraft.ChatFormatting.GREEN));
        RpgItemDataBridge.set(stack, ModDataComponents.IS_RPG_EQUIPMENT, true);
        RpgItemDataBridge.set(stack, ModDataComponents.RARITY, Rarity.COMMON.ordinal());
        RpgItemDataBridge.set(stack, ModDataComponents.EQUIPMENT_LEVEL, 1);
        RpgItemDataBridge.set(stack, ModDataComponents.SET_ID, STARTER_SET_ID);
        RpgItemDataBridge.set(stack, ModDataComponents.SET_MATERIAL, "leather");
        RpgItemDataBridge.set(stack, ModDataComponents.SET_ARCHETYPE, "vitality");
        return stack;
    }

    private void addOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
    }

    private void syncSwordFlightsTo(ServerPlayer viewer) {
        for (ServerPlayer target : viewer.level().getServer().getPlayerList().getPlayers()) {
            SyncSwordFlightPacket.syncTo(viewer, target);
        }
    }

    private void syncElementWingFlightsTo(ServerPlayer viewer) {
        for (ServerPlayer target : viewer.level().getServer().getPlayerList().getPlayers()) {
            ElementWingFlightSkill.syncTo(viewer, target);
        }
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        YiCheDeRPG.LOGGER.info("YiCheDe RPG System 伺服器啟動中...");
        
        MinecraftServer server = event.getServer();
        if (server == null) return;

        // 根據配置自動設定死亡不掉落
        if (RPGConfig.INSTANCE.keepInventoryOnDeath.get()) {
            try {
                GameRules rules = server.getGameRules();
                if (!rules.get(GameRules.KEEP_INVENTORY)) {
                    rules.set(GameRules.KEEP_INVENTORY, true, server);
                    YiCheDeRPG.LOGGER.info("已自動開啟死亡不掉落 (keepInventory) 遊戲規則。");
                }
            } catch (Exception e) {
                YiCheDeRPG.LOGGER.error("設定遊戲規則時發生錯誤", e);
            }
        }
    }
    
    @SubscribeEvent
    public void onPlayerContainerClose(net.neoforged.neoforge.event.entity.player.PlayerContainerEvent.Close event) {
        if (!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player)) {
            return;
        }
        
        // 檢查是否正在查看獎勵箱
        boolean viewing = player.getPersistentData().getBooleanOr("yichederrpg:viewing_rewards", false);
        
        if (viewing) {
            player.getPersistentData().remove("yichederrpg:viewing_rewards");
            
            // 獲取容器內剩餘物品
            net.minecraft.world.inventory.AbstractContainerMenu menu = event.getContainer();
            net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
            var registryAccess = player.registryAccess();
            
            // 遍歷容器槽位
            for (int i = 0; i < menu.slots.size(); i++) {
                net.minecraft.world.inventory.Slot slot = menu.getSlot(i);
                // 排除玩家背包區域，只保存「箱子」部分的物品
                if (slot.container != player.getInventory() && slot.hasItem()) {
                    // Using Codec for 1.21 compatibility
                    net.minecraft.world.item.ItemStack.CODEC.encodeStart(
                        registryAccess.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE),
                        slot.getItem()
                    ).result().ifPresent(list::add);
                }
            }
            
            // 更新剩餘獎勵
            if (list.isEmpty()) {
                player.getPersistentData().remove("yichederrpg:pending_rewards");
            } else {
                player.getPersistentData().put("yichederrpg:pending_rewards", list);
            }
        }
    }
}
