package com.yichede.yichederrpg.client;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.TeamColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Optional;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public class PoisonVisualHandler {

    private static final String POISON_TEAM = "rpg_poisoned";
    private static PlayerTeam poisonTeam;
    
    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) return;
        if (!entity.level().isClientSide()) return;
        
        // Comment removed: encoding was corrupted.
        if (entity.hasEffect(MobEffects.POISON)) {
            // Comment removed: encoding was corrupted.
            ensurePoisonTeam(entity);
            
            // Comment removed: encoding was corrupted.
            if (entity.getTeam() != poisonTeam) {
                entity.level().getScoreboard().addPlayerToTeam(entity.getScoreboardName(), poisonTeam);
            }
            
            // Comment removed: encoding was corrupted.
            if (!entity.isCurrentlyGlowing()) {
                entity.setGlowingTag(true);
            }
        } else {
            // Comment removed: encoding was corrupted.
            if (entity.getTeam() == poisonTeam && poisonTeam != null) {
                entity.level().getScoreboard().removePlayerFromTeam(entity.getScoreboardName(), poisonTeam);
            }
            // Comment removed: encoding was corrupted.
            if (entity.isCurrentlyGlowing() && entity.getTeam() == poisonTeam) {
                entity.setGlowingTag(false);
            }
        }
    }
    
    @SubscribeEvent
    public static void onEntityTickPost(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) return;
        if (!entity.level().isClientSide()) return;
        
        // Comment removed: encoding was corrupted.
        if (!entity.hasEffect(MobEffects.POISON)) return;
        
        // Comment removed: encoding was corrupted.
        if (entity.tickCount % 5 != 0) return;
        
        // Comment removed: encoding was corrupted.
        var random = entity.level().getRandom();
        double x = entity.getX() + (random.nextDouble() - 0.5) * entity.getBbWidth();
        double y = entity.getY() + random.nextDouble() * entity.getBbHeight();
        double z = entity.getZ() + (random.nextDouble() - 0.5) * entity.getBbWidth();
        
        // Comment removed: encoding was corrupted.
        entity.level().addParticle(
            ParticleTypes.ITEM_SLIME,
            x, y, z,
            0.0, 0.05, 0.0
        );
    }
    
    private static void ensurePoisonTeam(LivingEntity entity) {
        if (poisonTeam != null) return;
        
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        
        Scoreboard scoreboard = entity.level().getScoreboard();
        poisonTeam = scoreboard.getPlayerTeam(POISON_TEAM);
        
        if (poisonTeam == null) {
            poisonTeam = scoreboard.addPlayerTeam(POISON_TEAM);
            poisonTeam.setColor(Optional.of(TeamColor.GREEN));
            if (YiCheDeRPG.LOGGER.isDebugEnabled()) {
                YiCheDeRPG.LOGGER.debug("[Poison Visual] scoreboard team unavailable");
            }
        }
    }
}
