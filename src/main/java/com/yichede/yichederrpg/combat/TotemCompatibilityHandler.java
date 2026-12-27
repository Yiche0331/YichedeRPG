package com.yichede.yichederrpg.combat;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.DeathProtection;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public class TotemCompatibilityHandler {

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void preserveVanillaTotemOnLethalDamage(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player)) {
            return;
        }
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (event.getNewDamage() < player.getHealth()) {
            return;
        }

        ItemStack usedTotem = consumeTotem(player, event);
        if (usedTotem.isEmpty()) {
            return;
        }

        event.setNewDamage(0.0F);
        player.awardStat(Stats.ITEM_USED.get(usedTotem.getItem()), 1);
        CriteriaTriggers.USED_TOTEM.trigger(player, usedTotem);
        player.gameEvent(GameEvent.ITEM_INTERACT_FINISH);
        player.setHealth(1.0F);
        DeathProtection deathProtection = usedTotem.get(DataComponents.DEATH_PROTECTION);
        if (deathProtection != null) {
            deathProtection.applyEffects(usedTotem, player);
        }
        player.level().broadcastEntityEvent(player, (byte) 35);
    }

    private static ItemStack consumeTotem(net.minecraft.server.level.ServerPlayer player, LivingDamageEvent.Pre event) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.has(DataComponents.DEATH_PROTECTION)
                    && CommonHooks.onLivingUseTotem(player, event.getSource(), stack, hand)) {
                ItemStack copy = stack.copy();
                stack.shrink(1);
                return copy;
            }
        }
        return ItemStack.EMPTY;
    }
}
