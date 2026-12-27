package com.yichede.yichederrpg.attribute;

import com.yichede.yichederrpg.platform.RpgDamageBridge;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@SuppressWarnings({"null", "nullness", "deprecation"})
public class ThornsEventHandler {

    private final AttributeAPIImpl api;

    public ThornsEventHandler(AttributeAPIImpl api) {
        this.api = api;
    }

    @SubscribeEvent
    public void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (player.level().isClientSide()) {
            return;
        }

        double thornsPct = api.getAttribute(player, AttributeTypes.THORNS);
        if (thornsPct <= 0) {
            return;
        }

        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof LivingEntity attacker)) {
            return;
        }
        if (attacker == player) {
            return;
        }

        float taken = event.getHealthDamage();
        if (taken <= 0) {
            return;
        }

        double dmg = taken * (thornsPct / 100.0);
        if (dmg <= 0) {
            return;
        }

        // 以物理傷害來源回饋，讓物理吸血、物理減傷等邏輯可套用
        RpgDamageBridge.hurt(attacker, RpgDamageBridge.mobAttack(player), (float) dmg);
    }
}

