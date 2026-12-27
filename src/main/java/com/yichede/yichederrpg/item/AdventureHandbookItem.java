package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.network.packet.OpenAdventureHandbookPacket;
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
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Consumer;

@SuppressWarnings({"null", "MissingNullability"})
public class AdventureHandbookItem extends Item {
    public AdventureHandbookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            RpgNetworkBridge.sendToPlayer(serverPlayer, new OpenAdventureHandbookPacket());
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.yichederrpg.adventure_handbook.line1").withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.adventure_handbook.line2").withStyle(ChatFormatting.DARK_AQUA));
    }
}
