package com.yichede.yichederrpg.warship;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;

import java.util.List;

public record WarshipCompatibilityReport(
        int blockEntities,
        int menuProviders,
        int itemCapabilities,
        int fluidCapabilities,
        int shadowTickOnly
) {
    public static WarshipCompatibilityReport inspect(ServerLevel shadow, BlockPos anchor,
                                                     List<ShipBlockData> structure) {
        int blockEntities = 0;
        int menuProviders = 0;
        int itemCapabilities = 0;
        int fluidCapabilities = 0;
        int shadowTickOnly = 0;
        for (ShipBlockData block : structure) {
            BlockPos pos = anchor.offset(block.localPos());
            BlockEntity blockEntity = shadow.getBlockEntity(pos);
            if (blockEntity == null) {
                continue;
            }
            blockEntities++;
            if (shadow.getBlockState(pos).getMenuProvider(shadow, pos) != null) {
                menuProviders++;
            }
            boolean item = false;
            boolean fluid = false;
            for (Direction side : Direction.values()) {
                item |= shadow.getCapability(Capabilities.Item.BLOCK, pos, side) != null;
                fluid |= shadow.getCapability(Capabilities.Fluid.BLOCK, pos, side) != null;
            }
            if (item) itemCapabilities++;
            if (fluid) fluidCapabilities++;
            if (!item && !fluid && shadow.getBlockState(pos).getMenuProvider(shadow, pos) == null) {
                shadowTickOnly++;
            }
        }
        return new WarshipCompatibilityReport(blockEntities, menuProviders, itemCapabilities,
                fluidCapabilities, shadowTickOnly);
    }

    public void sendTo(ServerPlayer player) {
        player.sendSystemMessage(Component.literal(
                "戰艦功能方塊相容性：方塊實體 " + blockEntities
                        + "、可開啟介面 " + menuProviders
                        + "、物品能力 " + itemCapabilities
                        + "、流體能力 " + fluidCapabilities
                        + "、僅影子空間運作 " + shadowTickOnly + "。"));
        player.sendSystemMessage(Component.translatable("message.yichederrpg.warship.compatibility_unverified"));
    }
}
