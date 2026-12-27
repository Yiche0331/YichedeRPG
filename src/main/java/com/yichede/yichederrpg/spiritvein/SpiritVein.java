package com.yichede.yichederrpg.spiritvein;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

import java.util.Optional;

public class SpiritVein {
    private static final long TICKS_PER_MINUTE = 1_200L;
    private static final int MAX_STABILITY = 100;
    private static final int MIN_STABILITY = 20;
    private static final long STABILITY_REGEN_TICKS = 6_000L;

    private final String id;
    private final String dimension;
    private final BlockPos center;
    private final SpiritVeinTier tier;
    private final long createdGameTime;
    private BlockPos nodePos;
    private int aura;
    private long lastRegenGameTime;
    private long lastPhenomenonGameTime;
    private int stability;
    private long lastStabilityRegenGameTime;

    public SpiritVein(String id, String dimension, BlockPos center, SpiritVeinTier tier, int aura, long createdGameTime,
            long lastRegenGameTime, long lastPhenomenonGameTime, int stability, long lastStabilityRegenGameTime,
            BlockPos nodePos) {
        this.id = id;
        this.dimension = dimension;
        this.center = center.immutable();
        this.tier = tier;
        this.aura = Math.max(0, Math.min(aura, tier.maxAura()));
        this.createdGameTime = createdGameTime;
        this.nodePos = nodePos == null ? null : nodePos.immutable();
        this.lastRegenGameTime = lastRegenGameTime;
        this.lastPhenomenonGameTime = lastPhenomenonGameTime;
        this.stability = Math.max(MIN_STABILITY, Math.min(MAX_STABILITY, stability));
        this.lastStabilityRegenGameTime = lastStabilityRegenGameTime;
    }

    public static SpiritVein create(String id, String dimension, BlockPos center, SpiritVeinTier tier, long gameTime) {
        return new SpiritVein(id, dimension, center, tier, tier.maxAura(), gameTime, gameTime, 0L, MAX_STABILITY, gameTime, null);
    }

    public static SpiritVein load(CompoundTag tag) {
        String id = tag.getStringOr("id", "");
        String dimension = tag.getStringOr("dimension", "");
        BlockPos center = new BlockPos(tag.getIntOr("x", 0), tag.getIntOr("y", 0), tag.getIntOr("z", 0));
        SpiritVeinTier tier = SpiritVeinTier.byId(tag.getStringOr("tier", ""));
        int aura = tag.contains("aura") ? tag.getIntOr("aura", tier.maxAura()) : tier.maxAura();
        long createdGameTime = tag.getLongOr("createdGameTime", 0L);
        long lastRegenGameTime = tag.contains("lastRegenGameTime") ? tag.getLongOr("lastRegenGameTime", createdGameTime) : createdGameTime;
        long lastPhenomenonGameTime = tag.contains("lastPhenomenonGameTime") ? tag.getLongOr("lastPhenomenonGameTime", 0L) : 0L;
        int stability = tag.contains("stability") ? tag.getIntOr("stability", MAX_STABILITY) : MAX_STABILITY;
        long lastStabilityRegenGameTime = tag.contains("lastStabilityRegenGameTime")
                ? tag.getLongOr("lastStabilityRegenGameTime", createdGameTime)
                : createdGameTime;
        BlockPos nodePos = tag.contains("nodeX") && tag.contains("nodeY") && tag.contains("nodeZ")
                ? new BlockPos(tag.getIntOr("nodeX", 0), tag.getIntOr("nodeY", 0), tag.getIntOr("nodeZ", 0))
                : null;
        return new SpiritVein(id, dimension, center, tier, aura, createdGameTime, lastRegenGameTime,
                lastPhenomenonGameTime, stability, lastStabilityRegenGameTime, nodePos);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putString("dimension", dimension);
        tag.putInt("x", center.getX());
        tag.putInt("y", center.getY());
        tag.putInt("z", center.getZ());
        if (nodePos != null) {
            tag.putInt("nodeX", nodePos.getX());
            tag.putInt("nodeY", nodePos.getY());
            tag.putInt("nodeZ", nodePos.getZ());
        }
        tag.putString("tier", tier.id());
        tag.putInt("aura", aura);
        tag.putLong("createdGameTime", createdGameTime);
        tag.putLong("lastRegenGameTime", lastRegenGameTime);
        tag.putLong("lastPhenomenonGameTime", lastPhenomenonGameTime);
        tag.putInt("stability", stability);
        tag.putLong("lastStabilityRegenGameTime", lastStabilityRegenGameTime);
        return tag;
    }

    public boolean recoverTo(long gameTime) {
        return recoverTo(gameTime, 1.0D);
    }

    public boolean recoverTo(ServerLevel level) {
        long gameTime = level.getGameTime();
        boolean stabilityChanged = recoverStabilityTo(gameTime);
        boolean auraChanged = recoverTo(gameTime, SpiritVeinDynamics.regenMultiplier(level, this));
        return stabilityChanged || auraChanged;
    }

    private boolean recoverTo(long gameTime, double regenMultiplier) {
        if (gameTime <= lastRegenGameTime) {
            return false;
        }
        if (aura >= tier.maxAura()) {
            lastRegenGameTime = gameTime;
            return false;
        }

        long elapsed = gameTime - lastRegenGameTime;
        double effectiveRegen = Math.max(1.0D, tier.regenPerMinute() * Math.max(0.1D, regenMultiplier));
        long recovered = (long) Math.floor(elapsed * effectiveRegen / TICKS_PER_MINUTE);
        if (recovered <= 0L) {
            return false;
        }

        int before = aura;
        aura = (int) Math.min(tier.maxAura(), aura + recovered);
        long consumedTicks = (long) Math.floor(recovered * TICKS_PER_MINUTE / effectiveRegen);
        lastRegenGameTime = Math.min(gameTime, lastRegenGameTime + Math.max(1L, consumedTicks));
        if (aura >= tier.maxAura()) {
            lastRegenGameTime = gameTime;
        }
        return aura != before;
    }

    private boolean recoverStabilityTo(long gameTime) {
        if (gameTime <= lastStabilityRegenGameTime) {
            return false;
        }
        if (stability >= MAX_STABILITY) {
            lastStabilityRegenGameTime = gameTime;
            return false;
        }

        long recovered = (gameTime - lastStabilityRegenGameTime) / STABILITY_REGEN_TICKS;
        if (recovered <= 0L) {
            return false;
        }

        int before = stability;
        stability = Math.min(MAX_STABILITY, stability + (int) recovered);
        lastStabilityRegenGameTime += recovered * STABILITY_REGEN_TICKS;
        if (stability >= MAX_STABILITY) {
            lastStabilityRegenGameTime = gameTime;
        }
        return stability != before;
    }

    public int extractAura(int amount, long gameTime) {
        if (amount <= 0) {
            return 0;
        }
        recoverTo(gameTime);
        int extracted = Math.min(aura, amount);
        if (extracted > 0) {
            aura -= extracted;
            lastRegenGameTime = gameTime;
            applyExtractionStress(extracted, gameTime);
        }
        return extracted;
    }

    public int extractAura(int amount, ServerLevel level) {
        if (amount <= 0) {
            return 0;
        }
        recoverTo(level);
        int extracted = Math.min(aura, amount);
        if (extracted > 0) {
            aura -= extracted;
            lastRegenGameTime = level.getGameTime();
            applyExtractionStress(extracted, level.getGameTime());
        }
        return extracted;
    }

    private void applyExtractionStress(int extracted, long gameTime) {
        double ratio = auraRatio();
        int loss = 0;
        if (ratio < 0.20D) {
            loss = 3;
        } else if (ratio < 0.45D) {
            loss = 2;
        } else if (ratio < 0.70D && extracted >= tier.regenPerMinute()) {
            loss = 1;
        }

        if (loss > 0) {
            stability = Math.max(MIN_STABILITY, stability - loss);
            lastStabilityRegenGameTime = gameTime;
        }
    }

    public boolean stabilize(int amount, long gameTime) {
        if (amount <= 0 || stability >= MAX_STABILITY) {
            return false;
        }
        int before = stability;
        stability = Math.min(MAX_STABILITY, stability + amount);
        lastStabilityRegenGameTime = gameTime;
        return stability != before;
    }

    public String id() {
        return id;
    }

    public String dimension() {
        return dimension;
    }

    public BlockPos center() {
        return center;
    }

    public Optional<BlockPos> nodePos() {
        return Optional.ofNullable(nodePos);
    }

    public boolean setNodePos(BlockPos pos) {
        BlockPos next = pos == null ? null : pos.immutable();
        if (nodePos == null ? next == null : nodePos.equals(next)) {
            return false;
        }
        nodePos = next;
        return true;
    }

    public boolean clearNodePos() {
        return setNodePos(null);
    }

    public SpiritVeinTier tier() {
        return tier;
    }

    public int aura() {
        return aura;
    }

    public int stability() {
        return stability;
    }

    public double auraRatio() {
        return tier.maxAura() <= 0 ? 0.0D : (double) aura / tier.maxAura();
    }

    public SpiritVeinState state() {
        return SpiritVeinState.fromRatio(auraRatio());
    }

    public boolean isFull() {
        return aura >= tier.maxAura();
    }

    public long lastPhenomenonGameTime() {
        return lastPhenomenonGameTime;
    }

    public void markPhenomenon(long gameTime) {
        lastPhenomenonGameTime = gameTime;
    }

    public double distanceToSqr(BlockPos pos) {
        return center.distSqr(pos);
    }

    public double horizontalDistanceToSqr(BlockPos pos) {
        double dx = center.getX() - pos.getX();
        double dz = center.getZ() - pos.getZ();
        return dx * dx + dz * dz;
    }
}
