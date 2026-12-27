package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.hubraid.HubRaidManager;
import com.yichede.yichederrpg.util.TooltipListAdapter;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

@SuppressWarnings({"null", "MissingNullability"})
public class HubBarrierAnchorItem extends NamedBlockItem {
    public HubBarrierAnchorItem(Block block, String displayName, Properties properties) {
        super(block, displayName, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
            net.minecraft.world.item.component.TooltipDisplay display,
            java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.hub_barrier_anchor.line1")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.yichederrpg.hub_barrier_anchor.line2",
                        HubRaidManager.barrierAnchorBonusPercent(),
                        HubRaidManager.maxEffectiveBarrierAnchors(),
                        HubRaidManager.maxBarrierAnchorBonusPercent())
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.yichederrpg.hub_barrier_anchor.line3")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.yichederrpg.hub_barrier_anchor.line4")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
