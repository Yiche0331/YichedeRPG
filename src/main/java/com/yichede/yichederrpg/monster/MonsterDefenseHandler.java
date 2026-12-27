package com.yichede.yichederrpg.monster;

import com.yichede.yichederrpg.attribute.DefenseUtils;
import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.dungeon.DungeonEventHandler;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.skill.skills.WarriorSkillEffectHandler;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

public class MonsterDefenseHandler {
    private static final double RIFT_GUARDIAN_REDUCTION_CAP = 35.0;

    private final MonsterAPIImpl api;

    public MonsterDefenseHandler(MonsterAPIImpl api) {
        this.api = api;
    }

    @SubscribeEvent
    public void onLivingDamage(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof Mob mob)) {
            return;
        }

        if (mob.level().isClientSide()) {
            return;
        }

        boolean managedBoss = com.yichede.yichederrpg.boss.BossEncounterRules.managed(mob);
        if (!managedBoss && !(event.getSource().getEntity() instanceof Player)) {
            return;
        }
        if (managedBoss && event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;

        if (!api.isRPGMonster(mob) && !managedBoss) {
            return;
        }

        double rating = api.getDefenseRating(mob);
        if (PesticideFrenzyHandler.isFrenzied(mob)) {
            rating *= PesticideFrenzyHandler.DEFENSE_MULTIPLIER;
        }
        double maxCap = RPGConfig.INSTANCE.monsterDefenseReductionCap.get();
        double reductionPct = DefenseUtils.calcDiminishingReduction(rating, maxCap);
        if (managedBoss) reductionPct = com.yichede.yichederrpg.boss.BossBalance.reduction(
                mob.getPersistentData().getIntOr("yichederrpg:level", 1));

        // 攻擊者穿透
        Player attacker = com.yichede.yichederrpg.boss.BossEncounterRules.playerOwner(event.getSource().getEntity());
        if (attacker == null && event.getSource().getEntity() instanceof Player directPlayer) attacker = directPlayer;
        if (attacker != null) {
            Player penetrationOwner = attacker;
            boolean isMagic = DefenseUtils.isMagic(event.getSource());
            double pen = com.yichede.yichederrpg.api.RPGSystemAPI.getAttributeAPI()
                    .map(api -> api.getAttribute(penetrationOwner, isMagic ? com.yichede.yichederrpg.attribute.AttributeTypes.MAGIC_PENETRATION : com.yichede.yichederrpg.attribute.AttributeTypes.PHYSICAL_PENETRATION))
                    .orElse(0.0);
            reductionPct = reductionPct * Math.max(0.0, 1.0 - pen / 100.0);
        }

        if (!managedBoss && mob.getPersistentData().getBooleanOr(DungeonEventHandler.RIFT_GUARDIAN_TAG, false)) {
            double guardianReduction = mob.getPersistentData().getDoubleOr(DungeonEventHandler.RIFT_GUARDIAN_REDUCTION_TAG, 0.0D);
            reductionPct = Math.min(RIFT_GUARDIAN_REDUCTION_CAP, reductionPct + guardianReduction);
        }
        reductionPct = Math.max(0.0D, reductionPct - WarriorSkillEffectHandler.getArmorBreakReduction(mob));

        float baseDamage = event.getNewDamage();
        float multiplier = (float) Math.max(0.0, 1.0 - reductionPct / 100.0);
        float adjusted = Math.max(0.0f, baseDamage * multiplier);
        event.setNewDamage(adjusted);

        if (YiCheDeRPG.LOGGER.isTraceEnabled()) {
            YiCheDeRPG.LOGGER.trace("怪物 {} Lv.{} 防禦 {} 減傷 {} -> {}",
                    mob.getType().getDescriptionId(),
                    api.getMonsterLevel(mob),
                    String.format("%.1f", rating),
                    baseDamage,
                    adjusted);
        }
    }
}
