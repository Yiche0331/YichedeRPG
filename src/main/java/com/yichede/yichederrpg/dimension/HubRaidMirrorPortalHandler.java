package com.yichede.yichederrpg.dimension;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.blockentity.PsynergyTurretBlockEntity;
import com.yichede.yichederrpg.hubraid.HubRaidManager;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Set;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class HubRaidMirrorPortalHandler {
    private static final String PORTAL_COOLDOWN_TAG = "yichederrpg:hub_raid_mirror_portal_cooldown";
    private static final String CLOSED_MESSAGE_COOLDOWN_TAG = "yichederrpg:hub_raid_mirror_portal_closed_message_cooldown";
    private static final int ENTER_PORTAL_COOLDOWN_TICKS = 20;
    private static final int RETURN_PORTAL_COOLDOWN_TICKS = 6;
    private static final int CLOSED_MESSAGE_COOLDOWN_TICKS = 80;
    private static final DustParticleOptions OPEN_DUST = new DustParticleOptions(0x9DEFFF, 1.25F);
    private static final DustParticleOptions MIRROR_DUST = new DustParticleOptions(0xBB76FF, 1.15F);
    private static final DustParticleOptions PORTAL_CORE_DUST = new DustParticleOptions(0xF4FFFF, 1.05F);
    private static final DustParticleOptions PORTAL_DEEP_DUST = new DustParticleOptions(0x7234FF, 1.2F);
    private static final DustParticleOptions DORMANT_DUST = new DustParticleOptions(0x5D7080, 0.85F);

    private HubRaidMirrorPortalHandler() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        PortalLayout portal = activePortal(level.getServer());
        if (!portalInterior(portal).contains(player.position()) || !isFrameComplete(level, portal)) {
            return;
        }
        MinecraftServer server = level.getServer();
        long now = level.getGameTime();
        long cooldownUntil = player.getPersistentData().getLongOr(PORTAL_COOLDOWN_TAG, 0L);
        if (cooldownUntil > now) {
            if (cooldownUntil - now <= 200L) {
                return;
            }
            player.getPersistentData().remove(PORTAL_COOLDOWN_TAG);
        }

        if (ModDimensions.isRPGHub(level)) {
            enterMirror(player, server, now);
        } else if (ModDimensions.isRPGHubMirror(level)) {
            returnToHub(player, server, now);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !ModDimensions.isRPGHubLike(level)) {
            return;
        }
        if (level.getGameTime() % 8L != 0L) {
            return;
        }
        PortalLayout portal = activePortal(level.getServer());
        if (isFrameComplete(level, portal)) {
            renderPortal(level, HubRaidManager.isPortalOpen(level.getServer()), portal);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel() instanceof ServerLevel level && ModDimensions.isRPGHubMirror(level)) {
            if (handleMirrorDefenseInteraction(event, level)) {
                return;
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.CONSUME);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getEntity().level() instanceof ServerLevel level && ModDimensions.isRPGHubMirror(level)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.CONSUME);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBlockPlaced(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            if (ModDimensions.isRPGHubMirror(level)) {
                event.setCanceled(true);
            } else if (ModDimensions.isRPGHub(level)) {
                HubRaidManager.onDefenseBlockChanged(level, event.getPos(), event.getPlacedBlock());
                tryActivatePlacedFrame(level, event.getPos());
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBlockBroken(BreakBlockEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            if (ModDimensions.isRPGHubMirror(level)) {
                event.setCanceled(true);
            } else if (ModDimensions.isRPGHub(level)) {
                HubRaidManager.onDefenseBlockChanged(level, event.getPos(), Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static boolean handleMirrorDefenseInteraction(PlayerInteractEvent.RightClickBlock event, ServerLevel mirror) {
        BlockPos pos = event.getPos();
        if (!mirror.getBlockState(pos).is(ModBlocks.PSYNERGY_TURRET.get())) {
            return false;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.CONSUME);
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer player)) {
            return true;
        }
        ServerLevel hub = mirror.getServer().getLevel(ModDimensions.RPG_HUB_LEVEL);
        if (hub != null && hub.getBlockEntity(pos) instanceof PsynergyTurretBlockEntity turret) {
            player.openMenu(turret);
            player.awardStat(Stats.INTERACT_WITH_BEACON);
        } else {
            RpgPlayerBridge.sendClientMessage(player, Component.literal("倒影弩塔尚未連上現實本體。")
                    .withStyle(ChatFormatting.GRAY), true);
        }
        return true;
    }

    private static void enterMirror(ServerPlayer player, MinecraftServer server, long now) {
        if (!HubRaidManager.isPortalOpen(server)) {
            sendClosedMessage(player, now);
            return;
        }
        ServerLevel mirror = server.getLevel(ModDimensions.RPG_HUB_MIRROR_LEVEL);
        if (mirror == null) {
            RpgPlayerBridge.sendClientMessage(player, Component.literal("空島倒影尚未載入。").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (!HubIslandGenerator.ensureIslandExists(mirror)) {
            RpgPlayerBridge.sendClientMessage(player, Component.literal("空島倒影正在穩定中：" + HubIslandGenerator.generationProgressPercent(mirror) + "%")
                    .withStyle(ChatFormatting.AQUA), true);
            return;
        }
        PortalLayout portal = activePortal(server);
        syncPortalFrameToMirror(server, portal);
        HubRaidManager.syncMirrorDefenseNow(server);
        teleport(player, mirror, HubRaidManager.getRaidCorePlayerEntryPos(), 180.0F, now, ENTER_PORTAL_COOLDOWN_TICKS);
        HubRaidManager.recordMirrorEntry(player);
        mirror.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 0.9F);
    }

    private static void returnToHub(ServerPlayer player, MinecraftServer server, long now) {
        ServerLevel hub = server.getLevel(ModDimensions.RPG_HUB_LEVEL);
        if (hub == null) {
            return;
        }
        if (!HubIslandGenerator.ensureIslandExists(hub)) {
            RpgPlayerBridge.sendClientMessage(player, Component.literal("公會空島正在穩定中：" + HubIslandGenerator.generationProgressPercent(hub) + "%")
                    .withStyle(ChatFormatting.AQUA), true);
            return;
        }
        PortalLayout portal = activePortal(server);
        HubRaidManager.syncMirrorDefenseNow(server);
        teleport(player, hub, portalExit(portal), returnYaw(portal), now, RETURN_PORTAL_COOLDOWN_TICKS);
        hub.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.1F);
    }

    private static void teleport(ServerPlayer player, ServerLevel level, BlockPos pos, float yaw, long now, int cooldownTicks) {
        player.getPersistentData().putLong(PORTAL_COOLDOWN_TAG, now + Math.max(1, cooldownTicks));
        player.teleportTo(level, pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D,
                Set.<Relative>of(), yaw, player.getXRot(), false);
    }

    private static void sendClosedMessage(ServerPlayer player, long now) {
        long next = player.getPersistentData().getLongOr(CLOSED_MESSAGE_COOLDOWN_TAG, 0L);
        if (now < next) {
            return;
        }
        player.getPersistentData().putLong(CLOSED_MESSAGE_COOLDOWN_TAG, now + CLOSED_MESSAGE_COOLDOWN_TICKS);
        RpgPlayerBridge.sendClientMessage(player, Component.literal("空島倒影入口沉寂中，突襲警告或突襲開始後才會開啟。")
                .withStyle(ChatFormatting.DARK_AQUA), true);
    }

    public static BlockPos getActivePortalCenter(MinecraftServer server) {
        return activePortal(server).center();
    }

    public static BlockPos getActivePortalExit(MinecraftServer server) {
        return portalExit(activePortal(server));
    }

    private static PortalLayout activePortal(MinecraftServer server) {
        HubRaidMirrorPortalSavedData data = HubRaidMirrorPortalSavedData.get(server);
        return new PortalLayout(data.center(), data.widthAxis());
    }

    private static void tryActivatePlacedFrame(ServerLevel hub, BlockPos placedPos) {
        if (!isFrameMaterial(hub.getBlockState(placedPos))) {
            return;
        }
        for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            for (int horizontal = -2; horizontal <= 2; horizontal++) {
                for (int vertical = -2; vertical <= 3; vertical++) {
                    BlockPos center = axis == Direction.Axis.X
                            ? placedPos.offset(-horizontal, -vertical, 0)
                            : placedPos.offset(0, -vertical, -horizontal);
                    PortalLayout candidate = new PortalLayout(center, axis);
                    if (isFrameComplete(hub, candidate)) {
                        activatePortal(hub, candidate);
                        return;
                    }
                }
            }
        }
    }

    private static void activatePortal(ServerLevel hub, PortalLayout portal) {
        HubRaidMirrorPortalSavedData data = HubRaidMirrorPortalSavedData.get(hub.getServer());
        PortalLayout previous = new PortalLayout(data.center(), data.widthAxis());
        boolean moved = data.setPortal(portal.center(), portal.widthAxis());
        ServerLevel mirror = hub.getServer().getLevel(ModDimensions.RPG_HUB_MIRROR_LEVEL);
        if (mirror != null && HubIslandGenerator.ensureIslandExists(mirror)) {
            if (moved && !previous.equals(portal)) {
                clearMirroredFrame(mirror, previous);
            }
            copyPortalFrame(hub, mirror, portal);
        }
        hub.playSound(null, portal.center(), SoundEvents.END_PORTAL_FRAME_FILL,
                SoundSource.BLOCKS, 0.9F, moved ? 1.1F : 0.95F);
    }

    private static void syncPortalFrameToMirror(MinecraftServer server, PortalLayout portal) {
        ServerLevel hub = server.getLevel(ModDimensions.RPG_HUB_LEVEL);
        ServerLevel mirror = server.getLevel(ModDimensions.RPG_HUB_MIRROR_LEVEL);
        if (hub != null && mirror != null && isFrameComplete(hub, portal)) {
            copyPortalFrame(hub, mirror, portal);
        }
    }

    private static void copyPortalFrame(ServerLevel source, ServerLevel target, PortalLayout portal) {
        for (int horizontal = -2; horizontal <= 2; horizontal++) {
            for (int vertical = -2; vertical <= 3; vertical++) {
                BlockPos pos = framePosition(portal, horizontal, vertical);
                boolean boundary = Math.abs(horizontal) == 2 || vertical == -2 || vertical == 3;
                target.setBlock(pos, boundary ? source.getBlockState(pos) : Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    private static void clearMirroredFrame(ServerLevel mirror, PortalLayout portal) {
        for (int horizontal = -2; horizontal <= 2; horizontal++) {
            for (int vertical = -2; vertical <= 3; vertical++) {
                if (Math.abs(horizontal) != 2 && vertical != -2 && vertical != 3) {
                    continue;
                }
                BlockPos pos = framePosition(portal, horizontal, vertical);
                if (isFrameMaterial(mirror.getBlockState(pos))) {
                    mirror.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    private static boolean isFrameComplete(ServerLevel level, PortalLayout portal) {
        BlockPos lowerCorner = framePosition(portal, -2, -2);
        BlockPos upperCorner = framePosition(portal, 2, 3);
        if (!level.hasChunkAt(lowerCorner) || !level.hasChunkAt(upperCorner)) {
            return false;
        }
        for (int horizontal = -2; horizontal <= 2; horizontal++) {
            for (int vertical = -2; vertical <= 3; vertical++) {
                BlockState state = level.getBlockState(framePosition(portal, horizontal, vertical));
                boolean boundary = Math.abs(horizontal) == 2 || vertical == -2 || vertical == 3;
                if (!boundary) {
                    if (!state.isAir()) {
                        return false;
                    }
                    continue;
                }
                boolean corner = Math.abs(horizontal) == 2 && (vertical == -2 || vertical == 3);
                boolean valid = corner
                        ? state.is(Blocks.AMETHYST_BLOCK) || state.is(Blocks.GILDED_BLACKSTONE)
                        : state.is(Blocks.POLISHED_DEEPSLATE) || state.is(Blocks.CRYING_OBSIDIAN);
                if (!valid) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean isFrameMaterial(BlockState state) {
        return state.is(Blocks.POLISHED_DEEPSLATE) || state.is(Blocks.AMETHYST_BLOCK)
                || state.is(Blocks.CRYING_OBSIDIAN) || state.is(Blocks.GILDED_BLACKSTONE);
    }

    private static BlockPos framePosition(PortalLayout portal, int horizontal, int vertical) {
        BlockPos center = portal.center();
        return portal.widthAxis() == Direction.Axis.Z
                ? center.offset(0, vertical, horizontal)
                : center.offset(horizontal, vertical, 0);
    }

    private static BlockPos portalExit(PortalLayout portal) {
        BlockPos center = portal.center();
        return portal.widthAxis() == Direction.Axis.Z
                ? new BlockPos(center.getX() + 3, center.getY() - 2, center.getZ())
                : new BlockPos(center.getX(), center.getY() - 2, center.getZ() + 3);
    }

    private static float exitYaw(PortalLayout portal) {
        return portal.widthAxis() == Direction.Axis.Z ? -90.0F : 0.0F;
    }

    private static float returnYaw(PortalLayout portal) {
        return portal.widthAxis() == Direction.Axis.Z ? 90.0F : 180.0F;
    }

    private static Vec3 portalPoint(PortalLayout portal, double horizontal, double y, double depth) {
        BlockPos center = portal.center();
        return portal.widthAxis() == Direction.Axis.Z
                ? new Vec3(center.getX() + 0.5D + depth, y, center.getZ() + 0.5D + horizontal)
                : new Vec3(center.getX() + 0.5D + horizontal, y, center.getZ() + 0.5D + depth);
    }

    private static AABB portalInterior(PortalLayout portal) {
        BlockPos center = portal.center();
        if (portal.widthAxis() == Direction.Axis.Z) {
            return new AABB(
                    center.getX() + 0.18D, center.getY() - 1.0D, center.getZ() - 1.0D,
                    center.getX() + 0.82D, center.getY() + 3.0D, center.getZ() + 2.0D
            );
        }
        return new AABB(
                center.getX() - 1.0D, center.getY() - 1.0D, center.getZ() + 0.18D,
                center.getX() + 2.0D, center.getY() + 3.0D, center.getZ() + 0.82D
        );
    }

    private static void renderPortal(ServerLevel level, boolean open, PortalLayout portal) {
        BlockPos center = portal.center();
        long time = level.getGameTime();
        DustParticleOptions dust = !open ? DORMANT_DUST : ModDimensions.isRPGHubMirror(level) ? MIRROR_DUST : OPEN_DUST;
        int points = open ? 12 : 6;
        for (int i = 0; i < points; i++) {
            double angle = time * 0.055D + i * Math.PI * 2.0D / points;
            double y = center.getY() + 0.5D + Math.sin(angle) * 1.62D;
            Vec3 point = portalPoint(portal, Math.cos(angle) * 1.18D, y, 0.02D);
            level.sendParticles(dust, point.x, point.y, point.z, 1, 0.018D, 0.018D, 0.018D, 0.0D);
            if (open && i % 3 == 0) {
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, point.x, point.y, point.z,
                        1, 0.05D, 0.08D, 0.05D, 0.02D);
            }
        }
        if (open) {
            renderPortalCurtain(level, portal, time);
            renderPortalHelix(level, portal, time, dust);
            renderPortalCore(level, portal, time);
        } else if (time % 24L == 0L) {
            Vec3 middle = portalPoint(portal, 0.0D, center.getY() + 0.5D, 0.02D);
            level.sendParticles(ParticleTypes.SMOKE, middle.x, middle.y, middle.z,
                    2, 0.28D, 0.45D, 0.02D, 0.01D);
        }
    }

    private static void renderPortalCurtain(ServerLevel level, PortalLayout portal, long time) {
        BlockPos center = portal.center();
        int phase = (int) (time / 3L);
        for (int col = 0; col < 5; col++) {
            double tx = col / 4.0D;
            double horizontal = -1.05D + tx * 2.1D;
            for (int row = 0; row < 7; row++) {
                if (((col + row + phase) & 1) != 0) {
                    continue;
                }
                double ty = row / 6.0D;
                double y = center.getY() + 0.5D - 1.25D + ty * 2.9D;
                double wave = Math.sin(time * 0.13D + col * 0.82D + row * 0.37D) * 0.055D;
                DustParticleOptions curtainDust = ((col + row) % 3 == 0)
                        ? PORTAL_CORE_DUST
                        : ((col + row) % 2 == 0 ? OPEN_DUST : PORTAL_DEEP_DUST);
                Vec3 point = portalPoint(portal, horizontal + wave, y, 0.02D + wave * 0.35D);
                level.sendParticles(curtainDust, point.x, point.y, point.z,
                        1, 0.012D, 0.018D, 0.012D, 0.0D);
            }
        }
    }

    private static void renderPortalHelix(ServerLevel level, PortalLayout portal, long time, DustParticleOptions accentDust) {
        BlockPos center = portal.center();
        for (int i = 0; i < 10; i++) {
            double t = i / 9.0D;
            double y = center.getY() + 0.5D - 1.15D + t * 3.0D;
            double angle = time * 0.11D + i * 0.72D;
            double radius = 0.20D + Math.sin(t * Math.PI) * 0.82D;
            for (int side = 0; side < 2; side++) {
                double a = angle + side * Math.PI;
                Vec3 point = portalPoint(portal, Math.cos(a) * radius, y, 0.02D + Math.sin(a) * 0.045D);
                level.sendParticles(side == 0 ? accentDust : PORTAL_CORE_DUST, point.x, point.y, point.z,
                        1, 0.01D, 0.01D, 0.01D, 0.0D);
            }
        }
    }

    private static void renderPortalCore(ServerLevel level, PortalLayout portal, long time) {
        BlockPos center = portal.center();
        Vec3 middle = portalPoint(portal, 0.0D, center.getY() + 0.58D, 0.02D);
        level.sendParticles(ParticleTypes.PORTAL, middle.x, middle.y, middle.z,
                14, 0.58D, 0.98D, 0.045D, 0.04D);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, middle.x, middle.y, middle.z,
                8, 0.38D, 0.72D, 0.035D, 0.02D);
        if (time % 6L == 0L) {
            level.sendParticles(ModParticles.RPG_SPATIAL_RIFT.get(), middle.x, middle.y, middle.z,
                    5, 0.18D, 0.38D, 0.02D, 0.01D);
            level.sendParticles(ParticleTypes.END_ROD, middle.x, middle.y, middle.z,
                    6, 0.30D, 0.54D, 0.035D, 0.012D);
        }
        if (time % 15L == 0L) {
            level.sendParticles(ParticleTypes.WITCH, middle.x, middle.y, middle.z,
                    7, 0.42D, 0.82D, 0.035D, 0.018D);
        }
    }

    private record PortalLayout(BlockPos center, Direction.Axis widthAxis) {
        private PortalLayout {
            center = center.immutable();
            widthAxis = widthAxis == Direction.Axis.Z ? Direction.Axis.Z : Direction.Axis.X;
        }
    }
}
