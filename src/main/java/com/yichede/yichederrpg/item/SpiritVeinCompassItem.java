package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.quest.SpiritVeinMainQuestManager;
import com.yichede.yichederrpg.spiritvein.SpiritVein;
import com.yichede.yichederrpg.spiritvein.SpiritVeinSavedData;
import com.yichede.yichederrpg.spiritvein.SpiritVeinVillageScanner;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritVeinCompassItem extends Item {
    private static final int COOLDOWN_TICKS = 40;

    public SpiritVeinCompassItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal("尋脈羅盤").withStyle(ChatFormatting.AQUA);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.CONSUME;
        }
        if (serverLevel.dimension() != Level.OVERWORLD) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("尋脈羅盤只能在主世界感應村莊靈脈。")
                    .withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.SUCCESS;
        }

        SpiritVeinMainQuestManager.recordCompassUsed(serverPlayer);
        SpiritVeinVillageScanner.scanAround(serverLevel, player.blockPosition());
        SpiritVeinSavedData data = SpiritVeinSavedData.get(serverLevel);
        data.recoverAll(serverLevel);
        Optional<SpiritVein> nearest = data.allVeins().stream()
                .filter(vein -> vein.dimension().equals(Level.OVERWORLD.identifier().toString()))
                .min(Comparator.comparingDouble(vein -> vein.horizontalDistanceToSqr(player.blockPosition())));

        if (nearest.isEmpty()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("附近尚未感應到靈脈。靠近村莊後再使用。")
                    .withStyle(ChatFormatting.YELLOW), false);
            return InteractionResult.SUCCESS;
        }

        SpiritVein vein = nearest.get();
        int distance = (int) Math.round(Math.sqrt(vein.horizontalDistanceToSqr(player.blockPosition())));
        int auraPercent = (int) Math.round(vein.auraRatio() * 100.0D);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("尋脈羅盤指向：" + directionTo(player, vein)
                + "，約 " + distance + " 格。").withStyle(ChatFormatting.AQUA), false);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("靈脈階級：" + vein.tier().displayName()
                + "，靈氣 " + auraPercent + "%。").withStyle(vein.tier().color()), false);
        player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.literal("右鍵感應最近的村莊靈脈方向。").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("靠近村莊時會協助喚醒靈脈節點。").withStyle(ChatFormatting.DARK_AQUA));
    }

    private static String directionTo(Player player, SpiritVein vein) {
        int dx = vein.center().getX() - player.blockPosition().getX();
        int dz = vein.center().getZ() - player.blockPosition().getZ();
        if (Math.abs(dx) < 8 && Math.abs(dz) < 8) {
            return "就在附近";
        }

        String northSouth = dz > 8 ? "南" : dz < -8 ? "北" : "";
        String eastWest = dx > 8 ? "東" : dx < -8 ? "西" : "";
        String direction = northSouth + eastWest;
        return direction.isBlank() ? "就在附近" : direction;
    }
}
