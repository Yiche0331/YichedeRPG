package com.yichede.yichederrpg.dimension;

import com.yichede.yichederrpg.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class HubAnimalDockingManager {
    public static final BlockPos DEFAULT_DOCK_CENTER = new BlockPos(0, 65, 65);
    public static final int DEFAULT_DOCK_RADIUS = 10;

    private static final int TRANSPORT_DELAY_TICKS = 34;
    private static final int DOCK_CLEAR_HEIGHT = 5;
    private static final double EFFECT_VIEW_DISTANCE_SQR = 64.0D * 64.0D;
    private static final Map<UUID, PendingTransport> PENDING_TRANSPORTS = new ConcurrentHashMap<>();

    private HubAnimalDockingManager() {
    }

    public static void clearPending() {
        PENDING_TRANSPORTS.clear();
    }

    public static boolean isTransporting(LivingEntity target) {
        return PENDING_TRANSPORTS.containsKey(target.getUUID());
    }

    public static void buildDefaultDock(ServerLevel level) {
        HubBuildPlan plan = new HubBuildPlan();
        planDefaultDock(plan);
        plan.applyAll(level);
        registerDefaultDock(level);
    }

    static void planDefaultDock(HubBuildPlan level) {
        int floorY = DEFAULT_DOCK_CENTER.getY() - 1;
        int minX = DEFAULT_DOCK_CENTER.getX() - DEFAULT_DOCK_RADIUS;
        int maxX = DEFAULT_DOCK_CENTER.getX() + DEFAULT_DOCK_RADIUS;
        int minZ = DEFAULT_DOCK_CENTER.getZ() - DEFAULT_DOCK_RADIUS;
        int maxZ = DEFAULT_DOCK_CENTER.getZ() + DEFAULT_DOCK_RADIUS;

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                BlockPos floor = new BlockPos(x, floorY, z);
                boolean border = x == minX || x == maxX || z == minZ || z == maxZ;
                boolean gate = isDockGate(x, z, minX, maxX, minZ, maxZ);

                level.setBlock(floor, border ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState(), 3);
                for (int y = floorY + 1; y <= floorY + DOCK_CLEAR_HEIGHT; y++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                }

                if (border && !gate) {
                    level.setBlock(floor.above(), Blocks.OAK_FENCE.defaultBlockState(), 3);
                }
            }
        }

        placeGateRow(level, minZ, Direction.NORTH);
        placeGateRow(level, maxZ, Direction.SOUTH);

        level.setBlock(DEFAULT_DOCK_CENTER, ModBlocks.ANIMAL_DOCKING_ANCHOR.get().defaultBlockState(), 3);
    }

    static void registerDefaultDock(ServerLevel level) {
        HubAnimalDockingSavedData.get(level.getServer()).addAnchor(DEFAULT_DOCK_CENTER);
    }

    public static Optional<BlockPos> selectRandomAnchor(ServerLevel hubLevel, RandomSource random) {
        List<BlockPos> anchors = HubAnimalDockingSavedData.get(hubLevel.getServer()).getValidatedAnchors(hubLevel);
        if (anchors.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(anchors.get(random.nextInt(anchors.size())));
    }

    public static void beginTransport(ServerPlayer player, LivingEntity target, BlockPos anchor) {
        PENDING_TRANSPORTS.put(target.getUUID(), new PendingTransport(
                target.level().dimension(),
                target.getUUID(),
                player.getUUID(),
                anchor.immutable(),
                TRANSPORT_DELAY_TICKS
        ));

        if (target.level() instanceof ServerLevel level) {
            spawnDepartureEffects(level, target);
            level.playSound(null, target.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.NEUTRAL, 0.85F, 1.45F);
        }
    }

    public static void tick(MinecraftServer server) {
        if (PENDING_TRANSPORTS.isEmpty()) {
            return;
        }

        Iterator<PendingTransport> iterator = PENDING_TRANSPORTS.values().iterator();
        while (iterator.hasNext()) {
            PendingTransport pending = iterator.next();
            ServerLevel sourceLevel = server.getLevel(pending.sourceDimension);
            ServerLevel hubLevel = server.getLevel(ModDimensions.RPG_HUB_LEVEL);
            if (sourceLevel == null || hubLevel == null) {
                iterator.remove();
                notifyPlayer(server, pending.playerId, "message.yichederrpg.animal_transport_pass.failed");
                continue;
            }

            Entity entity = sourceLevel.getEntity(pending.targetId);
            if (!(entity instanceof LivingEntity target) || !target.isAlive()) {
                iterator.remove();
                notifyPlayer(server, pending.playerId, "message.yichederrpg.animal_transport_pass.failed");
                continue;
            }

            if ((TRANSPORT_DELAY_TICKS - pending.ticksLeft) % 4 == 0) {
                spawnDepartureEffects(sourceLevel, target);
            }

            pending.ticksLeft--;
            if (pending.ticksLeft > 0) {
                continue;
            }

            Optional<BlockPos> anchor = validateAnchor(hubLevel, pending.anchor)
                    ? Optional.of(pending.anchor)
                    : selectRandomAnchor(hubLevel, hubLevel.getRandom());
            if (anchor.isEmpty()) {
                iterator.remove();
                notifyPlayer(server, pending.playerId, "message.yichederrpg.animal_transport_pass.no_anchor");
                continue;
            }

            Vec3 destination = findLandingPosition(hubLevel, anchor.get(), target);
            boolean teleported = transferToHub(hubLevel, target, destination);
            if (teleported) {
                spawnArrivalEffects(hubLevel, destination);
                notifyPlayer(server, pending.playerId, "message.yichederrpg.animal_transport_pass.success");
            } else {
                notifyPlayer(server, pending.playerId, "message.yichederrpg.animal_transport_pass.failed");
            }
            iterator.remove();
        }
    }

    private static boolean transferToHub(ServerLevel hubLevel, LivingEntity target, Vec3 destination) {
        hubLevel.getChunk(BlockPos.containing(destination));
        target.stopRiding();
        target.setDeltaMovement(Vec3.ZERO);
        target.fallDistance = 0.0F;

        Entity replacement = target.getType().create(hubLevel, EntitySpawnReason.EVENT);
        if (!(replacement instanceof LivingEntity)) {
            return false;
        }

        replacement.restoreFrom(target);
        replacement.snapTo(destination.x, destination.y, destination.z, target.getYRot(), target.getXRot());
        replacement.setYHeadRot(target.getYRot());
        replacement.setDeltaMovement(Vec3.ZERO);
        replacement.fallDistance = 0.0F;
        markTransportedPersistent(replacement);

        if (!hubLevel.addWithUUID(replacement)) {
            return false;
        }

        target.setRemoved(Entity.RemovalReason.CHANGED_DIMENSION);
        return true;
    }

    private static void markTransportedPersistent(Entity entity) {
        if (entity instanceof Mob mob) {
            mob.setPersistenceRequired();
        }
    }

    private static boolean validateAnchor(ServerLevel hubLevel, BlockPos anchor) {
        return hubLevel.getBlockState(anchor).is(ModBlocks.ANIMAL_DOCKING_ANCHOR.get());
    }

    private static Vec3 findLandingPosition(ServerLevel level, BlockPos anchor, LivingEntity target) {
        int requiredClearance = Math.max(2, (int) Math.ceil(target.getBbHeight()) + 1);
        for (int radius = 0; radius <= 3; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos feet = landingFeetFor(level, anchor, dx, dz);
                    if (feet != null && hasClearance(level, feet, requiredClearance)) {
                        return new Vec3(feet.getX() + 0.5D, feet.getY(), feet.getZ() + 0.5D);
                    }
                }
            }
        }
        return new Vec3(anchor.getX() + 0.5D, anchor.getY() + 1.0D, anchor.getZ() + 0.5D);
    }

    private static BlockPos landingFeetFor(ServerLevel level, BlockPos anchor, int dx, int dz) {
        BlockPos base = anchor.offset(dx, 0, dz);
        if (dx == 0 && dz == 0) {
            return base.above();
        }
        BlockState baseState = level.getBlockState(base);
        if (baseState.getCollisionShape(level, base).isEmpty()
                && level.getBlockState(base.below()).isFaceSturdy(level, base.below(), Direction.UP)) {
            return base;
        }
        if (baseState.isFaceSturdy(level, base, Direction.UP)) {
            return base.above();
        }
        return null;
    }

    private static boolean hasClearance(ServerLevel level, BlockPos feet, int requiredClearance) {
        for (int i = 0; i < requiredClearance; i++) {
            BlockPos pos = feet.above(i);
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static boolean isDockGate(int x, int z, int minX, int maxX, int minZ, int maxZ) {
        int centerX = DEFAULT_DOCK_CENTER.getX();
        return Math.abs(x - centerX) <= 1 && (z == minZ || z == maxZ)
                && x > minX && x < maxX;
    }

    private static void placeGateRow(HubBuildPlan level, int z, Direction facing) {
        for (int x = DEFAULT_DOCK_CENTER.getX() - 1; x <= DEFAULT_DOCK_CENTER.getX() + 1; x++) {
            level.setBlock(new BlockPos(x, DEFAULT_DOCK_CENTER.getY(), z),
                    Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, facing), 3);
        }
    }

    private static void spawnDepartureEffects(ServerLevel level, LivingEntity target) {
        double x = target.getX();
        double y = target.getY() + target.getBbHeight() * 0.55D;
        double z = target.getZ();
        double width = Math.max(0.35D, target.getBbWidth() * 0.85D);
        double height = Math.max(1.1D, target.getBbHeight());

        sendVisibleParticles(level, ParticleTypes.REVERSE_PORTAL, x, y + height * 0.45D, z,
                30, width, height * 0.35D, width, 0.06D);
        for (int i = 0; i < 12; i++) {
            double beamY = target.getY() + 0.15D + i * 0.28D;
            sendVisibleParticles(level, ParticleTypes.END_ROD, x, beamY, z,
                    1, width * 0.18D, 0.02D, width * 0.18D, 0.0D);
        }
        sendVisibleParticles(level, ParticleTypes.PORTAL, x, y, z,
                18, width, height * 0.45D, width, 0.12D);
    }

    private static void spawnArrivalEffects(ServerLevel level, Vec3 pos) {
        sendVisibleParticles(level, ParticleTypes.END_ROD, pos.x, pos.y + 0.9D, pos.z,
                48, 0.55D, 0.9D, 0.55D, 0.03D);
        sendVisibleParticles(level, ParticleTypes.PORTAL, pos.x, pos.y + 0.55D, pos.z,
                28, 0.55D, 0.55D, 0.55D, 0.08D);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 0.85F, 1.35F);
    }

    private static <T extends ParticleOptions> void sendVisibleParticles(ServerLevel level, T particle,
            double x, double y, double z, int count,
            double xSpread, double ySpread, double zSpread, double speed) {
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(x, y, z) <= EFFECT_VIEW_DISTANCE_SQR) {
                level.sendParticles(viewer, particle, true, true,
                        x, y, z, count, xSpread, ySpread, zSpread, speed);
            }
        }
    }

    private static void notifyPlayer(MinecraftServer server, UUID playerId, String key) {
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player != null) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, net.minecraft.network.chat.Component.translatable(key), true);
        }
    }

    private static final class PendingTransport {
        private final ResourceKey<Level> sourceDimension;
        private final UUID targetId;
        private final UUID playerId;
        private final BlockPos anchor;
        private int ticksLeft;

        private PendingTransport(ResourceKey<Level> sourceDimension, UUID targetId, UUID playerId, BlockPos anchor, int ticksLeft) {
            this.sourceDimension = sourceDimension;
            this.targetId = targetId;
            this.playerId = playerId;
            this.anchor = anchor;
            this.ticksLeft = ticksLeft;
        }
    }
}
