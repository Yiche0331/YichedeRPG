package com.yichede.yichederrpg.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.monster.PesticideFrenzyHandler;
import java.util.function.BiConsumer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class PesticideFrenzyRenderHandler {
    public static final ContextKey<Float> VISUAL_SCALE = new ContextKey<>(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "pesticide_frenzy_visual_scale"));

    private PesticideFrenzyRenderHandler() {
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Pre<?, ?, ?> event) {
        applyVisualScale(event.getPoseStack(), event.getRenderState());
    }

    public static void applyVisualScale(PoseStack poseStack, LivingEntity entity) {
        float scale = visualScale(entity);
        if (scale != 1.0F) {
            poseStack.scale(scale, scale, scale);
        }
    }

    public static float visualScale(LivingEntity entity) {
        return PesticideFrenzyHandler.hasVisualFrenzy(entity)
                ? (float) PesticideFrenzyHandler.VISUAL_SCALE_MULTIPLIER
                : 1.0F;
    }

    public static void applyVisualScale(PoseStack poseStack, LivingEntityRenderState state) {
        float scale = state.getRenderDataOrDefault(VISUAL_SCALE, 1.0F);
        if (scale != 1.0F) {
            poseStack.scale(scale, scale, scale);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
    public static final class ModBusEvents {
        private ModBusEvents() {
        }

        @SubscribeEvent
        public static void registerRenderStateModifiers(RegisterRenderStateModifiersEvent event) {
            BiConsumer<LivingEntity, LivingEntityRenderState> modifier = (entity, state) ->
                    state.setRenderData(VISUAL_SCALE, visualScale(entity));
            event.registerEntityModifier((Class) LivingEntityRenderer.class, modifier);
        }
    }
}
