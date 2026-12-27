package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.network.packet.OpenSkillForgetSelectionPacket;
import com.yichede.yichederrpg.network.packet.SyncSkillsPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import java.util.List;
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

@SuppressWarnings({"null", "MissingNullability"})
public class SkillForgetScrollItem extends Item {
    public SkillForgetScrollItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        var skillApi = RPGSystemAPI.getSkillAPI();
        if (skillApi.isEmpty()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_system_unavailable"), true);
            return InteractionResult.FAIL;
        }
        if (skillApi.get().getLearnedSkills(player).isEmpty()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.skill_forget_scroll_no_skills"), true);
            return InteractionResult.FAIL;
        }

        if (player instanceof ServerPlayer serverPlayer) {
            SyncSkillsPacket.sync(serverPlayer);
            RpgNetworkBridge.sendToPlayer(serverPlayer, new OpenSkillForgetSelectionPacket());
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag tooltipFlag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.skill_forget_scroll.use").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.yichederrpg.consumed_on_use").withStyle(ChatFormatting.GRAY));
    }
}
