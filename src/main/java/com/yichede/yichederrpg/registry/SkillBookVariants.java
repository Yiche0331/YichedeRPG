package com.yichede.yichederrpg.registry;

import com.yichede.yichederrpg.platform.RpgItemDataBridge;

import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.skill.SkillClassRequirementHelper;
import com.yichede.yichederrpg.skill.SkillProgressionTiers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

import java.util.List;
import java.util.Set;

public final class SkillBookVariants {

    public record SkillBookEntry(String skillId, Rarity rarity) {}

    public enum Series {
        SP,
        MP
    }

    private static final int CUSTOM_MODEL_DATA_BASE = 42100;
    private static final Set<String> FALLBACK_SP_SKILLS = Set.of(
            "yichederrpg:arrow_rain",
            "yichederrpg:blade_storm",
            "yichederrpg:berserk",
            "yichederrpg:poison_touch",
            "yichederrpg:critical_strike",
            "yichederrpg:armor_break",
            "yichederrpg:evasion",
            "yichederrpg:iron_will",
            "yichederrpg:battle_focus",
            "yichederrpg:precision_shot",
            "yichederrpg:steady_aim",
            "yichederrpg:piercing_shot",
            "yichederrpg:charged_shot",
            "yichederrpg:binding_trap",
            "yichederrpg:retreat_roll",
            "yichederrpg:tracking_shot",
            "yichederrpg:marksman",
            "yichederrpg:steady_grip",
            "yichederrpg:spirit_round",
            "yichederrpg:overcharged_shot",
            "yichederrpg:spirit_bullet_sweep",
            "yichederrpg:startrail_bullet_rain",
            "yichederrpg:heartpiercer_snipe",
            "yichederrpg:formation_breaker_grenade",
            "yichederrpg:echo_ricochet",
            "yichederrpg:bullet_storm",
            "yichederrpg:judgment_gun_array",
            "yichederrpg:point_blank_blast",
            "yichederrpg:thorns",
            "yichederrpg:dual_wield_combo",
            "yichederrpg:backstab_mastery",
            "yichederrpg:bleeding_cut",
            "yichederrpg:execution",
            "yichederrpg:shadow_step",
            "yichederrpg:smoke_bomb",
            "yichederrpg:assassins_mark",
            "yichederrpg:sonic_throw",
            "yichederrpg:courage_slash",
            "yichederrpg:ground_stomp",
            "yichederrpg:stone_throw",
            "yichederrpg:mighty_strike",
            "yichederrpg:jump_slash",
            "yichederrpg:sunder_slash",
            "yichederrpg:charge_slash",
            "yichederrpg:ground_cleave",
            "yichederrpg:whirlwind_slash",
            "yichederrpg:battle_cry",
            "yichederrpg:ironwall_stance",
            "yichederrpg:execute_slash",
            "yichederrpg:heaven_splitter",
            "yichederrpg:guardian_oath",
            "yichederrpg:radiant_sword_domain",
            "yichederrpg:titan_breaker",
            "yichederrpg:void_chain_slash",
            "yichederrpg:shadow_lotus",
            "yichederrpg:nightfall_execution",
            "yichederrpg:gale_piercer",
            "yichederrpg:storm_arrow_volley",
            "yichederrpg:falcon_focus"
    );
    private static final Set<String> FALLBACK_MP_SKILLS = Set.of(
            "yichederrpg:holy_counter",
            "yichederrpg:heal",
            "yichederrpg:mana_shield",
            "yichederrpg:frost_aura",
            "yichederrpg:mana_drain",
            "yichederrpg:thunder_strike",
            "yichederrpg:flame_enchant",
            "yichederrpg:explosive_impact",
            "yichederrpg:mana_bolt",
            "yichederrpg:fireball_spell",
            "yichederrpg:lightning_spell",
            "yichederrpg:freeze_spell",
            "yichederrpg:tornado_spell",
            "yichederrpg:earth_spike",
            "yichederrpg:furious_thunder",
            "yichederrpg:blizzard_spell",
            "yichederrpg:meteor_spell",
            "yichederrpg:sword_flight",
            "yichederrpg:wind_wings",
            "yichederrpg:spirit_aura_wings",
            "yichederrpg:shadow_wings",
            "yichederrpg:thunder_wings",
            "yichederrpg:arcane_lance",
            "yichederrpg:gravity_well",
            "yichederrpg:mana_barrier"
    );

    private static final List<SkillBookEntry> ENTRIES = List.of(
            new SkillBookEntry("yichederrpg:life_steal", Rarity.UNCOMMON),
            new SkillBookEntry("yichederrpg:health_regen", Rarity.RARE),
            new SkillBookEntry("yichederrpg:thorns", Rarity.COMMON),
            new SkillBookEntry("yichederrpg:holy_counter", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:heal", Rarity.UNCOMMON),
            new SkillBookEntry("yichederrpg:arrow_rain", Rarity.UNCOMMON),
            new SkillBookEntry("yichederrpg:blade_storm", Rarity.RARE),
            new SkillBookEntry("yichederrpg:berserk", Rarity.RARE),
            new SkillBookEntry("yichederrpg:mana_shield", Rarity.RARE),
            new SkillBookEntry("yichederrpg:poison_touch", Rarity.UNCOMMON),
            new SkillBookEntry("yichederrpg:combo_master", Rarity.UNCOMMON),
            new SkillBookEntry("yichederrpg:frost_aura", Rarity.RARE),
            new SkillBookEntry("yichederrpg:indomitable_will", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:critical_strike", Rarity.RARE),
            new SkillBookEntry("yichederrpg:treasure_hunter", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:mana_drain", Rarity.RARE),
            new SkillBookEntry("yichederrpg:experience_master", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:thunder_strike", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:armor_break", Rarity.UNCOMMON),
            new SkillBookEntry("yichederrpg:evasion", Rarity.RARE),
            new SkillBookEntry("yichederrpg:iron_will", Rarity.UNCOMMON),
            new SkillBookEntry("yichederrpg:flame_enchant", Rarity.UNCOMMON),
            new SkillBookEntry("yichederrpg:battle_focus", Rarity.RARE),
            new SkillBookEntry("yichederrpg:berserker_soul", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:precision_shot", Rarity.RARE),
            new SkillBookEntry("yichederrpg:steady_aim", Rarity.RARE),
            new SkillBookEntry("yichederrpg:piercing_shot", Rarity.UNCOMMON),
            new SkillBookEntry("yichederrpg:explosive_impact", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:marksman", Rarity.LEGENDARY),
            new SkillBookEntry("yichederrpg:fireball_spell", Rarity.RARE),
            new SkillBookEntry("yichederrpg:lightning_spell", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:freeze_spell", Rarity.RARE),
            new SkillBookEntry("yichederrpg:tornado_spell", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:earth_spike", Rarity.RARE),
            new SkillBookEntry("yichederrpg:furious_thunder", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:blizzard_spell", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:meteor_spell", Rarity.LEGENDARY),
            new SkillBookEntry("yichederrpg:dual_wield_combo", Rarity.RARE),
            new SkillBookEntry("yichederrpg:backstab_mastery", Rarity.RARE),
            new SkillBookEntry("yichederrpg:bleeding_cut", Rarity.RARE),
            new SkillBookEntry("yichederrpg:execution", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:shadow_step", Rarity.RARE),
            new SkillBookEntry("yichederrpg:smoke_bomb", Rarity.RARE),
            new SkillBookEntry("yichederrpg:assassins_mark", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:sonic_throw", Rarity.RARE),
            new SkillBookEntry("yichederrpg:mighty_strike", Rarity.COMMON),
            new SkillBookEntry("yichederrpg:sunder_slash", Rarity.UNCOMMON),
            new SkillBookEntry("yichederrpg:charge_slash", Rarity.RARE),
            new SkillBookEntry("yichederrpg:ground_cleave", Rarity.RARE),
            new SkillBookEntry("yichederrpg:whirlwind_slash", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:battle_cry", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:ironwall_stance", Rarity.RARE),
            new SkillBookEntry("yichederrpg:execute_slash", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:charged_shot", Rarity.UNCOMMON),
            new SkillBookEntry("yichederrpg:binding_trap", Rarity.RARE),
            new SkillBookEntry("yichederrpg:retreat_roll", Rarity.UNCOMMON),
            new SkillBookEntry("yichederrpg:courage_slash", Rarity.COMMON),
            new SkillBookEntry("yichederrpg:ground_stomp", Rarity.UNCOMMON),
            new SkillBookEntry("yichederrpg:stone_throw", Rarity.COMMON),
            new SkillBookEntry("yichederrpg:sword_flight", Rarity.LEGENDARY),
            new SkillBookEntry("yichederrpg:mana_bolt", Rarity.COMMON),
            new SkillBookEntry("yichederrpg:tracking_shot", Rarity.UNCOMMON),
            new SkillBookEntry("yichederrpg:jump_slash", Rarity.UNCOMMON),
            new SkillBookEntry("yichederrpg:steady_grip", Rarity.UNCOMMON),
            new SkillBookEntry("yichederrpg:spirit_round", Rarity.RARE),
            new SkillBookEntry("yichederrpg:overcharged_shot", Rarity.UNCOMMON),
            new SkillBookEntry("yichederrpg:spirit_bullet_sweep", Rarity.UNCOMMON),
            new SkillBookEntry("yichederrpg:startrail_bullet_rain", Rarity.RARE),
            new SkillBookEntry("yichederrpg:heartpiercer_snipe", Rarity.RARE),
            new SkillBookEntry("yichederrpg:formation_breaker_grenade", Rarity.RARE),
            new SkillBookEntry("yichederrpg:echo_ricochet", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:bullet_storm", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:judgment_gun_array", Rarity.LEGENDARY),
            new SkillBookEntry("yichederrpg:point_blank_blast", Rarity.UNCOMMON),
            new SkillBookEntry("yichederrpg:wind_wings", Rarity.LEGENDARY),
            new SkillBookEntry("yichederrpg:spirit_aura_wings", Rarity.LEGENDARY),
            new SkillBookEntry("yichederrpg:shadow_wings", Rarity.LEGENDARY),
            new SkillBookEntry("yichederrpg:thunder_wings", Rarity.LEGENDARY),
            new SkillBookEntry("yichederrpg:heaven_splitter", Rarity.LEGENDARY),
            new SkillBookEntry("yichederrpg:guardian_oath", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:radiant_sword_domain", Rarity.LEGENDARY),
            new SkillBookEntry("yichederrpg:titan_breaker", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:void_chain_slash", Rarity.LEGENDARY),
            new SkillBookEntry("yichederrpg:shadow_lotus", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:nightfall_execution", Rarity.LEGENDARY),
            new SkillBookEntry("yichederrpg:gale_piercer", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:storm_arrow_volley", Rarity.LEGENDARY),
            new SkillBookEntry("yichederrpg:falcon_focus", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:arcane_lance", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:gravity_well", Rarity.LEGENDARY),
            new SkillBookEntry("yichederrpg:mana_barrier", Rarity.EPIC),
            new SkillBookEntry("yichederrpg:starburst_stream", Rarity.LEGENDARY)
    );
    private SkillBookVariants() {
    }

    public static List<SkillBookEntry> all() {
        return ENTRIES;
    }

    public static List<SkillBookEntry> bySeries(Series series) {
        return ENTRIES.stream()
                .filter(entry -> matchesSeries(entry, series))
                .toList();
    }

    public static List<SkillBookEntry> classExchangeCandidates(PlayerClass playerClass) {
        return ENTRIES.stream()
                .filter(entry -> RPGSystemAPI.getSkillAPI()
                        .flatMap(api -> api.getSkill(entry.skillId()))
                        .map(skill -> SkillClassRequirementHelper.maxLevelFor(playerClass, skill) > 0)
                        .orElse(false))
                .toList();
    }

    public static SkillBookEntry randomClassExchange(PlayerClass playerClass, RandomSource random) {
        List<SkillBookEntry> candidates = classExchangeCandidates(playerClass);
        if (candidates.isEmpty()) {
            return null;
        }
        int totalWeight = 0;
        for (SkillBookEntry entry : candidates) {
            totalWeight += exchangeWeight(entry.rarity());
        }
        if (totalWeight <= 0) {
            return candidates.get(random.nextInt(candidates.size()));
        }
        int roll = random.nextInt(totalWeight);
        for (SkillBookEntry entry : candidates) {
            roll -= exchangeWeight(entry.rarity());
            if (roll < 0) {
                return entry;
            }
        }
        return candidates.get(candidates.size() - 1);
    }

    public static SkillBookEntry find(String skillId) {
        if (skillId == null || skillId.isBlank()) {
            return null;
        }
        for (SkillBookEntry entry : ENTRIES) {
            if (entry.skillId().equals(skillId)) {
                return entry;
            }
        }
        return null;
    }

    public static ItemStack createSkillBook(String skillId, Rarity rarity) {
        ItemStack stack = new ItemStack(ModItems.SKILL_BOOK.get());
        RpgItemDataBridge.set(stack, ModDataComponents.SKILL_ID, skillId);
        RpgItemDataBridge.set(stack, ModDataComponents.RARITY, rarity.ordinal());
        applyModelData(stack);
        return stack;
    }

    public static ItemStack createSkillBook(SkillBookEntry entry) {
        return createSkillBook(entry.skillId(), entry.rarity());
    }

    public static void applyModelData(ItemStack stack) {
        String skillId = RpgItemDataBridge.get(stack, ModDataComponents.SKILL_ID);
        int modelData = customModelData(skillId);
        if (modelData > 0) {
            CustomModelData current = stack.get(DataComponents.CUSTOM_MODEL_DATA);
            Float currentValue = current == null ? null : current.getFloat(0);
            if (currentValue == null || currentValue.intValue() != modelData) {
                stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(java.util.List.of((float) modelData), java.util.List.of(), java.util.List.of(), java.util.List.of()));
            }
        }
    }

    public static int customModelData(String skillId) {
        if (skillId == null || skillId.isBlank()) {
            return 0;
        }
        for (int i = 0; i < ENTRIES.size(); i++) {
            if (ENTRIES.get(i).skillId().equals(skillId)) {
                return CUSTOM_MODEL_DATA_BASE + i + 1;
            }
        }
        return 0;
    }

    private static boolean matchesSeries(SkillBookEntry entry, Series series) {
        return switch (series) {
            case SP -> skillHasStaminaCost(entry) || FALLBACK_SP_SKILLS.contains(entry.skillId());
            case MP -> skillHasManaCost(entry) || FALLBACK_MP_SKILLS.contains(entry.skillId());
        };
    }

    private static int exchangeWeight(Rarity rarity) {
        return switch (rarity) {
            case COMMON -> 55;
            case UNCOMMON -> 35;
            case RARE -> 15;
            case EPIC -> 4;
            case LEGENDARY -> 0;
        };
    }

    private static boolean skillHasStaminaCost(SkillBookEntry entry) {
        return RPGSystemAPI.getSkillAPI()
                .flatMap(api -> api.getSkill(entry.skillId()))
                .map(skill -> skill.getStaminaCost(1) > 0)
                .orElse(false);
    }

    private static boolean skillHasManaCost(SkillBookEntry entry) {
        return RPGSystemAPI.getSkillAPI()
                .flatMap(api -> api.getSkill(entry.skillId()))
                .map(skill -> skill.getManaCost(1) > 0)
                .orElse(false);
    }
}
