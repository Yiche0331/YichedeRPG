package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.accessory.LightCharmHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class LightCharmItem extends Item {
    public static final int DEFAULT_DURATION_SECONDS = 2 * 60 * 60;
    public static final int LONG_DURATION_SECONDS = 6 * 60 * 60;

    private final int luminance;
    private final int maxDurationSeconds;

    public LightCharmItem(int luminance, Properties properties) {
        this(luminance, DEFAULT_DURATION_SECONDS, properties);
    }

    public LightCharmItem(int luminance, int maxDurationSeconds, Properties properties) {
        super(properties);
        this.luminance = Math.max(0, Math.min(15, luminance));
        this.maxDurationSeconds = Math.max(1, maxDurationSeconds);
    }

    public int getLuminance() {
        return luminance;
    }

    public int getMaxDurationSeconds() {
        return maxDurationSeconds;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.light_charm.slot").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.yichederrpg.light_charm.luminance", luminance).withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable(
                "tooltip.yichederrpg.light_charm.duration",
                LightCharmHelper.formatDuration(maxDurationSeconds)
        ).withStyle(ChatFormatting.YELLOW));
        tooltip.add(LightCharmHelper.remainingTimeTooltip(stack));
    }
}
