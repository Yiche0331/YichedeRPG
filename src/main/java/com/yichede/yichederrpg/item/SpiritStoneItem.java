package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.spiritvein.SpiritVeinTier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritStoneItem extends Item {
    private final SpiritVeinTier tier;
    private final String displayName;
    private final int fuelTicks;
    private final int liquidValue;
    private final int extractionAuraCost;

    public SpiritStoneItem(SpiritVeinTier tier, String displayName, int fuelTicks, int liquidValue, int extractionAuraCost, Properties properties) {
        super(properties);
        this.tier = tier;
        this.displayName = displayName;
        this.fuelTicks = fuelTicks;
        this.liquidValue = liquidValue;
        this.extractionAuraCost = extractionAuraCost;
    }

    public static Optional<SpiritVeinTier> tierOf(ItemStack stack) {
        if (stack.getItem() instanceof SpiritStoneItem stone) {
            return Optional.of(stone.tier());
        }
        return Optional.empty();
    }

    public static int fuelTicks(ItemStack stack) {
        return stack.getItem() instanceof SpiritStoneItem stone ? stone.fuelTicks() : 0;
    }

    public static int liquidValue(ItemStack stack) {
        return stack.getItem() instanceof SpiritStoneItem stone ? stone.liquidValue() : 0;
    }

    public static int auraCost(SpiritVeinTier tier) {
        return switch (tier) {
            case LOW -> 120;
            case MID -> 420;
            case HIGH -> 1_400;
            case PEAK -> 4_600;
            case HEAVENLY -> 12_000;
        };
    }

    public static Supplier<? extends Item> itemForTier(SpiritVeinTier tier) {
        return switch (tier) {
            case LOW -> ModItems.LOW_SPIRIT_STONE;
            case MID -> ModItems.MID_SPIRIT_STONE;
            case HIGH -> ModItems.HIGH_SPIRIT_STONE;
            case PEAK -> ModItems.PEAK_SPIRIT_STONE;
            case HEAVENLY -> ModItems.HEAVENLY_SPIRIT_STONE;
        };
    }

    public SpiritVeinTier tier() {
        return tier;
    }

    public int fuelTicks() {
        return fuelTicks;
    }

    public int liquidValue() {
        return liquidValue;
    }

    public int extractionAuraCost() {
        return extractionAuraCost;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal(displayName);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.spirit_stone.line1")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.yichederrpg.spirit_stone.fuel_time", Math.max(1, fuelTicks / 20))
                .withStyle(ChatFormatting.DARK_AQUA));
        tooltip.add(Component.translatable("tooltip.yichederrpg.spirit_stone.liquid_value", liquidValue)
                .withStyle(ChatFormatting.AQUA));
    }
}
