package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.quest.SpiritVeinMainQuestManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritGuidingStakeItem extends BlockItem {
    public SpiritGuidingStakeItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        InteractionResult result = super.place(context);
        if (result.consumesAction() && !context.getLevel().isClientSide()
                && context.getPlayer() instanceof ServerPlayer serverPlayer) {
            SpiritVeinMainQuestManager.recordGuidingNodePlaced(serverPlayer);
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.spirit_guiding_stake.use")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.yichederrpg.spirit_guiding_stake.connect")
                .withStyle(ChatFormatting.DARK_AQUA));
        tooltip.add(Component.translatable("tooltip.yichederrpg.spirit_guiding_stake.limit")
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.yichederrpg.spirit_guiding_stake.place")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
