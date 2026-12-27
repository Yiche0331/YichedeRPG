package com.yichede.yichederrpg.monster.abilities;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.monster.SpecialAbility;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public class RegenerationAbility extends SpecialAbility {

    private static final int RADIUS = 5;
    private static final float HEAL_PERCENT = 0.05f; // 治療5%最大生命

    public RegenerationAbility() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "regeneration"),
            Component.translatable("monster_ability.yichederrpg.regeneration"),
            Rarity.RARE,
            100 // 每5秒觸發一次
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

        // 找到周圍的怪物（包括自己）
        AABB area = new AABB(entity.blockPosition()).inflate(RADIUS);
        serverLevel.getEntitiesOfClass(Mob.class, area).forEach(mob -> {
            // 只治療RPG怪物
            if (mob.getPersistentData().contains("yichederrpg:rarity")) {
                float healAmount = mob.getMaxHealth() * HEAL_PERCENT;
                RpgDamageBridge.heal(mob, healAmount);

                // 治療粒子效果
                serverLevel.sendParticles(ParticleTypes.HEART,
                    mob.getX(), mob.getY() + 1, mob.getZ(),
                    3, 0.3, 0.3, 0.3, 0.1);
            }
        });

        // 額外的治療粒子環繞怪物
        for (int i = 0; i < 8; i++) {
            double angle = (2 * Math.PI * i) / 8;
            double x = entity.getX() + Math.cos(angle) * 1.5;
            double z = entity.getZ() + Math.sin(angle) * 1.5;
            serverLevel.sendParticles(ParticleTypes.COMPOSTER,
                x, entity.getY() + 1, z,
                1, 0, 0, 0, 0);
        }
    }
}





