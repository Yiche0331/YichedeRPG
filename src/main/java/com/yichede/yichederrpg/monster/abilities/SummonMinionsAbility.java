package com.yichede.yichederrpg.monster.abilities;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.monster.SpecialAbility;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.monster.zombie.Zombie;

public class SummonMinionsAbility extends SpecialAbility {

    private static final int MAX_MINIONS = 3;
    private static final int SPAWN_DISTANCE = 3;

    public SummonMinionsAbility() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "summon_minions"),
            Component.translatable("monster_ability.yichederrpg.summon_minions"),
            Rarity.EPIC,
            300 // 每15秒觸發一次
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

        // 計算當前的小怪數量
        int currentMinions = (int) serverLevel.getEntitiesOfClass(Mob.class,
            new net.minecraft.world.phys.AABB(entity.blockPosition()).inflate(20))
            .stream()
            .filter(mob -> mob.getPersistentData().getStringOr("summoned_by", "")
                .equals(entity.getStringUUID()))
            .count();

        // 如果小怪數量不足，召喚新的
        if (currentMinions < MAX_MINIONS) {
            for (int i = currentMinions; i < MAX_MINIONS; i++) {
                summonMinion(serverLevel, entity);
            }
        }
    }

    private void summonMinion(ServerLevel serverLevel, LivingEntity summoner) {
        // 隨機位置
        double angle = Math.random() * 2 * Math.PI;
        double distance = SPAWN_DISTANCE + Math.random() * 2;
        double x = summoner.getX() + Math.cos(angle) * distance;
        double z = summoner.getZ() + Math.sin(angle) * distance;
        double y = summoner.getY();

        // 創建殭屍小怪
        Zombie minion = new Zombie(EntityTypes.ZOMBIE, serverLevel);
        minion.snapTo(x, y, z);

        // 設置為召喚物
        minion.getPersistentData().putString("summoned_by", summoner.getStringUUID());
        minion.getPersistentData().putInt("yichederrpg:level", 1);

        // 添加到世界
        serverLevel.addFreshEntity(minion);

        // 音效和粒子效果
        serverLevel.playSound(null, x, y, z, SoundEvents.EVOKER_CAST_SPELL,
            SoundSource.HOSTILE, 1.0f, 0.8f);

        serverLevel.sendParticles(ParticleTypes.PORTAL,
            x, y + 1, z, 20, 0.5, 0.5, 0.5, 0.1);

        YiCheDeRPG.LOGGER.debug("怪物 {} 召喚了小怪在 ({}, {}, {})",
            summoner.getType().getDescriptionId(), x, y, z);
    }
}





