package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellArea;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class FrostAuraSkill extends PassiveSkill {

    public FrostAuraSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "frost_aura"),
            Component.translatable("skill.yichederrpg.frost_aura"),
            Rarity.RARE,
            10,
            PassiveTriggerType.CONTINUOUS
        );
    }

    @Override
    public int getManaCost(int level) {
        return 8;
    }

    @Override
    public int getCooldown(int level) {
        return 20; // 每秒觸發一次
    }

    @Override
    public Component getDescription(int level) {
        int range = level == 10 ? 15 : (3 + level);
        int amplifier = level == 10 ? 2 : (level / 3);
        return Component.translatable("skill.yichederrpg.frost_aura.desc", range, (amplifier + 1));
    }

    @Override
    public void onPassiveTick(Player player, int level) {
        if (player.level().isClientSide()) return;
        
        int range = level == 10 ? 15 : (3 + level);
        int amplifier = level == 10 ? 2 : (level / 3);
        
        ServerLevel serverLevel = (ServerLevel) player.level();
        
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.FROST_AURA,
                player.position().add(0.0D, 0.1D, 0.0D), range, 1.0F, 0);

        for (LivingEntity entity : SpellArea.livingTargets(serverLevel, player, player.position(), range, range)) {
            RpgDamageBridge.addEffect(entity, new MobEffectInstance(MobEffects.SLOWNESS, 40, amplifier));
        }
    }
}
