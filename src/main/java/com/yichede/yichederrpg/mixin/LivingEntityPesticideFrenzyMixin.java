package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.monster.PesticideFrenzyVisualState;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LivingEntity.class)
public abstract class LivingEntityPesticideFrenzyMixin implements PesticideFrenzyVisualState {
    @Override
    public boolean yichederrpg$isPesticideFrenzied() {
        return RpgPlayerBridge.pesticideFrenzied((LivingEntity) (Object) this);
    }

    @Override
    public void yichederrpg$setPesticideFrenzied(boolean frenzied) {
        RpgPlayerBridge.setPesticideFrenzied((LivingEntity) (Object) this, frenzied);
    }
}
