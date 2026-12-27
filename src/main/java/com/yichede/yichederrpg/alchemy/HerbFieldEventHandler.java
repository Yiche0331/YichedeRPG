package com.yichede.yichederrpg.alchemy;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.block.HerbCropBlock;
import com.yichede.yichederrpg.dimension.HubIslandGenerator;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.spiritpool.HubSpiritPoolSavedData;
import com.yichede.yichederrpg.spiritvein.SpiritVein;
import com.yichede.yichederrpg.spiritvein.SpiritVeinSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import java.util.Optional;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class HerbFieldEventHandler {
    private static final int SPIRIT_POOL_MUTATION_RADIUS = 36;
    private static final double SPIRIT_FARMLAND_MUTATION_CHANCE = 0.04D;
    private static final double SPIRIT_POOL_MUTATION_CHANCE = 0.02D;
    private static final double SPIRIT_POOL_SURPLUS_BONUS = 0.02D;
    private static final double MAX_MUTATION_CHANCE = 0.10D;

    private HerbFieldEventHandler() {
    }

    @SubscribeEvent
    public static void onFarmlandInfused(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND
                || !(event.getEntity() instanceof ServerPlayer player)
                || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }

        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        ItemStack stack = event.getItemStack();
        if (!state.is(Blocks.FARMLAND) || !stack.is(ModItems.HERB_ESSENCE.get())) {
            return;
        }

        if (!SpiritFarmlandManager.convertFarmland(level, pos, false)) {
            return;
        }
        if (!player.isCreative()) {
            stack.shrink(1);
        }
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.75F, 1.35F);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                pos.getX() + 0.5D, pos.getY() + 1.05D, pos.getZ() + 0.5D,
                12, 0.32D, 0.18D, 0.32D, 0.02D);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.spirit_farmland_created")
                .withStyle(ChatFormatting.GREEN), true);
        event.setCancellationResult(InteractionResult.CONSUME);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onHerbHarvest(BreakBlockEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)
                || player.isCreative()
                || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }

        BlockState state = event.getState();
        if (!(state.getBlock() instanceof HerbCropBlock herb) || !herb.isMaxAge(state)) {
            return;
        }

        BlockPos pos = event.getPos();
        double chance = mutationChance(level, pos);
        SpiritFarmlandManager.consumeSpiritFarmland(level, pos.below(), true);
        if (chance <= 0.0D || player.getRandom().nextDouble() >= chance) {
            return;
        }

        Block.popResource(level, pos, new ItemStack(ModItems.MUTATED_HERB_ESSENCE.get()));
        level.sendParticles(ParticleTypes.GLOW,
                pos.getX() + 0.5D, pos.getY() + 0.8D, pos.getZ() + 0.5D,
                10, 0.22D, 0.25D, 0.22D, 0.018D);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.herb_mutation")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    private static double mutationChance(ServerLevel level, BlockPos pos) {
        double chance = 0.0D;
        if (level.getBlockState(pos.below()).is(ModBlocks.SPIRIT_FARMLAND.get())) {
            chance += SPIRIT_FARMLAND_MUTATION_CHANCE;
        }

        Optional<SpiritVein> vein = SpiritVeinSavedData.get(level).findNearest(level, pos, 128.0D)
                .filter(found -> found.horizontalDistanceToSqr(pos) <= (double) found.tier().influenceRadius() * found.tier().influenceRadius())
                .filter(found -> found.auraRatio() >= 0.50D);
        if (vein.isPresent()) {
            chance += 0.01D + vein.get().tier().ordinal() * 0.005D;
        }

        if (ModDimensions.isRPGHub(level)) {
            BlockPos core = HubIslandGenerator.getSpiritPoolCorePos();
            double radiusSqr = (double) SPIRIT_POOL_MUTATION_RADIUS * SPIRIT_POOL_MUTATION_RADIUS;
            if (core.distSqr(pos) <= radiusSqr) {
                HubSpiritPoolSavedData pool = HubSpiritPoolSavedData.get(level);
                if (pool.liquid() > 0) {
                    chance += SPIRIT_POOL_MUTATION_CHANCE + (pool.surplusActive() ? SPIRIT_POOL_SURPLUS_BONUS : 0.0D);
                }
            }
        }

        return Math.min(MAX_MUTATION_CHANCE, chance);
    }
}
