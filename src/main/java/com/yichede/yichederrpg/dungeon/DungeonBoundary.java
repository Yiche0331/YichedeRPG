package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.dungeon.DungeonSavedData.InstanceInfo;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.registry.ModParticles;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static com.yichede.yichederrpg.dungeon.DungeonBounds.*;
import static com.yichede.yichederrpg.dungeon.DungeonTerrainLayout.RADIUS;

/** Server-thread only. Never force-load a chunk or keep a player/level alive for a boundary effect. */
final class DungeonBoundary {
    private static final Map<UUID, Trace> TRACES = new HashMap<>();

    private static final class Trace {
        final UUID instance;
        BlockPos lastGround;
        int previousBand;
        int warningTick;
        boolean debug;
        Trace(UUID instance) { this.instance = instance; }
    }

    private DungeonBoundary() {}
    static void clear() { TRACES.clear(); }
    static void forget(ServerPlayer player) { TRACES.remove(player.getUUID()); }

    static InstanceInfo owned(ServerPlayer player, ServerLevel level) {
        var info = DungeonSavedData.get(level).instance(DungeonSessionData.get(level).instance(player.getUUID()));
        return info != null && level.dimension().identifier().toString().equals(info.levelKey()) ? info : null;
    }

    private static Trace trace(ServerPlayer player, InstanceInfo info) {
        Trace trace = TRACES.get(player.getUUID());
        if (trace == null || !trace.instance.equals(info.uuid())) {
            trace = new Trace(info.uuid());
            TRACES.put(player.getUUID(), trace);
        }
        return trace;
    }

    private static boolean debug(ServerPlayer player, Trace trace) {
        if (trace.debug && !CommandPermissionLevels.LEVEL_GAMEMASTERS.check(player.permissions())) trace.debug = false;
        return trace.debug;
    }

    static int setDebug(ServerPlayer player, boolean enabled) {
        if (!CommandPermissionLevels.LEVEL_GAMEMASTERS.check(player.permissions())) return 0;
        var info = player.level() instanceof ServerLevel level && ModDimensions.isDungeon(level) ? owned(player, level) : null;
        if (info == null) {
            message(player, "debug_unavailable");
            return 0;
        }
        trace(player, info).debug = enabled;
        message(player, enabled ? "debug_on" : "debug_off");
        return 1;
    }

    static boolean allow(ServerPlayer player, ServerLevel target, double x, double y, double z) {
        if (!ModDimensions.isDungeon(target)) return true;
        InstanceInfo info = owned(player, target);
        if (info == null || !Double.isFinite(y) || y < target.getMinY() + 2 || y >= target.getMaxY() - 2) return false;
        return DungeonLimits.inside(info, x, y, z, debug(player, trace(player, info)));
    }

    static boolean edit(ServerPlayer player, BlockPos pos) {
        if (!(player.level() instanceof ServerLevel level) || !ModDimensions.isDungeon(level)) return true;
        return allow(player, level, pos.getX() + .5, pos.getY(), pos.getZ() + .5) && !DungeonSessions.waiting(player);
    }

    static boolean mayBreakBarrier(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level) || !ModDimensions.isDungeon(level)) return true;
        var info = owned(player, level);
        return info != null && debug(player, trace(player, info));
    }

    static InstanceInfo vessel(Entity ship, ServerLevel level) {
        UUID instance = DungeonSessions.owner(ship);
        if (instance != null) {
            var info = DungeonSavedData.get(level).instance(instance);
            return info != null && level.dimension().identifier().toString().equals(info.levelKey()) ? info : null;
        }
        return DungeonManager.findInstanceAt(level, ship.blockPosition()).orElse(null);
    }

    private static void message(ServerPlayer player, String suffix) {
        RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dungeon_boundary_" + suffix), true);
    }

    static boolean tick(ServerPlayer player, ServerLevel level, InstanceInfo info) {
        Trace trace = trace(player, info);
        double x = player.getX(), y = player.getY(), z = player.getZ();
        double dx = x - info.centerX(), dz = z - info.centerZ();
        double distance2 = dx * dx + dz * dz;
        boolean bypass = debug(player, trace);
        if (y < level.getMinY() + 2 || y >= level.getMaxY() - 2 || !DungeonLimits.inside(info, x, y, z, bypass)) {
            restore(player, level, info, trace, distance2);
            return false;
        }
        if (bypass) return DungeonLimits.inside(info, x, y, z, false);
        boolean template = "ancient_cave".equals(info.typeId()) || "herb_realm".equals(info.typeId());
        int phase = player.tickCount + player.getId();
        if ((template || distance2 > 880 * 880) && phase % 10 == 0 && player.onGround() && !player.isPassenger()
                && distance2 < DANGER * DANGER && !DungeonSessions.waiting(player)) {
            // Candidate only; verify the floor/clearance again when it is actually needed.
            trace.lastGround = player.blockPosition().immutable();
        }
        int band = warningBand(distance2);
        if (shouldWarn(band, trace.previousBand, player.tickCount, trace.warningTick)) {
            message(player, switch (band) {
                case 1 -> "approach";
                case 2 -> "near";
                default -> "danger";
            });
            trace.warningTick = player.tickCount + (band == 3 ? 40 : 100);
            trace.previousBand = band;
        } else if (band == 0 && distance2 < (TRANSITION - 4) * (TRANSITION - 4)) {
            trace.previousBand = 0;
        }
        if (phase % 10 == 0) {
            if (band >= 2) {
                double scale = (RADIUS - 1.0) / Math.sqrt(distance2);
                particles(player, level, info.typeId(), info.centerX() + dx * scale, y + 1, info.centerZ() + dz * scale);
            } else if (template) templateEffects(player, level, info, dx - .5, dz - .5);
        }
        return true;
    }

    static boolean shouldWarn(int band, int last, int tick, int due) {
        // A higher danger level always wins, even when crossing several bands in a single tick.
        return band != 0 && (band > last || tick >= due);
    }

    static int warningBand(double d2) {
        return d2 >= DANGER * DANGER ? 3 : d2 >= WARNING * WARNING ? 2 : d2 >= TRANSITION * TRANSITION ? 1 : 0;
    }

    private static void templateEffects(ServerPlayer player, ServerLevel level, InstanceInfo info, double x, double z) {
        // Existing carved walls are much closer than the dimension-wide radius. Keep the
        // entry bridges, encounter center and portal landings clear of ambient effects.
        boolean cave = "ancient_cave".equals(info.typeId());
        boolean field = !cave && z >= 130;
        double localZ = z - (cave ? AncientCaveArenaLayout.EVENT_OFFSET_Z + 1 : field ? 151 : 37);
        int width = cave ? 15 : field ? 18 : HerbRealmArenaLayout.HALF_WIDTH;
        int length = cave ? 14 : field ? 17 : 21;
        double edge = Math.max(Math.abs(x) / width, Math.abs(localZ) / length);
        if (edge < .78 || edge > 1.05 || (Math.abs(x) <= 4 && localZ < 0)) return;
        particles(player, level, info.typeId(), player.getX() + x * (.97 / edge - 1),
                player.getY() + 1.4, player.getZ() + localZ * (.97 / edge - 1));
    }

    private static void particles(ServerPlayer player, ServerLevel level, String type, double x, double y, double z) {
        SimpleParticleType particle = switch (type) {
            case "plains" -> ModParticles.RPG_WIND_SLIVER.get();
            case "desert" -> ModParticles.RPG_SAND_DUST.get();
            case "ice" -> ModParticles.RPG_FROST_MIST.get();
            case "nether" -> ModParticles.RPG_LAVA_SPARK.get();
            case "rift" -> ModParticles.RPG_PORTAL_SHARD.get();
            case "herb_realm" -> ModParticles.RPG_SPIRIT_MOTE.get();
            case "ancient_cave" -> ModParticles.RPG_RUNE_GLYPH.get();
            case "end" -> ModParticles.RPG_LIGHTNING_SPARK.get();
            default -> ModParticles.RPG_VOID_MOTE.get();
        };
        level.sendParticles(player, particle, false, false, x, y, z, 6, 1.75, 1.2, 1.75, .025);
    }

    private static void restore(ServerPlayer player, ServerLevel level, InstanceInfo info, Trace trace, double distance2) {
        player.stopRiding();
        player.setDeltaMovement(Vec3.ZERO);
        player.syncVelocity = true;
        player.fallDistance = 0;
        message(player, "return");
        int x = player.blockPosition().getX(), z = player.blockPosition().getZ();
        if (distance2 > DANGER * DANGER) {
            double scale = (DANGER - 4.0) / Math.sqrt(distance2);
            x = (int) Math.floor(info.centerX() + (player.getX() - info.centerX()) * scale);
            z = (int) Math.floor(info.centerZ() + (player.getZ() - info.centerZ()) * scale);
        }
        var last = trace.lastGround;
        trace.lastGround = null;
        if (!DungeonSessions.waiting(player)) {
            if (last != null && last.distSqr(player.blockPosition()) <= 64 * 64 && land(player, level, info, last)) return;
            int y = Math.clamp(player.blockPosition().getY(), DungeonLimits.MIN_Y + 2, DungeonLimits.MAX_Y - 2);
            for (int i = 0; i <= 16; i++) {
                int offset = ((i + 1) / 2) * (i % 2 == 0 ? 1 : -1);
                if (land(player, level, info, new BlockPos(x, y + offset, z))) return;
            }
            // A flyer may be far above ground. Never surface a player on a Nether/cave ceiling.
            if (!level.dimensionType().hasCeiling()) {
                for (int step = 0; step <= 24; step += 4) {
                    double scale = 1 - step / (double) RADIUS;
                    int sx = (int) Math.floor(info.centerX() + (x + .5 - info.centerX()) * scale);
                    int sz = (int) Math.floor(info.centerZ() + (z + .5 - info.centerZ()) * scale);
                    var loaded = level.getChunkSource().getChunkNow(sx >> 4, sz >> 4);
                    if (loaded == null) continue;
                    int top = loaded.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
                    if (top > level.getMinY() && land(player, level, info, new BlockPos(sx, top + 1, sz))) return;
                }
            }
            if (last != null && land(player, level, info, last)) return;
        }
        var session = DungeonSessionData.get(level).session(info.uuid());
        if (session != null) DungeonSessions.checkpoint(player, session);
        else DungeonSessions.evacuate(player, info.typeId());
    }

    private static boolean land(ServerPlayer player, ServerLevel level, InstanceInfo info, BlockPos pos) {
        double x = pos.getX() + .5, y = pos.getY(), z = pos.getZ() + .5;
        if (!DungeonLimits.inside(info, x, y, z, false)) return false;
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk == null) return false;
        BlockPos floor = pos.below();
        var state = chunk.getBlockState(floor);
        if (!state.getFluidState().isEmpty() || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS)
                || state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE) || state.is(Blocks.POWDER_SNOW)
                || state.is(Blocks.BARRIER) || state.is(net.minecraft.tags.BlockTags.LEAVES) || !state.isFaceSturdy(level, floor, Direction.UP)
                || !chunk.getBlockState(pos).isAir() || !chunk.getBlockState(pos.above()).isAir()) return false;
        AABB box = player.getBoundingBox().move(x - player.getX(), y - player.getY(), z - player.getZ());
        if (!level.getWorldBorder().isWithinBounds(box) || !level.noCollision(player, box) || level.containsAnyLiquid(box)) return false;
        player.teleportTo(x, y, z);
        return true;
    }
}
