package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.menu.SupplyTicketMenu;
import com.yichede.yichederrpg.quest.TutorialQuestManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class SupplyTicketItem extends Item {
    public SupplyTicketItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, p) -> new SupplyTicketMenu(id, inventory),
                    Component.translatable("container.yichederrpg.supply_ticket")
            ));
            TutorialQuestManager.recordSupplyTicketOpened(serverPlayer);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.supply_ticket.use").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.yichederrpg.supply_ticket.desc").withStyle(ChatFormatting.DARK_AQUA));
        tooltip.add(Component.translatable("tooltip.yichederrpg.supply_ticket.drop").withStyle(ChatFormatting.DARK_GREEN));
    }
}
