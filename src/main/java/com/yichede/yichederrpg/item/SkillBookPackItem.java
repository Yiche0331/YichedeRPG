package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.network.packet.OpenSkillBookSelectionPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.registry.SkillBookVariants;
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

public class SkillBookPackItem extends Item {
    private final SkillBookPackType type;

    public SkillBookPackItem(SkillBookPackType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (type == SkillBookPackType.SELECT) {
            if (player instanceof ServerPlayer serverPlayer) {
                RpgNetworkBridge.sendToPlayer(serverPlayer, new OpenSkillBookSelectionPacket());
            }
            return InteractionResult.CONSUME;
        }

        List<SkillBookVariants.SkillBookEntry> candidates = switch (type) {
            case SP -> SkillBookVariants.bySeries(SkillBookVariants.Series.SP);
            case MP -> SkillBookVariants.bySeries(SkillBookVariants.Series.MP);
            case RANDOM, SELECT -> SkillBookVariants.all();
        };
        if (candidates.isEmpty()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_book_pack_empty"), true);
            return InteractionResult.FAIL;
        }

        SkillBookVariants.SkillBookEntry selected = candidates.get(player.getRandom().nextInt(candidates.size()));
        ItemStack reward = SkillBookVariants.createSkillBook(selected);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        PlayerRewardDelivery.giveOrDrop(player, reward);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_book_pack_gained", reward.getHoverName()), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        String suffix = switch (type) {
            case RANDOM -> "random";
            case SP -> "sp";
            case MP -> "mp";
            case SELECT -> "select";
        };
        tooltip.add(Component.translatable("tooltip.yichederrpg.skill_book_pack." + suffix).withStyle(ChatFormatting.GRAY));
    }

}
