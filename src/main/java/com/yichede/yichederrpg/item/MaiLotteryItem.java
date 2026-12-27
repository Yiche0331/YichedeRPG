package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.lottery.MaiLotteryManager;
import com.yichede.yichederrpg.menu.MaiLotteryMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Consumer;

public class MaiLotteryItem extends Item {
    public MaiLotteryItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            if (player instanceof ServerPlayer serverPlayer) {
                if (MaiLotteryManager.isRegistered(stack)) {
                    MaiLotteryManager.refreshReceipt(stack, serverPlayer.level().getServer());
                    player.getInventory().setChanged();
                    serverPlayer.inventoryMenu.broadcastChanges();
                }
                serverPlayer.openMenu(new SimpleMenuProvider(
                        (id, inventory, p) -> new MaiLotteryMenu(id, inventory),
                        Component.translatable("container.yichederrpg.mai_lottery")
                ));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        if (MaiLotteryManager.isRegistered(stack)) {
            tooltip.accept(Component.translatable(
                    "tooltip.yichederrpg.mai_lottery.registered_draw",
                    MaiLotteryManager.receiptDrawId(stack)
            ).withStyle(ChatFormatting.GOLD));
            tooltip.accept(Component.translatable(
                    "tooltip.yichederrpg.mai_lottery.registered_numbers",
                    MaiLotteryManager.formatNumbers(MaiLotteryManager.receiptNumbers(stack))
            ).withStyle(ChatFormatting.GRAY));
            if (MaiLotteryManager.receiptHasResult(stack)) {
                tooltip.accept(Component.translatable(
                        "tooltip.yichederrpg.mai_lottery.result",
                        MaiLotteryManager.formatNumbers(MaiLotteryManager.receiptWinningNumbers(stack)),
                        MaiLotteryManager.receiptHits(stack),
                        Component.translatable(MaiLotteryManager.prizeTranslationKey(MaiLotteryManager.receiptHits(stack)))
                ).withStyle(MaiLotteryManager.isWinningHit(MaiLotteryManager.receiptHits(stack)) ? ChatFormatting.GREEN : ChatFormatting.GRAY));
            } else {
                tooltip.accept(Component.translatable("tooltip.yichederrpg.mai_lottery.receipt").withStyle(ChatFormatting.DARK_GREEN));
            }
        } else {
            tooltip.accept(Component.translatable("tooltip.yichederrpg.mai_lottery.use").withStyle(ChatFormatting.GOLD));
            tooltip.accept(Component.translatable("tooltip.yichederrpg.mai_lottery.desc").withStyle(ChatFormatting.GRAY));
        }
    }
}
