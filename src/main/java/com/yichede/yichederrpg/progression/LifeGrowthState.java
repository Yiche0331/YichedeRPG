package com.yichede.yichederrpg.progression;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** New-world progression. No inference from or migration of legacy class data. */
public final class LifeGrowthState {
    public static final MapCodec<LifeGrowthState> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.intRange(0, LifeRank.values().length - 1).optionalFieldOf("rank", 0).forGetter(s -> s.rank.ordinal()),
            Codec.LONG.optionalFieldOf("reserveXp", 0L).forGetter(s -> s.reserve)
    ).apply(instance, LifeGrowthState::new));
    private LifeRank rank;
    private long reserve;
    public LifeGrowthState() { this(0, 0); }
    public LifeGrowthState(int rank, long reserve) {
        this.rank = LifeRank.byId(rank);
        this.reserve = Math.clamp(reserve, 0L, LifeGrowthRules.reserveLimit(this.rank));
    }
    public LifeRank rank() { return rank; }
    public long reserve() { return reserve; }
    public long addReserve(long amount) {
        long added = Math.min(Math.max(0L, amount), LifeGrowthRules.reserveLimit(rank) - reserve);
        reserve += added;
        return added;
    }
    public boolean ready(int level) { return LifeGrowthRules.ready(rank, level, reserve); }
    /** Called once after authoritative trial/resource checks. Returned overflow belongs to the new rank. */
    public long advance(int expectedRank, int level) {
        if (rank.ordinal() != expectedRank || !ready(level)) return -1;
        long carry = reserve - LifeGrowthRules.xpNeeded(level);
        rank = rank.next();
        reserve = 0;
        return carry;
    }
}
