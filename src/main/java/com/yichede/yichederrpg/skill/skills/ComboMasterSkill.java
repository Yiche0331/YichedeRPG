package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.PassiveTriggerContext;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.UUID;

public class ComboMasterSkill extends PassiveSkill {

    private static final Map<UUID, ComboData> comboMap = new WeakHashMap<>();

    public ComboMasterSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "combo_master"),
            Component.translatable("skill.yichederrpg.combo_master"),
            Rarity.UNCOMMON,
            10,
            PassiveTriggerType.ON_ATTACK
        );
    }

    @Override
    public Component getDescription(int level) {
        int speedPerLayer = level == 10 ? 12 : (level + 2);
        int maxLayers = level == 10 ? 15 : 10;
        return Component.translatable("skill.yichederrpg.combo_master.desc", speedPerLayer, maxLayers);
    }

    @Override
    public void onPassiveTrigger(Player player, int level, PassiveTriggerContext context) {
        if (player.level().isClientSide()) return;
        
        ComboData data = comboMap.computeIfAbsent(player.getUUID(), k -> new ComboData());
        long now = player.level().getGameTime();
        
        if (now - data.lastAttackTime > 100) { 
            data.layers = 0;
        }
        
        int maxLayers = level == 10 ? 15 : 10;
        boolean gainedLayer = false;
        if (data.layers < maxLayers) {
            data.layers++;
            gainedLayer = true;
        }
        
        data.lastAttackTime = now;

        if (gainedLayer && player.level() instanceof ServerLevel serverLevel) {
            LivingEntity target = context.target();
            Vec3 origin = center(player);
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.COMBO_MASTER_STACK, origin,
                    target == null ? origin : center(target), 0.75D, 0.7F + level * 0.05F, 0);
        }
    }
    
    public int getLayers(Player player) {
        ComboData data = comboMap.get(player.getUUID());
        if (data == null) return 0;
        if (player.level().getGameTime() - data.lastAttackTime > 100) return 0;
        return data.layers;
    }
    
    public float getAttackSpeedBonus(Player player, int level) {
        int layers = getLayers(player);
        int speedPerLayer = level == 10 ? 12 : (level + 2);
        return (layers * speedPerLayer) / 100f;
    }

    private static class ComboData {
        int layers = 0;
        long lastAttackTime = 0;
    }

    private static Vec3 center(LivingEntity entity) {
        return entity.position().add(0.0D, entity.getBbHeight() * 0.55D, 0.0D);
    }
}
