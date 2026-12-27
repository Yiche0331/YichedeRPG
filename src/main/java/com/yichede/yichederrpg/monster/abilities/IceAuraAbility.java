package com.yichede.yichederrpg.monster.abilities;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.monster.SpecialAbility;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public class IceAuraAbility extends SpecialAbility {

    private static final int RADIUS = 4;
    private static final int DAMAGE = 1;
    private static final int SLOW_DURATION = 80; // 4秒

    public IceAuraAbility() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "ice_aura"),
            Component.translatable("monster_ability.yichederrpg.ice_aura"),
            Rarity.RARE,
            25 // 每1.25秒觸發一次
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
            RpgDamageBridge.hurt(player, RpgDamageBridge.freeze(player, entity), DAMAGE);

            // 添加緩速效果
            RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.SLOWNESS, SLOW_DURATION, 1)); // 4秒緩速II

            // 粒子效果
            serverLevel.sendParticles(ParticleTypes.SNOWFLAKE,
                player.getX(), player.getY() + 1, player.getZ(),
                15, 0.5, 0.5, 0.5, 0.02);
        });

        // 怪物周圍的雪花粒子
        serverLevel.sendParticles(ParticleTypes.SNOWFLAKE,
            entity.getX(), entity.getY() + 1, entity.getZ(),
            8, 1.5, 1.5, 1.5, 0.01);
    }
}





