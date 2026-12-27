package com.yichede.yichederrpg.warship;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public final class WarshipShieldStructure {
    private WarshipShieldStructure() {
    }

    /**
     * The placed block is the bottom-center control core. The remaining blocks form a
     * true 3 x 3 x 3 reserved generator volume above the deck.
     */
    public static List<BlockPos> offsets() {
        List<BlockPos> result = new ArrayList<>(27);
        for (int y = 0; y < 3; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    result.add(new BlockPos(x, y, z));
                }
            }
        }
        return result;
    }

    public static boolean assemble(ServerLevel level, BlockPos anchor,
                                   @Nullable LivingEntity placer, ItemStack placedStack) {
        List<BlockPos> offsets = offsets();
        for (BlockPos offset : offsets) {
            if (offset.equals(BlockPos.ZERO)) {
                continue;
            }
            if (!level.getBlockState(anchor.offset(offset)).isAir()) {
                failPlacement(level, anchor, offsets, placer, placedStack);
                return false;
            }
        }
        for (BlockPos offset : offsets) {
            if (!offset.equals(BlockPos.ZERO)) {
                level.setBlock(anchor.offset(offset),
                        WarshipContent.SHIELD_GENERATOR_PART.get().defaultBlockState(), 3);
            }
        }
        return true;
    }

    private static void failPlacement(ServerLevel level, BlockPos anchor, List<BlockPos> offsets,
                                      @Nullable LivingEntity placer, ItemStack placedStack) {
        // Nothing was staged: do not delete a neighboring generator's reserved parts.
        level.removeBlock(anchor, false);
        if (placer instanceof Player player && !player.getAbilities().instabuild) {
            placedStack.grow(1);
        }
        if (placer instanceof Player player) {
            player.sendSystemMessage(Component.translatable(
                    "message.yichederrpg.warship.shield_space_blocked"));
        }
    }

    public static boolean complete(Level level, BlockPos anchor) {
        for (BlockPos offset : offsets()) {
            BlockState state = level.getBlockState(anchor.offset(offset));
            if (offset.equals(BlockPos.ZERO)) {
                if (!state.is(WarshipContent.SHIELD_GENERATOR.get())) {
                    return false;
                }
            } else if (!state.is(WarshipContent.SHIELD_GENERATOR_PART.get())) {
                return false;
            }
        }
        return true;
    }

    public static void dismantle(ServerLevel level, BlockPos anchor) {
        clearParts(level, anchor, offsets());
    }

    private static void clearParts(ServerLevel level, BlockPos anchor, List<BlockPos> offsets) {
        for (BlockPos offset : offsets) {
            if (offset.equals(BlockPos.ZERO)) {
                continue;
            }
            BlockPos target = anchor.offset(offset);
            if (level.getBlockState(target).is(WarshipContent.SHIELD_GENERATOR_PART.get())) {
                level.removeBlock(target, false);
            }
        }
    }

    @Nullable
    public static BlockPos findAnchor(Level level, BlockPos partPos) {
        if (level.getBlockState(partPos).is(WarshipContent.SHIELD_GENERATOR.get())) {
            return partPos.immutable();
        }
        if (!level.getBlockState(partPos).is(WarshipContent.SHIELD_GENERATOR_PART.get())) return null;
        for (BlockPos candidate : BlockPos.betweenClosed(
                partPos.offset(-1, -2, -1), partPos.offset(1, 0, 1))) {
            if (!level.getBlockState(candidate).is(WarshipContent.SHIELD_GENERATOR.get())) {
                continue;
            }
            for (BlockPos offset : offsets()) {
                if (candidate.offset(offset).equals(partPos)) {
                    return candidate.immutable();
                }
            }
        }
        return null;
    }
}
