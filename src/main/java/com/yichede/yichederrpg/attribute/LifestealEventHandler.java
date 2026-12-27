package com.yichede.yichederrpg.attribute;

import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@SuppressWarnings({"null", "nullness"})
public class LifestealEventHandler {

    private final AttributeAPIImpl api;

    public LifestealEventHandler(AttributeAPIImpl api) {
        this.api = api;
    }

    @SubscribeEvent
    public void onLivingDamagePost(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof Player player)) {
            return;
        }
        if (player.level().isClientSide()) {
            return;
        }
        float dealt = event.getHealthDamage();
        if (dealt <= 0) {
            return;
        }

        boolean isMagic = source.is(net.minecraft.world.damagesource.DamageTypes.MAGIC);
        double globalLs = api.getAttribute(player, AttributeTypes.GLOBAL_LIFESTEAL);
        double lifestealPct = isMagic
                ? api.getAttribute(player, AttributeTypes.MAGIC_LIFESTEAL) + globalLs
                : api.getAttribute(player, AttributeTypes.PHYSICAL_LIFESTEAL) + globalLs;

        // 物理吸血：排除穿透、魔法；魔法吸血：要求魔法標籤
        if (isMagic) {
            if (lifestealPct <= 0) return;
        } else {
            if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR)) return;
            if (lifestealPct <= 0) return;
        }

        double healAmount = dealt * (lifestealPct / 100.0);
        RpgDamageBridge.heal(player, healAmount);

        // 標記屬性容器為乾淨，避免額外同步
        RpgPlayerBridge.attributes(player).markClean();
    }
}

