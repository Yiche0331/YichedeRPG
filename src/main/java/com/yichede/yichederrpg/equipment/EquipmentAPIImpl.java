package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.equipment.*;
import com.yichede.yichederrpg.firearm.item.FirearmItem;
import com.yichede.yichederrpg.registry.ModAttachments;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgArmorBridge;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@SuppressWarnings("nullness")
public class EquipmentAPIImpl implements IEquipmentAPI {
    
    private final Map<String, Affix> affixes = new ConcurrentHashMap<>();
    private final Map<String, EquipmentType> customMappings = new ConcurrentHashMap<>();
    
    // ==================== Affix registration ====================
    
    @Override
    public void registerAffix(Affix affix) {
        affixes.put(affix.getStringId(), affix);
    }
    
    @Override
    public Optional<Affix> getAffix(String affixId) {
        Affix affix = affixes.get(affixId);
        if (affix != null) {
            return Optional.of(affix);
        }
        if (!affixId.contains(":")) {
            affix = affixes.get("yichederrpg:" + affixId);
            if (affix != null) {
                return Optional.of(affix);
            }
        }
        int separator = affixId.indexOf(':');
        if (separator >= 0 && separator + 1 < affixId.length()) {
            affix = affixes.get("yichederrpg:" + affixId.substring(separator + 1));
            if (affix != null) {
                return Optional.of(affix);
            }
        }
        return Optional.empty();
    }
    
    @Override
    public Collection<Affix> getAllAffixes() {
        return affixes.values();
    }
    
    @Override
    public List<AffixInstance> getAffixes(ItemStack equipment) {
        List<String> affixIds = RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.AFFIXES, List.of());
        List<Double> values = RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.AFFIX_VALUES, List.of());
        List<Integer> tiers = RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.AFFIX_TIERS, List.of());
        List<Double> bonusPercents = RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.AFFIX_BONUS_PERCENTS, List.of());
        List<Boolean> lockedFlags = RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.AFFIX_LOCKED, List.of());
        int equipmentLevel = Math.max(1, EquipmentLevelHelper.getTotalGrowthLevel(equipment));
        
        List<AffixInstance> result = new ArrayList<>();
        for (int i = 0; i < affixIds.size(); i++) {
            double value = i < values.size() ? values.get(i) : 0;
            int tier = i < tiers.size() ? tiers.get(i) : 0;
            double bonusPercent = i < bonusPercents.size() ? bonusPercents.get(i) : 0.0;
            boolean locked = i < lockedFlags.size() ? lockedFlags.get(i) : false;
            result.add(new AffixInstance(affixIds.get(i), value, equipmentLevel, tier, bonusPercent, locked));
        }
        return result;
    }
    
    @Override
    public void addAffix(ItemStack equipment, AffixInstance affix) {
        List<String> affixIds = new ArrayList<>(RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.AFFIXES, List.of()));
        List<Double> values = new ArrayList<>(RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.AFFIX_VALUES, List.of()));
        List<Integer> tiers = new ArrayList<>(RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.AFFIX_TIERS, List.of()));
        List<Double> bonusPercents = new ArrayList<>(RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.AFFIX_BONUS_PERCENTS, List.of()));
        List<Boolean> lockedFlags = new ArrayList<>(RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.AFFIX_LOCKED, List.of()));
        
        affixIds.add(affix.affixId());
        values.add(affix.value());
        tiers.add(affix.affixTier());
        bonusPercents.add(affix.bonusPercent());
        lockedFlags.add(affix.locked());
        
        RpgItemDataBridge.set(equipment, ModDataComponents.AFFIXES, affixIds);
        RpgItemDataBridge.set(equipment, ModDataComponents.AFFIX_VALUES, values);
        RpgItemDataBridge.set(equipment, ModDataComponents.AFFIX_TIERS, tiers);
        RpgItemDataBridge.set(equipment, ModDataComponents.AFFIX_BONUS_PERCENTS, bonusPercents);
        RpgItemDataBridge.set(equipment, ModDataComponents.AFFIX_LOCKED, lockedFlags);
        RpgItemDataBridge.set(equipment, ModDataComponents.IS_RPG_EQUIPMENT, true);
    }
    
    @Override
    public void removeAffix(ItemStack equipment, String affixId) {
        List<String> affixIds = new ArrayList<>(RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.AFFIXES, List.of()));
        List<Double> values = new ArrayList<>(RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.AFFIX_VALUES, List.of()));
        List<Integer> tiers = new ArrayList<>(RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.AFFIX_TIERS, List.of()));
        List<Double> bonusPercents = new ArrayList<>(RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.AFFIX_BONUS_PERCENTS, List.of()));
        List<Boolean> lockedFlags = new ArrayList<>(RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.AFFIX_LOCKED, List.of()));
        
        int index = affixIds.indexOf(affixId);
        if (index >= 0) {
            affixIds.remove(index);
            if (index < values.size()) {
                values.remove(index);
            }
            if (index < tiers.size()) {
                tiers.remove(index);
            }
            if (index < bonusPercents.size()) {
                bonusPercents.remove(index);
            }
            if (index < lockedFlags.size()) {
                lockedFlags.remove(index);
            }
            
            RpgItemDataBridge.set(equipment, ModDataComponents.AFFIXES, affixIds);
            RpgItemDataBridge.set(equipment, ModDataComponents.AFFIX_VALUES, values);
            RpgItemDataBridge.set(equipment, ModDataComponents.AFFIX_TIERS, tiers);
            RpgItemDataBridge.set(equipment, ModDataComponents.AFFIX_BONUS_PERCENTS, bonusPercents);
            RpgItemDataBridge.set(equipment, ModDataComponents.AFFIX_LOCKED, lockedFlags);
        }
    }
    
    @Override
    public void clearAffixes(ItemStack equipment) {
        RpgItemDataBridge.set(equipment, ModDataComponents.AFFIXES, List.of());
        RpgItemDataBridge.set(equipment, ModDataComponents.AFFIX_VALUES, List.of());
        RpgItemDataBridge.set(equipment, ModDataComponents.AFFIX_TIERS, List.of());
        RpgItemDataBridge.set(equipment, ModDataComponents.AFFIX_BONUS_PERCENTS, List.of());
        RpgItemDataBridge.set(equipment, ModDataComponents.AFFIX_LOCKED, List.of());
    }
    
    // Comment removed: encoding was corrupted.
    
    @Override
    public Rarity getRarity(ItemStack equipment) {
        int index = RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.RARITY, 0);
        return Rarity.fromIndex(index);
    }
    
    @Override
    public void setRarity(ItemStack equipment, Rarity rarity) {
        RpgItemDataBridge.set(equipment, ModDataComponents.RARITY, rarity.ordinal());
        RpgItemDataBridge.set(equipment, ModDataComponents.IS_RPG_EQUIPMENT, true);
    }
    
    @Override
    public boolean isRPGEquipment(ItemStack stack) {
        return RpgItemDataBridge.getOrDefault(stack, ModDataComponents.IS_RPG_EQUIPMENT, false);
    }
    
    // ==================== Reforge ====================
    
    @Override
    public void reforge(ItemStack equipment) {
        Rarity rarity = getRarity(equipment);
        clearAffixes(equipment);
        generateRandomAffixes(equipment, rarity);
    }
    
    @Override
    public void generateRandomAffixes(ItemStack equipment, Rarity rarity) {
        EquipmentType type = getEquipmentType(equipment);
        int equipmentLevel = resolveEquipmentLevel(equipment, rarity);
        EquipmentProfile profile = EquipmentProfileHelper.ensureProfile(equipment);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        
        // Comment removed: encoding was corrupted.
        List<Affix> prefixPool = affixes.values().stream()
                .filter(a -> a.getType() == AffixType.PREFIX)
                .filter(a -> !SpiritTemperingAffixHelper.isTemperingExclusive(a))
                .filter(a -> a.canApplyTo(equipment, type, rarity))
                // Comment removed: encoding was corrupted.
                .filter(a -> equipmentLevel >= a.getMinimumEquipLevel())
                .toList();
        
        List<Affix> suffixPool = affixes.values().stream()
                .filter(a -> a.getType() == AffixType.SUFFIX)
                .filter(a -> !SpiritTemperingAffixHelper.isTemperingExclusive(a))
                .filter(a -> a.canApplyTo(equipment, type, rarity))
                // Comment removed: encoding was corrupted.
                .filter(a -> equipmentLevel >= a.getMinimumEquipLevel())
                .toList();
        
        // Comment removed: encoding was corrupted.
        int[] prefixRange = rarity.getPrefixRange();
        int prefixCount = random.nextInt(prefixRange[0], prefixRange[1] + 1);
        prefixCount = Math.min(prefixCount, 3);
        addRandomAffixes(equipment, prefixPool, prefixCount, equipmentLevel, profile);
        
        // Comment removed: encoding was corrupted.
        int[] suffixRange = rarity.getSuffixRange();
        int suffixCount = random.nextInt(suffixRange[0], suffixRange[1] + 1);
        suffixCount = Math.min(suffixCount, 3);
        addRandomAffixes(equipment, suffixPool, suffixCount, equipmentLevel, profile);
        
        setRarity(equipment, rarity);
    }
    
    private int resolveEquipmentLevel(ItemStack equipment, Rarity rarity) {
        int storedLevel = RpgItemDataBridge.getOrDefault(equipment, ModDataComponents.EQUIPMENT_LEVEL, 0);
        if (storedLevel > 0) {
            EquipmentLevelHelper.setLevel(equipment, storedLevel);
            return Math.max(1, EquipmentLevelHelper.getTotalGrowthLevel(equipment));
        }
        int perRarity = Math.max(1, RPGConfig.INSTANCE.equipLevelPerRarity.get());
        int computed = Math.max(1, 1 + rarity.ordinal() * perRarity);
        EquipmentLevelHelper.setLevel(equipment, computed);
        return Math.max(1, EquipmentLevelHelper.getTotalGrowthLevel(equipment));
    }

    private double calculateBonusPercent(Affix affix, int equipmentLevel) {
        int baseLevel = Math.max(1, affix.getMinimumEquipLevel());
        int levelDelta = Math.max(0, equipmentLevel - baseLevel);
        double configBonus = RPGConfig.INSTANCE.bonusPercentPerEquipLevel.get();
        return levelDelta * (configBonus + affix.getExtraPercentPerLevel());
    }
    
    private void addRandomAffixes(ItemStack equipment, List<Affix> pool, int count, int equipmentLevel,
                                  EquipmentProfile profile) {
        if (pool.isEmpty() || count <= 0) {
            return;
        }

        List<Affix> remaining = new ArrayList<>(pool);
        for (int index = 0; index < count && !remaining.isEmpty(); index++) {
            List<Affix> candidates = remaining;
            if (index == 0) {
                List<Affix> primaryCandidates = remaining.stream()
                        .filter(affix -> EquipmentProfileStatHelper.matchesPrimaryAffinity(affix, profile))
                        .toList();
                if (!primaryCandidates.isEmpty()) {
                    candidates = primaryCandidates;
                }
            }

            Affix affix = selectWeightedAffix(candidates, profile);
            double bonusPercent = calculateBonusPercent(affix, equipmentLevel);
            addAffix(equipment, AffixInstance.random(affix, equipmentLevel, bonusPercent));
            remaining.remove(affix);
        }
    }

    private Affix selectWeightedAffix(List<Affix> candidates, EquipmentProfile profile) {
        double totalWeight = candidates.stream()
                .mapToDouble(affix -> adjustedAffixWeight(affix, profile))
                .sum();
        double roll = ThreadLocalRandom.current().nextDouble(totalWeight);
        double cursor = 0.0D;
        for (Affix affix : candidates) {
            cursor += adjustedAffixWeight(affix, profile);
            if (roll < cursor) {
                return affix;
            }
        }
        return candidates.get(candidates.size() - 1);
    }

    private double adjustedAffixWeight(Affix affix, EquipmentProfile profile) {
        return Math.max(1, affix.getWeight())
                * EquipmentProfileStatHelper.affixWeightMultiplier(affix, profile);
    }
    
    // ==================== Equipment type detection ====================
    
    @Override
    public EquipmentType getEquipmentType(ItemStack stack) {
        // Comment removed: encoding was corrupted.
        String itemId = stack.getItem().toString();
        if (customMappings.containsKey(itemId)) {
            return customMappings.get(itemId);
        }
        
        // Detect vanilla tool tags.
        if (stack.is(ItemTags.SWORDS)) return EquipmentType.SWORD;
        if (stack.is(ItemTags.AXES)) return EquipmentType.AXE;
        if (stack.is(ItemTags.SPEARS)) return EquipmentType.TRIDENT;
        if (stack.is(ItemTags.PICKAXES)) return EquipmentType.PICKAXE;
        if (stack.is(ItemTags.SHOVELS)) return EquipmentType.SHOVEL;
        if (stack.is(ItemTags.HOES)) return EquipmentType.HOE;
        
        // Detect vanilla armor tags.
        if (stack.is(ItemTags.HEAD_ARMOR)) return EquipmentType.HELMET;
        if (stack.is(ItemTags.CHEST_ARMOR)) return EquipmentType.CHESTPLATE;
        if (stack.is(ItemTags.LEG_ARMOR)) return EquipmentType.LEGGINGS;
        if (stack.is(ItemTags.FOOT_ARMOR)) return EquipmentType.BOOTS;
        
        // Detect custom weapon classes.
        Item item = stack.getItem();
        if (item instanceof FirearmItem) return EquipmentType.FIREARM;
        if (item instanceof BowItem) return EquipmentType.BOW;
        if (item instanceof CrossbowItem) return EquipmentType.CROSSBOW;
        if (item instanceof TridentItem) return EquipmentType.TRIDENT;
        var armorType = RpgArmorBridge.armorType(stack);
        if (armorType.isPresent()) {
            return switch (armorType.get()) {
                case HELMET -> EquipmentType.HELMET;
                case CHESTPLATE -> EquipmentType.CHESTPLATE;
                case LEGGINGS -> EquipmentType.LEGGINGS;
                case BOOTS -> EquipmentType.BOOTS;
                default -> EquipmentType.ARMOR;
            };
        }
        // Minecraft 1.21 adds mace support.
        if (item instanceof net.minecraft.world.item.MaceItem) return EquipmentType.MACE;
        if (item instanceof ShieldItem) return EquipmentType.SHIELD;
        
        return EquipmentType.OTHER;
    }
    
    @Override
    public void registerEquipmentTypeMapping(String itemId, EquipmentType type) {
        customMappings.put(itemId, type);
    }


    @Override
    public boolean isValidWeapon(ItemStack stack) {
        if (stack.isEmpty()) {
            return true;
        }

        EquipmentType type = getEquipmentType(stack);
        return type == EquipmentType.SWORD ||
               type == EquipmentType.AXE ||
               type == EquipmentType.BOW ||
               type == EquipmentType.CROSSBOW ||
               type == EquipmentType.FIREARM ||
               type == EquipmentType.TRIDENT ||
               type == EquipmentType.MACE;
    }
}
