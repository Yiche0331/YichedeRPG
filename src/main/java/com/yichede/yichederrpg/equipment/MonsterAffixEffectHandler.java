package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.monster.IMonsterAPI;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@SuppressWarnings("nullness")

public class MonsterAffixEffectHandler {

    private static final double BASE_CHANCE = 0.08;
    private static final double PER_RARITY_CHANCE = 0.05;

    @SubscribeEvent
    public void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof Mob mob)) {
            return;
        }
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (mob.level().isClientSide()) {
            return;
        }

        var monsterAPIOpt = RPGSystemAPI.getMonsterAPI();
        if (monsterAPIOpt.isEmpty()) {
            return;
        }
        IMonsterAPI monsterAPI = monsterAPIOpt.get();

        if (!monsterAPI.isRPGMonster(mob) || monsterAPI.getRarity(mob).ordinal() < Rarity.RARE.ordinal()) {
            return;
        }
        Rarity rarity = monsterAPI.getRarity(mob);
        double chance = calculateChance(rarity);
        if (mob.getRandom().nextDouble() >= chance) {
            return;
        }

        applyMonsterEffect(player, rarity);
    }

    private double calculateChance(Rarity rarity) {
        return Math.min(0.6, BASE_CHANCE + rarity.ordinal() * PER_RARITY_CHANCE);
    }

    private void applyMonsterEffect(Player player, Rarity rarity) {
        int duration = 40 + rarity.ordinal() * 10;
        RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.POISON, duration, rarity.ordinal()));
        RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.SLOWNESS, duration, rarity.ordinal()));
    }
}
