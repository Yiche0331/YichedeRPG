package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.PassiveTriggerContext;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellDamage;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class ThornsSkill extends PassiveSkill {

    public ThornsSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "thorns"),
            Component.translatable("skill.yichederrpg.thorns"),
            Rarity.COMMON,
            10,
            PassiveTriggerType.ON_HURT
        );
    }

    @Override
    public int getStaminaCost(int level) {
        return 8;
    }

    @Override
    public Component getDescription(int level) {
        float percent = 20.0f + (level * 5.0f); 
        return Component.translatable("skill.yichederrpg.thorns.desc", String.format("%.1f", percent));
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        var attacker = context.target();
        if (attacker == null || attacker == player) return;

        float damageReceived = context.damage();
        if (damageReceived <= 0) return;

        float reflectDamage = damageReceived * (0.20f + (level * 0.05f));
        if (reflectDamage > 0) {
            SpellDamage.thorns(player, attacker, reflectDamage);
            if (player.level() instanceof ServerLevel serverLevel) {
                Vec3 origin = center(player);
                SkillVisualEffects.play(serverLevel, SkillVisualEffects.THORNS_REFLECT, origin, center(attacker),
                        0.85D, 0.75F + level * 0.06F, 0);
            }
        }
    }

    private static Vec3 center(net.minecraft.world.entity.LivingEntity entity) {
        return entity.position().add(0.0D, entity.getBbHeight() * 0.55D, 0.0D);
    }
}
