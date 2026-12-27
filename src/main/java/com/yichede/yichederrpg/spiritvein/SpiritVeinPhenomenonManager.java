package com.yichede.yichederrpg.spiritvein;

import com.yichede.yichederrpg.block.HerbCropBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SpiritVeinPhenomenonManager {
    public static final int OVERFLOW_INTERVAL_TICKS = 200;

    private static final int OVERFLOW_EXP_REWARD = 1;
    private static final long BLOOM_COOLDOWN_TICKS = 12_000L;
    private static final long BLOOM_DURATION_TICKS = 1_200L;
    private static final int BLOOM_Y_RANGE = 5;
    private static final int MAX_BLOOMS_PER_EVENT = 48;
    private static final double BLESSING_MIN_AURA_RATIO = 0.50D;
    private final Map<BlockPos, BloomedHerb> activeBlooms = new HashMap<>();

    SpiritVeinPhenomenonManager() {
    }

    void clear() {
        activeBlooms.clear();
    }

    void tick(ServerLevel level, SpiritVeinSavedData data) {
        long gameTime = level.getGameTime();
        expireBlooms(level, gameTime);

        String dimension = level.dimension().identifier().toString();
        for (SpiritVein vein : data.allVeins()) {
            if (!vein.dimension().equals(dimension)) {
                continue;
            }

            List<ServerPlayer> nearbyPlayers = nearbyPlayers(level, vein);
            if (nearbyPlayers.isEmpty()) {
                continue;
            }

            if (vein.auraRatio() >= BLESSING_MIN_AURA_RATIO) {
                blessNearbyCrops(level, vein);
            }

            if (!vein.isFull()) {
                continue;
            }

            rewardOverflow(level, vein, nearbyPlayers);
            if (gameTime - vein.lastPhenomenonGameTime() >= BLOOM_COOLDOWN_TICKS) {
                int bloomed = bloomNearbyHerbs(level, vein, gameTime);
                data.markPhenomenon(vein, gameTime);
                if (bloomed > 0) {
                    announceBloom(level, vein, nearbyPlayers, bloomed);
                }
            }
        }
    }

    private static void blessNearbyCrops(ServerLevel level, SpiritVein vein) {
        int radius = blessingRadius(vein);
        int attempts = 8 + vein.tier().ordinal() * 3;
        BlockPos center = vein.center();

        for (int i = 0; i < attempts; i++) {
            int dx = level.getRandom().nextInt(radius * 2 + 1) - radius;
            int dz = level.getRandom().nextInt(radius * 2 + 1) - radius;
            if (dx * dx + dz * dz > radius * radius) {
                continue;
            }
            int dy = level.getRandom().nextInt(BLOOM_Y_RANGE * 2 + 1) - BLOOM_Y_RANGE;
            BlockPos pos = center.offset(dx, dy, dz);
            if (!level.hasChunkAt(pos)) {
                continue;
            }

            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof CropBlock crop) || crop.isMaxAge(state)) {
                continue;
            }
            if (level.getRandom().nextDouble() > blessingChance(vein)) {
                continue;
            }

            level.setBlock(pos, crop.getStateForAge(Math.min(crop.getMaxAge(), crop.getAge(state) + 1)), 2);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    pos.getX() + 0.5D, pos.getY() + 0.72D, pos.getZ() + 0.5D,
                    3, 0.14D, 0.18D, 0.14D, 0.01D);
        }
    }

    private static int blessingRadius(SpiritVein vein) {
        return Math.max(10, Math.min(24, vein.tier().influenceRadius() / 3));
    }

    private static double blessingChance(SpiritVein vein) {
        return 0.16D + vein.tier().ordinal() * 0.02D;
    }

    private static List<ServerPlayer> nearbyPlayers(ServerLevel level, SpiritVein vein) {
        double radius = vein.tier().influenceRadius();
        AABB area = new AABB(
                vein.center().getX() - radius, level.getMinY(), vein.center().getZ() - radius,
                vein.center().getX() + radius + 1.0D, level.getMaxY(), vein.center().getZ() + radius + 1.0D
        );
        double radiusSqr = radius * radius;
        return level.getEntitiesOfClass(ServerPlayer.class, area,
                player -> !player.isSpectator() && vein.horizontalDistanceToSqr(player.blockPosition()) <= radiusSqr);
    }

    private static void rewardOverflow(ServerLevel level, SpiritVein vein, List<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            com.yichede.yichederrpg.experience.ExperienceBalance.grantExperienceAndGetActual(player, OVERFLOW_EXP_REWARD);
            level.sendParticles(ParticleTypes.ENCHANT,
                    player.getX(), player.getY() + 0.8D, player.getZ(),
                    8, 0.28D, 0.32D, 0.28D, 0.015D);
        }
        if (!players.isEmpty()) {
            level.sendParticles(ParticleTypes.END_ROD,
                    vein.center().getX() + 0.5D, vein.center().getY() + 1.1D, vein.center().getZ() + 0.5D,
                    14, 0.8D, 0.35D, 0.8D, 0.025D);
        }
    }

    private int bloomNearbyHerbs(ServerLevel level, SpiritVein vein, long gameTime) {
        int radius = bloomRadius(vein);
        int bloomed = 0;
        BlockPos center = vein.center();
        BlockPos from = center.offset(-radius, -BLOOM_Y_RANGE, -radius);
        BlockPos to = center.offset(radius, BLOOM_Y_RANGE, radius);
        double radiusSqr = radius * radius;

        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            if (bloomed >= MAX_BLOOMS_PER_EVENT) {
                break;
            }
            if (!level.hasChunkAt(pos) || center.distSqr(pos) > radiusSqr + BLOOM_Y_RANGE * BLOOM_Y_RANGE) {
                continue;
            }

            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof HerbCropBlock herb) || herb.isMaxAge(state)) {
                continue;
            }

            BlockState bloomedState = herb.getStateForAge(herb.getMaxAge());
            BlockPos key = pos.immutable();
            activeBlooms.putIfAbsent(key, new BloomedHerb(state, bloomedState, gameTime + BLOOM_DURATION_TICKS));
            level.setBlock(key, bloomedState, 3);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    key.getX() + 0.5D, key.getY() + 0.75D, key.getZ() + 0.5D,
                    6, 0.2D, 0.25D, 0.2D, 0.02D);
            bloomed++;
        }
        return bloomed;
    }

    private static int bloomRadius(SpiritVein vein) {
        return Math.max(14, Math.min(24, vein.tier().influenceRadius() / 4));
    }

    private static void announceBloom(ServerLevel level, SpiritVein vein, List<ServerPlayer> players, int bloomed) {
        level.playSound(null, vein.center(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 1.0F, 1.35F);
        level.sendParticles(ParticleTypes.GLOW,
                vein.center().getX() + 0.5D, vein.center().getY() + 1.2D, vein.center().getZ() + 0.5D,
                48, 1.2D, 0.55D, 1.2D, 0.035D);
        Component message = Component.translatable("message.yichederrpg.spirit_vein_bloom", bloomed);
        for (ServerPlayer player : players) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, message, true);
        }
    }

    private void expireBlooms(ServerLevel level, long gameTime) {
        activeBlooms.entrySet().removeIf(entry -> {
            BloomedHerb bloom = entry.getValue();
            if (gameTime < bloom.expireGameTime) {
                return false;
            }

            BlockPos pos = entry.getKey();
            if (level.hasChunkAt(pos) && level.getBlockState(pos).equals(bloom.bloomedState)) {
                level.setBlock(pos, bloom.originalState, 3);
            }
            return true;
        });
    }

    private record BloomedHerb(BlockState originalState, BlockState bloomedState, long expireGameTime) {
    }
}
