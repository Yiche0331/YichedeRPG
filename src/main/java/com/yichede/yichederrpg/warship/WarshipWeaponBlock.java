package com.yichede.yichederrpg.warship;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;

public final class WarshipWeaponBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

    private final WarshipWeaponType type;

    public WarshipWeaponBlock(WarshipWeaponType type, BlockBehaviour.Properties properties) {
        super(properties);
        this.type = type;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
    }

    public WarshipWeaponType type() {
        return type;
    }


    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WarshipWeaponBlockEntity(pos, state);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        SpiritWarshipEntity ship = context.getLevel() instanceof ServerLevel server
                ? SpiritWarshipEntity.findByShadowPosition(server, context.getClickedPos()) : null;
        return defaultBlockState().setValue(FACING, ship == null
                ? context.getHorizontalDirection().getOpposite() : ship.bowFacing());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
                            ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel serverLevel) {
            WarshipWeaponStructure.assemble(serverLevel, pos, state, placer, stack);
        }
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, net.minecraft.world.InteractionHand hand,
                                          BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof WarshipWeaponBlockEntity weapon
                && weapon.weaponType().requiresAmmo() && stack.is(weapon.weaponType().ammoItem())) {
            if (!level.isClientSide() && weapon.insertOneAmmo(stack)) {
                player.sendSystemMessage(Component.translatable(
                        "message.yichederrpg.warship.weapon_ammo_inserted", weapon.ammoCount()));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof WarshipWeaponBlockEntity weapon) {
            player.sendSystemMessage(Component.translatable(
                    "message.yichederrpg.warship.weapon_ground_status",
                    Component.translatable("block.yichederrpg.warship_" + type.id()), weapon.ammoCount()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel serverLevel) {
            WarshipWeaponStructure.dismantle(serverLevel, pos, type, state.getValue(FACING));
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos,
                                               boolean movedByPiston) {
        if (level.getBlockEntity(pos) instanceof WarshipWeaponBlockEntity weapon) {
            Containers.dropContents(level, pos, weapon);
        }
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
    }
}
