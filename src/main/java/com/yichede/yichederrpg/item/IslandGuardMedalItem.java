package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.hubraid.HubRaidManager;
import com.yichede.yichederrpg.util.TooltipListAdapter;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

@SuppressWarnings({"null", "MissingNullability"})
public class IslandGuardMedalItem extends NamedItem {
    public IslandGuardMedalItem(Properties properties) {
        super("守島勳印", properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer
                && HubRaidManager.useIslandGuardMedal(serverPlayer, stack, player.isShiftKeyDown())) {
            player.getCooldowns().addCooldown(stack, 20);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.FAIL;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
            net.minecraft.world.item.component.TooltipDisplay display,
            java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.literal("突襲中右鍵：消耗 1 枚，恢復 10% 結界耐久。")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("每場突襲全服最多使用 5 次結界修復。")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("突襲中蹲下右鍵：消耗 15 枚，召喚一支臨時公會守衛小隊。")
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("小隊包含五種職業各一名，僅參與本場突襲，陣亡不會產生招募任務。")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
