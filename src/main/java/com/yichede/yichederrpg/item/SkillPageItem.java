package com.yichede.yichederrpg.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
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

@SuppressWarnings({"null", "MissingNullability"})
public class SkillPageItem extends Item {
    private final SkillPageType type;

    public SkillPageItem(SkillPageType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_page_shop_only"), true);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.yichederrpg.skill_page.use").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.skill_page.cost_basic", 16, 24, 40)
                .withStyle(ChatFormatting.AQUA));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.skill_page.cost_advanced", 72, 16, 120, 48)
                .withStyle(ChatFormatting.GOLD));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.skill_page.restriction").withStyle(ChatFormatting.DARK_GRAY));
    }
}
