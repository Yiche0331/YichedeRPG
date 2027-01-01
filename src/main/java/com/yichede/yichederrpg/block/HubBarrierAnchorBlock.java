package com.yichede.yichederrpg.block;

import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.hubraid.HubRaidManager;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

@SuppressWarnings({"null", "MissingNullability"})
public class HubBarrierAnchorBlock extends Block {
    private static final DustParticleOptions ANCHOR_DUST = new DustParticleOptions(0x7DEBFF, 1.15F);
    private static final VoxelShape SHAPE = Shapes.or(
            box(3.0D, 0.0D, 3.0D, 13.0D, 2.0D, 13.0D),
            box(5.0D, 2.0D, 5.0D, 11.0D, 12.0D, 11.0D),
            box(4.0D, 12.0D, 4.0D, 12.0D, 15.0D, 12.0D)
    );

    public HubBarrierAnchorBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }


    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moved) {
        super.onPlace(state, level, pos, previous, moved);
        if (level instanceof ServerLevel server) HubRaidManager.checkDefenseAfterEvent(server, pos);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        HubRaidManager.checkDefenseAfterEvent(level, pos);
        super.affectNeighborsAfterRemoval(state, level, pos, moved);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel) || !ModDimensions.isRPGHub(level)) {
            RpgPlayerBridge.sendClientMessage(player, Component.literal("結界錨樁只有放在空島大廳結界附近才會提供加成。")
                    .withStyle(ChatFormatting.GRAY), false);
            return InteractionResult.CONSUME;
        }

        HubRaidManager.BarrierAnchorStatus status = HubRaidManager.barrierAnchorStatus(serverLevel, pos);
        if (!status.inDefenseRange()) {
            RpgPlayerBridge.sendClientMessage(player, Component.literal("此結界錨樁不在大廳結界範圍內，目前不會生效。")
                    .withStyle(ChatFormatting.RED), false);
        }
        RpgPlayerBridge.sendClientMessage(player, Component.literal("結界錨樁：有效 " + status.effectiveAnchors()
                        + "/" + status.maxEffectiveAnchors() + "，結界耐久 +" + status.bonusPercent()
                        + "% / +" + status.maxBonusPercent() + "%。")
                .withStyle(ChatFormatting.AQUA), false);
        if (status.anchorDamageEnabled()) {
            int chancePercent = (int) Math.round(status.anchorDamageChance() * 100.0D);
            RpgPlayerBridge.sendClientMessage(player, Component.literal("破損風險：裂痕達 "
                            + status.anchorDamageCrackThresholdPercent() + "% 後，每 "
                            + status.anchorDamageCooldownSeconds() + " 秒有 " + chancePercent
                            + "% 機率毀損 1 個，本場最多 " + status.anchorDamageMaxBreaksPerRaid() + " 個。")
                    .withStyle(ChatFormatting.YELLOW), false);
        } else {
            RpgPlayerBridge.sendClientMessage(player, Component.literal("破損風險：目前已關閉。")
                    .withStyle(ChatFormatting.GRAY), false);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) != 0) {
            return;
        }
        level.addParticle(ANCHOR_DUST, pos.getX() + 0.5D, pos.getY() + 1.05D, pos.getZ() + 0.5D,
                0.0D, 0.025D, 0.0D);
    }
}
