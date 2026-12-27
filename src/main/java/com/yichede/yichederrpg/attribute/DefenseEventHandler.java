package com.yichede.yichederrpg.attribute;

import com.yichede.yichederrpg.dungeon.RiftGuardianCombatRules;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageTypes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import java.util.Objects;

public class DefenseEventHandler {
    
    private final AttributeAPIImpl api;
    
    public DefenseEventHandler(AttributeAPIImpl api) {
        this.api = api;
    }
    
    @SubscribeEvent
    public void onLivingDamage(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        
        // Bypassing vanilla armor must not bypass RPG magic defense; true bypass damage still does.
        boolean riftGuardianDamage = RiftGuardianCombatRules.isRiftGuardianDamageSource(event.getSource());
        boolean isMagic = DefenseUtils.isMagic(event.getSource())
                || (riftGuardianDamage && RiftGuardianCombatRules.usesMagicReduction(event.getSource()));
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || (event.getSource().is(DamageTypeTags.BYPASSES_ARMOR) && !riftGuardianDamage && !isMagic)) {
            return;
        }
        
        float original = event.getNewDamage(); // Respect shields/other handlers that already reduced damage to zero.
        if (original <= 0) {
            return;
        }
        
        String attrId = isMagic ? AttributeTypes.MAGIC_REDUCTION : AttributeTypes.PHYSICAL_REDUCTION;
        
        double reductionPct = api.getAttribute(player, attrId);
        // 穿透：若攻擊者是玩家，套用其穿透以降低減傷
        if (event.getSource().getEntity() instanceof Player attacker) {
            double pen = api.getAttribute(attacker, isMagic ? AttributeTypes.MAGIC_PENETRATION : AttributeTypes.PHYSICAL_PENETRATION);
            reductionPct = reductionPct * Math.max(0.0, 1.0 - pen / 100.0);
        }
        double clamped = Math.min(90.0, Math.max(0.0, reductionPct));
        double factor = 1.0 - (clamped / 100.0);
        
        float newDamage = (float) (original * factor);
        event.setNewDamage(newDamage);
    }
}

