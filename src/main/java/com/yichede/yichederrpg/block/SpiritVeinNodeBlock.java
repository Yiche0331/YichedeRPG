package com.yichede.yichederrpg.block;

import com.yichede.yichederrpg.quest.SpiritVeinMainQuestManager;
import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.spiritvein.SpiritVein;
import com.yichede.yichederrpg.spiritvein.SpiritVeinDynamics;
import com.yichede.yichederrpg.spiritvein.SpiritVeinSavedData;
import com.yichede.yichederrpg.spiritvein.SpiritVeinTier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Optional;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritVeinNodeBlock extends Block {
    public static final IntegerProperty TIER = IntegerProperty.create("tier", 0, 4);
    private static final int LOOKUP_RADIUS = 20;
    private static final VoxelShape SHAPE = Shapes.or(
            box(0.0D, 0.0D, 0.0D, 16.0D, 4.0D, 16.0D),
            box(2.0D, 4.0D, 2.0D, 14.0D, 7.0D, 14.0D),
            box(4.0D, 7.0D, 4.0D, 12.0D, 16.0D, 12.0D),
            box(0.0D, 4.0D, 6.0D, 4.0D, 12.0D, 10.0D),
            box(12.0D, 4.0D, 6.0D, 16.0D, 12.0D, 10.0D),
            box(6.0D, 4.0D, 0.0D, 10.0D, 12.0D, 4.0D),
            box(6.0D, 4.0D, 12.0D, 10.0D, 12.0D, 16.0D)
    );

    public SpiritVeinNodeBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(TIER, 0));
    }


    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TIER);
    }

    public static BlockState stateForTier(SpiritVeinTier tier) {
        return ModBlocks.SPIRIT_VEIN_NODE.get()
                .defaultBlockState()
                .setValue(TIER, Math.max(0, Math.min(4, tier.ordinal())));
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return ItemStack.EMPTY;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        boolean herbEssence = stack.is(ModItems.HERB_ESSENCE.get());
        boolean spiritEssence = stack.is(ModItems.SPIRIT_ESSENCE.get());
        if (!herbEssence && !spiritEssence) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.CONSUME;
        }

        SpiritVeinSavedData data = SpiritVeinSavedData.get(serverLevel);
        data.recoverAll(serverLevel);
        Optional<SpiritVein> veinOptional = data.findNearest(serverLevel, pos, LOOKUP_RADIUS);
        if (veinOptional.isEmpty()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.spirit_vein_node.no_data")
                    .withStyle(ChatFormatting.GRAY), false);
            return InteractionResult.CONSUME;
        }

        SpiritVein vein = veinOptional.get();
        int amount = spiritEssence ? 6 : 3;
        data.stabilize(vein, amount, serverLevel.getGameTime());
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        spawnStabilizeParticles(serverLevel, pos, spiritEssence);
        serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.85F, spiritEssence ? 1.25F : 1.05F);
        if (player instanceof ServerPlayer serverPlayer) {
            SpiritVeinMainQuestManager.recordVeinStabilized(serverPlayer, vein);
        }
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.spirit_vein_node.stabilized", vein.stability())
                .withStyle(stabilityColor(vein.stability())), false);
        return InteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.CONSUME;
        }

        SpiritVeinSavedData data = SpiritVeinSavedData.get(serverLevel);
        data.recoverAll(serverLevel);
        Optional<SpiritVein> veinOptional = data.findNearest(serverLevel, pos, LOOKUP_RADIUS);
        if (veinOptional.isEmpty()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.spirit_vein_node.no_data")
                    .withStyle(ChatFormatting.GRAY), false);
            return InteractionResult.CONSUME;
        }

        SpiritVein vein = veinOptional.get();
        int auraPercent = (int) Math.round(vein.auraRatio() * 100.0D);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.spirit_vein_node.tier", vein.tier().displayName())
                .withStyle(vein.tier().color()), false);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.spirit_vein_node.center",
                vein.center().getX(), vein.center().getY(), vein.center().getZ()).withStyle(ChatFormatting.DARK_AQUA), false);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.spirit_vein_node.aura",
                vein.aura(), vein.tier().maxAura(), auraPercent, vein.state().displayName()).withStyle(vein.state().color()), false);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.spirit_vein_node.stability", vein.stability())
                .withStyle(stabilityColor(vein.stability())), false);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.spirit_vein_node.tide",
                Component.translatable(SpiritVeinDynamics.tideNameKey(serverLevel.getGameTime(), vein)),
                percent(SpiritVeinDynamics.tideMultiplier(serverLevel.getGameTime(), vein))).withStyle(ChatFormatting.AQUA), false);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.spirit_vein_node.moon",
                Component.translatable(SpiritVeinDynamics.moonNameKey(serverLevel, vein)),
                percent(SpiritVeinDynamics.moonMultiplier(serverLevel, vein))).withStyle(ChatFormatting.LIGHT_PURPLE), false);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.spirit_vein_node.range",
                vein.tier().influenceRadius()).withStyle(ChatFormatting.GRAY), false);
        if (player instanceof ServerPlayer serverPlayer) {
            SpiritVeinMainQuestManager.recordNodeInspected(serverPlayer, vein);
        }
        return InteractionResult.CONSUME;
    }

    private static void spawnStabilizeParticles(ServerLevel level, BlockPos pos, boolean stronger) {
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.9D;
        double z = pos.getZ() + 0.5D;
        int count = stronger ? 28 : 18;
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y, z, count, 0.65D, 0.45D, 0.65D, 0.02D);
        level.sendParticles(ParticleTypes.ENCHANT, x, y + 0.15D, z, count / 2, 0.7D, 0.35D, 0.7D, 0.08D);
    }

    private static int percent(double multiplier) {
        return (int) Math.round(multiplier * 100.0D);
    }

    private static ChatFormatting stabilityColor(int stability) {
        if (stability >= 80) {
            return ChatFormatting.GREEN;
        }
        if (stability >= 50) {
            return ChatFormatting.YELLOW;
        }
        return ChatFormatting.RED;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double centerX = pos.getX() + 0.5D;
        double centerY = pos.getY();
        double centerZ = pos.getZ() + 0.5D;
        double spin = level.getGameTime() * 0.12D;

        for (int i = 0; i < 2; i++) {
            double angle = spin + i * Math.PI + random.nextDouble() * 0.35D;
            double radius = 0.62D + random.nextDouble() * 0.38D;
            double x = centerX + Math.cos(angle) * radius;
            double y = centerY + 0.35D + random.nextDouble() * 1.35D;
            double z = centerZ + Math.sin(angle) * radius;
            level.addParticle(ParticleTypes.END_ROD, x, y, z, 0.0D, 0.018D, 0.0D);
        }

        if (random.nextInt(2) == 0) {
            double x = centerX + (random.nextDouble() - 0.5D) * 1.45D;
            double y = centerY + 0.18D + random.nextDouble() * 1.65D;
            double z = centerZ + (random.nextDouble() - 0.5D) * 1.45D;
            level.addParticle(ParticleTypes.GLOW, x, y, z, 0.0D, 0.01D, 0.0D);
        }

        if (random.nextInt(3) == 0) {
            double angle = spin * 0.7D + random.nextDouble() * Math.PI * 2.0D;
            double radius = 0.85D + random.nextDouble() * 0.35D;
            double x = centerX + Math.cos(angle) * radius;
            double z = centerZ + Math.sin(angle) * radius;
            level.addParticle(ParticleTypes.ENCHANT, x, centerY + 0.95D, z,
                    (centerX - x) * 0.05D, 0.02D, (centerZ - z) * 0.05D);
        }

        if (random.nextInt(5) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK,
                    centerX + (random.nextDouble() - 0.5D) * 0.5D,
                    centerY + 1.15D + random.nextDouble() * 0.8D,
                    centerZ + (random.nextDouble() - 0.5D) * 0.5D,
                    0.0D, 0.025D, 0.0D);
        }
    }
}
