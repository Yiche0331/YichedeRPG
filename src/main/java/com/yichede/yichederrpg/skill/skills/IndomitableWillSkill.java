package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.PassiveTriggerContext;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

public class IndomitableWillSkill extends PassiveSkill {

    public IndomitableWillSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "indomitable_will"),
            Component.translatable("skill.yichederrpg.indomitable_will"),
            Rarity.EPIC,
            10,
            PassiveTriggerType.ON_HURT
        );
    }

    @Override
    public int getCooldown(int level) {
        return (600 - level * 30) * 20; // 轉為 tick
    }

    @Override
    public Component getDescription(int level) {
        int cdSeconds = 600 - level * 30;
        if (level == 10) cdSeconds = 180;
        return Component.translatable(level == 10
                ? "skill_desc.yichederrpg.indomitable_will.max"
                : "skill_desc.yichederrpg.indomitable_will", cdSeconds);
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        if (player.level().isClientSide()) return;

        // 保留 1 點血量
        player.setHealth(1.0f);
        
        // 回復效果
        RpgDamageBridge.heal(player, level * 2.0f);
        
        if (level == 10) {
            // 質變：3 秒無敵 (抗性 V = 100% 減傷)
            RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.RESISTANCE, 60, 4));
            RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.REGENERATION, 100, 2));
        } else {
            RpgDamageBridge.addEffect(player, new MobEffectInstance(MobEffects.REGENERATION, 60, 1));
        }

        // 特效
        if (player.level() instanceof ServerLevel serverLevel) {
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.GENERIC_TOTEM_SELF,
                    player.position().add(0.0D, 1.0D, 0.0D), 1.0D);
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 1.0f);
        }
    }
}
