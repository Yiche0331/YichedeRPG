package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.attribute.AttributeAPIImpl;
import com.yichede.yichederrpg.job.ClassQuestManager;
import com.yichede.yichederrpg.network.packet.SyncAttributesPacket;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

@SuppressWarnings({"null", "MissingNullability"})
public class ForgetScrollItem extends Item {

    public ForgetScrollItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        var attributeApi = RPGSystemAPI.getAttributeAPI();
        if (attributeApi.isEmpty()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.attribute_system_unavailable"), true);
            return InteractionResult.FAIL;
        }

        attributeApi.get().resetAttributes(player);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.forget_scroll_used"), true);
        if (player instanceof ServerPlayer serverPlayer && attributeApi.get() instanceof AttributeAPIImpl api) {
            syncAttributes(serverPlayer, api);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag tooltipFlag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.forget_scroll.use").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.yichederrpg.consumed_on_use").withStyle(ChatFormatting.GRAY));
    }

    private static void syncAttributes(ServerPlayer player, AttributeAPIImpl api) {
        var container = RpgPlayerBridge.attributes(player);
        var snapshot = api.getDefinitions().keySet().stream().collect(Collectors.toMap(
                id -> id,
                id -> api.getAttribute(player, id)
        ));
        var baseSnapshot = api.getDefinitions().keySet().stream().collect(Collectors.toMap(
                id -> id,
                id -> api.getBaseAttribute(player, id)
        ));
        player.connection.send(new ClientboundCustomPayloadPacket(
                new SyncAttributesPacket(
                        snapshot,
                        baseSnapshot,
                        container.getAvailablePoints(),
                        ClassQuestManager.data(player).getCurrentClass().id()
                )
        ));
    }
}
