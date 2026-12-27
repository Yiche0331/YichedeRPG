package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.network.packet.OpenSpiritVeinRecordBookPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.quest.SpiritVeinMainQuestManager;
import com.yichede.yichederrpg.spiritvein.SpiritVein;
import com.yichede.yichederrpg.spiritvein.SpiritVeinSavedData;
import com.yichede.yichederrpg.spiritvein.SpiritVeinVillageScanner;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritVeinRecordBookItem extends Item {
    public SpiritVeinRecordBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.CONSUME;
        }
        MinecraftServer server = serverPlayer.level().getServer();

        if (level instanceof ServerLevel serverLevel && serverLevel.dimension() == Level.OVERWORLD) {
            Optional<SpiritVein> nearby = SpiritVeinVillageScanner.scanAround(serverLevel, player.blockPosition());
            nearby.ifPresent(vein -> SpiritVeinMainQuestManager.recordKnownVein(serverPlayer, vein));
        }

        ServerLevel overworld = server.overworld();
        SpiritVeinSavedData data = SpiritVeinSavedData.get(overworld);
        data.recoverAll(overworld);
        List<String> ids = SpiritVeinMainQuestManager.knownVeinIds(serverPlayer);
        List<OpenSpiritVeinRecordBookPacket.Entry> entries = new ArrayList<>();
        for (String id : ids) {
            Optional<SpiritVein> veinOptional = data.findById(id);
            if (veinOptional.isEmpty()) {
                continue;
            }
            SpiritVein vein = veinOptional.get();
            int auraPercent = (int) Math.round(vein.auraRatio() * 100.0D);
            entries.add(new OpenSpiritVeinRecordBookPacket.Entry(
                    vein.id(),
                    vein.tier().id(),
                    vein.tier().displayName(),
                    textColor(vein.tier().color()),
                    vein.center().getX(),
                    vein.center().getY(),
                    vein.center().getZ(),
                    auraPercent,
                    vein.stability()
            ));
        }
        SpiritVeinMainQuestManager.recordRecordBookReviewed(serverPlayer, entries.size());
        boolean originValid = level instanceof ServerLevel serverLevel && serverLevel.dimension() == Level.OVERWORLD;
        RpgNetworkBridge.sendToPlayer(serverPlayer, new OpenSpiritVeinRecordBookPacket(
                originValid,
                originValid ? player.getX() : 0.0D,
                originValid ? player.getZ() : 0.0D,
                entries
        ));
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag flag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.spirit_vein_record_book.line1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.yichederrpg.spirit_vein_record_book.line2").withStyle(ChatFormatting.DARK_AQUA));
    }

    private static int textColor(ChatFormatting formatting) {
        if (formatting == null) {
            return 0xFFFFFFFF;
        }
        return 0xFF000000 | switch (formatting) {
            case BLACK -> 0x000000;
            case DARK_BLUE -> 0x0000AA;
            case DARK_GREEN -> 0x00AA00;
            case DARK_AQUA -> 0x00AAAA;
            case DARK_RED -> 0xAA0000;
            case DARK_PURPLE -> 0xAA00AA;
            case GOLD -> 0xFFAA00;
            case GRAY -> 0xAAAAAA;
            case DARK_GRAY -> 0x555555;
            case BLUE -> 0x5555FF;
            case GREEN -> 0x55FF55;
            case AQUA -> 0x55FFFF;
            case RED -> 0xFF5555;
            case LIGHT_PURPLE -> 0xFF55FF;
            case YELLOW -> 0xFFFF55;
            case WHITE -> 0xFFFFFF;
            default -> 0xFFFFFF;
        };
    }
}
