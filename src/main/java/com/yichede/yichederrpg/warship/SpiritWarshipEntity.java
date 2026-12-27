package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.dungeon.DungeonAPI;
import com.yichede.yichederrpg.debug.RpgPerformance;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.party.PartyAPI;
import com.yichede.yichederrpg.registry.ModParticles;
import com.yichede.yichederrpg.warship.network.SyncWarshipDeltaPacket;
import com.yichede.yichederrpg.warship.network.SyncWarshipStructurePacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import java.util.UUID;

public final class SpiritWarshipEntity extends Entity {
    private static final int NETWORK_FUEL = 1;
    private static final int NETWORK_WEAPON = 1 << 1;
    private static final int NETWORK_SHIELD = 1 << 2;
    private static final Map<BlockPos, SpiritWarshipEntity> ACTIVE_SHADOW_SHIPS = new HashMap<>();
    private static final EntityDataAccessor<Integer> BOW = SynchedEntityData.defineId(SpiritWarshipEntity.class, EntityDataSerializers.INT);
    private final WarshipEnergyMonitor energyMonitor = new WarshipEnergyMonitor();
    private boolean shadowAwake;
    private int idleTicks;
    private long lastDamageTick;
    private boolean diagnosticsDirty = true;
    private List<WarshipScanResult.Issue> equipmentReport = List.of();
    private int activeEngines;
    private static final EntityDataAccessor<Integer> INTEGRITY =
            SynchedEntityData.defineId(SpiritWarshipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MAX_INTEGRITY =
            SynchedEntityData.defineId(SpiritWarshipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OPERATION_STATE =
            SynchedEntityData.defineId(SpiritWarshipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RAILGUN_COOLDOWN =
            SynchedEntityData.defineId(SpiritWarshipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SHIELD =
            SynchedEntityData.defineId(SpiritWarshipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MAX_SHIELD =
            SynchedEntityData.defineId(SpiritWarshipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SHIELD_GENERATORS =
            SynchedEntityData.defineId(SpiritWarshipEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SHIELD_RECHARGE_DELAY =
            SynchedEntityData.defineId(SpiritWarshipEntity.class, EntityDataSerializers.INT);
    public static final int SHIELD_PER_GENERATOR = 12_000;
    public static final int SHIELD_RECHARGE_PER_GENERATOR = 20;
    public static final int SHIELD_RECHARGE_DELAY_TICKS = 100;
    private static final int SHIELD_ENERGY_PER_GENERATOR = 5;
    public static final int STATE_ACTIVE = 0;
    public static final int STATE_DISABLED_DESCENDING = 1;
    public static final int STATE_DISABLED_GROUNDED = 2;

    private final List<ShipBlockData> blocks = new ArrayList<>();
    // Retained byte-for-byte until the authoritative machine space has been verified and read.
    private List<CompoundTag> unresolvedStateSnapshot = List.of();
    private final Map<BlockPos, ShipBlockData> blockIndex = new HashMap<>();
    private final Map<BlockPos, ShipBlockData> equipmentIndex = new HashMap<>();
    private final Map<Block, Integer> blockCounts = new HashMap<>();
    private Boolean hullConnected;
    private final WarshipBottomIndex bottom = new WarshipBottomIndex();
    private long topologyVersion;
    private List<BlockPos> orderedTanks;
    private static boolean equipment(BlockState state) {
        return state.getBlock() instanceof WarshipEngineBlock || state.getBlock() instanceof WarshipWeaponBlock
                || state.is(WarshipContent.CORE.get()) || state.is(WarshipContent.HELM.get())
                || state.is(WarshipContent.FUEL_TANK.get()) || state.is(WarshipContent.FUEL_RACK.get())
                || state.is(WarshipContent.SHIELD_GENERATOR.get());
    }
    private final Map<BlockPos, Integer> blockListIndexes = new HashMap<>();
    private final Set<BlockPos> visibleBlocks = new HashSet<>();
    private final Map<BlockPos, SyncWarshipDeltaPacket.Change> pendingRenderChanges = new HashMap<>();
    private final SectionedSnapshot<BlockPos, ClientRenderBlock> clientRenderBlocks =
            new SectionedSnapshot<>(pos -> BlockPos.asLong(pos.getX() >> 4, pos.getY() >> 4, pos.getZ() >> 4));
    private int structureRevision;
    private com.yichede.yichederrpg.warship.network.SyncWarshipStructurePacket structureSnapshot;
    public com.yichede.yichederrpg.warship.network.SyncWarshipStructurePacket structureSnapshot() {
        var old = structureSnapshot;
        if (old == null || old.entityId() != getId() || old.revision() != structureRevision
                || old.width() != shipWidth || old.height() != shipHeight || old.depth() != shipDepth)
            structureSnapshot = com.yichede.yichederrpg.warship.network.SyncWarshipStructurePacket.capture(this);
        return structureSnapshot;
    }
    private int pendingRenderBaseRevision = -1;
    private int pendingRenderFlushTicks;
    private int pendingNetworkMask;
    private int pendingNetworkRefreshTicks;
    private int clientStructureRevision = -1;
    private UUID owner;
    private BlockPos helmLocal = BlockPos.ZERO;
    private BlockPos coreLocal;
    private int shipWidth = 1;
    private int shipHeight = 1;
    private int shipDepth = 1;
    // Width/depth remain the assembly frame: expanding must not move existing blocks, beds or seats.
    private WarshipHullBounds hullBounds;
    private boolean hullBoundsDirty = true;
    private final Set<BlockPos> pendingShadowRefresh = new HashSet<>();
    private int mass;
    private int thrust;
    private int energyTicks;
    private Vec3 lastShipMovement = Vec3.ZERO;
    private float previousShipYaw;
    private long nextWakeAttempt;
    private BlockPos shadowAnchor = BlockPos.ZERO;
    private BlockPos registeredShadowAnchor = BlockPos.ZERO;

    public SpiritWarshipEntity(EntityType<? extends SpiritWarshipEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override public void setPos(double x, double y, double z) {
        super.setPos(x, y, z);
        // Entity's constructor also calls setPos, before the hull fields have been initialized.
        if (blockIndex != null && !blockIndex.isEmpty()) WarshipCrewIndex.update(this);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(BOW, Direction.SOUTH.get2DDataValue());
        builder.define(INTEGRITY, 1_000);
        builder.define(MAX_INTEGRITY, 1_000);
        builder.define(OPERATION_STATE, STATE_ACTIVE);
        builder.define(RAILGUN_COOLDOWN, 0);
        builder.define(SHIELD, 0);
        builder.define(MAX_SHIELD, 0);
        builder.define(SHIELD_GENERATORS, 0);
        builder.define(SHIELD_RECHARGE_DELAY, 0);
    }

    public void installStructure(List<ShipBlockData> structure, UUID owner, BlockPos helmLocal,
                                 int width, int height, int depth, int mass, int thrust, int energyTicks) {
        blocks.clear();
        blocks.addAll(structure);
        rebuildBlockIndexesAndVisibility();
        coreLocal = structure.stream()
                .filter(block -> block.state().is(WarshipContent.CORE.get()))
                .map(ShipBlockData::localPos).findFirst().orElse(null);
        this.owner = owner;
        this.helmLocal = helmLocal.immutable();
        ShipBlockData helm = blockIndex.get(helmLocal);
        if (helm != null && helm.state().is(WarshipContent.HELM.get()))
            entityData.set(BOW, helm.state().getValue(WarshipHelmBlock.FACING).getOpposite().get2DDataValue());
        this.shipWidth = Math.max(1, width);
        this.shipHeight = Math.max(1, height);
        this.shipDepth = Math.max(1, depth);
        this.mass = Math.max(1, mass);
        this.thrust = Math.max(0, thrust);
        this.energyTicks = Math.max(0, energyTicks);
        int structureIntegrity = Math.max(1_000, this.mass * 4);
        entityData.set(MAX_INTEGRITY, structureIntegrity);
        entityData.set(INTEGRITY, structureIntegrity);
        entityData.set(OPERATION_STATE, STATE_ACTIVE);
        int generators = countBlocks(WarshipContent.SHIELD_GENERATOR.get());
        int shieldCapacity = shieldCapacity(generators);
        entityData.set(SHIELD_GENERATORS, generators);
        entityData.set(MAX_SHIELD, shieldCapacity);
        entityData.set(SHIELD, shieldCapacity);
        entityData.set(SHIELD_RECHARGE_DELAY, 0);
        refreshDimensions();
    }

    public List<ShipBlockData> blocks() {
        return List.copyOf(blocks);
    }

    public boolean needsStateRecovery() { return !unresolvedStateSnapshot.isEmpty(); }

    /** Read-only world recovery. Never writes a guessed legacy state over machine-space inventories. */
    public boolean recoverStateFromShadow(ServerLevel shadow) {
        if (!needsStateRecovery()) return true;
        var recovered = WarshipStateStorage.recover(blocks, local -> {
            BlockPos pos = shadowAnchor.offset(local);
            if (shadow.isOutsideBuildHeight(pos)) return null;
            BlockState state = shadow.getBlockState(pos);
            BlockEntity be = shadow.getBlockEntity(pos);
            return new ShipBlockData(local, state, be == null ? null : be.saveWithFullMetadata(shadow.registryAccess()));
        }, block -> block.state().is(WarshipContent.CORE.get()), block ->
                shadow.getBlockEntity(shadowAnchor.offset(block.localPos())) instanceof WarshipCoreBlockEntity core
                        && getUUID().equals(core.attachedShipId()));
        if (recovered.isEmpty()) return false;
        blocks.clear(); blocks.addAll(recovered.get());
        unresolvedStateSnapshot = List.of();
        coreLocal = blocks.stream().filter(block -> block.state().is(WarshipContent.CORE.get()))
                .map(ShipBlockData::localPos).findFirst().orElseThrow();
        rebuildBlockIndexesAndVisibility();
        mass = Math.max(1, blocks.size());
        structureRevision++;
        refreshDimensions();
        RpgNetworkBridge.sendToTrackingAndSelf(this, SyncWarshipStructurePacket.from(this));
        return true;
    }

    public Direction bowFacing() { return Direction.from2DDataValue(entityData.get(BOW)); }
    public boolean isBedAt(BlockPos local) {
        if (!(level() instanceof ServerLevel source) || !systemsReady()) return false;
        ServerLevel shadow = source.getServer().getLevel(WarshipDimensions.MACHINE_SPACE);
        return shadow != null && shadow.getBlockState(shadowAnchor.offset(local)).getBlock() instanceof BedBlock;
    }
    public boolean hasHeadroom(Vec3 local) {
        AABB body = new AABB(local.x - .31, local.y, local.z - .31, local.x + .31, local.y + 1.8, local.z + .31);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(body.minX, body.minY, body.minZ),
                BlockPos.containing(body.maxX, body.maxY, body.maxZ))) {
            ShipBlockData block = blockIndex.get(pos);
            if (block == null) continue;
            if (!block.state().getFluidState().isEmpty() || block.state().is(net.minecraft.world.level.block.Blocks.FIRE)) return false;
            for (AABB collision : block.state().getCollisionShape(level(), BlockPos.ZERO).toAabbs())
                if (collision.move(pos).intersects(body)) return false;
        }
        return true;
    }
    public float heading() { return WarshipOperationalRules.heading(getYRot(), bowFacing().toYRot()); }
    public int operationState() { return entityData.get(OPERATION_STATE); }
    public boolean isParked() { return operationState() == WarshipOperationalRules.PARKED || operationState() == WarshipOperationalRules.SLEEPING; }
    public boolean systemsReady() { return shadowAwake && operationState() != WarshipOperationalRules.RECOVERING; }
    public void parkAfterAssembly() { entityData.set(OPERATION_STATE, WarshipOperationalRules.PARKED); shadowAwake = true; setDeltaMovement(Vec3.ZERO); }
    public long availableEnergy() {
        WarshipCoreBlockEntity core = coreBlockEntity();
        return (long) energyTicks + (core == null ? 0 : core.usableEnergyUnits());
    }
    public boolean toggleNavigation(ServerPlayer player) {
        if (!canModify(player) || !ensureAwake()) return false;
        if (isDisabled() && !navigationIssues().isEmpty()) {
            navigationIssues().forEach(issue -> player.sendSystemMessage(WarshipDiagnostics.message(issue)));
            return false;
        }
        if (isDisabled() && !tryReactivate(player)) return false;
        if (isParked()) {
            var issues = navigationIssues();
            if (!issues.isEmpty()) {
                issues.forEach(issue -> player.sendSystemMessage(WarshipDiagnostics.message(issue)));
                return false;
            }
            entityData.set(OPERATION_STATE, STATE_ACTIVE);
        } else {
            // Emergency damage descent cannot be frozen by a parking request.
            if (isDisabled()) return false;
            entityData.set(OPERATION_STATE, WarshipOperationalRules.PARKED);
        }
        setDeltaMovement(Vec3.ZERO);
        player.sendSystemMessage(Component.translatable("message.yichederrpg.warship.navigation_state",
                Component.translatable("screen.yichederrpg.warship_core.operation." + operationState())));
        updateCoreTelemetry();
        return true;
    }

    public List<WarshipScanResult.Issue> navigationIssues() {
        ShipBlockData helm = blockIndex.get(helmLocal);
        return WarshipDiagnostics.navigation(helm != null && helm.state().is(WarshipContent.HELM.get()), thrust, mass, availableEnergy(), coreLocal);
    }

    public void updateCoreTelemetry() {
        WarshipCoreBlockEntity core = coreBlockEntity();
        if (core == null || !(level() instanceof ServerLevel source)) return;
        var shadow = source.getServer().getLevel(WarshipDimensions.MACHINE_SPACE);
        if (shadow == null) return;
        List<WarshipScanResult.Issue> report = new ArrayList<>(navigationIssues());
        int engines = 0;
        if (diagnosticsDirty) {
        List<WarshipScanResult.Issue> devices = new ArrayList<>();
        for (ShipBlockData block : blocks) {
            var state = block.state();
            var pos = shadowAnchor.offset(block.localPos());
            WarshipScanResult.Status status = null;
            if (state.getBlock() instanceof WarshipEngineBlock engine) {
                boolean clear = WarshipScanner.outletIsClear(shadow, pos, state, engine);
                if (clear) engines++;
                status = clear ? WarshipScanResult.Status.VALID : WarshipScanResult.Status.MISSING_ENGINE;
            } else if (state.getBlock() instanceof WarshipWeaponBlock weapon) {
                status = WarshipWeaponStructure.complete(shadow, pos, weapon.type(), state.getValue(WarshipWeaponBlock.FACING))
                        ? WarshipScanResult.Status.VALID : WarshipScanResult.Status.INVALID_WEAPON_STRUCTURE;
                if (weapon.type() == WarshipWeaponType.RAILGUN) {
                    if (countBlocks(WarshipContent.RAILGUN.get()) > 1) status = WarshipScanResult.Status.MULTIPLE_RAILGUNS;
                    else if (state.getValue(WarshipWeaponBlock.FACING) != bowFacing()) status = WarshipScanResult.Status.RAILGUN_WRONG_DIRECTION;
                }
            } else if (state.is(WarshipContent.SHIELD_GENERATOR.get())) {
                status = WarshipShieldStructure.complete(shadow, pos) ? WarshipScanResult.Status.VALID : WarshipScanResult.Status.INVALID_SHIELD_STRUCTURE;
            }
            if (status != null && devices.size() < 128)
                devices.add(new WarshipScanResult.Issue(status, WarshipScanResult.Layer.EQUIPMENT, block.localPos(), Block.getId(state)));
        }
        equipmentReport = List.copyOf(devices);
        activeEngines = engines;
        diagnosticsDirty = false;
        }
        report.addAll(equipmentReport);
        core.updateTelemetry(operationState(), integrity(), maxIntegrity(), shield(), maxShield(), energyMonitor,
                (int) Math.min(Integer.MAX_VALUE, availableEnergy()), mass, thrust, activeEngines, report);
    }

    public boolean ensureAwake() {
        if (!(level() instanceof ServerLevel source) || shadowAnchor.equals(BlockPos.ZERO)) return false;
        if (shadowAwake) return true;
        if (level().getGameTime() < nextWakeAttempt) return false;
        try {
            if (WarshipShadowTickets.wake(this)) {
                shadowAwake = true;
                relinkFuelNetwork();
                relinkShieldNetwork();
                relinkWeaponMounts();
                if (operationState() == WarshipOperationalRules.SLEEPING || operationState() == WarshipOperationalRules.RECOVERING)
                    entityData.set(OPERATION_STATE, WarshipOperationalRules.PARKED);
                idleTicks = 0;
                return true;
            }
        } catch (RuntimeException failure) {
            com.yichede.yichederrpg.YiCheDeRPG.LOGGER.warn("Warship {} wake failed; shadow data retained at {}", getUUID(), shadowAnchor, failure);
        }
        shadowAwake = false;
        WarshipShadowTickets.sleep(this);
        nextWakeAttempt = level().getGameTime() + 100;
        entityData.set(OPERATION_STATE, WarshipOperationalRules.RECOVERING);
        return false;
    }

    public void suspendShadow() {
        if (!shadowAwake) return;
        try { refreshAllBlockEntitiesFromShadow(); }
        catch (RuntimeException failure) {
            com.yichede.yichederrpg.YiCheDeRPG.LOGGER.warn("Warship {} snapshot failed; authoritative shadow blocks retained", getUUID(), failure);
        } finally { WarshipShadowTickets.sleep(this); shadowAwake = false; }
    }

    public static void clearShadowOwners() { ACTIVE_SHADOW_SHIPS.clear(); }

    public List<ShipBlockData> visibleBlocks() {
        List<ShipBlockData> result = new ArrayList<>(visibleBlocks.size());
        for (BlockPos pos : visibleBlocks) {
            ShipBlockData block = blockIndex.get(pos);
            if (block != null) {
                result.add(block);
            }
        }
        return List.copyOf(result);
    }

    public int structureRevision() {
        return structureRevision;
    }

    public int shipWidth() {
        return shipWidth;
    }

    public int shipHeight() {
        return shipHeight;
    }

    public int shipDepth() {
        return shipDepth;
    }

    public Vec3 lastShipMovement() {
        return lastShipMovement;
    }
    public Vec3 previousWorldToLocal(Vec3 world) {
        Vec3 previousOrigin = position().subtract(lastShipMovement);
        double x = world.x - previousOrigin.x, z = world.z - previousOrigin.z;
        double radians = Math.toRadians(previousShipYaw);
        return new Vec3(x * Math.cos(radians) - z * Math.sin(radians) + shipWidth / 2.0,
                world.y - previousOrigin.y, x * Math.sin(radians) + z * Math.cos(radians) + shipDepth / 2.0);
    }

    public BlockPos shadowAnchor() {
        return shadowAnchor;
    }

    public void setShadowAnchor(BlockPos shadowAnchor) {
        unregisterShadowOwner();
        orderedTanks = null;
        topologyVersion++;
        this.shadowAnchor = shadowAnchor == null ? BlockPos.ZERO : shadowAnchor.immutable();
        registerShadowOwner();
    }

    private void tickShadowLifecycle() {
        if (tickCount % 20 == 1) {
            boolean occupied = level().getNearestPlayer(getX(), getY(), getZ(),
                    Math.max(shipWidth, shipDepth) + 48.0D, false) != null || isVehicle();
            if (occupied || operationState() == STATE_ACTIVE || operationState() == STATE_DISABLED_DESCENDING) {
                if (!ensureAwake()) return;
                idleTicks = 0;
            } else {
                idleTicks += 20;
                if (WarshipOperationalRules.canSleep(operationState(), idleTicks, false,
                        level().getGameTime() - lastDamageTick < 200)) {
                    suspendShadow();
                    if (operationState() == WarshipOperationalRules.PARKED)
                        entityData.set(OPERATION_STATE, WarshipOperationalRules.SLEEPING);
                }
            }
        }
        if (shadowAwake && tickCount % 20 == 0) {
            energyMonitor.sample();
            updateCoreTelemetry();
        }
    }

    public static SpiritWarshipEntity findByShadowPosition(ServerLevel level, BlockPos shadowPos) {
        if (level == null || !level.dimension().equals(WarshipDimensions.MACHINE_SPACE)) {
            return null;
        }
        UUID ownerId = WarshipShadowTickets.get(level.getServer()).ownerAt(shadowPos);
        if (ownerId == null) return null;
        for (SpiritWarshipEntity ship : ACTIVE_SHADOW_SHIPS.values()) {
            if (!ship.isRemoved() && ship.getUUID().equals(ownerId)) return ship;
        }
        return null;
    }

    public boolean canAcceptShadowPlacement(BlockPos shadowPos, BlockState placedState) {
        BlockPos local = shadowPos.subtract(shadowAnchor);
        return canPlaceAt(local) && (placedState.isAir() || findBlock(local) != null
                || blocks.size() < WarshipConstants.MAX_BLOCKS);
    }

    public boolean containsShadowBlock(BlockPos shadowPos) {
        return blockIndex.containsKey(shadowPos.subtract(shadowAnchor));
    }

    public boolean canAcceptShadowPlacements(ServerLevel shadow, List<BlockPos> positions) {
        WarshipHullBounds proposed = hullBounds();
        Set<BlockPos> additions = new HashSet<>();
        Set<BlockPos> removals = new HashSet<>();
        for (BlockPos pos : positions) {
            BlockPos local = pos.subtract(shadowAnchor);
            BlockState state = shadow.getBlockState(pos);
            if (state.is(WarshipContent.CORE.get()) && !blockIndex.containsKey(local)) return false;
            if (state.isAir()) { if (blockIndex.containsKey(local)) removals.add(local); } else {
                proposed = proposed.include(local); additions.add(local);
            }
        }
        int count = blockIndex.size() - removals.size();
        for (BlockPos pos : additions) if (!blockIndex.containsKey(pos)) count++;
        if (!fitsHere(proposed) || count > WarshipConstants.MAX_BLOCKS) return false;
        java.util.function.Predicate<BlockPos> occupied = pos -> !removals.contains(pos)
                && (blockIndex.containsKey(pos) || additions.contains(pos));
        if (hullConnected == null) hullConnected = WarshipRefitRules.connected(blockIndex.keySet(), coreLocal);
        if (removals.isEmpty() && hullConnected) {
            if (!WarshipRefitRules.additionsConnected(blockIndex.keySet(), additions)) return false;
        } else {
            Set<BlockPos> full = new HashSet<>(blockIndex.keySet());
            full.removeAll(removals); full.addAll(additions);
            if (!WarshipRefitRules.connected(full, coreLocal)) return false;
        }
        if (!isParked()) {
            int available = 0;
            Set<BlockPos> candidates = new HashSet<>(equipmentIndex.keySet());
            candidates.addAll(additions); candidates.removeAll(removals);
            for (BlockPos local : candidates) {
                BlockState state = shadow.getBlockState(shadowAnchor.offset(local));
                if (!(state.getBlock() instanceof WarshipEngineBlock engine)) continue;
                boolean clear = true;
                for (int distance = 1; distance <= 3; distance++)
                    if (occupied.test(local.relative(engine.outletDirection(state), distance))) clear = false;
                if (clear) available += engine.tier().thrust();
            }
            if (available < Math.ceil(count * WarshipConstants.MIN_THRUST_RATIO)) return false;
        }
        return WarshipShadowTickets.extend(this, additions);
    }

    public void queueShadowRefresh(List<BlockPos> positions) {
        for (BlockPos pos : positions) pendingShadowRefresh.add(pos.immutable());
    }

    public void onShadowBlockChanged(ServerLevel shadow, BlockPos shadowPos) {
        if (shadow == null || !shadow.dimension().equals(WarshipDimensions.MACHINE_SPACE)) {
            return;
        }
        BlockPos local = shadowPos.subtract(shadowAnchor);
        if (!canPlaceAt(local)) {
            return;
        }
        if (!shadow.getBlockState(shadowPos).isAir() && local.getY() >= shipHeight) {
            shipHeight = local.getY() + 1;
            refreshDimensions();
        }
        refreshLocalBlock(shadow, local);
    }

    public boolean canModify(Player player) {
        if (player == null || owner == null) {
            return false;
        }
        if (owner.equals(player.getUUID())) {
            return true;
        }
        if (!(level() instanceof ServerLevel serverLevel)) {
            return false;
        }
        return PartyAPI.sameParty(serverLevel.getServer(), owner, player.getUUID());
    }

    public Vec3 worldToLocal(Vec3 world) {
        double offsetX = world.x - getX();
        double offsetZ = world.z - getZ();
        double radians = Math.toRadians(getYRot());
        double localX = offsetX * Math.cos(radians) - offsetZ * Math.sin(radians);
        double localZ = offsetX * Math.sin(radians) + offsetZ * Math.cos(radians);
        return new Vec3(localX + shipWidth / 2.0D, world.y - getY(), localZ + shipDepth / 2.0D);
    }

    public Vec3 localToWorld(Vec3 local) {
        double x = local.x - shipWidth / 2.0D;
        double z = local.z - shipDepth / 2.0D;
        double radians = Math.toRadians(-getYRot());
        return new Vec3(
                getX() + x * Math.cos(radians) - z * Math.sin(radians),
                getY() + local.y,
                getZ() + x * Math.sin(radians) + z * Math.cos(radians));
    }

    public double deckHeightBelow(Vec3 localFeet, double tolerance) {
        int x = (int) Math.floor(localFeet.x);
        int z = (int) Math.floor(localFeet.z);
        int highest = Math.min(hullBounds().maxY(), (int) Math.floor(localFeet.y + tolerance - 1.0D));
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int y = highest; y >= hullBounds().minY(); y--) {
            ShipBlockData block = blockIndex.get(cursor.set(x, y, z));
            if (block != null && !block.state().getCollisionShape(level(), BlockPos.ZERO).isEmpty()) {
                return y + 1.0D;
            }
        }
        return Double.NEGATIVE_INFINITY;
    }

    public Map<Long, Map<BlockPos, ClientRenderBlock>> clientRenderSections() {
        return clientRenderBlocks.snapshot();
    }

    public int clientStructureRevision() {
        return clientStructureRevision;
    }

    public void installClientRenderBlocks(List<ClientRenderBlock> renderBlocks, int width, int height, int depth,
                                          int revision) {
        clientRenderBlocks.clear();
        for (ClientRenderBlock block : renderBlocks) {
            clientRenderBlocks.put(new BlockPos(block.x(), block.y(), block.z()), block);
        }
        updateClientDimensions(width, height, depth);
        clientStructureRevision = revision;
    }

    public boolean applyClientRenderDelta(List<ClientRenderChange> changes, int width, int height, int depth,
                                          int baseRevision, int revision) {
        if (clientStructureRevision != baseRevision || revision < baseRevision) {
            return false;
        }
        for (ClientRenderChange change : changes) {
            BlockPos pos = new BlockPos(change.x(), change.y(), change.z());
            if (change.removed()) {
                clientRenderBlocks.remove(pos);
            } else if (change.state() != null) {
                clientRenderBlocks.put(pos,
                        new ClientRenderBlock(change.x(), change.y(), change.z(), change.state()));
            }
        }
        updateClientDimensions(width, height, depth);
        clientStructureRevision = revision;
        return true;
    }

    private void updateClientDimensions(int width, int height, int depth) {
        hullBoundsDirty = true;
        int newWidth = Math.max(1, width);
        int newHeight = Math.max(1, height);
        int newDepth = Math.max(1, depth);
        if (shipWidth != newWidth || shipHeight != newHeight || shipDepth != newDepth) {
            shipWidth = newWidth;
            shipHeight = newHeight;
            shipDepth = newDepth;
            refreshDimensions();
        }
        setBoundingBox(makeBoundingBox(position()));
    }

    @Override
    public void tick() {
        try (var timing = level().isClientSide() ? null : RpgPerformance.SHIPS.sample()) { tickShip(); }
        finally { WarshipCrewIndex.update(this); }
    }

    private void tickShip() {
        super.tick();
        setBoundingBox(makeBoundingBox(position()));
        previousShipYaw = getYRot();
        setNoGravity(true);
        if (level().isClientSide()) {
            return;
        }
        registerShadowOwner();
        tickShadowLifecycle();
        if (!shadowAwake) { lastShipMovement = Vec3.ZERO; return; }
        if (tickCount % 200 == 41) WarshipShadowTickets.pruneUnused(this);
        if (!pendingShadowRefresh.isEmpty() && level() instanceof ServerLevel source) {
            ServerLevel shadow = source.getServer().getLevel(WarshipDimensions.MACHINE_SPACE);
            if (shadow != null) for (BlockPos pos : pendingShadowRefresh) onShadowBlockChanged(shadow, pos);
            pendingShadowRefresh.clear();
            setBoundingBox(makeBoundingBox(position()));
        }
        Entity currentPilot = getFirstPassenger();
        if (currentPilot instanceof ServerPlayer pilot && !isPilot(pilot)) {
            pilot.stopRiding();
            pilot.sendSystemMessage(Component.translatable("message.yichederrpg.warship.access_denied"));
        }

        if (!pendingRenderChanges.isEmpty() && --pendingRenderFlushTicks <= 0) {
            flushPendingRenderChanges();
        }
        // Merge the periodic repair pass with scheduled changes, never run both separately.
        if (tickCount % 200 == 1) {
            pendingNetworkMask |= NETWORK_FUEL | NETWORK_WEAPON | NETWORK_SHIELD;
            pendingNetworkRefreshTicks = 0;
        }
        if (pendingNetworkMask != 0 && --pendingNetworkRefreshTicks <= 0) {
            int refreshMask = pendingNetworkMask;
            pendingNetworkMask = 0;
            if ((refreshMask & NETWORK_FUEL) != 0) {
                relinkFuelNetwork();
            }
            if ((refreshMask & NETWORK_WEAPON) != 0) {
                relinkWeaponMounts();
            }
            if ((refreshMask & NETWORK_SHIELD) != 0) {
                relinkShieldNetwork();
            }
        }
        if (entityData.get(RAILGUN_COOLDOWN) > 0) {
            entityData.set(RAILGUN_COOLDOWN, entityData.get(RAILGUN_COOLDOWN) - 1);
        }
        if (energyTicks <= 0) {
            WarshipCoreBlockEntity activeCore = coreBlockEntity();
            if (activeCore != null) {
                energyTicks = activeCore.provideEnergy(200);
            }
        }
        WarshipCoreBlockEntity activeCore = coreBlockEntity();
        if (activeCore != null) {
            activeCore.setActiveEnergyBuffer(energyTicks);
        }
        if (isDisabled()) {
            if (shield() > 0) {
                entityData.set(SHIELD, 0);
            }
            tickDisabledDescent();
            return;
        }
        tickShieldRecharge();

        if (isParked()) { setDeltaMovement(Vec3.ZERO); lastShipMovement = Vec3.ZERO; return; }
        if (energyTicks <= 0 || thrust < Math.ceil(mass * WarshipConstants.MIN_THRUST_RATIO)) {
            entityData.set(OPERATION_STATE, STATE_DISABLED_DESCENDING);
            tickDisabledDescent();
            return;
        }

        Vec3 velocity = getDeltaMovement();
        boolean boosting = false;
        Entity firstPassenger = getFirstPassenger();
        if (firstPassenger instanceof ServerPlayer pilot && isPilot(pilot) && energyTicks > 0) {
            Input input = pilot.getLastClientInput();
            float turn = (input.left() ? 1.0F : 0.0F) - (input.right() ? 1.0F : 0.0F);
            float previousYaw = getYRot();
            setYRot(previousYaw + turn * 1.8F);
            if (turn != 0 && com.yichede.yichederrpg.dimension.ModDimensions.isDungeon(level())) {
                AABB rotated = makeBoundingBox(position());
                if (DungeonAPI.allowsTurn(this, getBoundingBox(), rotated)) setBoundingBox(rotated);
                else setYRot(previousYaw);
            }
            boosting = input.forward() && input.sprint()
                    && WarshipOperationalRules.optionalPower(availableEnergy(), WarshipOperationalRules.cruisePerTick(mass) * 3, mass);
            double radians = Math.toRadians(heading());
            double acceleration = Math.min(0.035D, 0.012D + (double) thrust / Math.max(1, mass) * 0.00035D);
            if (boosting) {
                acceleration *= 1.75D;
            }
            if (input.forward()) {
                velocity = velocity.add(-Math.sin(radians) * acceleration, 0.0D,
                        Math.cos(radians) * acceleration);
            }
            if (input.backward()) {
                velocity = new Vec3(velocity.x * 0.78D, velocity.y, velocity.z * 0.78D);
            }
            if (input.jump()) {
                velocity = velocity.add(0.0D, 0.045D, 0.0D);
            } else if (input.shift()) {
                velocity = velocity.add(0.0D, -0.04D, 0.0D);
            } else {
                velocity = new Vec3(velocity.x, velocity.y * 0.6D, velocity.z);
            }
        } else if (energyTicks <= 0) {
            velocity = velocity.add(0.0D, -0.025D, 0.0D);
        } else {
            velocity = new Vec3(velocity.x * 0.85D, velocity.y * 0.55D, velocity.z * 0.85D);
        }

        // An active hovering ship also consumes lift energy; only explicit parking is free.
        int baseDrain = WarshipOperationalRules.cruisePerTick(mass);
        int consumed = Math.min(energyTicks, boosting ? baseDrain * 3 : baseDrain);
        energyTicks -= consumed;
        energyMonitor.record(WarshipEnergyMonitor.FLIGHT, Math.min(baseDrain, consumed));
        if (consumed > baseDrain) energyMonitor.record(WarshipEnergyMonitor.BOOST, consumed - baseDrain);

        double maxSpeed = boosting ? 1.0D : 0.65D;
        if (velocity.horizontalDistance() > maxSpeed) {
            Vec3 horizontal = new Vec3(velocity.x, 0.0D, velocity.z).normalize().scale(maxSpeed);
            velocity = new Vec3(horizontal.x, velocity.y, horizontal.z);
        }
        velocity = new Vec3(velocity.x, Math.max(-0.35D, Math.min(0.35D, velocity.y)), velocity.z);
        Vec3 beforeMove = position();
        velocity = DungeonAPI.constrainMotion(this, velocity);
        setDeltaMovement(velocity);
        move(MoverType.SELF, velocity);
        lastShipMovement = position().subtract(beforeMove);
        setDeltaMovement(getDeltaMovement().scale(0.96D));
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide()) suspendShadow();
        unregisterShadowOwner();
        WarshipCrewIndex.remove(this);
        super.remove(reason);
    }

    private void registerShadowOwner() {
        if (!(level() instanceof ServerLevel) || shadowAnchor.equals(BlockPos.ZERO)
                || shadowAnchor.equals(registeredShadowAnchor)) {
            return;
        }
        ACTIVE_SHADOW_SHIPS.put(shadowAnchor, this);
        registeredShadowAnchor = shadowAnchor;
    }

    private void unregisterShadowOwner() {
        if (registeredShadowAnchor.equals(BlockPos.ZERO)) {
            return;
        }
        ACTIVE_SHADOW_SHIPS.remove(registeredShadowAnchor, this);
        registeredShadowAnchor = BlockPos.ZERO;
    }

    private void tickDisabledDescent() {
        Vec3 velocity = getDeltaMovement();
        velocity = new Vec3(velocity.x * 0.5D,
                Math.max(-0.08D, velocity.y - 0.008D),
                velocity.z * 0.5D);
        if (entityData.get(OPERATION_STATE) == STATE_DISABLED_GROUNDED
                || !canDescend(Math.max(0.02D, -velocity.y))) {
            velocity = new Vec3(velocity.x, 0.0D, velocity.z);
            entityData.set(OPERATION_STATE, STATE_DISABLED_GROUNDED);
        }
        Vec3 beforeMove = position();
        velocity = DungeonAPI.constrainMotion(this, velocity);
        setDeltaMovement(velocity);
        setPos(getX() + velocity.x, getY() + velocity.y, getZ() + velocity.z);
        lastShipMovement = position().subtract(beforeMove);
        setDeltaMovement(getDeltaMovement().scale(0.94D));
    }

    private boolean canDescend(double distance) {
        if (getY() - distance <= level().getMinY() + 1.0D) {
            return false;
        }
        for (BlockPos local : bottom.exposed()) {
            ShipBlockData block = blockIndex.get(local);
            if (block.state().getCollisionShape(level(), BlockPos.ZERO).isEmpty()) {
                continue;
            }
            Vec3 center = localToWorld(Vec3.atCenterOf(local));
            AABB probe = new AABB(center.x - 0.46D, center.y - 0.5D - distance,
                    center.z - 0.46D, center.x + 0.46D, center.y + 0.48D - distance,
                    center.z + 0.46D);
            if (!level().noCollision(this, probe)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (!level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
            if (!ensureAwake()) {
                player.sendSystemMessage(Component.translatable("screen.yichederrpg.warship_core.operation.5"));
                return InteractionResult.FAIL;
            }
            LocalHit hit = traceLocalBlock(player);
            if (hit != null && !canModify(player)) {
                player.sendSystemMessage(Component.translatable("message.yichederrpg.warship.access_denied"));
                return InteractionResult.FAIL;
            }
            if (hit != null && hit.block().state().is(WarshipContent.HELM.get())
                    && hand == InteractionHand.MAIN_HAND && player.getItemInHand(hand).isEmpty()
                    && getPassengers().isEmpty() && isPilot(player)) {
                player.startRiding(this, true, true);
                return InteractionResult.SUCCESS_SERVER;
            }
            if (hit != null) {
                return interactWithShadow(serverPlayer, hand, hit);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private InteractionResult interactWithShadow(ServerPlayer player, InteractionHand hand, LocalHit hit) {
        if (!(level() instanceof ServerLevel sourceLevel)) {
            return InteractionResult.PASS;
        }
        var menus = WarshipRemoteMenuSession.current();
        if (menus == null) return InteractionResult.FAIL;
        ServerLevel shadow = sourceLevel.getServer().getLevel(WarshipDimensions.MACHINE_SPACE);
        if (shadow == null || shadowAnchor.equals(BlockPos.ZERO)) {
            return InteractionResult.PASS;
        }
        if (hit.block().state().getBlock() instanceof BedBlock && player.getItemInHand(hand).isEmpty()) {
            WarshipCrewRecovery.bindBed(player, this, hit.block().localPos());
            return InteractionResult.SUCCESS_SERVER;
        }

        BlockPos shadowPos = shadowAnchor.offset(hit.block().localPos());
        BlockState state = shadow.getBlockState(shadowPos);
        Vec3 shadowLocation = new Vec3(
                shadowPos.getX() + hit.fractional().x,
                shadowPos.getY() + hit.fractional().y,
                shadowPos.getZ() + hit.fractional().z);
        BlockHitResult shadowHit = new BlockHitResult(shadowLocation, hit.face(), shadowPos, false);
        ItemStack held = player.getItemInHand(hand);
        BlockPos placementPos = hit.block().localPos().relative(hit.face());
        BlockPos shieldAnchor = WarshipShieldStructure.findAnchor(shadow, shadowPos);
        if (shieldAnchor != null && held.isEmpty() && hand == InteractionHand.MAIN_HAND) {
            player.sendSystemMessage(Component.translatable(
                    "message.yichederrpg.warship.shield_status",
                    shield(), maxShield(), shieldGeneratorCount()));
            return InteractionResult.SUCCESS_SERVER;
        }
        WarshipWeaponStructure.Anchor weaponAnchor = WarshipWeaponStructure.findAnchor(shadow, shadowPos);
        if (weaponAnchor != null) {
            BlockEntity anchorEntity = shadow.getBlockEntity(weaponAnchor.pos());
            if (anchorEntity instanceof WarshipWeaponBlockEntity weapon
                    && weaponAnchor.type().requiresAmmo()
                    && held.is(weaponAnchor.type().ammoItem())) {
                if (weapon.insertOneAmmo(held)) {
                    refreshLocalBlock(shadow, weaponAnchor.pos().subtract(shadowAnchor));
                    player.sendSystemMessage(Component.translatable(
                            "message.yichederrpg.warship.weapon_ammo_inserted", weapon.ammoCount()));
                }
                return InteractionResult.SUCCESS_SERVER;
            }
            if (held.isEmpty() && hand == InteractionHand.MAIN_HAND) {
                if (weaponAnchor.type() == WarshipWeaponType.RAILGUN) {
                    player.sendSystemMessage(Component.translatable(
                            "message.yichederrpg.warship.railgun_pilot_only"));
                    return InteractionResult.SUCCESS_SERVER;
                }
                BlockPos anchorLocal = weaponAnchor.pos().subtract(shadowAnchor);
                WarshipWeaponMountEntity mount = findWeaponMount(anchorLocal);
                if (mount != null && mount.beginControl(player)) {
                    return InteractionResult.SUCCESS_SERVER;
                }
            }
        }
        if (held.getItem() instanceof BlockItem blockItem) {
            String placementError = null;
            if (blockItem.getBlock() == WarshipContent.SHIELD_GENERATOR.get()) {
                placementError = validateFootprint(placementPos, WarshipShieldStructure.offsets(), true,
                        "message.yichederrpg.warship.shield_out_of_bounds");
            } else if (blockItem.getBlock() instanceof WarshipWeaponBlock weapon) {
                placementError = validateFootprint(placementPos,
                        WarshipWeaponStructure.offsets(weapon.type(), localWeaponFacing(player)), true,
                        "message.yichederrpg.warship.weapon_out_of_bounds");
            }
            if (placementError != null) {
                player.sendSystemMessage(Component.translatable(placementError));
                return InteractionResult.FAIL;
            }
        }
        if (held.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof WarshipWeaponBlock weapon
                && weapon.type() == WarshipWeaponType.RAILGUN && countBlocks(WarshipContent.RAILGUN.get()) >= 1) {
            player.sendSystemMessage(Component.translatable(
                    countBlocks(WarshipContent.RAILGUN.get()) >= 1
                            ? "message.yichederrpg.warship.multiple_railguns"
                            : "message.yichederrpg.warship.railgun_wrong_direction"));
            return InteractionResult.FAIL;
        }
        if (held.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() == WarshipContent.FUEL_TANK.get()
                && countBlocks(WarshipContent.FUEL_TANK.get()) >= WarshipCoreBlockEntity.MAX_TANKS) {
            player.sendSystemMessage(Component.translatable(
                    "message.yichederrpg.warship.too_many_fuel_tanks"));
            return InteractionResult.FAIL;
        }
        if (held.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() == WarshipContent.FUEL_RACK.get()
                && countBlocks(WarshipContent.FUEL_RACK.get()) >= WarshipCoreBlockEntity.MAX_RACKS) {
            player.sendSystemMessage(Component.translatable(
                    "message.yichederrpg.warship.too_many_fuel_racks"));
            return InteractionResult.FAIL;
        }
        if (held.getItem() instanceof BlockItem && !canPlaceAt(placementPos)) {
            player.sendSystemMessage(Component.translatable("message.yichederrpg.warship.refit_bounds"));
            return InteractionResult.FAIL;
        }
        if (held.getItem() instanceof BlockItem && findBlock(placementPos) == null
                && blocks.size() >= WarshipConstants.MAX_BLOCKS) {
            player.sendSystemMessage(Component.translatable("message.yichederrpg.warship.too_large_in_flight"));
            return InteractionResult.FAIL;
        }
        if (held.getItem() instanceof BlockItem item) {
            if (item.getBlock() == WarshipContent.CORE.get()) {
                player.sendSystemMessage(Component.translatable("message.yichederrpg.warship.refit_single_core"));
                return InteractionResult.FAIL;
            }
            List<BlockPos> offsets = item.getBlock() instanceof WarshipWeaponBlock weapon
                    ? WarshipWeaponStructure.offsets(weapon.type(), bowFacing())
                    : item.getBlock() == WarshipContent.SHIELD_GENERATOR.get()
                    ? WarshipShieldStructure.offsets() : List.of(BlockPos.ZERO);
            List<BlockPos> additions = offsets.stream().map(placementPos::offset).toList();
            // Test the complete projected hull, including corners formed by different parts.
            if (com.yichede.yichederrpg.dimension.ModDimensions.isDungeon(level())) {
                WarshipHullBounds proposed = hullBounds();
                for (BlockPos part : additions) proposed = proposed.include(part);
                if (!fitsHere(proposed)) {
                    player.sendSystemMessage(Component.translatable("message.yichederrpg.warship.refit_bounds"));
                    return InteractionResult.FAIL;
                }
            }
            // Own/load every equipment chunk before BlockItem writes its anchor or any parts.
            if (additions.stream().anyMatch(pos -> !shadow.getBlockState(shadowAnchor.offset(pos)).isAir())
                    || !WarshipShadowTickets.extend(this, additions)) {
                player.sendSystemMessage(Component.translatable("message.yichederrpg.warship.refit_space_blocked"));
                return InteractionResult.FAIL;
            }
        }
        menus.open(player, this);

        InteractionResult result;
        if (held.isEmpty()) {
            result = state.useWithoutItem(shadow, player, shadowHit);
        } else {
            result = state.useItemOn(held, shadow, player, hand, shadowHit);
            if (result == InteractionResult.TRY_WITH_EMPTY_HAND && hand == InteractionHand.MAIN_HAND) {
                result = state.useWithoutItem(shadow, player, shadowHit);
            }
            if (!result.consumesAction()) {
                result = held.useOn(new UseOnContext(shadow, player, hand, held, shadowHit));
            }
        }

        absorbEngineFuel(shadow, hit.block().localPos());
        refreshLocalBlock(shadow, hit.block().localPos());
        BlockPos adjacent = hit.block().localPos().relative(hit.face());
        BlockState adjacentState = shadow.getBlockState(shadowAnchor.offset(adjacent));
        if (adjacentState.is(WarshipContent.SHIELD_GENERATOR.get())) {
            List<BlockPos> shieldOffsets = WarshipShieldStructure.offsets();
            int highestShieldY = shieldOffsets.stream()
                    .mapToInt(offset -> adjacent.getY() + offset.getY()).max().orElse(adjacent.getY());
            if (highestShieldY >= shipHeight) {
                shipHeight = highestShieldY + 1;
                refreshDimensions();
            }
            for (BlockPos offset : shieldOffsets) {
                refreshLocalBlock(shadow, adjacent.offset(offset));
            }
            player.sendSystemMessage(Component.translatable(
                    "message.yichederrpg.warship.shield_link_pending"));
        }
        if (adjacentState.getBlock() instanceof WarshipWeaponBlock weapon) {
            Direction desiredFacing = adjacentState.getValue(WarshipWeaponBlock.FACING);
            List<BlockPos> weaponOffsets = WarshipWeaponStructure.offsets(weapon.type(), desiredFacing);
            int highestWeaponY = weaponOffsets.stream()
                    .mapToInt(offset -> adjacent.getY() + offset.getY()).max().orElse(adjacent.getY());
            if (highestWeaponY >= shipHeight) {
                shipHeight = highestWeaponY + 1;
                refreshDimensions();
            }
            for (BlockPos offset : weaponOffsets) {
                refreshLocalBlock(shadow, adjacent.offset(offset));
            }
        }
        if (canPlaceAt(adjacent)) {
            if (adjacent.getY() >= shipHeight) {
                shipHeight = adjacent.getY() + 1;
                refreshDimensions();
            }
            refreshLocalBlock(shadow, adjacent);
        }
        // ItemStack.useOn has now completed all placement listeners and any cancellation rollback.
        for (BlockPos changed : pendingShadowRefresh) onShadowBlockChanged(shadow, changed);
        pendingShadowRefresh.clear();
        setBoundingBox(makeBoundingBox(position()));
        return result.consumesAction() ? InteractionResult.SUCCESS_SERVER : result;
    }

    public void relinkFuelNetwork() {
        diagnosticsDirty = true;
        mass = blocks.size();
        thrust = calculateStructureThrust(blockIndex.keySet(), Set.of());
        ShipBlockData primary = blockIndex.get(helmLocal);
        if (primary == null || !primary.state().is(WarshipContent.HELM.get())) {
            equipmentIndex.values().stream().filter(b -> b.state().is(WarshipContent.HELM.get()))
                    .min(java.util.Comparator.comparingInt(b -> blockListIndexes.get(b.localPos()))).ifPresent(b -> {
                helmLocal = b.localPos();
                entityData.set(BOW, b.state().getValue(WarshipHelmBlock.FACING).getOpposite().get2DDataValue());
            });
        } else {
            entityData.set(BOW, primary.state().getValue(WarshipHelmBlock.FACING).getOpposite().get2DDataValue());
        }
        if (!(level() instanceof ServerLevel sourceLevel)) {
            return;
        }
        ServerLevel shadow = sourceLevel.getServer().getLevel(WarshipDimensions.MACHINE_SPACE);
        if (shadow == null || shadowAnchor.equals(BlockPos.ZERO)) {
            return;
        }
        if (orderedTanks == null) {
            // Preserve installation order (including swap-removal) for the eight active tank slots.
            orderedTanks = equipmentIndex.values().stream().filter(b -> b.state().is(WarshipContent.FUEL_TANK.get()))
                    .sorted(java.util.Comparator.comparingInt(b -> blockListIndexes.get(b.localPos())))
                    .limit(WarshipCoreBlockEntity.MAX_TANKS).map(b -> shadowAnchor.offset(b.localPos())).toList();
        }
        if (coreLocal == null || !blockIndex.containsKey(coreLocal)
                || !blockIndex.get(coreLocal).state().is(WarshipContent.CORE.get())) {
            coreLocal = equipmentIndex.values().stream().filter(b -> b.state().is(WarshipContent.CORE.get()))
                    .map(ShipBlockData::localPos).findFirst().orElse(null);
        }
        if (coreLocal != null && shadow.getBlockEntity(shadowAnchor.offset(coreLocal))
                instanceof WarshipCoreBlockEntity core) {
            pendingNetworkMask &= ~NETWORK_FUEL;
            core.setAttachedShipId(getUUID());
            core.configureModules(orderedTanks, countBlocks(WarshipContent.FUEL_RACK.get()));
        }
    }

    public void relinkShieldNetwork() {
        diagnosticsDirty = true;
        int generators = 0;
        ServerLevel shadow = null;
        if (level() instanceof ServerLevel sourceLevel && !shadowAnchor.equals(BlockPos.ZERO)) {
            shadow = sourceLevel.getServer().getLevel(WarshipDimensions.MACHINE_SPACE);
        }
        for (ShipBlockData block : equipmentIndex.values()) {
            if (block.state().is(WarshipContent.SHIELD_GENERATOR.get())
                    && (shadow == null || WarshipShieldStructure.complete(
                    shadow, shadowAnchor.offset(block.localPos())))) {
                generators++;
            }
        }
        int capacity = shieldCapacity(generators);
        entityData.set(SHIELD_GENERATORS, generators);
        entityData.set(MAX_SHIELD, capacity);
        entityData.set(SHIELD, Math.min(shield(), capacity));
        if (capacity == 0) {
            entityData.set(SHIELD_RECHARGE_DELAY, 0);
        }
    }

    private void tickShieldRecharge() {
        if (maxShield() <= 0 || shield() >= maxShield()) {
            return;
        }
        int delay = shieldRechargeDelay();
        if (delay > 0) {
            entityData.set(SHIELD_RECHARGE_DELAY, delay - 1);
            return;
        }
        int generators = shieldGeneratorCount();
        int energyCost = Math.max(1, generators * SHIELD_ENERGY_PER_GENERATOR);
        if (!WarshipOperationalRules.optionalPower(availableEnergy(), energyCost, mass) || !consumeShipEnergy(energyCost)) {
            return;
        }
        energyMonitor.record(WarshipEnergyMonitor.SHIELD, energyCost);
        int restored = Math.max(1, generators * SHIELD_RECHARGE_PER_GENERATOR);
        entityData.set(SHIELD, Math.min(maxShield(), shield() + restored));
        if (level() instanceof ServerLevel serverLevel && tickCount % 20 == 0) {
            for (ShipBlockData block : equipmentIndex.values()) {
                if (!block.state().is(WarshipContent.SHIELD_GENERATOR.get())) {
                    continue;
                }
                Vec3 center = localToWorld(Vec3.atCenterOf(block.localPos()).add(0.0D, 1.0D, 0.0D));
                serverLevel.sendParticles(ModParticles.RPG_MANA_SPARK.get(),
                        center.x, center.y, center.z, 4, 0.75D, 0.85D, 0.75D, 0.025D);
            }
        }
    }

    private static int shieldCapacity(int generators) {
        return (int) Math.min(Integer.MAX_VALUE,
                (long) Math.max(0, generators) * SHIELD_PER_GENERATOR);
    }

    public void relinkWeaponMounts() {
        diagnosticsDirty = true;
        if (!(level() instanceof ServerLevel sourceLevel)) {
            return;
        }
        ServerLevel shadow = sourceLevel.getServer().getLevel(WarshipDimensions.MACHINE_SPACE);
        if (shadow == null || shadowAnchor.equals(BlockPos.ZERO)) {
            return;
        }
        Map<BlockPos, WeaponAnchorData> desired = new HashMap<>();
        for (ShipBlockData block : equipmentIndex.values()) {
            if (!(block.state().getBlock() instanceof WarshipWeaponBlock weapon)) {
                continue;
            }
            Direction facing = block.state().getValue(WarshipWeaponBlock.FACING);
            BlockPos shadowPos = shadowAnchor.offset(block.localPos());
            if (WarshipWeaponStructure.complete(shadow, shadowPos, weapon.type(), facing)
                    && (weapon.type() != WarshipWeaponType.RAILGUN
                    || facing == bowFacing() && countBlocks(WarshipContent.RAILGUN.get()) == 1)) {
                desired.put(block.localPos(), new WeaponAnchorData(weapon.type(), facing));
            }
        }
        List<WarshipWeaponMountEntity> existing = sourceLevel.getEntitiesOfClass(
                WarshipWeaponMountEntity.class, getBoundingBox().inflate(32.0D),
                mount -> mount.parentShip() == this);
        for (WarshipWeaponMountEntity mount : existing) {
            WeaponAnchorData expected = desired.get(mount.localPos());
            if (expected == null || expected.type() != mount.type()
                    || expected.facing() != mount.localFacing()) {
                mount.ejectPassengers();
                mount.discard();
            }
        }
        Set<BlockPos> presentPositions = new HashSet<>();
        for (WarshipWeaponMountEntity mount : existing) if (!mount.isRemoved()) presentPositions.add(mount.localPos());
        for (Map.Entry<BlockPos, WeaponAnchorData> entry : desired.entrySet()) {
            boolean present = presentPositions.contains(entry.getKey());
            if (!present) {
                WarshipWeaponMountEntity mount = new WarshipWeaponMountEntity(
                        WarshipContent.WEAPON_MOUNT_ENTITY.get(), sourceLevel);
                mount.configure(this, entry.getKey(), entry.getValue().type(), entry.getValue().facing());
                sourceLevel.addFreshEntity(mount);
            }
        }
    }

    private WarshipWeaponMountEntity findWeaponMount(BlockPos localPos) {
        for (WarshipWeaponMountEntity mount : level().getEntitiesOfClass(
                WarshipWeaponMountEntity.class, getBoundingBox().inflate(32.0D),
                mount -> mount.parentShip() == this)) {
            if (mount.localPos().equals(localPos)) {
                return mount;
            }
        }
        return null;
    }

    public boolean fireMountedWeapon(WarshipWeaponMountEntity mount, ServerPlayer shooter) {
        if (!canModify(shooter) || !systemsReady() || isDisabled() || mount == null || mount.parentShip() != this
                || shooter.getVehicle() != mount
                || mount.type() == WarshipWeaponType.RAILGUN) {
            return false;
        }
        return fireWeapon(shooter, mount.localPos(), mount.type(), mount.muzzlePosition(),
                mount.aimDirection(), mount.targetId());
    }

    public boolean fireRailgun(ServerPlayer pilot, float pitch) {
        if (!Float.isFinite(pitch) || !canModify(pilot) || !systemsReady() || pilot.getVehicle() != this || isDisabled()
                || entityData.get(RAILGUN_COOLDOWN) > 0) {
            return false;
        }
        WarshipWeaponMountEntity railgun = null;
        for (WarshipWeaponMountEntity mount : level().getEntitiesOfClass(
                WarshipWeaponMountEntity.class, getBoundingBox().inflate(32.0D),
                mount -> mount.parentShip() == this && mount.type() == WarshipWeaponType.RAILGUN)) {
            railgun = mount;
            break;
        }
        if (railgun == null) {
            pilot.sendSystemMessage(Component.translatable(
                    "message.yichederrpg.warship.no_railgun"));
            return false;
        }
        railgun.aimRailgun(pitch);
        if (fireWeapon(pilot, railgun.localPos(), WarshipWeaponType.RAILGUN,
                railgun.muzzlePosition(), railgun.aimDirection(), -1)) {
            entityData.set(RAILGUN_COOLDOWN, WarshipWeaponType.RAILGUN.cooldownTicks());
            railgun.playFireAnimation();
            return true;
        }
        return false;
    }

    private boolean fireWeapon(ServerPlayer shooter, BlockPos localPos, WarshipWeaponType type,
                               Vec3 muzzle, Vec3 direction, int targetId) {
        WarshipWeaponBlockEntity weapon = weaponBlockEntity(localPos);
        if (weapon == null || weapon.weaponType() != type) {
            return false;
        }
        if (type.requiresAmmo() && weapon.ammoCount() <= 0) {
            shooter.sendSystemMessage(Component.translatable(
                    "message.yichederrpg.warship.weapon_no_ammo"));
            return false;
        }
        if (!muzzleClear(localPos, type, muzzle, direction)) {
            shooter.sendSystemMessage(Component.translatable(
                    "message.yichederrpg.warship.muzzle_blocked"));
            return false;
        }
        if (!WarshipOperationalRules.optionalPower(availableEnergy(), type.energyCost(), mass)) {
            shooter.sendSystemMessage(Component.translatable("message.yichederrpg.warship.reserve_protected"));
            return false;
        }
        if (!consumeShipEnergy(type.energyCost())) {
            shooter.sendSystemMessage(Component.translatable(
                    "message.yichederrpg.warship.weapon_no_energy"));
            return false;
        }
        energyMonitor.record(WarshipEnergyMonitor.WEAPON, type.energyCost());
        if (!weapon.consumeAmmo()) {
            return false;
        }
        WarshipProjectileEntity projectile = new WarshipProjectileEntity(
                level(), shooter, this, type, muzzle, direction, targetId);
        if (!(level() instanceof ServerLevel serverLevel) || !serverLevel.addFreshEntity(projectile)) {
            return false;
        }
        int particles = type == WarshipWeaponType.RAILGUN ? 42 : 18;
        serverLevel.sendParticles(ModParticles.RPG_QI_STREAM.get(),
                muzzle.x, muzzle.y, muzzle.z, particles, 0.35D, 0.35D, 0.35D, 0.16D);
        serverLevel.sendParticles(ModParticles.RPG_METAL_SPARK.get(),
                muzzle.x, muzzle.y, muzzle.z, particles / 2, 0.28D, 0.28D, 0.28D, 0.12D);
        if (type == WarshipWeaponType.RAILGUN) {
            serverLevel.sendParticles(ModParticles.RPG_SHOCKWAVE_RING.get(),
                    muzzle.x, muzzle.y, muzzle.z, 24, 0.65D, 0.65D, 0.65D, 0.08D);
        }
        serverLevel.playSound(null, BlockPos.containing(muzzle),
                type == WarshipWeaponType.RAILGUN
                        ? SoundEvents.LIGHTNING_BOLT_THUNDER : SoundEvents.FIREWORK_ROCKET_BLAST,
                SoundSource.PLAYERS, type == WarshipWeaponType.RAILGUN ? 2.5F : 1.2F,
                type == WarshipWeaponType.RAILGUN ? 0.62F : 1.15F);
        return true;
    }

    private boolean consumeShipEnergy(int cost) {
        if (energyTicks < cost) {
            WarshipCoreBlockEntity core = coreBlockEntity();
            if (core != null) {
                int supplied = core.provideEnergy(cost - energyTicks);
                energyTicks = (int) Math.min(Integer.MAX_VALUE, (long) energyTicks + supplied);
            }
        }
        if (energyTicks < cost) {
            return false;
        }
        energyTicks -= cost;
        return true;
    }

    private WarshipWeaponBlockEntity weaponBlockEntity(BlockPos localPos) {
        if (!(level() instanceof ServerLevel sourceLevel)) {
            return null;
        }
        ServerLevel shadow = sourceLevel.getServer().getLevel(WarshipDimensions.MACHINE_SPACE);
        if (shadow != null && shadow.getBlockEntity(shadowAnchor.offset(localPos))
                instanceof WarshipWeaponBlockEntity weapon) {
            return weapon;
        }
        return null;
    }

    private boolean muzzleClear(BlockPos weaponLocal, WarshipWeaponType type,
                                Vec3 muzzle, Vec3 direction) {
        Vec3 barrelBase = muzzle.subtract(direction.scale(type.barrelLength()));
        Vec3 end = muzzle.add(direction.normalize().scale(2.5D));
        BlockHitResult terrain = level().clip(new net.minecraft.world.level.ClipContext(
                barrelBase, end, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        if (terrain.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            return false;
        }
        ShipBlockData anchor = findBlock(weaponLocal);
        if (anchor == null || !(anchor.state().getBlock() instanceof WarshipWeaponBlock)) {
            return false;
        }
        Direction installedFacing = anchor.state().getValue(WarshipWeaponBlock.FACING);
        Set<BlockPos> ownStructure = new HashSet<>();
        for (BlockPos offset : WarshipWeaponStructure.offsets(type, installedFacing)) {
            ownStructure.add(weaponLocal.offset(offset));
        }
        double totalDistance = type.barrelLength() + 2.5D;
        for (double distance = 0.15D; distance <= totalDistance; distance += 0.15D) {
            BlockPos local = BlockPos.containing(worldToLocal(barrelBase.add(direction.scale(distance))));
            ShipBlockData block = findBlock(local);
            if (block != null && !ownStructure.contains(local)) {
                return false;
            }
        }
        return true;
    }

    public BlockPos traceLocalBlockPos(Player player) {
        LocalHit hit = traceLocalBlock(player);
        return hit == null ? null : hit.block().localPos();
    }

    public BlockPos clientTraceLocalBlockPos(Player player) {
        Vec3 start = player.getEyePosition();
        Vec3 direction = player.getLookAngle();
        double reach = player.blockInteractionRange() + 1.0D;
        for (double distance = 0.0D; distance <= reach; distance += 0.08D) {
            BlockPos localPos = BlockPos.containing(worldToLocal(start.add(direction.scale(distance))));
            if (clientRenderBlocks.get(localPos) != null) {
                return localPos;
            }
        }
        return null;
    }

    public Vec3 firstHullHit(Vec3 start, Vec3 end) {
        Vec3 delta = end.subtract(start);
        double length = delta.length();
        if (length < 0.001D) {
            return null;
        }
        Vec3 step = delta.normalize().scale(0.1D);
        Vec3 point = start;
        int steps = Math.min(2_048, (int) Math.ceil(length / 0.1D));
        for (int i = 0; i <= steps; i++) {
            BlockPos local = BlockPos.containing(worldToLocal(point));
            if (findBlock(local) != null) {
                return point;
            }
            point = point.add(step);
        }
        return null;
    }

    public void applyWeaponDamage(float damage, Vec3 impact, WarshipWeaponType weaponType) {
        lastDamageTick = level().getGameTime();
        ensureAwake();
        if (level().isClientSide() || damage <= 0.0F) {
            return;
        }
        float shieldMultiplier = weaponType == WarshipWeaponType.RAILGUN ? 1.75F : 1.0F;
        int hullDamage = Math.max(1, Mth.ceil(damage));
        int shieldBefore = shield();
        if (maxShield() > 0) {
            entityData.set(SHIELD_RECHARGE_DELAY, SHIELD_RECHARGE_DELAY_TICKS);
        }
        if (shieldBefore > 0) {
            int shieldDamage = Math.max(1, Mth.ceil(damage * shieldMultiplier));
            int absorbed = Math.min(shieldBefore, shieldDamage);
            int shieldAfter = shieldBefore - absorbed;
            entityData.set(SHIELD, shieldAfter);
            int overflow = shieldDamage - absorbed;
            hullDamage = overflow <= 0 ? 0 : Math.max(1, Mth.ceil(overflow / shieldMultiplier));
            if (level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ModParticles.RPG_BARRIER_SHARD.get(),
                        impact.x, impact.y, impact.z,
                        weaponType == WarshipWeaponType.RAILGUN ? 44 : 24,
                        0.9D, 0.9D, 0.9D, 0.12D);
                serverLevel.sendParticles(ModParticles.RPG_SHOCKWAVE_RING.get(),
                        impact.x, impact.y, impact.z, 12,
                        0.8D, 0.8D, 0.8D, 0.055D);
                serverLevel.playSound(null, BlockPos.containing(impact),
                        shieldAfter == 0 ? SoundEvents.GLASS.breakSound().orElseThrow().value() : SoundEvents.AMETHYST_BLOCK.hitSound().orElseThrow().value(),
                        SoundSource.PLAYERS, shieldAfter == 0 ? 2.0F : 1.15F,
                        shieldAfter == 0 ? 0.72F : 1.35F);
                if (shieldAfter == 0) {
                    serverLevel.sendParticles(ModParticles.RPG_BARRIER_SHARD.get(),
                            getX(), getY() + shipHeight * 0.5D, getZ(), 90,
                            shipWidth * 0.35D, shipHeight * 0.35D,
                            shipDepth * 0.35D, 0.16D);
                }
            }
        }
        if (hullDamage <= 0) {
            return;
        }
        int remaining = Math.max(0, integrity() - hullDamage);
        entityData.set(INTEGRITY, remaining);
        if (level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ModParticles.RPG_METAL_SPARK.get(),
                    impact.x, impact.y, impact.z,
                    weaponType == WarshipWeaponType.RAILGUN ? 36 : 16,
                    0.7D, 0.7D, 0.7D, 0.1D);
        }
        if (remaining == 0 && !isDisabled()) {
            entityData.set(SHIELD, 0);
            entityData.set(OPERATION_STATE, STATE_DISABLED_DESCENDING);
            setDeltaMovement(getDeltaMovement().multiply(0.65D, 0.25D, 0.65D));
            for (Entity passenger : List.copyOf(getPassengers())) {
                if (passenger instanceof ServerPlayer player) {
                    player.sendSystemMessage(Component.translatable(
                            "message.yichederrpg.warship.disabled_descending"));
                }
            }
            for (WarshipWeaponMountEntity mount : level().getEntitiesOfClass(
                    WarshipWeaponMountEntity.class, getBoundingBox().inflate(32.0D),
                    mount -> mount.parentShip() == this)) {
                mount.ejectPassengers();
            }
        }
    }

    public boolean repairIntegrity(int amount) {
        if (amount <= 0 || integrity() >= maxIntegrity()) {
            return false;
        }
        entityData.set(INTEGRITY, Math.min(maxIntegrity(), integrity() + amount));
        return true;
    }

    public boolean tryReactivate(ServerPlayer player) {
        if (!isDisabled()) {
            return true;
        }
        int required = Math.max(1, maxIntegrity() / 4);
        WarshipCoreBlockEntity core = coreBlockEntity();
        if (integrity() < required || (energyTicks <= 0 && (core == null || !core.hasFuel()))) {
            player.sendSystemMessage(Component.translatable(
                    "message.yichederrpg.warship.reactivate_requirements",
                    integrity(), required));
            return false;
        }
        entityData.set(OPERATION_STATE, WarshipOperationalRules.PARKED);
        setDeltaMovement(Vec3.ZERO);
        player.sendSystemMessage(Component.translatable(
                "message.yichederrpg.warship.reactivated"));
        return true;
    }

    public boolean isDisabled() {
        return WarshipOperationalRules.disabled(operationState());
    }

    public boolean isGroundedDisabled() {
        return entityData.get(OPERATION_STATE) == STATE_DISABLED_GROUNDED;
    }

    public int integrity() {
        return entityData.get(INTEGRITY);
    }

    public int maxIntegrity() {
        return entityData.get(MAX_INTEGRITY);
    }

    public int shield() {
        return entityData.get(SHIELD);
    }

    public int maxShield() {
        return entityData.get(MAX_SHIELD);
    }

    public int shieldGeneratorCount() {
        return entityData.get(SHIELD_GENERATORS);
    }

    public int shieldRechargeDelay() {
        return entityData.get(SHIELD_RECHARGE_DELAY);
    }

    public int railgunCooldown() {
        return entityData.get(RAILGUN_COOLDOWN);
    }

    public boolean safeBreakBlock(ServerPlayer player, BlockPos localPos) {
        try (var timing = RpgPerformance.REFIT.sample()) {
            return breakFromHull(player, localPos);
        }
    }

    private boolean breakFromHull(ServerPlayer player, BlockPos localPos) {
        if (!canModify(player) || !systemsReady() || !(level() instanceof ServerLevel sourceLevel)) {
            return false;
        }
        // During a nested placement event the shadow may still be rolled back. Never validate a stale hull.
        if (!pendingShadowRefresh.isEmpty()) return false;
        ShipBlockData target = findBlock(localPos);
        if (target == null) {
            return false;
        }
        if (target.state().is(WarshipContent.CORE.get())) {
            player.sendSystemMessage(Component.translatable("message.yichederrpg.warship.break_core_denied"));
            return false;
        }
        if (target.state().is(WarshipContent.WEAPON_PART.get())
                || target.state().getBlock() instanceof WarshipWeaponBlock
                || target.state().is(WarshipContent.SHIELD_GENERATOR.get())
                || target.state().is(WarshipContent.SHIELD_GENERATOR_PART.get())
                || target.state().getBlock() instanceof BedBlock
                || target.state().getBlock() instanceof net.minecraft.world.level.block.DoorBlock) {
            return safeBreakEquipment(player, localPos, sourceLevel);
        }
        ServerLevel shadow = sourceLevel.getServer().getLevel(WarshipDimensions.MACHINE_SPACE);
        if (shadow == null || shadowAnchor.equals(BlockPos.ZERO)) {
            return false;
        }
        BlockPos shadowPos = shadowAnchor.offset(localPos);
        BlockState state = shadow.getBlockState(shadowPos);
        if (state.isAir() || !state.is(target.state().getBlock())) return false;
        // A working furnace, redstone component or rotating engine can change state between syncs.
        // Refresh the same block before proving connectivity; a replacement must be targeted again.
        if (!state.equals(target.state())) refreshLocalBlock(shadow, localPos);
        relinkFuelNetwork();
        Validation validation = validateRemoval(Set.of(localPos));
        if (!validation.valid()) {
            player.sendSystemMessage(Component.translatable(validation.messageKey()));
            return false;
        }
        var breakEvent = net.neoforged.neoforge.common.CommonHooks.fireBlockBreak(
                shadow, player.gameMode.getGameModeForPlayer(), player, shadowPos, state);
        if (breakEvent.isCanceled()) {
            return false;
        }
        if (!canModify(player) || !systemsReady() || !shadowAnchor.offset(localPos).equals(shadowPos)) return false;
        if (!shadow.getBlockState(shadowPos).equals(state)) return false;
        validation = revalidateRemoval(Set.of(localPos), validation);
        if (!validation.valid()) return false;
        WarshipCoreBlockEntity core = coreBlockEntity();
        if (state.is(WarshipContent.FUEL_TANK.get())
                && core != null && !core.evacuateTank(shadowPos)) {
            player.sendSystemMessage(Component.translatable(
                    "message.yichederrpg.warship.break_capacity_denied"));
            return false;
        }

        Set<UUID> existingDrops = new HashSet<>();
        AABB dropArea = new AABB(shadowPos).inflate(3.0D);
        for (ItemEntity item : shadow.getEntitiesOfClass(ItemEntity.class, dropArea)) {
            existingDrops.add(item.getUUID());
        }

        BlockEntity blockEntity = shadow.getBlockEntity(shadowPos);
        Block block = state.getBlock();
        BlockState adjusted = block.playerWillDestroy(shadow, shadowPos, state, player);
        ItemStack held = player.getMainHandItem();
        ItemStack toolCopy = held.copy();
        boolean canHarvest = adjusted.canHarvestBlock(shadow, shadowPos, player);
        if (!player.preventsBlockDrops()) {
            held.mineBlock(shadow, adjusted, shadowPos, player);
        }
        boolean removed = adjusted.onDestroyedByPlayer(
                shadow, shadowPos, player, toolCopy, canHarvest, shadow.getFluidState(shadowPos));
        if (!removed) {
            return false;
        }
        block.destroy(shadow, shadowPos, adjusted);
        if (!player.preventsBlockDrops() && canHarvest) {
            block.playerDestroy(shadow, player, shadowPos, adjusted, blockEntity, toolCopy);
        }

        List<ItemStack> delivered = new ArrayList<>();
        for (ItemEntity item : shadow.getEntitiesOfClass(ItemEntity.class, dropArea)) {
            if (!existingDrops.contains(item.getUUID())) {
                delivered.add(item.getItem().copy());
                item.discard();
            }
        }
        refreshLocalBlock(shadow, localPos);
        thrust = validation.remainingThrust();
        if (core != null && state.is(WarshipContent.FUEL_RACK.get()))
            core.compactFuelForRacks(countBlocks(WarshipContent.FUEL_RACK.get()));
        relinkFuelNetwork();
        setBoundingBox(makeBoundingBox(position()));
        for (ItemStack drop : delivered) {
            if (!player.getInventory().add(drop)) {
                player.drop(drop, false, net.minecraft.util.Prediction.SERVER_ONLY);
            }
        }
        player.sendSystemMessage(Component.translatable("message.yichederrpg.warship.block_removed"));
        return true;
    }

    private boolean safeBreakEquipment(ServerPlayer player, BlockPos hit, ServerLevel source) {
        ServerLevel shadow = source.getServer().getLevel(WarshipDimensions.MACHINE_SPACE);
        if (shadow == null) return false;
        BlockPos clicked = shadowAnchor.offset(hit);
        var weapon = WarshipWeaponStructure.findAnchor(shadow, clicked);
        BlockPos shield = weapon == null ? WarshipShieldStructure.findAnchor(shadow, clicked) : null;
        BlockState clickedState = shadow.getBlockState(clicked);
        BlockPos anchor;
        List<BlockPos> offsets;
        Block partBlock;
        if (weapon != null) {
            anchor = weapon.pos(); offsets = WarshipWeaponStructure.offsets(weapon.type(), weapon.facing());
            partBlock = WarshipContent.WEAPON_PART.get();
        } else if (shield != null) {
            anchor = shield; offsets = WarshipShieldStructure.offsets();
            partBlock = WarshipContent.SHIELD_GENERATOR_PART.get();
        } else if (clickedState.getBlock() instanceof BedBlock) {
            Direction facing = clickedState.getValue(BedBlock.FACING);
            anchor = clickedState.getValue(BedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.HEAD
                    ? clicked.relative(facing.getOpposite()) : clicked;
            offsets = List.of(BlockPos.ZERO, BlockPos.ZERO.relative(facing));
            partBlock = clickedState.getBlock();
        } else if (clickedState.getBlock() instanceof net.minecraft.world.level.block.DoorBlock) {
            anchor = clickedState.getValue(net.minecraft.world.level.block.DoorBlock.HALF)
                    == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER ? clicked.below() : clicked;
            offsets = List.of(BlockPos.ZERO, BlockPos.ZERO.above());
            partBlock = clickedState.getBlock();
        } else return false;
        if (weapon == null && shield == null && !shadow.getBlockState(anchor).is(clickedState.getBlock())) return false;
        Set<BlockPos> removal = new HashSet<>();
        List<ShipBlockData> snapshots = new ArrayList<>();
        for (BlockPos offset : offsets) {
            BlockPos pos = anchor.offset(offset);
            BlockState state = shadow.getBlockState(pos);
            // Refuse damaged/foreign footprints rather than deleting unrelated blocks.
            if (!offset.equals(BlockPos.ZERO) && !state.is(partBlock)) return false;
            ShipBlockData indexed = blockIndex.get(pos.subtract(shadowAnchor));
            if (indexed == null || !state.is(indexed.state().getBlock())) return false;
            BlockEntity be = shadow.getBlockEntity(pos);
            removal.add(pos.subtract(shadowAnchor));
            snapshots.add(new ShipBlockData(pos, state, be == null ? null : be.saveWithFullMetadata(shadow.registryAccess())));
        }
        relinkFuelNetwork();
        Validation validation = validateRemoval(removal);
        if (!validation.valid()) {
            player.sendSystemMessage(Component.translatable(validation.messageKey()));
            return false;
        }
        // All cancellation hooks run before any block, inventory or passenger is changed.
        for (ShipBlockData block : snapshots) {
            if (net.neoforged.neoforge.common.CommonHooks.fireBlockBreak(shadow,
                    player.gameMode.getGameModeForPlayer(), player, block.localPos(), block.state()).isCanceled()) return false;
        }
        for (ShipBlockData block : snapshots) {
            if (!shadow.getBlockState(block.localPos()).equals(block.state())) return false;
            BlockEntity current = shadow.getBlockEntity(block.localPos());
            if (!java.util.Objects.equals(block.blockEntityTag(), current == null ? null
                    : current.saveWithFullMetadata(shadow.registryAccess()))) return false;
        }
        if (!canModify(player) || !systemsReady() || !shadowAnchor.offset(hit).equals(clicked)) return false;
        validation = revalidateRemoval(removal, validation);
        if (!validation.valid()) return false;
        BlockState anchorState = shadow.getBlockState(anchor);
        BlockEntity anchorEntity = shadow.getBlockEntity(anchor);
        List<ItemStack> drops = new ArrayList<>();
        if (!player.preventsBlockDrops()) drops.addAll(Block.getDrops(anchorState, shadow, anchor, anchorEntity,
                player, player.getMainHandItem().copy()));
        // Ammo is contents, not the equipment loot. Return it exactly once, also in creative mode.
        if (anchorEntity instanceof WarshipWeaponBlockEntity inventory)
            for (int slot = 0; slot < inventory.getContainerSize(); slot++)
                if (!inventory.getItem(slot).isEmpty()) drops.add(inventory.getItem(slot).copy());
        MutationJournal<ShipBlockData> journal = new MutationJournal<>();
        try {
            for (ShipBlockData block : snapshots) journal.mutate(block, entry -> {
                shadow.removeBlockEntity(entry.localPos());
                if (!shadow.setBlock(entry.localPos(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),
                        WarshipShadowSpace.TRANSFER_FLAGS)) throw new IllegalStateException("Equipment removal rejected");
            });
            journal.commit();
        } catch (RuntimeException failure) {
            journal.rollback(entry -> {
                if (!shadow.setBlock(entry.localPos(), entry.state(), WarshipShadowSpace.TRANSFER_FLAGS)
                        && !shadow.getBlockState(entry.localPos()).equals(entry.state()))
                    throw new IllegalStateException("Equipment rollback rejected", failure);
                if (entry.blockEntityTag() != null) {
                    BlockEntity restored = BlockEntity.loadStatic(entry.localPos(), entry.state(), entry.blockEntityTag(), shadow.registryAccess());
                    if (restored == null) throw new IllegalStateException("Equipment inventory rollback rejected", failure);
                    shadow.setBlockEntity(restored);
                }
            });
            return false;
        }
        for (BlockPos local : removal) refreshLocalBlock(shadow, local);
        thrust = validation.remainingThrust();
        relinkWeaponMounts(); // Eject the operator before allowing another fire request.
        relinkShieldNetwork();
        relinkFuelNetwork();
        setBoundingBox(makeBoundingBox(position()));
        if (!player.preventsBlockDrops()) player.getMainHandItem().mineBlock(shadow, anchorState, anchor, player);
        for (ItemStack drop : drops) if (!player.getInventory().add(drop)) player.drop(drop, false, net.minecraft.util.Prediction.SERVER_ONLY);
        player.sendSystemMessage(Component.translatable("message.yichederrpg.warship.block_removed"));
        return true;
    }

    private Validation validateRemoval(Set<BlockPos> removal) {
        return checkRemoval(removal, false);
    }

    private Validation revalidateRemoval(Set<BlockPos> removal, Validation proof) {
        // Our own NeoForge break hooks enqueue the original positions before anything is removed.
        // They are refreshed explicitly on success. An unrelated pending edit must settle first.
        for (BlockPos pos : removal) pendingShadowRefresh.remove(shadowAnchor.offset(pos));
        if (!pendingShadowRefresh.isEmpty()) return Validation.failure("message.yichederrpg.warship.break_split_denied");
        if (!proof.valid() || proof.version() != topologyVersion || !proof.removal().equals(removal)
                || (pendingNetworkMask & NETWORK_FUEL) != 0) {
            relinkFuelNetwork();
            return validateRemoval(removal);
        }
        return checkRemoval(removal, true);
    }

    private Validation checkRemoval(Set<BlockPos> removal, boolean connectedProof) {
        WarshipCoreBlockEntity core = coreBlockEntity();
        if (core == null || countBlocks(WarshipContent.CORE.get()) != 1
                || coreLocal == null || !equipmentIndex.containsKey(coreLocal)
                || !equipmentIndex.get(coreLocal).state().is(WarshipContent.CORE.get())) {
            return Validation.failure("message.yichederrpg.warship.break_core_denied");
        }
        int helms = countBlocks(WarshipContent.HELM.get());
        int tanks = countBlocks(WarshipContent.FUEL_TANK.get());
        int racks = countBlocks(WarshipContent.FUEL_RACK.get());
        for (BlockPos pos : removal) {
            ShipBlockData block = blockIndex.get(pos);
            if (block == null) return Validation.failure("message.yichederrpg.warship.break_split_denied");
            if (block.state().is(WarshipContent.HELM.get())) helms--;
            if (block.state().is(WarshipContent.FUEL_TANK.get())) tanks--;
            if (block.state().is(WarshipContent.FUEL_RACK.get())) racks--;
        }
        int remainingThrust = calculateStructureThrust(blockIndex.keySet(), removal);
        String error = WarshipRefitRules.removalError(blockIndex.keySet(), removal, coreLocal, helms,
                isParked(), remainingThrust, core.canReduceTo(tanks, racks), connectedProof);
        if (error != null) return Validation.failure(error);
        return new Validation(true, "", remainingThrust, topologyVersion, Set.copyOf(removal));
    }

    private int calculateStructureThrust(Set<BlockPos> occupied, Set<BlockPos> removed) {
        int total = 0;
        for (ShipBlockData block : equipmentIndex.values()) {
            if (removed.contains(block.localPos()) || !occupied.contains(block.localPos())
                    || !(block.state().getBlock() instanceof WarshipEngineBlock engine)) {
                continue;
            }
            Direction outlet = engine.outletDirection(block.state());
            boolean clear = true;
            for (int distance = 1; distance <= 3; distance++) {
                BlockPos exhaust = block.localPos().relative(outlet, distance);
                if (!removed.contains(exhaust) && occupied.contains(exhaust)) {
                    clear = false;
                    break;
                }
            }
            if (clear) {
                total += engine.tier().thrust();
            }
        }
        return total;
    }

    private WarshipCoreBlockEntity coreBlockEntity() {
        if (!(level() instanceof ServerLevel sourceLevel)) {
            return null;
        }
        ServerLevel shadow = sourceLevel.getServer().getLevel(WarshipDimensions.MACHINE_SPACE);
        if (shadow == null || shadowAnchor.equals(BlockPos.ZERO)) {
            return null;
        }
        if (coreLocal == null) {
            coreLocal = blocks.stream().filter(block -> block.state().is(WarshipContent.CORE.get()))
                    .map(ShipBlockData::localPos).findFirst().orElse(null);
        }
        if (coreLocal != null && shadow.getBlockEntity(shadowAnchor.offset(coreLocal))
                instanceof WarshipCoreBlockEntity core) {
            return core;
        }
        return null;
    }

    public void absorbEngineFuel(ServerLevel shadow, BlockPos localPos) {
        BlockEntity blockEntity = shadow.getBlockEntity(shadowAnchor.offset(localPos));
        if (blockEntity instanceof WarshipEngineBlockEntity engine && engine.hasFuel()) {
            energyTicks = (int) Math.min(Integer.MAX_VALUE,
                    (long) energyTicks + engine.storedFuelTicks());
            engine.extractAll();
        }
    }

    private LocalHit traceLocalBlock(Player player) {
        Vec3 start = player.getEyePosition();
        Vec3 direction = player.getLookAngle();
        double reach = player.blockInteractionRange() + 1.0D;
        BlockPos previous = null;
        for (double distance = 0.0D; distance <= reach; distance += 0.08D) {
            Vec3 world = start.add(direction.scale(distance));
            Vec3 local = worldToLocal(world);
            BlockPos localPos = BlockPos.containing(local);
            ShipBlockData block = findBlock(localPos);
            if (block != null) {
                Vec3 fractional = new Vec3(
                        local.x - Math.floor(local.x),
                        local.y - Math.floor(local.y),
                        local.z - Math.floor(local.z));
                return new LocalHit(block, faceFrom(previous, localPos), fractional);
            }
            previous = localPos;
        }
        return null;
    }

    private ShipBlockData findBlock(BlockPos localPos) {
        return blockIndex.get(localPos);
    }

    private int countBlocks(Block target) {
        return blockCounts.getOrDefault(target, 0);
    }

    private static Direction faceFrom(BlockPos previous, BlockPos current) {
        if (previous == null) return Direction.UP;
        int dx = current.getX() - previous.getX();
        int dy = current.getY() - previous.getY();
        int dz = current.getZ() - previous.getZ();
        if (dx > 0) return Direction.WEST;
        if (dx < 0) return Direction.EAST;
        if (dy > 0) return Direction.DOWN;
        if (dy < 0) return Direction.UP;
        if (dz > 0) return Direction.NORTH;
        if (dz < 0) return Direction.SOUTH;
        return Direction.UP;
    }

    private boolean insideStructureBounds(BlockPos pos) {
        return blockIndex.containsKey(pos) || canPlaceAt(pos);
    }

    private boolean canPlaceAt(BlockPos pos) {
        return fitsHere(hullBounds().include(pos));
    }

    private boolean fitsHere(WarshipHullBounds proposed) {
        if (!proposed.fits()) return false;
        if (!(level() instanceof ServerLevel) || !com.yichede.yichederrpg.dimension.ModDimensions.isDungeon(level())
                || proposed.equals(hullBounds())) return true;
        return DungeonAPI.allowsHull(this, projectedBounds(position(), proposed));
    }

    public WarshipHullBounds hullBounds() {
        if (hullBounds == null || hullBoundsDirty) {
            if (level().isClientSide()) {
                List<BlockPos> positions = new ArrayList<>();
                clientRenderBlocks.snapshot().values().forEach(section -> positions.addAll(section.keySet()));
                hullBounds = WarshipHullBounds.of(positions);
            } else hullBounds = WarshipHullBounds.of(blockIndex.keySet());
            hullBoundsDirty = false;
        }
        return hullBounds;
    }

    @Override
    protected AABB makeBoundingBox(Vec3 origin) {
        // Entity's constructor runs before subclass fields exist.
        if (blockIndex == null || clientRenderBlocks == null) return super.makeBoundingBox(origin);
        return projectedBounds(origin, hullBounds());
    }

    private AABB projectedBounds(Vec3 origin, WarshipHullBounds bounds) {
        double minX = Double.POSITIVE_INFINITY, minZ = minX, maxX = -minX, maxZ = -minX;
        for (int x : new int[]{bounds.minX(), bounds.maxX() + 1})
            for (int z : new int[]{bounds.minZ(), bounds.maxZ() + 1}) {
                Vec3 corner = localToWorld(new Vec3(x, 0, z)).subtract(position()).add(origin);
                minX = Math.min(minX, corner.x); maxX = Math.max(maxX, corner.x);
                minZ = Math.min(minZ, corner.z); maxZ = Math.max(maxZ, corner.z);
            }
        return new AABB(minX, origin.y + bounds.minY(), minZ, maxX, origin.y + bounds.maxY() + 1, maxZ);
    }

    private String validateFootprint(BlockPos anchor, List<BlockPos> offsets,
                                     boolean requireEmpty, String boundsMessage) {
        int additions = 0;
        boolean fits = true;
        WarshipHullBounds proposed = hullBounds();
        for (BlockPos offset : offsets) {
            BlockPos position = anchor.offset(offset);
            proposed = proposed.include(position);
            boolean occupied = blockIndex.containsKey(position);
            if (!occupied) {
                additions++;
            }
            if (!canPlaceAt(position) || (requireEmpty && occupied)) {
                fits = false;
            }
        }
        if ((long) blocks.size() + additions > WarshipConstants.MAX_BLOCKS) {
            return "message.yichederrpg.warship.too_large_in_flight";
        }
        return fits && fitsHere(proposed) ? null : boundsMessage;
    }

    private Direction localWeaponFacing(Player player) {
        return bowFacing();
    }

    private void refreshLocalBlock(ServerLevel shadow, BlockPos localPos) {
        if (!insideStructureBounds(localPos)) {
            return;
        }
        BlockPos shadowPos = shadowAnchor.offset(localPos);
        BlockState state = shadow.getBlockState(shadowPos);
        ShipBlockData previous = blockIndex.get(localPos);
        BlockState previousState = previous == null ? null : previous.state();
        ShipBlockData replacement = null;
        if (!state.isAir()) {
            BlockEntity blockEntity = shadow.getBlockEntity(shadowPos);
            CompoundTag tag = blockEntity == null ? null
                    : blockEntity.saveWithFullMetadata(shadow.registryAccess());
            replacement = new ShipBlockData(localPos.immutable(), state, tag);
        }
        replaceIndexedBlock(localPos, replacement);
        WarshipCrewIndex.invalidate(this);
        mass = Math.max(1, blocks.size());
        if ((previousState == null && state.isAir())
                || (previousState != null && previousState.equals(state))) {
            return;
        }
        int oldRevision = structureRevision;
        if (pendingRenderChanges.isEmpty()) {
            pendingRenderBaseRevision = oldRevision;
            pendingRenderFlushTicks = 2;
        }
        structureRevision++;
        markNetworksDirty(localPos, previousState, state);
        queueVisibilityChange(localPos);
        for (Direction direction : Direction.values()) {
            queueVisibilityChange(localPos.relative(direction));
        }
    }

    private void rebuildBlockIndexesAndVisibility() {
        structureSnapshot = null;
        hullBoundsDirty = true;
        blockIndex.clear();
        equipmentIndex.clear(); blockCounts.clear(); hullConnected = null;
        orderedTanks = null;
        topologyVersion++;
        blockListIndexes.clear();
        visibleBlocks.clear();
        for (int index = 0; index < blocks.size(); index++) {
            ShipBlockData block = blocks.get(index);
            blockIndex.put(block.localPos(), block);
            if (equipment(block.state())) equipmentIndex.put(block.localPos(), block);
            blockCounts.merge(block.state().getBlock(), 1, Integer::sum);
            blockListIndexes.put(block.localPos(), index);
        }
        bottom.rebuild(blockIndex.keySet());
        for (ShipBlockData block : blocks) {
            if (isVisible(block.localPos())) {
                visibleBlocks.add(block.localPos());
            }
        }
    }

    private void replaceIndexedBlock(BlockPos localPos, ShipBlockData replacement) {
        ShipBlockData old = blockIndex.get(localPos);
        if (old == null && replacement == null) return;
        if (old == null || replacement == null || !old.state().equals(replacement.state())) {
            topologyVersion++;
            if ((old != null && old.state().is(WarshipContent.FUEL_TANK.get()))
                    || (replacement != null && replacement.state().is(WarshipContent.FUEL_TANK.get()))) {
                orderedTanks = null;
            }
        }
        if ((old == null) != (replacement == null)) {
            bottom.changed(blockIndex.keySet(), localPos, replacement != null);
            // For pure additions, preserve the connectivity proof using the six local neighbours.
            if (replacement != null && Boolean.TRUE.equals(hullConnected))
                hullConnected = WarshipRefitRules.additionsConnected(blockIndex.keySet(), Set.of(localPos));
            else hullConnected = null;
        }
        if (old == null || replacement == null || old.state().getBlock() != replacement.state().getBlock()) {
            if (old != null) blockCounts.computeIfPresent(old.state().getBlock(), (key,value) -> value <= 1 ? null : value-1);
            if (replacement != null) blockCounts.merge(replacement.state().getBlock(), 1, Integer::sum);
        }
        if (replacement != null && equipment(replacement.state())) equipmentIndex.put(localPos, replacement);
        else equipmentIndex.remove(localPos);
        if (hullBounds != null && !hullBoundsDirty) {
            if (replacement != null) hullBounds = hullBounds.include(localPos);
            else if (localPos.getX() == hullBounds.minX() || localPos.getX() == hullBounds.maxX()
                    || localPos.getY() == hullBounds.minY() || localPos.getY() == hullBounds.maxY()
                    || localPos.getZ() == hullBounds.minZ() || localPos.getZ() == hullBounds.maxZ()) hullBoundsDirty = true;
        }
        Integer index = blockListIndexes.get(localPos);
        if (index == null) {
            if (replacement != null) {
                blockListIndexes.put(replacement.localPos(), blocks.size());
                blockIndex.put(replacement.localPos(), replacement);
                blocks.add(replacement);
            }
            return;
        }
        if (replacement != null) {
            blocks.set(index, replacement);
            blockIndex.put(replacement.localPos(), replacement);
            return;
        }
        int lastIndex = blocks.size() - 1;
        ShipBlockData last = blocks.remove(lastIndex);
        blockIndex.remove(localPos);
        blockListIndexes.remove(localPos);
        if (index < lastIndex) {
            if (last.state().is(WarshipContent.FUEL_TANK.get())) orderedTanks = null;
            blocks.set(index, last);
            blockListIndexes.put(last.localPos(), index);
        }
    }

    private boolean isVisible(BlockPos pos) {
        if (!blockIndex.containsKey(pos)) {
            return false;
        }
        for (Direction direction : Direction.values()) {
            if (!blockIndex.containsKey(pos.relative(direction))) {
                return true;
            }
        }
        return false;
    }

    private void queueVisibilityChange(BlockPos pos) {
        ShipBlockData block = blockIndex.get(pos);
        if (block != null && isVisible(pos)) {
            visibleBlocks.add(pos);
            pendingRenderChanges.put(pos, SyncWarshipDeltaPacket.Change.upsert(
                    pos.getX(), pos.getY(), pos.getZ(), Block.getId(block.state())));
        } else {
            visibleBlocks.remove(pos);
            pendingRenderChanges.put(pos, SyncWarshipDeltaPacket.Change.remove(
                    pos.getX(), pos.getY(), pos.getZ()));
        }
    }

    private void flushPendingRenderChanges() {
        if (pendingRenderChanges.isEmpty() || pendingRenderBaseRevision < 0) {
            return;
        }
        RpgNetworkBridge.sendToTrackingAndSelf(this, new SyncWarshipDeltaPacket(
                getId(), pendingRenderBaseRevision, structureRevision,
                shipWidth, shipHeight, shipDepth,
                List.copyOf(pendingRenderChanges.values())));
        pendingRenderChanges.clear();
        pendingRenderBaseRevision = -1;
        pendingRenderFlushTicks = 0;
    }

    private void markNetworksDirty(BlockPos changed, BlockState previous, BlockState current) {
        diagnosticsDirty = true;
        int mask = networkMask(previous) | networkMask(current);
        // A hull block can obstruct an engine without being a fuel module itself.
        for (Direction direction : Direction.values()) for (int distance = 1; distance <= 3; distance++) {
            ShipBlockData nearby = blockIndex.get(changed.relative(direction, distance));
            if (nearby != null && nearby.state().getBlock() instanceof WarshipEngineBlock) mask |= NETWORK_FUEL;
        }
        if (mask == 0) {
            return;
        }
        if (pendingNetworkMask == 0) {
            pendingNetworkRefreshTicks = 4;
        }
        pendingNetworkMask |= mask;
    }

    private static int networkMask(BlockState state) {
        if (state == null || state.isAir()) {
            return 0;
        }
        int mask = 0;
        if (state.getBlock() instanceof WarshipEngineBlock || state.is(WarshipContent.HELM.get())
                || state.is(WarshipContent.CORE.get()) || state.is(WarshipContent.FUEL_TANK.get())
                || state.is(WarshipContent.FUEL_RACK.get())) {
            mask |= NETWORK_FUEL;
        }
        if (state.getBlock() instanceof WarshipWeaponBlock || state.is(WarshipContent.WEAPON_PART.get())) {
            mask |= NETWORK_WEAPON;
        }
        if (state.is(WarshipContent.SHIELD_GENERATOR.get())
                || state.is(WarshipContent.SHIELD_GENERATOR_PART.get())) {
            mask |= NETWORK_SHIELD;
        }
        return mask;
    }

    private boolean isPilot(Player player) {
        return canModify(player);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        if (!hasPassenger(passenger)) {
            return;
        }
        Vec3 local = new Vec3(
                helmLocal.getX() + 0.5D - shipWidth / 2.0D,
                helmLocal.getY() + 1.1D,
                helmLocal.getZ() + 0.5D - shipDepth / 2.0D);
        double radians = Math.toRadians(-getYRot());
        double rotatedX = local.x * Math.cos(radians) - local.z * Math.sin(radians);
        double rotatedZ = local.x * Math.sin(radians) + local.z * Math.cos(radians);
        moveFunction.accept(passenger, getX() + rotatedX, getY() + local.y, getZ() + rotatedZ);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().isEmpty() && passenger instanceof Player && isPilot((Player) passenger);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.fixed(Math.max(shipWidth, shipDepth), shipHeight);
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        if (!needsStateRecovery()) refreshAllBlockEntitiesFromShadow();
        if (owner != null) {
            output.putString("Owner", owner.toString());
        }
        output.putLong("Helm", helmLocal.asLong());
        output.putInt("Width", shipWidth);
        output.putInt("Height", shipHeight);
        output.putInt("Depth", shipDepth);
        output.putInt("Mass", mass);
        output.putInt("Thrust", thrust);
        output.putInt("EnergyTicks", energyTicks);
        output.putInt("Integrity", integrity());
        output.putInt("MaxIntegrity", maxIntegrity());
        output.putInt("OperationState", entityData.get(OPERATION_STATE));
        output.putInt("BowFacing", bowFacing().get2DDataValue());
        output.putInt("RailgunCooldown", entityData.get(RAILGUN_COOLDOWN));
        output.putInt("Shield", shield());
        output.putInt("MaxShield", maxShield());
        output.putInt("ShieldGenerators", shieldGeneratorCount());
        output.putInt("ShieldRechargeDelay", shieldRechargeDelay());
        output.putLong("ShadowAnchor", shadowAnchor.asLong());

        output.putInt("ShipStateSchema", needsStateRecovery() ? 1 : WarshipStateStorage.SCHEMA);
        List<CompoundTag> encoded = needsStateRecovery() ? unresolvedStateSnapshot : WarshipStateStorage.encode(blocks);
        output.store("ShipBlocks", CompoundTag.CODEC.listOf(), encoded);
    }

    private void refreshAllBlockEntitiesFromShadow() {
        if (!shadowAwake) return;
        if (!(level() instanceof ServerLevel source) || shadowAnchor.equals(BlockPos.ZERO)) {
            return;
        }
        ServerLevel shadow = source.getServer().getLevel(WarshipDimensions.MACHINE_SPACE);
        if (shadow == null) {
            return;
        }
        List<BlockPos> positions = blocks.stream().map(ShipBlockData::localPos).toList();
        for (BlockPos position : positions) {
            refreshLocalBlock(shadow, position);
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        String ownerId = input.getStringOr("Owner", "");
        owner = ownerId.isBlank() ? null : UUID.fromString(ownerId);
        helmLocal = BlockPos.of(input.getLongOr("Helm", BlockPos.ZERO.asLong()));
        shipWidth = Math.max(1, input.getIntOr("Width", 1));
        shipHeight = Math.max(1, input.getIntOr("Height", 1));
        shipDepth = Math.max(1, input.getIntOr("Depth", 1));
        mass = Math.max(1, input.getIntOr("Mass", 1));
        thrust = Math.max(0, input.getIntOr("Thrust", 0));
        energyTicks = Math.max(0, input.getIntOr("EnergyTicks", 0));
        int loadedMaxIntegrity = Math.max(1_000,
                input.getIntOr("MaxIntegrity", Math.max(1_000, mass * 4)));
        entityData.set(MAX_INTEGRITY, loadedMaxIntegrity);
        entityData.set(INTEGRITY, Math.clamp(
                input.getIntOr("Integrity", loadedMaxIntegrity), 0, loadedMaxIntegrity));
        entityData.set(OPERATION_STATE, Math.clamp(
                input.getIntOr("OperationState", STATE_ACTIVE),
                STATE_ACTIVE, WarshipOperationalRules.RECOVERING));
        entityData.set(BOW, input.getIntOr("BowFacing", Direction.SOUTH.get2DDataValue()));
        entityData.set(RAILGUN_COOLDOWN, Math.max(0,
                input.getIntOr("RailgunCooldown", 0)));
        int loadedShield = Math.max(0, input.getIntOr("Shield", 0));
        int loadedShieldDelay = Math.max(0, input.getIntOr("ShieldRechargeDelay", 0));
        shadowAnchor = BlockPos.of(input.getLongOr("ShadowAnchor", BlockPos.ZERO.asLong()));
        blocks.clear();
        var decoded = WarshipStateStorage.decode(input.read("ShipBlocks", CompoundTag.CODEC.listOf()).orElse(List.of()));
        blocks.addAll(decoded.blocks());
        unresolvedStateSnapshot = decoded.recoveryCopy();
        rebuildBlockIndexesAndVisibility();
        coreLocal = blocks.stream().filter(block -> block.state().is(WarshipContent.CORE.get()))
                .map(ShipBlockData::localPos).findFirst().orElse(null);
        int generators = needsStateRecovery() ? Math.max(0, input.getIntOr("ShieldGenerators", 0))
                : countBlocks(WarshipContent.SHIELD_GENERATOR.get());
        int shieldCapacity = shieldCapacity(generators);
        entityData.set(SHIELD_GENERATORS, generators);
        entityData.set(MAX_SHIELD, shieldCapacity);
        entityData.set(SHIELD, Math.min(loadedShield, shieldCapacity));
        entityData.set(SHIELD_RECHARGE_DELAY, loadedShieldDelay);
        refreshDimensions();
    }

    public record ClientRenderBlock(int x, int y, int z, BlockState state) {
    }

    public record ClientRenderChange(int x, int y, int z, boolean removed, BlockState state) {
    }

    private record LocalHit(ShipBlockData block, Direction face, Vec3 fractional) {
    }

    private record Validation(boolean valid, String messageKey, int remainingThrust, long version, Set<BlockPos> removal) {
        private static Validation failure(String messageKey) {
            return new Validation(false, messageKey, 0, -1L, Set.of());
        }
    }

    private record WeaponAnchorData(WarshipWeaponType type, Direction facing) {
    }
}
