package com.yichede.yichederrpg.monster;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.monster.MonsterAPIImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

public class MonsterDamageTracker {

    public static final String LAST_PLAYER_HIT_TAG = "yichederrpg:last_player_hit";

    private final MonsterAPIImpl api;

    public MonsterDamageTracker(MonsterAPIImpl api) {
        this.api = api;
    }

    @SubscribeEvent
    public void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) {
            return;
        }

        if (!(entity instanceof net.minecraft.world.entity.Mob mob)) {
            return;
        }

        if (mob.level().isClientSide()) {
            return;
        }

        if (!api.isRPGMonster(mob)) {
            return;
        }

        if (!isPlayerOrPet(event.getSource())) {
            return;
        }

        float damage = event.getHealthDamage();
        if (damage <= 0) {
            return;
        }

        double current = mob.getPersistentData().getDoubleOr(MonsterAPIImpl.PLAYER_DAMAGE_TAG, 0.0D);
        mob.getPersistentData().putDouble(MonsterAPIImpl.PLAYER_DAMAGE_TAG, current + damage);
        mob.getPersistentData().putLong(LAST_PLAYER_HIT_TAG, mob.level().getGameTime());

        if (YiCheDeRPG.LOGGER.isTraceEnabled()) {
            YiCheDeRPG.LOGGER.trace("追蹤 {} Lv.{} 玩家傷害 {} (累積 {})",
                    mob.getType().getDescriptionId(),
                    api.getMonsterLevel(mob),
                    damage,
                    current + damage);
        }
    }

    private boolean isPlayerOrPet(DamageSource source) {
        Player player = extractPlayer(source.getEntity());
        if (player != null) {
            return true;
        }
        player = extractPlayer(source.getDirectEntity());
        return player != null;
    }

    private Player extractPlayer(Entity entity) {
        if (entity instanceof Player player) {
            return player;
        }
        if (entity instanceof OwnableEntity ownable && ownable.getOwner() instanceof Player owner) {
            return owner;
        }
        if (entity instanceof Projectile projectile) {
            return extractPlayer(projectile.getOwner());
        }
        return null;
    }
}
