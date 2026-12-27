package com.yichede.yichederrpg.alchemy;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public class AlchemyEventHandler {
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        AlchemyEffectManager.tickPlayer(event.getEntity());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (AlchemyEffectManager.blocksEnvironmentalFire(player, event.getSource())) {
            event.setNewDamage(0.0F);
            RpgDamageBridge.clearFire(player);
            return;
        }
        AlchemyEffectManager.preventLethalDamage(player, event);
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        if (event.isWasDeath()) {
            AlchemyEffectManager.copyCooldownsOnDeath(event.getOriginal(), event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        AlchemyEffectManager.clearPlayerState(event.getEntity());
    }
}
