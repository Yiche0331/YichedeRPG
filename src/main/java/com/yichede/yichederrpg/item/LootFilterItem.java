package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.loot.LootFilterManager;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.network.packet.OpenLootFilterPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class LootFilterItem extends Item {
    public LootFilterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            RpgNetworkBridge.sendToPlayer(serverPlayer, OpenLootFilterPacket.from(LootFilterManager.load(serverPlayer)));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.loot_filter.use").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.yichederrpg.loot_filter.requires_item").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.yichederrpg.loot_filter.default_off").withStyle(ChatFormatting.DARK_GREEN));
    }
}
