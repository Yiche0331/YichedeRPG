package com.yichede.yichederrpg.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import com.yichede.yichederrpg.util.PlayerRewardDelivery;

import java.util.List;

@SuppressWarnings({"null", "MissingNullability"})
public class SkillPagePackItem extends Item {
    private static final int MIN_PAGES = 3;
    private static final int PAGE_RANGE = 4;
    private static final SkillPageType[] RANDOM_TYPES = SkillPageType.values();
    private static final SkillPageType[] SP_TYPES = {
            SkillPageType.WARRIOR,
            SkillPageType.ASSASSIN,
            SkillPageType.HUNTER,
            SkillPageType.SPIRIT_GUNNER
    };
    private static final SkillPageType[] MP_TYPES = {
            SkillPageType.MAGE,
            SkillPageType.COMMON
    };

    private final SkillPagePackType type;

    public SkillPagePackItem(SkillPagePackType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        SkillPageType pageType = selectPageType(player);
        int count = MIN_PAGES + player.getRandom().nextInt(PAGE_RANGE);
        ItemStack reward = new ItemStack(pageType.item(), count);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        PlayerRewardDelivery.giveOrDrop(player, reward);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_page_pack_gained",
                reward.getHoverName(), count), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        String suffix = switch (type) {
            case RANDOM -> "random";
            case SP -> "sp";
            case MP -> "mp";
            case CLASS -> "class";
        };
        tooltip.add(Component.translatable("tooltip.yichederrpg.skill_page_pack." + suffix).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.yichederrpg.skill_page_pack.count", MIN_PAGES, MIN_PAGES + PAGE_RANGE - 1)
                .withStyle(ChatFormatting.AQUA));
    }

    private SkillPageType selectPageType(Player player) {
        return switch (type) {
            case RANDOM -> pick(RANDOM_TYPES, player);
            case SP -> pick(SP_TYPES, player);
            case MP -> pick(MP_TYPES, player);
            case CLASS -> currentClassPage(player);
        };
    }

    private static SkillPageType currentClassPage(Player player) {
        return SkillPageType.fromCurrentWeapon(player);
    }

    private static SkillPageType pick(SkillPageType[] types, Player player) {
        return types[player.getRandom().nextInt(types.length)];
    }

}
