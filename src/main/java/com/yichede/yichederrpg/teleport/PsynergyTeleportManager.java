package com.yichede.yichederrpg.teleport;

import com.yichede.yichederrpg.block.PsynergyTeleportArrayBlock;
import com.yichede.yichederrpg.block.PsynergyTeleportArrayPartBlock;
import com.yichede.yichederrpg.blockentity.PsynergyTeleportArrayBlockEntity;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.network.packet.OpenPsynergyTeleportScreenPacket;
import com.yichede.yichederrpg.platform.RpgPlatform;
import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class PsynergyTeleportManager {
    private static final int STRUCTURE_RADIUS = 1;
    private static final int STRUCTURE_HEIGHT = 3;
    private static final int SAME_DIMENSION_BASE_COST = 500;
    private static final int CROSS_DIMENSION_BASE_COST = 5000;
    private static final int NATURAL_SCAN_DISPATCH_INTERVAL = 20;
    private static final int BROKEN_REPAIR_HINT_INTERVAL = 20 * 60;
    private static final int NATURAL_RESCAN_INTERVAL = 20 * 60;
    private static final int NATURAL_RESCAN_CHUNK_DISTANCE = 8;
    private static final int NATURAL_SEARCH_RADIUS = 2;
    private static final int MAX_STRUCTURE_DISTANCE = 360;
    private static final ThreadLocal<Boolean> STRUCTURE_SWAP = ThreadLocal.withInitial(() -> false);
    private static final Map<UUID, NaturalScanState> NATURAL_SCAN_STATES = new HashMap<>();
    private static int naturalScanCursor;
    private static final Map<UUID, AccessSession> ACCESS = new HashMap<>();
    private static final Map<UUID, Long> LAST_ACTION = new HashMap<>();
    private record AccessSession(ResourceKey<Level> dimension, BlockPos pos, long tick) {}

    public static void forgetPlayer(UUID id) {
        ACCESS.remove(id); LAST_ACTION.remove(id); NATURAL_SCAN_STATES.remove(id);
    }
    public static void clearTransientState() {
        ACCESS.clear(); LAST_ACTION.clear(); NATURAL_SCAN_STATES.clear(); naturalScanCursor = 0;
    }
    private static boolean nearby(ServerPlayer player, ServerLevel level, BlockPos pos) {
        return player.isAlive() && !player.isSpectator() && isAllowedTeleportLevel(level)
                && player.blockPosition().distSqr(pos) <= 64.0D && level.hasChunkAt(pos);
    }
    private static BlockPos authorize(ServerPlayer player, BlockPos requested) {
        ServerLevel level = (ServerLevel) player.level();
        if (!nearby(player, level, requested)) {
            message(player, "message.yichederrpg.psynergy_teleport.access_expired", ChatFormatting.RED);
            return null;
        }
        BlockPos resolved = resolveMainPos(level, requested);
        AccessSession session = ACCESS.get(player.getUUID());
        long now = level.getServer().getTickCount();
        if (session == null || !TeleportAccessRules.sessionValid(session.dimension.equals(level.dimension()),
                session.pos, resolved, player.blockPosition().distSqr(resolved), session.tick, now)) {
            message(player, "message.yichederrpg.psynergy_teleport.access_expired", ChatFormatting.RED);
            return null;
        }
        if (LAST_ACTION.getOrDefault(player.getUUID(), Long.MIN_VALUE) == now) return null;
        LAST_ACTION.put(player.getUUID(), now);
        return resolved;
    }

    private record NaturalScanState(int chunkX, int chunkZ, int tick) {
    }

    private PsynergyTeleportManager() {
    }

    public static boolean canPlaceArray(LevelReader level, BlockPos mainPos) {
        for (int dy = 0; dy < STRUCTURE_HEIGHT; dy++) {
            for (int dx = -STRUCTURE_RADIUS; dx <= STRUCTURE_RADIUS; dx++) {
                for (int dz = -STRUCTURE_RADIUS; dz <= STRUCTURE_RADIUS; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    BlockPos pos = mainPos.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(pos);
                    if (!state.canBeReplaced()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    public static void installArrayParts(LevelAccessor level, BlockPos mainPos) {
        BlockState part = ModBlocks.PSYNERGY_TELEPORT_ARRAY_PART.get().defaultBlockState();
        boolean broken = level.getBlockState(mainPos).is(ModBlocks.BROKEN_PSYNERGY_TELEPORT_ARRAY.get());
        for (int dy = 0; dy < STRUCTURE_HEIGHT; dy++) {
            for (int dx = -STRUCTURE_RADIUS; dx <= STRUCTURE_RADIUS; dx++) {
                for (int dz = -STRUCTURE_RADIUS; dz <= STRUCTURE_RADIUS; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    BlockPos pos = mainPos.offset(dx, dy, dz);
                    level.setBlock(pos, PsynergyTeleportArrayPartBlock.stateForOffset(part, dx, dy, dz, broken), Block.UPDATE_ALL);
                }
            }
        }
    }

    public static void removeArrayStructure(ServerLevel level, BlockPos mainPos, boolean keepMain) {
        boolean previousSwapState = STRUCTURE_SWAP.get();
        STRUCTURE_SWAP.set(true);
        try {
            for (int dy = 0; dy < STRUCTURE_HEIGHT; dy++) {
                for (int dx = -STRUCTURE_RADIUS; dx <= STRUCTURE_RADIUS; dx++) {
                    for (int dz = -STRUCTURE_RADIUS; dz <= STRUCTURE_RADIUS; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0 && keepMain) {
                            continue;
                        }
                        BlockPos pos = mainPos.offset(dx, dy, dz);
                        BlockState state = level.getBlockState(pos);
                        if (state.is(ModBlocks.PSYNERGY_TELEPORT_ARRAY_PART.get())
                                || (!keepMain && PsynergyTeleportArrayBlock.isArrayBlock(state))) {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                        }
                    }
                }
            }
        } finally {
            STRUCTURE_SWAP.set(previousSwapState);
        }
        unregisterArray(level, mainPos);
    }

    public static boolean isStructureSwapInProgress() {
        return STRUCTURE_SWAP.get();
    }

    public static void registerArray(ServerLevel level, BlockPos pos, Direction facing, boolean natural) {
        if (!isAllowedTeleportLevel(level)) {
            return;
        }
        PsynergyTeleportSavedData data = PsynergyTeleportSavedData.get(level.getServer());
        String dimensionId = level.dimension().identifier().toString();
        String key = PsynergyTeleportSavedData.Node.key(dimensionId, pos);
        PsynergyTeleportSavedData.Node existing = data.get(key);
        data.put(new PsynergyTeleportSavedData.Node(
                dimensionId,
                pos.immutable(),
                facing,
                existing != null ? existing.name() : PsynergyTeleportSavedData.Node.defaultName(pos),
                existing != null ? existing.natural() : natural));
    }

    public static void unregisterArray(ServerLevel level, BlockPos pos) {
        PsynergyTeleportSavedData data = PsynergyTeleportSavedData.get(level.getServer());
        data.remove(PsynergyTeleportSavedData.Node.key(level.dimension().identifier().toString(), pos));
    }

    public static void open(ServerPlayer player, BlockPos mainPos) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (!nearby(player, level, mainPos)) return;
        BlockPos resolved = resolveMainPos(level, mainPos);
        if (!isAllowedTeleportLevel(level)) {
            message(player, "message.yichederrpg.psynergy_teleport.blocked_dimension", ChatFormatting.RED);
            return;
        }
        BlockState state = level.getBlockState(resolved);
        if (!PsynergyTeleportArrayBlock.isArrayBlock(state)
                || !(level.getBlockEntity(resolved) instanceof PsynergyTeleportArrayBlockEntity entity)) {
            return;
        }
        if (state.is(ModBlocks.PSYNERGY_TELEPORT_ARRAY.get())) {
            registerArray(level, resolved, state.getValue(PsynergyTeleportArrayBlock.FACING), false);
        }
        ACCESS.put(player.getUUID(), new AccessSession(level.dimension(), resolved.immutable(), level.getServer().getTickCount()));
        ModNetworking.sendToPlayer(player, buildScreenPacket(player, level, resolved, entity, state));
    }

    public static void charge(ServerPlayer player, BlockPos mainPos) {
        ServerLevel level = (ServerLevel) player.level();
        BlockPos resolved = authorize(player, mainPos);
        if (resolved == null) return;
        if (!(level.getBlockEntity(resolved) instanceof PsynergyTeleportArrayBlockEntity entity)
                || !level.getBlockState(resolved).is(ModBlocks.PSYNERGY_TELEPORT_ARRAY.get())) {
            return;
        }
        boolean lacksCapacity = false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            int value = SpiritStoneItem.liquidValue(stack);
            if (value > 0 && (long) entity.energy() + value > Integer.MAX_VALUE) lacksCapacity = true;
            if (value > 0 && (long) entity.energy() + value <= Integer.MAX_VALUE) {
                stack.shrink(1);
                entity.addEnergy(value);
                message(player, "message.yichederrpg.psynergy_teleport.charged", ChatFormatting.AQUA, value);
                open(player, resolved);
                return;
            }
        }
        message(player, lacksCapacity ? "message.yichederrpg.psynergy_teleport.capacity_full"
                : "message.yichederrpg.psynergy_teleport.no_spirit_stone", ChatFormatting.RED);
    }

    public static void rename(ServerPlayer player, BlockPos mainPos, String requestedName) {
        ServerLevel level = (ServerLevel) player.level();
        BlockPos resolved = authorize(player, mainPos);
        if (resolved == null) return;
        if (player.blockPosition().distSqr(resolved) > 64.0D
                || !level.getBlockState(resolved).is(ModBlocks.PSYNERGY_TELEPORT_ARRAY.get())) {
            return;
        }

        String name = sanitizeName(requestedName);
        if (name.isBlank()) {
            message(player, "message.yichederrpg.psynergy_teleport.name_empty", ChatFormatting.RED);
            open(player, resolved);
            return;
        }

        PsynergyTeleportSavedData data = PsynergyTeleportSavedData.get(level.getServer());
        String key = PsynergyTeleportSavedData.Node.key(level.dimension().identifier().toString(), resolved);
        PsynergyTeleportSavedData.Node node = data.get(key);
        if (node == null) {
            BlockState state = level.getBlockState(resolved);
            registerArray(level, resolved, state.getValue(PsynergyTeleportArrayBlock.FACING), false);
            node = data.get(key);
        }
        if (node == null) {
            return;
        }
        data.put(new PsynergyTeleportSavedData.Node(
                node.dimensionId(), node.pos(), node.facing(), name, node.natural()));
        message(player, "message.yichederrpg.psynergy_teleport.renamed", ChatFormatting.GREEN, name);
        open(player, resolved);
    }

    private static String sanitizeName(String requestedName) {
        if (requestedName == null) {
            return "";
        }
        String cleaned = requestedName.replaceAll("[\\p{Cntrl}§]", "").strip();
        if (cleaned.length() > 32) {
            cleaned = cleaned.substring(0, 32).stripTrailing();
        }
        return cleaned;
    }

    public static void repair(ServerPlayer player, BlockPos mainPos) {
        ServerLevel level = (ServerLevel) player.level();
        BlockPos resolved = authorize(player, mainPos);
        if (resolved == null) return;
        BlockState state = level.getBlockState(resolved);
        if (!state.is(ModBlocks.BROKEN_PSYNERGY_TELEPORT_ARRAY.get())) {
            return;
        }
        if (!hasRepairMaterials(player)) {
            message(player, "message.yichederrpg.psynergy_teleport.repair_missing", ChatFormatting.RED);
            open(player, resolved);
            return;
        }
        consumeRepairMaterials(player);
        Direction facing = state.getValue(PsynergyTeleportArrayBlock.FACING);
        STRUCTURE_SWAP.set(true);
        try {
            level.setBlock(resolved, ModBlocks.PSYNERGY_TELEPORT_ARRAY.get().defaultBlockState()
                    .setValue(PsynergyTeleportArrayBlock.FACING, facing), Block.UPDATE_ALL);
        } finally {
            STRUCTURE_SWAP.set(false);
        }
        installArrayParts(level, resolved);
        registerArray(level, resolved, facing, true);
        message(player, "message.yichederrpg.psynergy_teleport.repaired", ChatFormatting.GREEN);
        open(player, resolved);
    }

    public static void teleport(ServerPlayer player, BlockPos mainPos, String destinationKey) {
        ServerLevel sourceLevel = (ServerLevel) player.level();
        BlockPos resolved = authorize(player, mainPos);
        if (resolved == null) return;
        BlockState sourceState = sourceLevel.getBlockState(resolved);
        if (!sourceState.is(ModBlocks.PSYNERGY_TELEPORT_ARRAY.get())
                || !(sourceLevel.getBlockEntity(resolved) instanceof PsynergyTeleportArrayBlockEntity source)) {
            return;
        }
        PsynergyTeleportSavedData data = PsynergyTeleportSavedData.get(sourceLevel.getServer());
        PsynergyTeleportSavedData.Node destination = data.get(destinationKey);
        if (destination == null) {
            message(player, "message.yichederrpg.psynergy_teleport.destination_missing", ChatFormatting.RED);
            open(player, resolved);
            return;
        }
        ServerLevel targetLevel = levelFor(sourceLevel.getServer(), destination.dimensionId());
        if (targetLevel == null || !isAllowedTeleportLevel(targetLevel)) {
            message(player, "message.yichederrpg.psynergy_teleport.destination_missing", ChatFormatting.RED);
            open(player, resolved);
            return;
        }
        int cost = teleportCost(sourceLevel, resolved, destination);
        if (source.energy() < cost) {
            message(player, "message.yichederrpg.psynergy_teleport.energy_missing", ChatFormatting.RED, cost);
            open(player, resolved);
            return;
        }
        Entity vehicle = player.getVehicle();
        if (vehicle != null && (vehicle.isPassenger() || vehicle.getPassengers().size() != 1
                || vehicle.getBbWidth() > 4.0F || vehicle.getBbHeight() > 4.0F)) {
            message(player, "message.yichederrpg.psynergy_teleport.vehicle_blocked", ChatFormatting.RED);
            return;
        }
        if (!targetLevel.getWorldBorder().isWithinBounds(destination.pos())
                || destination.pos().getY() < targetLevel.getMinY()
                || destination.pos().getY() >= targetLevel.getMaxY()) {
            message(player, "message.yichederrpg.psynergy_teleport.destination_missing", ChatFormatting.RED);
            return;
        }
        // Only the registered destination is loaded, never an arbitrary packet coordinate.
        targetLevel.getChunk(destination.pos());
        BlockState targetState = targetLevel.getBlockState(destination.pos());
        if (!targetState.is(ModBlocks.PSYNERGY_TELEPORT_ARRAY.get())
                || !(targetLevel.getBlockEntity(destination.pos()) instanceof PsynergyTeleportArrayBlockEntity)) {
            unregisterArray(targetLevel, destination.pos());
            message(player, "message.yichederrpg.psynergy_teleport.destination_missing", ChatFormatting.RED);
            open(player, resolved);
            return;
        }
        BlockPos landing = findSafeLanding(targetLevel, destination.pos(),
                targetState.getValue(PsynergyTeleportArrayBlock.FACING), player, vehicle);
        if (landing == null) {
            message(player, "message.yichederrpg.psynergy_teleport.no_safe_landing", ChatFormatting.RED);
            return;
        }
        Vec3 originalVehicle = vehicle == null ? null : vehicle.position();
        Vec3 originalPlayer = player.position();
        float playerYaw = player.getYRot();
        float playerPitch = player.getXRot();
        float vehicleYaw = vehicle == null ? 0 : vehicle.getYRot();
        float vehiclePitch = vehicle == null ? 0 : vehicle.getXRot();
        UUID vehicleId = vehicle == null ? null : vehicle.getUUID();
        double x = landing.getX() + 0.5D, y = landing.getY(), z = landing.getZ() + 0.5D;
        // Reserve only after validation; compensate vetoes and throwing third-party callbacks.
        if (!source.consumeEnergy(cost)) return;
        var result = TeleportAttempt.execute(() -> {
            if (vehicle != null) {
                player.stopRiding();
                if (!vehicle.teleportTo(targetLevel, x, y, z, Set.<Relative>of(), vehicleYaw, vehiclePitch, false)) return false;
            }
            double playerY = y + (vehicle == null ? 0 : vehicle.getBbHeight());
            if (!player.teleportTo(targetLevel, x, playerY, z, Set.<Relative>of(),
                    targetState.getValue(PsynergyTeleportArrayBlock.FACING).toYRot(), playerPitch, false)) return false;
            Entity moved = vehicleId == null ? null : targetLevel.getEntity(vehicleId);
            return vehicleId == null || (moved != null && player.startRiding(moved, true, true));
        }, () -> restoreTeleport(player, vehicleId, sourceLevel, targetLevel, originalPlayer, originalVehicle,
                playerYaw, playerPitch, vehicleYaw, vehiclePitch), () -> source.addEnergy(cost));
        if (!result.success()) {
            for (RuntimeException failure : result.failures())
                com.yichede.yichederrpg.YiCheDeRPG.LOGGER.warn("Teleport callback failed for player " + player.getUUID(), failure);
            if (!result.recovered() || !result.refunded()) {
                Entity stranded = vehicleId == null ? null : targetLevel.getEntity(vehicleId);
                if (stranded == null && vehicleId != null) stranded = sourceLevel.getEntity(vehicleId);
                com.yichede.yichederrpg.YiCheDeRPG.LOGGER.error(
                        "Teleport compensation incomplete: player={} actual={}/{} vehicle={} actual={}/{} source={}/{} target={}/{} refunded={}",
                        player.getUUID(), player.level().dimension().identifier(), player.position(), vehicleId,
                        stranded == null ? "missing" : stranded.level().dimension().identifier(), stranded == null ? "missing" : stranded.position(),
                        sourceLevel.dimension().identifier(), originalPlayer, targetLevel.dimension().identifier(), landing, result.refunded());
            }
            message(player, !result.refunded() ? "message.yichederrpg.psynergy_teleport.refund_failed"
                    : !result.recovered() ? "message.yichederrpg.psynergy_teleport.recovery_incomplete"
                    : "message.yichederrpg.psynergy_teleport.failed", ChatFormatting.RED);
            return;
        }
        ACCESS.remove(player.getUUID());
    }

    private static boolean restoreTeleport(ServerPlayer player, UUID vehicleId, ServerLevel source, ServerLevel target,
            Vec3 playerOrigin, Vec3 vehicleOrigin, float playerYaw, float playerPitch, float vehicleYaw, float vehiclePitch) {
        boolean vehicleRestored = vehicleId == null;
        boolean playerRestored = false;
        RuntimeException failure = null;
        try {
            if (vehicleId != null) {
                Entity current = target.getEntity(vehicleId);
                if (current == null) current = source.getEntity(vehicleId);
                if (current != null) {
                    if (atOrigin(current, source, vehicleOrigin)) vehicleRestored = true;
                    else vehicleRestored = current.teleportTo(source, vehicleOrigin.x, vehicleOrigin.y, vehicleOrigin.z,
                            Set.<Relative>of(), vehicleYaw, vehiclePitch, false);
                }
            }
        } catch (RuntimeException caught) { failure = caught; }
        // A callback can throw after moving the player. Check actual position rather than assuming false means unmoved.
        try {
            playerRestored = atOrigin(player, source, playerOrigin) || player.teleportTo(source,
                    playerOrigin.x, playerOrigin.y, playerOrigin.z, Set.<Relative>of(), playerYaw, playerPitch, false);
            if (vehicleId != null && vehicleRestored && playerRestored) {
                Entity returned = source.getEntity(vehicleId);
                vehicleRestored = returned != null && (player.getVehicle() == returned || player.startRiding(returned, true, true));
            }
        } catch (RuntimeException caught) {
            if (failure == null) failure = caught; else failure.addSuppressed(caught);
        }
        if (failure != null) throw failure;
        return vehicleRestored && playerRestored;
    }

    private static boolean atOrigin(Entity entity, ServerLevel level, Vec3 origin) {
        return entity.level() == level && entity.position().distanceToSqr(origin) < 0.0001D;
    }

    private static BlockPos findSafeLanding(ServerLevel level, BlockPos array, Direction facing,
            ServerPlayer player, Entity vehicle) {
        // Bounded preload: a 13x13 footprint including margins for a small mount.
        for (int cx = (array.getX() - 6) >> 4; cx <= (array.getX() + 6) >> 4; cx++)
            for (int cz = (array.getZ() - 6) >> 4; cz <= (array.getZ() + 6) >> 4; cz++) level.getChunk(cx, cz);
        for (BlockPos candidate : TeleportAccessRules.landingCandidates(array, facing)) {
            double x = candidate.getX() + 0.5D, y = candidate.getY(), z = candidate.getZ() + 0.5D;
            double mountHeight = vehicle == null ? 0 : vehicle.getBbHeight();
            AABB box = player.getBoundingBox().move(x - player.getX(), y + mountHeight - player.getY(), z - player.getZ());
            if (vehicle != null) box = box.minmax(vehicle.getBoundingBox().move(
                    x - vehicle.getX(), y - vehicle.getY(), z - vehicle.getZ()));
            if (box.minY < level.getMinY() || box.maxY >= level.getMaxY()
                    || !level.getWorldBorder().isWithinBounds(box) || !level.noCollision(player, box)
                    || level.containsAnyLiquid(box)) continue;
            boolean safe = true;
            for (BlockPos cell : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY - 1, box.minZ),
                    BlockPos.containing(box.maxX - 0.00001, box.maxY, box.maxZ - 0.00001))) {
                BlockState state = level.getBlockState(cell);
                if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE) || state.is(Blocks.MAGMA_BLOCK)
                        || state.is(Blocks.CACTUS) || state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)
                        || state.is(Blocks.POWDER_SNOW) || !level.getFluidState(cell).isEmpty()) {
                    safe = false; break;
                }
            }
            if (safe && level.getBlockState(candidate.below()).isFaceSturdy(level, candidate.below(), Direction.UP))
                return candidate;
        }
        return null;
    }

    public static void tickNaturalGeneration(MinecraftServer server) {
        int now = server.getTickCount();
        if (now % NATURAL_SCAN_DISPATCH_INTERVAL != 0) {
            return;
        }
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        for (int attempt = 0; attempt < players.size(); attempt++) {
            ServerPlayer player = players.get(Math.floorMod(naturalScanCursor++, players.size()));
            if (player.level() instanceof ServerLevel level && isAllowedNaturalGenerationLevel(level)) {
                int chunkX = player.getBlockX() >> 4;
                int chunkZ = player.getBlockZ() >> 4;
                NaturalScanState previous = NATURAL_SCAN_STATES.get(player.getUUID());
                if (previous != null && now - previous.tick() < NATURAL_RESCAN_INTERVAL
                        && Math.abs(chunkX - previous.chunkX()) < NATURAL_RESCAN_CHUNK_DISTANCE
                        && Math.abs(chunkZ - previous.chunkZ()) < NATURAL_RESCAN_CHUNK_DISTANCE) {
                    continue;
                }
                NATURAL_SCAN_STATES.put(player.getUUID(), new NaturalScanState(chunkX, chunkZ, now));
                scanNaturalAround(level, player.blockPosition());
                break;
            }
        }
        if (now % NATURAL_RESCAN_INTERVAL == 0) {
            Set<UUID> online = new java.util.HashSet<>();
            players.forEach(player -> online.add(player.getUUID()));
            NATURAL_SCAN_STATES.keySet().removeIf(uuid -> !online.contains(uuid));
        }
    }

    public static void tickBrokenRepairHints(MinecraftServer server) {
        if (server.getTickCount() % BROKEN_REPAIR_HINT_INTERVAL != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!(player.level() instanceof ServerLevel level) || !isAllowedTeleportLevel(level)) {
                continue;
            }
            BlockPos origin = player.blockPosition();
            BlockPos.betweenClosedStream(origin.offset(-4, -1, -4), origin.offset(4, 3, 4))
                    .filter(pos -> level.getBlockState(pos).is(ModBlocks.BROKEN_PSYNERGY_TELEPORT_ARRAY.get()))
                    .findFirst()
                    .ifPresent(pos -> message(player, "message.yichederrpg.psynergy_teleport.repair_quest", ChatFormatting.GOLD));
        }
    }

    private static void scanNaturalAround(ServerLevel level, BlockPos origin) {
        scanNaturalTag(level, origin, StructureTags.VILLAGE, "village");
        scanNaturalTag(level, origin, StructureTags.MINESHAFT, "mineshaft");
        scanNaturalTag(level, origin, StructureTags.RUINED_PORTAL, "ruined_portal");
        scanNaturalTag(level, origin, StructureTags.OCEAN_RUIN, "ocean_ruin");
    }

    private static void scanNaturalTag(ServerLevel level, BlockPos origin, net.minecraft.tags.TagKey<Structure> tag, String type) {
        BlockPos anchor = level.findNearestMapStructure(tag, origin, NATURAL_SEARCH_RADIUS, false);
        if (anchor == null || anchor.distSqr(origin) > (double) MAX_STRUCTURE_DISTANCE * MAX_STRUCTURE_DISTANCE) {
            return;
        }
        String anchorKey = level.dimension().identifier() + "|" + type + "|" + (anchor.getX() >> 4) + "|" + (anchor.getZ() >> 4);
        PsynergyTeleportSavedData data = PsynergyTeleportSavedData.get(level.getServer());
        if (data.hasGeneratedAnchor(anchorKey)) {
            return;
        }
        BlockPos pos = findNaturalPlacement(level, anchor);
        if (pos == null) {
            data.markGeneratedAnchor(anchorKey);
            return;
        }
        boolean broken = Math.abs(anchor.getX() * 31 + anchor.getZ() * 17 + type.hashCode()) % 100 < 70;
        Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(level.getRandom());
        BlockState state = (broken ? ModBlocks.BROKEN_PSYNERGY_TELEPORT_ARRAY.get() : ModBlocks.PSYNERGY_TELEPORT_ARRAY.get())
                .defaultBlockState()
                .setValue(PsynergyTeleportArrayBlock.FACING, facing);
        level.setBlock(pos, state, Block.UPDATE_ALL);
        installArrayParts(level, pos);
        if (!broken) {
            registerArray(level, pos, facing, true);
        }
        data.markGeneratedAnchor(anchorKey);
    }

    private static BlockPos findNaturalPlacement(ServerLevel level, BlockPos anchor) {
        for (int radius = 7; radius <= 24; radius += 4) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos candidate = surfaceAt(level, anchor.relative(direction, radius));
                if (canPlaceArray(level, candidate) && level.getBlockState(candidate.below()).isSolid()) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private static OpenPsynergyTeleportScreenPacket buildScreenPacket(ServerPlayer player, ServerLevel level, BlockPos pos,
                                                                     PsynergyTeleportArrayBlockEntity entity,
                                                                     BlockState state) {
        boolean broken = state.is(ModBlocks.BROKEN_PSYNERGY_TELEPORT_ARRAY.get());
        String sourceKey = PsynergyTeleportSavedData.Node.key(level.dimension().identifier().toString(), pos);
        List<OpenPsynergyTeleportScreenPacket.Destination> destinations = new ArrayList<>();
        PsynergyTeleportSavedData data = PsynergyTeleportSavedData.get(level.getServer());
        PsynergyTeleportSavedData.Node sourceNode = data.get(sourceKey);
        String sourceName = sourceNode != null ? sourceNode.name() : PsynergyTeleportSavedData.Node.defaultName(pos);
        for (PsynergyTeleportSavedData.Node node : data.nodes()) {
            if (node.key().equals(sourceKey)) {
                continue;
            }
            ServerLevel targetLevel = levelFor(level.getServer(), node.dimensionId());
            if (targetLevel == null || !isAllowedTeleportLevel(targetLevel)) {
                continue;
            }
            int cost = teleportCost(level, pos, node);
            destinations.add(new OpenPsynergyTeleportScreenPacket.Destination(
                    node.key(),
                    node.name(),
                    node.dimensionId(),
                    node.pos(),
                    cost,
                    targetLevel.dimension() == level.dimension()));
        }
        destinations.sort(Comparator.comparingInt(OpenPsynergyTeleportScreenPacket.Destination::cost));
        return new OpenPsynergyTeleportScreenPacket(
                pos,
                sourceKey,
                sourceName,
                broken,
                entity.energy(),
                repairOwned(player),
                destinations.stream().limit(24).toList());
    }

    private static int teleportCost(ServerLevel sourceLevel, BlockPos source, PsynergyTeleportSavedData.Node destination) {
        boolean sameDimension = sourceLevel.dimension().identifier().toString().equals(destination.dimensionId());
        double distance = Math.sqrt(source.distSqr(destination.pos()));
        return sameDimension
                ? SAME_DIMENSION_BASE_COST + (int) Math.floor(distance / 4.0D)
                : CROSS_DIMENSION_BASE_COST + (int) Math.floor(distance / 8.0D);
    }

    private static boolean isAllowedTeleportLevel(ServerLevel level) {
        return !ModDimensions.isDungeon(level)
                && !ModDimensions.isNestSpace(level)
                && !ModDimensions.isRPGHubMirror(level);
    }

    private static boolean isAllowedNaturalGenerationLevel(ServerLevel level) {
        return level.dimension() == Level.OVERWORLD && isAllowedTeleportLevel(level);
    }

    private static ServerLevel levelFor(MinecraftServer server, String dimensionId) {
        Identifier id = Identifier.tryParse(dimensionId);
        if (id == null) {
            return null;
        }
        ResourceKey<Level> key = RpgPlatform.levelKey(id);
        return server.getLevel(key);
    }

    private static BlockPos resolveMainPos(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(ModBlocks.PSYNERGY_TELEPORT_ARRAY_PART.get())) {
            return PsynergyTeleportArrayPartBlock.mainPos(pos, state);
        }
        return pos;
    }

    private static BlockPos surfaceAt(ServerLevel level, BlockPos pos) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
        return new BlockPos(pos.getX(), y, pos.getZ());
    }

    private static boolean hasRepairMaterials(ServerPlayer player) {
        return count(player, ModItems.SPACE_STONE.get()) >= 2
                && count(player, Items.AMETHYST_SHARD) >= 16
                && count(player, ModItems.SPIRIT_STONE_POWDER.get()) >= 32
                && count(player, Items.OBSIDIAN) >= 8
                && count(player, ModItems.HIGH_SPIRIT_STONE.get()) >= 1;
    }

    private static void consumeRepairMaterials(ServerPlayer player) {
        take(player, ModItems.SPACE_STONE.get(), 2);
        take(player, Items.AMETHYST_SHARD, 16);
        take(player, ModItems.SPIRIT_STONE_POWDER.get(), 32);
        take(player, Items.OBSIDIAN, 8);
        take(player, ModItems.HIGH_SPIRIT_STONE.get(), 1);
    }

    private static List<OpenPsynergyTeleportScreenPacket.RepairEntry> repairOwned(ServerPlayer player) {
        return List.of(
                repairEntry(player, "space_stone", "item.yichederrpg.space_stone", ModItems.SPACE_STONE.get(), 2),
                repairEntry(player, "amethyst", "item.minecraft.amethyst_shard", Items.AMETHYST_SHARD, 16),
                repairEntry(player, "powder", "item.yichederrpg.spirit_stone_powder", ModItems.SPIRIT_STONE_POWDER.get(), 32),
                repairEntry(player, "obsidian", "block.minecraft.obsidian", Items.OBSIDIAN, 8),
                repairEntry(player, "high_stone", "item.yichederrpg.high_spirit_stone", ModItems.HIGH_SPIRIT_STONE.get(), 1)
        );
    }

    private static OpenPsynergyTeleportScreenPacket.RepairEntry repairEntry(ServerPlayer player, String id, String label, Item item, int required) {
        return new OpenPsynergyTeleportScreenPacket.RepairEntry(id, label, count(player, item), required);
    }

    private static int count(ServerPlayer player, Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void take(ServerPlayer player, Item item, int amount) {
        int remaining = amount;
        for (int i = 0; i < player.getInventory().getContainerSize() && remaining > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                int taken = Math.min(stack.getCount(), remaining);
                stack.shrink(taken);
                remaining -= taken;
            }
        }
    }

    private static void message(ServerPlayer player, String key, ChatFormatting color, Object... args) {
        player.sendSystemMessage(Component.translatable(key, args).withStyle(color));
    }
}
