package com.yichede.yichederrpg.alchemy;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public class AlchemyStatusMobEffect extends MobEffect {
    public AlchemyStatusMobEffect(int color) {
        super(MobEffectCategory.BENEFICIAL, color);
    }
}
