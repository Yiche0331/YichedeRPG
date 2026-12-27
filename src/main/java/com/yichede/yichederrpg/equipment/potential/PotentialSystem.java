package com.yichede.yichederrpg.equipment.potential;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.attribute.AttributeContainer;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.item.PotentialCubeItem;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public final class PotentialSystem {
    public static final int LINE_COUNT = 3;

    private static final List<PotentialDefinition> DEFINITIONS = List.of(
            def("of_strength", AttributeTypes.STRENGTH, false, false, 0, 1, 2, 3, 5, 2, 5, 8, 15),
            def("of_agility", AttributeTypes.AGILITY, false, false, 0, 1, 2, 3, 5, 2, 5, 8, 15),
            def("of_vitality", AttributeTypes.VITALITY, false, false, 0, 1, 2, 3, 5, 2, 5, 8, 15),
            def("of_intelligence", AttributeTypes.INTELLIGENCE, false, false, 0, 1, 2, 3, 5, 2, 5, 8, 15),
            def("of_luck", AttributeTypes.LUCK, false, false, 0, 1, 2, 3, 5, 2, 5, 8, 15),
            def("sturdy", AttributeTypes.MAX_HEALTH, false, false, 0, 5, 15, 30, 60, 20, 40, 80, 140),
            def("max_health_pct", AttributeTypes.MAX_HEALTH, true, true, 1, 0, 3, 6, 10, 0, 5, 9, 15),
            def("max_mana_flat", AttributeTypes.MAX_MANA, false, false, 0, 10, 25, 50, 90, 25, 50, 90, 160),
            def("max_stamina_flat", AttributeTypes.MAX_STAMINA, false, false, 0, 10, 25, 50, 90, 25, 50, 90, 160),
            def("sharp", AttributeTypes.PHYSICAL_ATTACK, false, false, 0, 2, 8, 15, 28, 10, 20, 35, 55),
            def("physical_attack_pct", AttributeTypes.PHYSICAL_ATTACK, true, true, 1, 0, 3, 6, 10, 0, 5, 9, 15),
            def("arcane", AttributeTypes.MAGIC_ATTACK, false, false, 0, 3, 8, 15, 28, 12, 25, 40, 60),
            def("magic_attack_pct", AttributeTypes.MAGIC_ATTACK, true, true, 1, 0, 3, 6, 10, 0, 5, 9, 15),
            def("defense_flat", AttributeTypes.DEFENSE, false, false, 0, 1, 4, 8, 14, 4, 8, 14, 24),
            def("magic_defense_flat", AttributeTypes.MAGIC_DEFENSE, false, false, 0, 1, 4, 8, 14, 4, 8, 14, 24),
            def("of_precision", AttributeTypes.CRIT_RATE, false, true, 1, 0, 1, 2, 4, 0, 3, 5, 8),
            def("of_devastation", AttributeTypes.CRIT_DAMAGE, false, true, 1, 0, 6, 10, 16, 0, 12, 18, 30),
            def("of_evasion", AttributeTypes.EVASION_RATE, false, true, 1, 0, 1, 2, 3, 0, 3, 5, 8),
            def("cdr_minor", AttributeTypes.COOLDOWN_REDUCTION, false, true, 1, 0, 1, 2, 4, 0, 3, 5, 8),
            def("bow_draw_speed", AttributeTypes.BOW_DRAW_SPEED, false, true, 1, 0, 5, 10, 18, 0, 10, 18, 35),
            def("attack_speed", AttributeTypes.ATTACK_SPEED, false, true, 1, 0, 1, 2, 4, 0, 3, 5, 8),
            def("move_speed", AttributeTypes.MOVE_SPEED, false, true, 1, 0, 1, 2, 3, 0, 2, 4, 6),
            def("lifesteal_physical", AttributeTypes.PHYSICAL_LIFESTEAL, false, true, 1, 0, 1, 2, 3, 0, 3, 5, 8),
            def("lifesteal_magic", AttributeTypes.MAGIC_LIFESTEAL, false, true, 1, 0, 1, 2, 3, 0, 3, 5, 8),
            def("lifesteal_global", AttributeTypes.GLOBAL_LIFESTEAL, false, true, 2, 0, 0, 2, 4, 0, 0, 5, 8),
            def("physical_penetration", AttributeTypes.PHYSICAL_PENETRATION, false, true, 2, 0, 0, 2, 5, 0, 0, 6, 10),
            def("magic_penetration", AttributeTypes.MAGIC_PENETRATION, false, true, 2, 0, 0, 2, 5, 0, 0, 6, 10),
            def("fortified_body", AttributeTypes.PHYSICAL_REDUCTION, false, true, 1, 0, 2, 4, 7, 0, 4, 7, 10),
            def("magic_reduction", AttributeTypes.MAGIC_REDUCTION, false, true, 1, 0, 2, 4, 7, 0, 4, 7, 10),
            def("thorns", AttributeTypes.THORNS, false, true, 1, 0, 2, 4, 7, 0, 4, 8, 12)
    );

    private PotentialSystem() {
    }

    public static boolean isValidEquipment(ItemStack stack) {
        return !stack.isEmpty() && RpgItemDataBridge.getOrDefault(stack, ModDataComponents.IS_RPG_EQUIPMENT, false);
    }

    public static Optional<PotentialCubeType> getCubeType(ItemStack stack) {
        if (!stack.isEmpty() && stack.getItem() instanceof PotentialCubeItem cube) {
            return Optional.of(cube.type());
        }
        return Optional.empty();
    }

    public static RollResult reroll(ItemStack equipment, PotentialCubeType cubeType, RandomSource random) {
        int oldTier = getTier(equipment);
        int newTier = oldTier;
        if (oldTier < cubeType.maxTier() && random.nextDouble() < cubeType.tierUpChance()) {
            newTier++;
        }

        final int rollTier = newTier;
        List<PotentialDefinition> pool = DEFINITIONS.stream()
                .filter(def -> def.minTier() <= rollTier)
                .toList();
        List<String> ids = new ArrayList<>();
        List<Double> values = new ArrayList<>();
        Set<String> used = new HashSet<>();
        for (int i = 0; i < LINE_COUNT; i++) {
            PotentialDefinition def = pickDefinition(pool, used, random);
            ids.add(def.id());
            values.add(def.rollValue(newTier, random));
            used.add(def.id());
        }

        RpgItemDataBridge.set(equipment, ModDataComponents.POTENTIAL_TIER, newTier);
        RpgItemDataBridge.set(equipment, ModDataComponents.POTENTIAL_IDS, ids);
        RpgItemDataBridge.set(equipment, ModDataComponents.POTENTIAL_VALUES, values);
        return new RollResult(oldTier, newTier);
    }

    public static int getTier(ItemStack stack) {
        return Math.max(0, Math.min(3, RpgItemDataBridge.getOrDefault(stack, ModDataComponents.POTENTIAL_TIER, 0)));
    }

    public static List<PotentialLine> getLines(ItemStack stack) {
        List<String> ids = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.POTENTIAL_IDS, List.of());
        List<Double> values = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.POTENTIAL_VALUES, List.of());
        List<PotentialLine> lines = new ArrayList<>();
        for (int i = 0; i < Math.min(ids.size(), values.size()); i++) {
            lines.add(new PotentialLine(ids.get(i), values.get(i)));
        }
        return lines;
    }

    public static List<Component> buildTooltip(ItemStack stack) {
        List<Component> lines = new ArrayList<>();
        int tier = getTier(stack);
        lines.add(Component.translatable("tooltip.yichederrpg.potential.title", tierName(tier)).withStyle(tierColor(tier)));
        List<PotentialLine> potentials = getLines(stack);
        if (potentials.isEmpty()) {
            lines.add(Component.translatable("tooltip.yichederrpg.potential.empty").withStyle(ChatFormatting.GRAY));
            return lines;
        }
        for (PotentialLine line : potentials) {
            definition(line.id()).ifPresent(def -> lines.add(def.displayLine(line.value()).copy().withStyle(ChatFormatting.AQUA)));
        }
        return lines;
    }

    public static void applyModifiers(AttributeContainer container, ItemStack stack, int slotIndex) {
        applyModifiers(container, stack, slotIndex, 1.0D);
    }

    public static void applyModifiers(AttributeContainer container, ItemStack stack, int slotIndex, double valueScale) {
        List<PotentialLine> lines = getLines(stack);
        for (int i = 0; i < lines.size(); i++) {
            PotentialLine line = lines.get(i);
            Optional<PotentialDefinition> optional = definition(line.id());
            if (optional.isEmpty()) {
                continue;
            }
            PotentialDefinition def = optional.get();
            Identifier id = Identifier.fromNamespaceAndPath(
                    YiCheDeRPG.MOD_ID,
                    "potential_" + safe(def.attributeId()) + "_s" + slotIndex + "_" + i
            );
            def.apply(container, line.value() * valueScale, id);
        }
    }

    public static Component tierName(int tier) {
        String key = switch (Math.max(0, Math.min(3, tier))) {
            case 1 -> "rare";
            case 2 -> "epic";
            case 3 -> "legendary";
            default -> "common";
        };
        return Component.translatable("potential_tier.yichederrpg." + key);
    }

    public static ChatFormatting tierColor(int tier) {
        return switch (Math.max(0, Math.min(3, tier))) {
            case 1 -> ChatFormatting.BLUE;
            case 2 -> ChatFormatting.DARK_PURPLE;
            case 3 -> ChatFormatting.GOLD;
            default -> ChatFormatting.WHITE;
        };
    }

    private static PotentialDefinition pickDefinition(List<PotentialDefinition> pool, Set<String> used, RandomSource random) {
        List<PotentialDefinition> candidates = pool.stream()
                .filter(def -> !used.contains(def.id()))
                .toList();
        if (candidates.isEmpty()) {
            candidates = pool;
        }
        return candidates.get(random.nextInt(candidates.size()));
    }

    private static Optional<PotentialDefinition> definition(String id) {
        return DEFINITIONS.stream().filter(def -> def.id().equals(id)).findFirst();
    }

    private static PotentialDefinition def(String id, String attributeId, boolean percentModifier, boolean displayPercent, int minTier,
                                           double cMin, double rMin, double eMin, double lMin,
                                           double cMax, double rMax, double eMax, double lMax) {
        return new PotentialDefinition(
                id,
                attributeId,
                percentModifier,
                displayPercent,
                minTier,
                new double[]{cMin, rMin, eMin, lMin},
                new double[]{cMax, rMax, eMax, lMax}
        );
    }

    private static String safe(String id) {
        return id.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
    }

    public record RollResult(int oldTier, int newTier) {
        public boolean tierUp() {
            return newTier > oldTier;
        }
    }
}
