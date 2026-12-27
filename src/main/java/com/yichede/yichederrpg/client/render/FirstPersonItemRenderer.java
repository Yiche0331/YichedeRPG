package com.yichede.yichederrpg.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/** Equipment-slot items can differ from the stack already extracted for the vanilla hand. */
public final class FirstPersonItemRenderer {
    private FirstPersonItemRenderer() {
    }

    public static void submit(Minecraft mc, RenderHandEvent event, ItemStack item, HumanoidArm arm) {
        ItemDisplayContext display = arm == HumanoidArm.RIGHT
                ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        ItemStackRenderState state = new ItemStackRenderState();
        mc.getItemModelResolver().updateForLiving(state, item, display, mc.player);
        state.submit(event.getPoseStack(), event.getSubmitNodeCollector(), event.getPackedLight(), OverlayTexture.NO_OVERLAY, 0);
    }
}
