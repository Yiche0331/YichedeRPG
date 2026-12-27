package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.api.attribute.AttributeModifier;
import com.yichede.yichederrpg.api.equipment.AffixInstance;
import com.yichede.yichederrpg.attribute.AttributeAPIImpl;
import com.yichede.yichederrpg.attribute.AttributeContainer;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.equipment.potential.PotentialSystem;
import com.yichede.yichederrpg.item.RiftHunterBowItem;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.api.equipment.EquipmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@SuppressWarnings("null")
public class EquipmentAttributeApplier {

    private static final int OFFHAND_SLOT_INDEX = 5;
    private static final int MAINHAND_SLOT_INDEX = 4;
    private static final double OFFHAND_DAGGER_ATTRIBUTE_SCALE = 0.5D;
    
    private final EquipmentAPIImpl equipmentAPI;
    private final AttributeAPIImpl attributeAPI;
    private final Map<UUID, Integer> equipmentFingerprints = new HashMap<>();
    
    public EquipmentAttributeApplier(EquipmentAPIImpl equipmentAPI, AttributeAPIImpl attributeAPI) {
        this.equipmentAPI = equipmentAPI;
        this.attributeAPI = attributeAPI;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) {
            refreshPlayerAttributes(player);
            equipmentFingerprints.put(player.getUUID(), equipmentFingerprint(player));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) {
            refreshPlayerAttributes(player);
            equipmentFingerprints.put(player.getUUID(), equipmentFingerprint(player));
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        equipmentFingerprints.remove(event.getEntity().getUUID());
    }
    
    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        // 每 20 tick 執行一次
        if (player.tickCount % 20 != 0) {
            return;
        }

        int fingerprint = equipmentFingerprint(player);
        Integer previous = equipmentFingerprints.put(player.getUUID(), fingerprint);
        if (previous == null || previous.intValue() != fingerprint) {
            refreshPlayerAttributes(player);
        }
    }

    private int equipmentFingerprint(Player player) {
        List<ItemStack> equipped = collectEquipped(player);
        int result = 1;
        for (ItemStack stack : equipped) {
            ItemStack normalized = stack.copy();
            if (!normalized.isEmpty()) {
                normalized.setCount(1);
                if (normalized.isDamageableItem()) {
                    normalized.setDamageValue(0);
                }
            }
            result = 31 * result + ItemStack.hashItemAndComponents(normalized);
            result = 31 * result + (stack.isEmpty() || EquipmentSetHelper.canUse(player, stack) ? 1 : 0);
        }
        return 31 * result + RpgPlayerBridge.attributes(player).getLevel();
    }

    private List<ItemStack> collectEquipped(Player player) {
        List<ItemStack> equipped = new ArrayList<>();
        equipped.add(player.getItemBySlot(EquipmentSlot.HEAD));
        equipped.add(player.getItemBySlot(EquipmentSlot.CHEST));
        equipped.add(player.getItemBySlot(EquipmentSlot.LEGS));
        equipped.add(player.getItemBySlot(EquipmentSlot.FEET));
        equipped.add(EquippedWeaponHelper.getPrimaryWeapon(player));
        equipped.add(player.getOffhandItem());
        return equipped;
    }

    private void refreshPlayerAttributes(Player player) {
        var container = RpgPlayerBridge.attributes(player);
        
        // 1) 清除舊的 affix 修飾
        attributeAPI.getDefinitions().keySet().forEach(attrId -> {
            List<AttributeModifier> mods = new ArrayList<>(container.getModifiers(attrId));
            for (AttributeModifier mod : mods) {
                Identifier id = mod.id();
                if (id.getNamespace().equals(YiCheDeRPG.MOD_ID) && (
                        id.getPath().startsWith("affix_") ||
                        id.getPath().startsWith("refine_") ||
                        id.getPath().startsWith("set_") ||
                        id.getPath().startsWith("fixed_bonus_") ||
                        id.getPath().startsWith("potential_") ||
                        id.getPath().startsWith("equiplevel_") ||
                        id.getPath().startsWith("vanilla_mainhand_") ||
                        id.getPath().startsWith("vanilla_offhand_"))) {
                    container.removeModifier(attrId, id);
                }
            }
        });
        
        // 2) 收集當前裝備的詞綴並套用
        List<ItemStack> equipped = collectEquipped(player);
        
        int slotIndex = 0;
        for (ItemStack stack : equipped) {
            if (stack.isEmpty()) {
                slotIndex++;
                continue;
            }
            if (slotIndex == MAINHAND_SLOT_INDEX) {
                applyVanillaMainHandModifier(container, stack);
            }
            if (!equipmentAPI.isRPGEquipment(stack)) {
                slotIndex++;
                continue;
            }
            boolean offhandSlot = slotIndex == OFFHAND_SLOT_INDEX;
            if (offhandSlot && !RiftGuardianWeaponHelper.isAssassinDagger(stack)) {
                slotIndex++;
                continue;
            }
            if (!EquipmentSetHelper.canUse(player, stack)) {
                slotIndex++;
                continue;
            }
            double modifierScale = offhandSlot ? OFFHAND_DAGGER_ATTRIBUTE_SCALE : 1.0D;
            if (offhandSlot) {
                applyVanillaOffhandDaggerModifier(container, stack, modifierScale);
            }
            
            List<AffixInstance> affixes = equipmentAPI.getAffixes(stack);
            for (int i = 0; i < affixes.size(); i++) {
                AffixInstance inst = affixes.get(i);
                final int currentSlot = slotIndex;
                final int affixIndex = i;
                equipmentAPI.getAffix(inst.affixId()).ifPresent(affix -> {
                    affix.getAttributeModifiers(stack, inst.effectiveValue(), (attrId, modifier) -> {
                        // 使用 slot 與序號避免覆蓋
                        Identifier newId = Identifier.fromNamespaceAndPath(
                                YiCheDeRPG.MOD_ID, "affix_" + attrId + "_s" + currentSlot + "_" + affixIndex);
                        AttributeModifier modWithId = new AttributeModifier(
                                newId,
                                modifier.value() * modifierScale,
                                modifier.operation(),
                                modifier.priority()
                        );
                        container.addModifier(attrId, modWithId);
                    });
                });
            }
            applyRefineModifier(container, stack, slotIndex, modifierScale);
            applyEquipmentLevelModifier(container, stack, slotIndex, modifierScale);
            FixedEquipmentBonusHelper.applyModifiers(container, stack, slotIndex, modifierScale);
            applyRiftGuardianWeaponModifier(container, stack, slotIndex, modifierScale);
            applyRiftHunterBowModifier(container, stack, slotIndex, modifierScale);
            PotentialSystem.applyModifiers(container, stack, slotIndex, modifierScale);
            slotIndex++;
        }
        applyStarterSetModifier(container, player);
        applyFirstJobStarterSetModifier(container, player);
    }

    private void applyVanillaMainHandModifier(AttributeContainer container, ItemStack stack) {
        double attackDamage = VanillaMainHandAttributeHelper.attackDamageBonus(stack);
        if (Math.abs(attackDamage) <= 0.0001D) {
            return;
        }
        Identifier id = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "vanilla_mainhand_attack_damage");
        container.addModifier(AttributeTypes.PHYSICAL_ATTACK, AttributeModifier.additive(id, attackDamage));
    }

    private void applyVanillaOffhandDaggerModifier(AttributeContainer container, ItemStack stack, double modifierScale) {
        double attackDamage = VanillaMainHandAttributeHelper.attackDamageBonus(stack) * modifierScale;
        if (Math.abs(attackDamage) <= 0.0001D) {
            return;
        }
        Identifier id = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "vanilla_offhand_dagger_attack_damage");
        container.addModifier(AttributeTypes.PHYSICAL_ATTACK, AttributeModifier.additive(id, attackDamage));
    }

    private void applyStarterSetModifier(AttributeContainer container, Player player) {
        boolean active = EquipmentSetHelper.collectSetCounts(player).stream()
                .anyMatch(info -> "starter_vitality".equals(info.setId()) && info.pieceCount() >= 4);
        if (!active) {
            return;
        }

        Identifier id = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "set_starter_vitality_all_attributes");
        container.addModifier(AttributeTypes.STRENGTH, AttributeModifier.additive(id, 1.0));
        container.addModifier(AttributeTypes.AGILITY, AttributeModifier.additive(id, 1.0));
        container.addModifier(AttributeTypes.VITALITY, AttributeModifier.additive(id, 1.0));
        container.addModifier(AttributeTypes.INTELLIGENCE, AttributeModifier.additive(id, 1.0));
        container.addModifier(AttributeTypes.LUCK, AttributeModifier.additive(id, 1.0));
    }

    private void applyFirstJobStarterSetModifier(AttributeContainer container, Player player) {
        EquipmentSetHelper.SetInfo activeSet = EquipmentSetHelper.collectSetCounts(player).stream()
                .filter(info -> EquipmentProgression.isFirstJobStarterSetId(info.setId()) && info.pieceCount() >= 4)
                .findFirst()
                .orElse(null);
        if (activeSet == null) {
            return;
        }

        String setKey = activeSet.setId();
        int starterTier = EquipmentProgression.classStarterTier(setKey);
        double allStats = switch (starterTier) {
            case EquipmentProgression.SECOND_JOB_TIER -> 5.0D;
            case EquipmentProgression.THIRD_JOB_TIER -> 8.0D;
            default -> 3.0D;
        };
        double health = switch (starterTier) {
            case EquipmentProgression.SECOND_JOB_TIER -> 140.0D;
            case EquipmentProgression.THIRD_JOB_TIER -> 220.0D;
            default -> 80.0D;
        };
        double resource = switch (starterTier) {
            case EquipmentProgression.SECOND_JOB_TIER -> 70.0D;
            case EquipmentProgression.THIRD_JOB_TIER -> 110.0D;
            default -> 40.0D;
        };
        addSetModifier(container, AttributeTypes.STRENGTH, setKey, "strength", allStats);
        addSetModifier(container, AttributeTypes.AGILITY, setKey, "agility", allStats);
        addSetModifier(container, AttributeTypes.VITALITY, setKey, "vitality", allStats);
        addSetModifier(container, AttributeTypes.INTELLIGENCE, setKey, "intelligence", allStats);
        addSetModifier(container, AttributeTypes.LUCK, setKey, "luck", allStats);
        addSetModifier(container, AttributeTypes.MAX_HEALTH, setKey, "health", health);
        addSetModifier(container, AttributeTypes.MAX_MANA, setKey, "mana", resource);
        addSetModifier(container, AttributeTypes.MAX_STAMINA, setKey, "stamina", resource);
    }

    private void addSetModifier(AttributeContainer container, String attributeId, String setId, String suffix, double value) {
        Identifier id = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID,
                "set_" + setId + "_" + suffix);
        container.addModifier(attributeId, AttributeModifier.additive(id, value));
    }

    private void applyRefineModifier(AttributeContainer container, ItemStack stack, int slotIndex, double modifierScale) {
        int level = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.REFINE_LEVEL, 0);
        if (level <= 0) {
            return;
        }

        EquipmentType type = equipmentAPI.getEquipmentType(stack);
        var bonus = type.isWeapon()
                ? com.yichede.yichederrpg.api.refine.RefineBonus.forWeapon(level)
                : type.isArmor()
                    ? com.yichede.yichederrpg.api.refine.RefineBonus.forArmor(level)
                    : com.yichede.yichederrpg.api.refine.RefineBonus.NONE;

        if (type.isWeapon() && !RiftGuardianWeaponHelper.isSpellStaff(stack)) {
            // 武器：攻擊加成採用百分比（乘算）
            double attackPct = bonus.attackBonus() / 100.0;
            Identifier attackId = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "refine_attack_pct_s" + slotIndex);
            container.addModifier(AttributeTypes.PHYSICAL_ATTACK, AttributeModifier.multiplyBase(attackId, attackPct * modifierScale));

            // 保留原有攻擊速度線性加成（每級 0.05）
            double attackSpeedBonus = level * 0.05;
            Identifier attackSpeedId = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "refine_attack_speed_s" + slotIndex);
            container.addModifier(AttributeTypes.ATTACK_SPEED, AttributeModifier.additive(attackSpeedId, attackSpeedBonus * modifierScale));

            if (level >= 15) {
                Identifier extraSpeedId = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "refine_speed_15_s" + slotIndex);
                container.addModifier(AttributeTypes.ATTACK_SPEED, AttributeModifier.additive(extraSpeedId, 5.0 * modifierScale));
            }
        } else if (type.isWeapon()) {
            double attackPct = bonus.attackBonus() / 100.0;
            Identifier magicAttackId = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "refine_magic_attack_pct_s" + slotIndex);
            container.addModifier(AttributeTypes.MAGIC_ATTACK, AttributeModifier.multiplyBase(magicAttackId, attackPct * modifierScale));

            double cooldownBonus = level * 0.05;
            Identifier cooldownId = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "refine_staff_cooldown_s" + slotIndex);
            container.addModifier(AttributeTypes.COOLDOWN_REDUCTION, AttributeModifier.additive(cooldownId, cooldownBonus * modifierScale));
        } else if (type.isArmor()) {
            // 防具：使用 RefineBonus 規則（百分比）
            double defPct = bonus.defenseBonus() / 100.0;
            double hpPct = bonus.healthBonus() / 100.0;
            double reductionPct = bonus.damageReduction() / 100.0;

            if (defPct > 0) {
                Identifier defId = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "refine_def_pct_s" + slotIndex);
                container.addModifier(AttributeTypes.DEFENSE, AttributeModifier.multiplyBase(defId, defPct * modifierScale));
            }
            if (hpPct > 0) {
                Identifier hpId = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "refine_hp_pct_s" + slotIndex);
                container.addModifier(AttributeTypes.MAX_HEALTH, AttributeModifier.multiplyBase(hpId, hpPct * modifierScale));
            }
            if (reductionPct > 0) {
                Identifier redId = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "refine_reduction_pct_s" + slotIndex);
                container.addModifier(AttributeTypes.PHYSICAL_REDUCTION, AttributeModifier.additive(redId, reductionPct * modifierScale));
            }
        }
    }
    private void applyEquipmentLevelModifier(AttributeContainer container, ItemStack stack, int slotIndex, double modifierScale) {
        int level = EquipmentLevelHelper.getTotalGrowthLevel(stack);
        if (level <= 0) {
            return;
        }

        EquipmentType type = equipmentAPI.getEquipmentType(stack);
        String typeTag = type.name().toLowerCase(Locale.ROOT);

        // 武器：穿戴等級 × 1.5 → 直接加到物理攻擊
        if (type.isWeapon() && !RiftGuardianWeaponHelper.usesDedicatedLevelBonus(stack)) {
            addLevelModifier(container, AttributeTypes.PHYSICAL_ATTACK, level * 1.5 * modifierScale, typeTag, "equip_attack", slotIndex);
        }

        // 盔甲：依部位套用不同係數
        switch (type) {
            case HELMET -> {
                addLevelModifier(container, AttributeTypes.DEFENSE, level * 0.2 * modifierScale, typeTag, "equip_def", slotIndex);
                addLevelModifier(container, AttributeTypes.MAX_HEALTH, level * 0.2 * modifierScale, typeTag, "equip_health", slotIndex);
            }
            case CHESTPLATE -> {
                addLevelModifier(container, AttributeTypes.DEFENSE, level * 0.5 * modifierScale, typeTag, "equip_def", slotIndex);
                addLevelModifier(container, AttributeTypes.MAX_HEALTH, level * 0.4 * modifierScale, typeTag, "equip_health", slotIndex);
            }
            case LEGGINGS -> {
                addLevelModifier(container, AttributeTypes.DEFENSE, level * 0.3 * modifierScale, typeTag, "equip_def", slotIndex);
                addLevelModifier(container, AttributeTypes.MAX_HEALTH, level * 0.3 * modifierScale, typeTag, "equip_health", slotIndex);
            }
            case BOOTS -> {
                addLevelModifier(container, AttributeTypes.DEFENSE, level * 0.2 * modifierScale, typeTag, "equip_def", slotIndex);
                addLevelModifier(container, AttributeTypes.MOVE_SPEED, level * 0.1 * modifierScale, typeTag, "equip_movespeed", slotIndex);
            }
            default -> {
                // 其他裝備不套用穿戴等級的防禦/生命/移速
            }
        }
    }

    private void addLevelModifier(AttributeContainer container, String attributeId, double value, String typeTag, String suffix, int slotIndex) {
        if (value <= 0) {
            return;
        }
        Identifier id = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID,
                "equiplevel_" + typeTag + "_" + suffix + "_s" + slotIndex);
        container.addModifier(attributeId, AttributeModifier.additive(id, value));
    }

    private void applyRiftHunterBowModifier(AttributeContainer container, ItemStack stack, int slotIndex, double modifierScale) {
        if (!(stack.getItem() instanceof RiftHunterBowItem)) {
            return;
        }
        addLevelModifier(container, AttributeTypes.BOW_DRAW_SPEED,
                RiftHunterBowHelper.FIXED_DRAW_SPEED_PERCENT * modifierScale,
                "rift_hunter_bow", "fixed_draw_speed", slotIndex);
    }

    private void applyRiftGuardianWeaponModifier(AttributeContainer container, ItemStack stack, int slotIndex, double modifierScale) {
        int level = EquipmentLevelHelper.getTotalGrowthLevel(stack);
        if (level <= 0) {
            return;
        }
        String weaponId = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.RIFT_GUARDIAN_WEAPON_ID, "");
        if (weaponId.isBlank()) {
            return;
        }
        int bonusIndex = 0;
        for (RiftGuardianWeaponHelper.AttributeBonus bonus : RiftGuardianWeaponHelper.getIntrinsicBonuses(weaponId, level)) {
            addLevelModifier(container, bonus.attributeId(), bonus.value() * modifierScale, weaponId,
                    "intrinsic_" + bonusIndex, slotIndex);
            bonusIndex++;
        }
    }
}
