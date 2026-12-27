package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.api.skill.SkillRuneDefinition;
import com.yichede.yichederrpg.fivedomain.FiveDomainRuneRewardService;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.util.PlayerRewardDelivery;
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
import java.util.Optional;

@SuppressWarnings({"null", "MissingNullability"})
public class UnidentifiedFiveDomainRuneItem extends Item {
    public UnidentifiedFiveDomainRuneItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.FAIL;
        }

        int rewardLevel = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.FIVE_DOMAIN_RUNE_REWARD_LEVEL, 0);
        Optional<SkillRuneDefinition> selected = FiveDomainRuneRewardService.selectRune(serverPlayer, rewardLevel);
        if (selected.isEmpty()) {
            RpgPlayerBridge.sendClientMessage(serverPlayer,
                    Component.translatable("message.yichederrpg.unidentified_five_domain_rune.no_candidate").withStyle(ChatFormatting.RED),
                    true);
            return InteractionResult.FAIL;
        }

        ItemStack reward = SkillRuneItem.create(selected.get());
        boolean consumesRune = !serverPlayer.getAbilities().instabuild;
        boolean replacesHeldStack = consumesRune && stack.getCount() == 1;
        if (consumesRune) {
            stack.shrink(1);
        }
        if (replacesHeldStack) {
            serverPlayer.setItemInHand(hand, reward.copy());
        } else if (PlayerRewardDelivery.giveOrDrop(serverPlayer, reward)) {
            RpgPlayerBridge.sendClientMessage(serverPlayer,
                    Component.translatable("message.yichederrpg.unidentified_five_domain_rune.dropped").withStyle(ChatFormatting.YELLOW),
                    true);
        }
        serverPlayer.getInventory().setChanged();
        RpgPlayerBridge.sendClientMessage(serverPlayer,
                Component.translatable("message.yichederrpg.unidentified_five_domain_rune.identified", reward.getHoverName()).withStyle(ChatFormatting.LIGHT_PURPLE),
                true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.unidentified_five_domain_rune.use")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        int rewardLevel = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.FIVE_DOMAIN_RUNE_REWARD_LEVEL, 0);
        if (rewardLevel > 0) {
            tooltip.add(Component.translatable("tooltip.yichederrpg.unidentified_five_domain_rune.power", rewardLevel)
                    .withStyle(ChatFormatting.GOLD));
        } else {
            tooltip.add(Component.translatable("tooltip.yichederrpg.unidentified_five_domain_rune.power_dynamic")
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
