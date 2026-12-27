package com.yichede.yichederrpg.accessory;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.attribute.AttributeModifier;
import com.yichede.yichederrpg.attribute.AttributeAPIImpl;
import com.yichede.yichederrpg.attribute.AttributeContainer;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class AccessoryAttributeApplier {

    private static final String MODIFIER_PREFIX = "accessory_";

    private final AttributeAPIImpl attributeAPI;
    private final Map<UUID, Integer> accessoryFingerprints = new HashMap<>();

    public AccessoryAttributeApplier(AttributeAPIImpl attributeAPI) {
        this.attributeAPI = attributeAPI;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) {
            refreshPlayerAttributes(player);
            accessoryFingerprints.put(player.getUUID(), accessoryFingerprint(player));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) {
            refreshPlayerAttributes(player);
            accessoryFingerprints.put(player.getUUID(), accessoryFingerprint(player));
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        accessoryFingerprints.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % 20 != 0) {
            return;
        }
        int fingerprint = accessoryFingerprint(player);
        Integer previous = accessoryFingerprints.put(player.getUUID(), fingerprint);
        if (previous == null || previous.intValue() != fingerprint) {
            refreshPlayerAttributes(player);
        }
    }

    private int accessoryFingerprint(Player player) {
        AccessoryContainer accessories = RpgPlayerBridge.accessories(player);
        int result = 1;
        for (int slot : new int[]{AccessoryContainer.SLOT_NECKLACE, AccessoryContainer.SLOT_RING}) {
            ItemStack normalized = accessories.getItem(slot).copy();
            if (!normalized.isEmpty()) {
                normalized.setCount(1);
            }
            result = 31 * result + ItemStack.hashItemAndComponents(normalized);
        }
        double ratio = player.getMaxHealth() <= 0.0 ? 1.0 : player.getHealth() / player.getMaxHealth();
        int dynamicState = (ratio > 0.80 ? 1 : 0) | (ratio < 0.30 ? 2 : 0) | (ratio < 0.35 ? 4 : 0);
        return 31 * result + dynamicState;
    }

    private void refreshPlayerAttributes(Player player) {
        AttributeContainer container = RpgPlayerBridge.attributes(player);
        clearAccessoryModifiers(container);

        AccessoryContainer accessories = RpgPlayerBridge.accessories(player);
        applyItemBonuses(container, accessories.getItem(AccessoryContainer.SLOT_NECKLACE), AccessoryContainer.SLOT_NECKLACE);
        applyItemBonuses(container, accessories.getItem(AccessoryContainer.SLOT_RING), AccessoryContainer.SLOT_RING);
        applyDynamicBonuses(container, player, accessories);
    }

    private void clearAccessoryModifiers(AttributeContainer container) {
        attributeAPI.getDefinitions().keySet().forEach(attrId -> {
            List<AttributeModifier> modifiers = new ArrayList<>(container.getModifiers(attrId));
            for (AttributeModifier modifier : modifiers) {
                Identifier id = modifier.id();
                if (id.getNamespace().equals(YiCheDeRPG.MOD_ID) && id.getPath().startsWith(MODIFIER_PREFIX)) {
                    container.removeModifier(attrId, id);
                }
            }
        });
    }

    private void applyItemBonuses(AttributeContainer container, ItemStack stack, int slotIndex) {
        AccessoryDefinition.fromStack(stack).ifPresent(definition -> {
            List<AccessoryDefinition.AttributeBonus> bonuses = definition.attributeBonuses();
            for (int i = 0; i < bonuses.size(); i++) {
                AccessoryDefinition.AttributeBonus bonus = bonuses.get(i);
                Identifier id = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID,
                        MODIFIER_PREFIX + definition.id() + "_s" + slotIndex + "_" + i);
                container.addModifier(bonus.attributeId(), bonus.toModifier(id));
            }
        });
    }

    private void applyDynamicBonuses(AttributeContainer container, Player player, AccessoryContainer accessories) {
        ItemStack ring = accessories.getItem(AccessoryContainer.SLOT_RING);
        if (AccessoryDefinition.isAccessoryId(ring, AccessoryDefinition.ID_WARBREAKER_RING)) {
            double healthRatio = player.getMaxHealth() <= 0.0 ? 1.0 : player.getHealth() / player.getMaxHealth();
            if (healthRatio > 0.80) {
                Identifier id = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID,
                        MODIFIER_PREFIX + "warbreaker_high_health_attack");
                container.addModifier(AttributeTypes.PHYSICAL_ATTACK, AttributeModifier.multiplyBase(id, 0.08));
            }
            if (healthRatio < 0.30) {
                Identifier id = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID,
                        MODIFIER_PREFIX + "warbreaker_low_health_crit");
                container.addModifier(AttributeTypes.CRIT_RATE, AttributeModifier.additive(id, 5.0));
            }
        }

        if (AccessorySpecialEffectHandler.hasActiveSet(accessories, AccessoryDefinition.SET_ABYSS_SIPHON)) {
            double healthRatio = player.getMaxHealth() <= 0.0 ? 1.0 : player.getHealth() / player.getMaxHealth();
            if (healthRatio < 0.35) {
                Identifier physicalId = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID,
                        MODIFIER_PREFIX + "abyss_siphon_low_health_physical_lifesteal");
                Identifier magicId = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID,
                        MODIFIER_PREFIX + "abyss_siphon_low_health_magic_lifesteal");
                container.addModifier(AttributeTypes.PHYSICAL_LIFESTEAL, AttributeModifier.additive(physicalId, 2.0));
                container.addModifier(AttributeTypes.MAGIC_LIFESTEAL, AttributeModifier.additive(magicId, 2.0));
            }
        }
    }
}
