package com.yichede.yichederrpg.compat;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.equipment.EquipmentType;
import com.yichede.yichederrpg.attribute.AttributeContainer;
import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.equipment.EquipmentLevelHelper;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class ExternalModBridgeHandler {

    private ExternalModBridgeHandler() {
    }

    @SubscribeEvent
    public static void onItemPickup(ItemEntityPickupEvent.Post event) {
        if (!RPGConfig.INSTANCE.enableExternalPickupAffixBridge.get()) {
            return;
        }

        Player player = event.getPlayer();
        if (player == null || player.level().isClientSide()) {
            return;
        }

        ItemStack stack = event.getItemEntity().getItem();
        if (stack.isEmpty()) {
            return;
        }
        if (RpgItemDataBridge.getOrDefault(stack, ModDataComponents.EXTERNAL_BRIDGED, false)) {
            return;
        }

        Identifier itemId = RpgRegistryBridge.itemId(stack.getItem());
        if (itemId == null) {
            return;
        }

        String namespace = itemId.getNamespace().toLowerCase(Locale.ROOT);
        if (!isWhitelisted(namespace)) {
            return;
        }

        RPGSystemAPI.getEquipmentAPI().ifPresent(equipmentAPI -> {
            if (equipmentAPI.isRPGEquipment(stack)) {
                return;
            }

            EquipmentType type = equipmentAPI.getEquipmentType(stack);
            if (!isEquipmentTypeBridgeTarget(type)) {
                return;
            }

            Rarity rarity = inferRarity(itemId.getPath());
            int equipLevel = resolveEquipmentLevel(player);
            RpgItemDataBridge.set(stack, ModDataComponents.EQUIPMENT_LEVEL, equipLevel);
            boolean applyLegendaryRefineBonus = rarity == Rarity.LEGENDARY
                    && ThreadLocalRandom.current().nextDouble() < RPGConfig.INSTANCE.legendaryRefineBonusChance.get();
            equipmentAPI.generateRandomAffixes(stack, rarity);
            RpgItemDataBridge.set(stack, ModDataComponents.EXTERNAL_BRIDGED, true);

            if (YiCheDeRPG.LOGGER.isDebugEnabled()) {
                YiCheDeRPG.LOGGER.debug("[External Bridge] Applied RPG affixes to {} ({}) -> rarity={}, level={}, legendaryBonus={}",
                        itemId, type, rarity, equipLevel, applyLegendaryRefineBonus);
            }
        });
    }

    private static int resolveEquipmentLevel(Player player) {
        AttributeContainer attributes = RpgPlayerBridge.attributes(player);
        if (attributes == null) {
            return EquipmentLevelHelper.clampLevel(player.experienceLevel);
        }
        return EquipmentLevelHelper.clampLevel(attributes.getLevel());
    }

    private static boolean isWhitelisted(String namespace) {
        List<? extends String> list = RPGConfig.INSTANCE.externalEquipmentBridgeModWhitelist.get();
        if (list == null || list.isEmpty()) {
            return true;
        }
        for (String entry : list) {
            if (entry == null) {
                continue;
            }
            if (namespace.equals(entry.trim().toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isEquipmentTypeBridgeTarget(EquipmentType type) {
        return type.isWeapon() || type.isArmor() || type == EquipmentType.ARMOR || type == EquipmentType.RANGED || type == EquipmentType.MELEE;
    }

    private static Rarity inferRarity(String path) {
        String lower = path.toLowerCase(Locale.ROOT);
        if (containsAny(lower, "legendary", "mythic", "ancient", "relic")) {
            return Rarity.LEGENDARY;
        }
        if (containsAny(lower, "epic", "masterwork", "elite")) {
            return Rarity.EPIC;
        }
        if (containsAny(lower, "rare", "advanced", "refined")) {
            return Rarity.RARE;
        }
        if (containsAny(lower, "uncommon", "improved")) {
            return Rarity.UNCOMMON;
        }
        return Rarity.COMMON;
    }

    private static boolean containsAny(String text, String... words) {
        for (String word : words) {
            if (text.contains(word)) {
                return true;
            }
        }
        return false;
    }
}
