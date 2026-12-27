package com.yichede.yichederrpg.alchemy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record AlchemyActiveEffect(String pillId, long endTick, double multiplier, boolean reviveUsed) {
    public static final MapCodec<AlchemyActiveEffect> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.STRING.fieldOf("pillId").forGetter(AlchemyActiveEffect::pillId),
                    Codec.LONG.fieldOf("endTick").forGetter(AlchemyActiveEffect::endTick),
                    Codec.DOUBLE.fieldOf("multiplier").forGetter(AlchemyActiveEffect::multiplier),
                    Codec.BOOL.optionalFieldOf("reviveUsed", false).forGetter(AlchemyActiveEffect::reviveUsed)
            ).apply(instance, AlchemyActiveEffect::new)
    );

    public boolean isExpired(long gameTime) {
        return endTick <= gameTime;
    }

    public AlchemyActiveEffect withReviveUsed() {
        return new AlchemyActiveEffect(pillId, endTick, multiplier, true);
    }
}
