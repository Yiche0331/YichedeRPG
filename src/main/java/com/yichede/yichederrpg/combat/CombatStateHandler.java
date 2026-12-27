package com.yichede.yichederrpg.combat;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.network.packet.WeaponAttackVisualPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class CombatStateHandler {
    private CombatStateHandler() {
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            WeaponAttackVisualPacket.refreshActive(player);
        }
    }

    @SubscribeEvent
    public static void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (event.getHealthDamage() <= 0.0F) {
            return;
        }
        Entity source = event.getSource().getEntity();
        if (source instanceof ServerPlayer player) {
            WeaponAttackVisualPacket.refreshActive(player);
        }
    }
}
