package com.yichede.yichederrpg.warship;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

public final class WarshipWeaponStructure {
    private static final int SEARCH_RADIUS = 12;

    private WarshipWeaponStructure() {
    }

    public static List<BlockPos> offsets(WarshipWeaponType type, Direction facing) {
        Direction forward = facing.getAxis().isHorizontal() ? facing : Direction.SOUTH;
        Direction right = forward.getClockWise();
        int halfWidth = type.width() / 2;
        List<BlockPos> result = new ArrayList<>(type.width() * type.height() * type.length());
        for (int longitudinal = 0; longitudinal < type.length(); longitudinal++) {
            for (int vertical = 0; vertical < type.height(); vertical++) {
                for (int lateral = -halfWidth; lateral <= halfWidth; lateral++) {
                    result.add(new BlockPos(
                            forward.getStepX() * longitudinal + right.getStepX() * lateral,
                            vertical,
                            forward.getStepZ() * longitudinal + right.getStepZ() * lateral));
                }
            }
        }
        return result;
    }

    public static boolean assemble(ServerLevel level, BlockPos anchor, BlockState anchorState,
                                   @Nullable LivingEntity placer, ItemStack placedStack) {
        if (!(anchorState.getBlock() instanceof WarshipWeaponBlock weapon)) {
            return false;
        }
        Direction facing = anchorState.getValue(WarshipWeaponBlock.FACING);
        List<BlockPos> offsets = offsets(weapon.type(), facing);
        for (BlockPos offset : offsets) {
            if (offset.equals(BlockPos.ZERO)) {
                continue;
            }
            BlockState existing = level.getBlockState(anchor.offset(offset));
            if (!existing.isAir()) {
                failPlacement(level, anchor, offsets, placer, placedStack);
                return false;
            }
        }
        for (BlockPos offset : offsets) {
            if (!offset.equals(BlockPos.ZERO)) {
                level.setBlock(anchor.offset(offset), WarshipContent.WEAPON_PART.get().defaultBlockState(), 3);
            }
        }
        return true;
    }

    private static void failPlacement(ServerLevel level, BlockPos anchor, List<BlockPos> offsets,
                                      @Nullable LivingEntity placer, ItemStack placedStack) {
        // Preflight failed before any parts were written. Existing parts belong to another device.
        level.removeBlock(anchor, false);
        if (placer instanceof Player player && !player.getAbilities().instabuild) {
            placedStack.grow(1);
        }
        if (placer instanceof Player player) {
            player.sendSystemMessage(Component.translatable(
                    "message.yichederrpg.warship.weapon_space_blocked"));
        }
    }

    public static boolean complete(Level level, BlockPos anchor, WarshipWeaponType type, Direction facing) {
        for (BlockPos offset : offsets(type, facing)) {
            BlockState state = level.getBlockState(anchor.offset(offset));
            if (offset.equals(BlockPos.ZERO)) {
                if (!(state.getBlock() instanceof WarshipWeaponBlock weapon) || weapon.type() != type) {
                    return false;
                }
            } else if (!state.is(WarshipContent.WEAPON_PART.get())) {
                return false;
            }
        }
        return true;
    }

    public static void dismantle(ServerLevel level, BlockPos anchor, WarshipWeaponType type, Direction facing) {
        clearParts(level, anchor, offsets(type, facing));
    }

    private static void clearParts(ServerLevel level, BlockPos anchor, List<BlockPos> offsets) {
        for (BlockPos offset : offsets) {
            if (offset.equals(BlockPos.ZERO)) {
                continue;
            }
            BlockPos target = anchor.offset(offset);
            if (level.getBlockState(target).is(WarshipContent.WEAPON_PART.get())) {
                level.removeBlock(target, false);
            }
        }
    }

    @Nullable
    public static Anchor findAnchor(Level level, BlockPos partPos) {
        BlockState direct = level.getBlockState(partPos);
        if (direct.getBlock() instanceof WarshipWeaponBlock weapon) {
            return new Anchor(partPos.immutable(), weapon.type(), direct.getValue(WarshipWeaponBlock.FACING));
        }
        if (!direct.is(WarshipContent.WEAPON_PART.get())) return null;
        for (BlockPos candidate : BlockPos.betweenClosed(
                partPos.offset(-SEARCH_RADIUS, -5, -SEARCH_RADIUS),
                partPos.offset(SEARCH_RADIUS, 1, SEARCH_RADIUS))) {
            BlockState state = level.getBlockState(candidate);
            if (!(state.getBlock() instanceof WarshipWeaponBlock weapon)) {
                continue;
            }
            Direction facing = state.getValue(WarshipWeaponBlock.FACING);
            for (BlockPos offset : offsets(weapon.type(), facing)) {
                if (candidate.offset(offset).equals(partPos)) {
                    return new Anchor(candidate.immutable(), weapon.type(), facing);
                }
            }
        }
        return null;
    }

    public record Anchor(BlockPos pos, WarshipWeaponType type, Direction facing) {
    }
}
