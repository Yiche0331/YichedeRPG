package com.yichede.yichederrpg.accessory;

import com.yichede.yichederrpg.api.attribute.AttributeModifier;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.item.RPGAccessoryItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class AccessoryDefinition {

    public static final String SET_STAR_GUARD = "star_guard";
    public static final String SET_FLAME_CONQUEROR = "flame_conqueror";
    public static final String SET_FROSTMOON_ARCANA = "frostmoon_arcana";
    public static final String SET_WINDPIERCER = "windpiercer";
    public static final String SET_ABYSS_SIPHON = "abyss_siphon";
    public static final String SET_WANDERER_LUCK = "wanderer_luck";

    public static final String ID_STAR_GUARD_RING = "star_guard_ring";
    public static final String ID_STAR_GUARD_NECKLACE = "star_guard_necklace";
    public static final String ID_FLAME_CONQUEROR_RING = "flame_conqueror_ring";
    public static final String ID_FLAME_CONQUEROR_NECKLACE = "flame_conqueror_necklace";
    public static final String ID_FROSTMOON_ARCANA_RING = "frostmoon_arcana_ring";
    public static final String ID_FROSTMOON_ARCANA_NECKLACE = "frostmoon_arcana_necklace";
    public static final String ID_WINDPIERCER_RING = "windpiercer_ring";
    public static final String ID_WINDPIERCER_NECKLACE = "windpiercer_necklace";
    public static final String ID_ABYSS_SIPHON_RING = "abyss_siphon_ring";
    public static final String ID_ABYSS_SIPHON_NECKLACE = "abyss_siphon_necklace";
    public static final String ID_WANDERER_LUCK_RING = "wanderer_luck_ring";
    public static final String ID_WANDERER_LUCK_NECKLACE = "wanderer_luck_necklace";
    public static final String ID_STEELHEART_NECKLACE = "steelheart_necklace";
    public static final String ID_ARCANE_CIRCUIT_RING = "arcane_circuit_ring";
    public static final String ID_WARBREAKER_RING = "warbreaker_ring";
    public static final String ID_TIMESAND_NECKLACE = "timesand_necklace";

    public static final AccessoryDefinition STAR_GUARD_RING = new AccessoryDefinition(
            ID_STAR_GUARD_RING, SlotType.RING, SET_STAR_GUARD,
            List.of(
                    AttributeBonus.additive(AttributeTypes.MAX_HEALTH, 30.0, false),
                    AttributeBonus.additive(AttributeTypes.PHYSICAL_REDUCTION, 3.0, true)
            ),
            0.0, 0.0,
            List.of("tooltip.yichederrpg.accessory.star_guard.set_bonus_1",
                    "tooltip.yichederrpg.accessory.star_guard.set_bonus_2")
    );

    public static final AccessoryDefinition STAR_GUARD_NECKLACE = new AccessoryDefinition(
            ID_STAR_GUARD_NECKLACE, SlotType.NECKLACE, SET_STAR_GUARD,
            List.of(
                    AttributeBonus.additive(AttributeTypes.MAX_HEALTH, 50.0, false),
                    AttributeBonus.additive(AttributeTypes.MAGIC_REDUCTION, 3.0, true)
            ),
            0.0, 0.0,
            List.of("tooltip.yichederrpg.accessory.star_guard.set_bonus_1",
                    "tooltip.yichederrpg.accessory.star_guard.set_bonus_2")
    );

    public static final AccessoryDefinition FLAME_CONQUEROR_RING = new AccessoryDefinition(
            ID_FLAME_CONQUEROR_RING, SlotType.RING, SET_FLAME_CONQUEROR,
            List.of(
                    AttributeBonus.additive(AttributeTypes.PHYSICAL_ATTACK, 35.0, false),
                    AttributeBonus.additive(AttributeTypes.CRIT_RATE, 3.0, true)
            ),
            0.0, 0.0,
            List.of("tooltip.yichederrpg.accessory.flame_conqueror.set_bonus_1",
                    "tooltip.yichederrpg.accessory.flame_conqueror.set_bonus_2")
    );

    public static final AccessoryDefinition FLAME_CONQUEROR_NECKLACE = new AccessoryDefinition(
            ID_FLAME_CONQUEROR_NECKLACE, SlotType.NECKLACE, SET_FLAME_CONQUEROR,
            List.of(
                    AttributeBonus.additive(AttributeTypes.PHYSICAL_ATTACK, 45.0, false),
                    AttributeBonus.additive(AttributeTypes.CRIT_DAMAGE, 12.0, true)
            ),
            0.0, 0.0,
            List.of("tooltip.yichederrpg.accessory.flame_conqueror.set_bonus_1",
                    "tooltip.yichederrpg.accessory.flame_conqueror.set_bonus_2")
    );

    public static final AccessoryDefinition FROSTMOON_ARCANA_RING = new AccessoryDefinition(
            ID_FROSTMOON_ARCANA_RING, SlotType.RING, SET_FROSTMOON_ARCANA,
            List.of(
                    AttributeBonus.additive(AttributeTypes.MAGIC_ATTACK, 40.0, false),
                    AttributeBonus.additive(AttributeTypes.MAX_MANA, 80.0, false)
            ),
            0.0, 0.0,
            List.of("tooltip.yichederrpg.accessory.frostmoon_arcana.set_bonus_1",
                    "tooltip.yichederrpg.accessory.frostmoon_arcana.set_bonus_2")
    );

    public static final AccessoryDefinition FROSTMOON_ARCANA_NECKLACE = new AccessoryDefinition(
            ID_FROSTMOON_ARCANA_NECKLACE, SlotType.NECKLACE, SET_FROSTMOON_ARCANA,
            List.of(
                    AttributeBonus.additive(AttributeTypes.MAGIC_ATTACK, 55.0, false),
                    AttributeBonus.additive(AttributeTypes.MAX_MANA, 60.0, false),
                    AttributeBonus.additive(AttributeTypes.COOLDOWN_REDUCTION, 3.0, true)
            ),
            0.0, 0.0,
            List.of("tooltip.yichederrpg.accessory.frostmoon_arcana.set_bonus_1",
                    "tooltip.yichederrpg.accessory.frostmoon_arcana.set_bonus_2")
    );

    public static final AccessoryDefinition WINDPIERCER_RING = new AccessoryDefinition(
            ID_WINDPIERCER_RING, SlotType.RING, SET_WINDPIERCER,
            List.of(),
            8.0, 15.0,
            List.of("tooltip.yichederrpg.accessory.windpiercer.set_bonus_1",
                    "tooltip.yichederrpg.accessory.windpiercer.set_bonus_2")
    );

    public static final AccessoryDefinition WINDPIERCER_NECKLACE = new AccessoryDefinition(
            ID_WINDPIERCER_NECKLACE, SlotType.NECKLACE, SET_WINDPIERCER,
            List.of(AttributeBonus.additive(AttributeTypes.CRIT_RATE, 4.0, true)),
            10.0, 0.0,
            List.of("tooltip.yichederrpg.accessory.windpiercer.set_bonus_1",
                    "tooltip.yichederrpg.accessory.windpiercer.set_bonus_2")
    );

    public static final AccessoryDefinition ABYSS_SIPHON_RING = new AccessoryDefinition(
            ID_ABYSS_SIPHON_RING, SlotType.RING, SET_ABYSS_SIPHON,
            List.of(
                    AttributeBonus.additive(AttributeTypes.PHYSICAL_LIFESTEAL, 2.0, true),
                    AttributeBonus.additive(AttributeTypes.PHYSICAL_ATTACK, 25.0, false)
            ),
            0.0, 0.0,
            List.of("tooltip.yichederrpg.accessory.abyss_siphon.set_bonus_1",
                    "tooltip.yichederrpg.accessory.abyss_siphon.set_bonus_2")
    );

    public static final AccessoryDefinition ABYSS_SIPHON_NECKLACE = new AccessoryDefinition(
            ID_ABYSS_SIPHON_NECKLACE, SlotType.NECKLACE, SET_ABYSS_SIPHON,
            List.of(
                    AttributeBonus.additive(AttributeTypes.MAX_HEALTH, 40.0, false),
                    AttributeBonus.additive(AttributeTypes.MAGIC_LIFESTEAL, 2.0, true)
            ),
            0.0, 0.0,
            List.of("tooltip.yichederrpg.accessory.abyss_siphon.set_bonus_1",
                    "tooltip.yichederrpg.accessory.abyss_siphon.set_bonus_2")
    );

    public static final AccessoryDefinition WANDERER_LUCK_RING = new AccessoryDefinition(
            ID_WANDERER_LUCK_RING, SlotType.RING, SET_WANDERER_LUCK,
            List.of(AttributeBonus.additive(AttributeTypes.LUCK, 12.0, false)),
            0.0, 0.0,
            List.of("tooltip.yichederrpg.accessory.wanderer_luck.stat_1",
                    "tooltip.yichederrpg.accessory.wanderer_luck.set_bonus_1",
                    "tooltip.yichederrpg.accessory.wanderer_luck.set_bonus_2")
    );

    public static final AccessoryDefinition WANDERER_LUCK_NECKLACE = new AccessoryDefinition(
            ID_WANDERER_LUCK_NECKLACE, SlotType.NECKLACE, SET_WANDERER_LUCK,
            List.of(AttributeBonus.additive(AttributeTypes.LUCK, 18.0, false)),
            0.0, 0.0,
            List.of("tooltip.yichederrpg.accessory.wanderer_luck.stat_2",
                    "tooltip.yichederrpg.accessory.wanderer_luck.set_bonus_1",
                    "tooltip.yichederrpg.accessory.wanderer_luck.set_bonus_2")
    );

    public static final AccessoryDefinition STEELHEART_NECKLACE = new AccessoryDefinition(
            ID_STEELHEART_NECKLACE, SlotType.NECKLACE, "",
            List.of(
                    AttributeBonus.additive(AttributeTypes.MAX_HEALTH, 100.0, false),
                    AttributeBonus.additive(AttributeTypes.PHYSICAL_REDUCTION, 5.0, true)
            ),
            0.0, 0.0,
            List.of("tooltip.yichederrpg.accessory.steelheart.special_1",
                    "tooltip.yichederrpg.accessory.steelheart.special_2")
    );

    public static final AccessoryDefinition ARCANE_CIRCUIT_RING = new AccessoryDefinition(
            ID_ARCANE_CIRCUIT_RING, SlotType.RING, "",
            List.of(
                    AttributeBonus.additive(AttributeTypes.MAX_MANA, 120.0, false),
                    AttributeBonus.additive(AttributeTypes.MAGIC_ATTACK, 30.0, false)
            ),
            0.0, 0.0,
            List.of("tooltip.yichederrpg.accessory.arcane_circuit.special_1",
                    "tooltip.yichederrpg.accessory.arcane_circuit.special_2")
    );

    public static final AccessoryDefinition WARBREAKER_RING = new AccessoryDefinition(
            ID_WARBREAKER_RING, SlotType.RING, "",
            List.of(
                    AttributeBonus.additive(AttributeTypes.PHYSICAL_ATTACK, 80.0, false),
                    AttributeBonus.additive(AttributeTypes.CRIT_DAMAGE, 20.0, true),
                    AttributeBonus.additive(AttributeTypes.PHYSICAL_REDUCTION, -3.0, true)
            ),
            0.0, 0.0,
            List.of("tooltip.yichederrpg.accessory.warbreaker.special_1",
                    "tooltip.yichederrpg.accessory.warbreaker.special_2")
    );

    public static final AccessoryDefinition TIMESAND_NECKLACE = new AccessoryDefinition(
            ID_TIMESAND_NECKLACE, SlotType.NECKLACE, "",
            List.of(
                    AttributeBonus.additive(AttributeTypes.MAX_MANA, 60.0, false),
                    AttributeBonus.additive(AttributeTypes.MAX_STAMINA, 60.0, false),
                    AttributeBonus.additive(AttributeTypes.COOLDOWN_REDUCTION, 5.0, true)
            ),
            0.0, 0.0,
            List.of("tooltip.yichederrpg.accessory.timesand.special_1",
                    "tooltip.yichederrpg.accessory.timesand.special_2")
    );

    public static final List<AccessoryDefinition> ALL = List.of(
            STAR_GUARD_RING,
            STAR_GUARD_NECKLACE,
            FLAME_CONQUEROR_RING,
            FLAME_CONQUEROR_NECKLACE,
            FROSTMOON_ARCANA_RING,
            FROSTMOON_ARCANA_NECKLACE,
            WINDPIERCER_RING,
            WINDPIERCER_NECKLACE,
            ABYSS_SIPHON_RING,
            ABYSS_SIPHON_NECKLACE,
            WANDERER_LUCK_RING,
            WANDERER_LUCK_NECKLACE,
            STEELHEART_NECKLACE,
            ARCANE_CIRCUIT_RING,
            WARBREAKER_RING,
            TIMESAND_NECKLACE
    );

    private final String id;
    private final SlotType slotType;
    private final String setId;
    private final List<AttributeBonus> attributeBonuses;
    private final double rangedDamagePercent;
    private final double bowDrawSpeedPercent;
    private final List<String> specialTooltipKeys;

    private AccessoryDefinition(String id,
                                SlotType slotType,
                                String setId,
                                List<AttributeBonus> attributeBonuses,
                                double rangedDamagePercent,
                                double bowDrawSpeedPercent,
                                List<String> specialTooltipKeys) {
        this.id = id;
        this.slotType = slotType;
        this.setId = setId;
        this.attributeBonuses = attributeBonuses;
        this.rangedDamagePercent = rangedDamagePercent;
        this.bowDrawSpeedPercent = bowDrawSpeedPercent;
        this.specialTooltipKeys = specialTooltipKeys;
    }

    public String id() {
        return id;
    }

    public SlotType slotType() {
        return slotType;
    }

    public String setId() {
        return setId;
    }

    public boolean hasSet() {
        return !setId.isEmpty();
    }

    public String setNameKey() {
        return hasSet() ? "set.yichederrpg.accessory." + setId : "";
    }

    public String itemNameKey() {
        return "item.yichederrpg." + id;
    }

    public List<AttributeBonus> attributeBonuses() {
        return attributeBonuses;
    }

    public double rangedDamagePercent() {
        return rangedDamagePercent;
    }

    public double bowDrawSpeedPercent() {
        return bowDrawSpeedPercent;
    }

    public List<String> specialTooltipKeys() {
        return specialTooltipKeys;
    }

    public static Optional<AccessoryDefinition> fromStack(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof RPGAccessoryItem item)) {
            return Optional.empty();
        }
        return Optional.of(item.definition());
    }

    public static boolean isAccessoryId(ItemStack stack, String id) {
        return fromStack(stack).map(definition -> definition.id().equals(id)).orElse(false);
    }

    public record AttributeBonus(String attributeId, double value, AttributeModifier.Operation operation, boolean percentage) {
        public static AttributeBonus additive(String attributeId, double value, boolean percentage) {
            return new AttributeBonus(attributeId, value, AttributeModifier.Operation.ADDITIVE, percentage);
        }

        public static AttributeBonus multiplyBase(String attributeId, double value, boolean percentage) {
            return new AttributeBonus(attributeId, value, AttributeModifier.Operation.MULTIPLY_BASE, percentage);
        }

        public AttributeModifier toModifier(net.minecraft.resources.Identifier id) {
            return switch (operation) {
                case ADDITIVE -> AttributeModifier.additive(id, value);
                case MULTIPLY_BASE -> AttributeModifier.multiplyBase(id, value);
                case MULTIPLY_TOTAL -> AttributeModifier.multiplyTotal(id, value);
                case MULTIPLY_FINAL -> AttributeModifier.multiplyFinal(id, value);
            };
        }

        public Component nameComponent() {
            return Component.translatable("attribute.yichederrpg." + attributeId);
        }

        public String formattedValue() {
            double shown = operation == AttributeModifier.Operation.ADDITIVE ? value : value * 100.0;
            String sign = shown > 0 ? "+" : "";
            String suffix = percentage ? "%" : "";
            return sign + String.format(Locale.ROOT, "%.0f", shown) + suffix;
        }
    }

    public enum SlotType {
        RING("tooltip.yichederrpg.accessory.slot.ring"),
        NECKLACE("tooltip.yichederrpg.accessory.slot.necklace");

        private final String tooltipKey;

        SlotType(String tooltipKey) {
            this.tooltipKey = tooltipKey;
        }

        public String tooltipKey() {
            return tooltipKey;
        }
    }
}
