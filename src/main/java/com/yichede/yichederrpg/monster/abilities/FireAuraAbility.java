package com.yichede.yichederrpg.monster.abilities;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.monster.SpecialAbility;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public class FireAuraAbility extends SpecialAbility {

    private static final int RADIUS = 3;
    private static final int DAMAGE = 2;
    private static final int FIRE_DURATION = 100; // 5秒

    public FireAuraAbility() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "fire_aura"),
            Component.translatable("monster_ability.yichederrpg.fire_aura"),
            Rarity.RARE,
            20 // 每秒觸發一次
        );
    }

    @Override
    public void execute(LivingEntity monster, Player target) {
        tick(monster);
    }

    @Override
    public void tick(LivingEntity entity) {
        if (entity.level().isClientSide()) return;

        ServerLevel serverLevel = (ServerLevel) entity.level();

        // 找到周圍的玩家
        AABB area = new AABB(entity.blockPosition()).inflate(RADIUS);
        serverLevel.getEntitiesOfClass(Player.class, area).forEach(player -> {
            // 造成傷害
            RpgDamageBridge.hurt(player, RpgDamageBridge.onFire(player, entity), DAMAGE);

            // 點燃玩家
            RpgDamageBridge.setRemainingFireTicks(player, FIRE_DURATION);

            // 添加虛弱效果
            RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.WEAKNESS, 60, 0)); // 3秒虛弱

            // 粒子效果
            serverLevel.sendParticles(ParticleTypes.FLAME,
                player.getX(), player.getY() + 1, player.getZ(),
                10, 0.3, 0.3, 0.3, 0.02);
        });

        // 怪物周圍的火焰粒子
        serverLevel.sendParticles(ParticleTypes.FLAME,
            entity.getX(), entity.getY() + 1, entity.getZ(),
            5, 1.0, 1.0, 1.0, 0.01);
    }
}





