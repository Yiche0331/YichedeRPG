package com.yichede.yichederrpg.firearm.client;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.client.VisibleWeaponClientData;
import com.yichede.yichederrpg.firearm.FirearmTrajectory;
import com.yichede.yichederrpg.firearm.item.FirearmItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import org.joml.Matrix4f;

/** Combat-only world anchor; idle items still use vanilla hand rendering. */
@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class FirearmThirdPersonRenderer {
    private FirearmThirdPersonRenderer() {}

    public static AbstractClientPlayer activePlayer(LivingEntityRenderState state) {
        Minecraft mc = Minecraft.getInstance();
        if (!(state instanceof AvatarRenderState avatar) || mc.level == null) return null;
        if (!(mc.level.getEntity(avatar.id) instanceof AbstractClientPlayer player)
                || !player.isAlive() || player.isSpectator()
                || !(player.getMainHandItem().getItem() instanceof FirearmItem)) return null;
        boolean active = VisibleWeaponClientData.isWeaponAttackActive(player)
                || player == mc.player && (FirearmClientState.isAiming() || FirearmClientState.isReloading());
        return active ? player : null;
    }

    public static Matrix4f barrelBasis(Vec3 right, Vec3 look) {
        Vec3 up = right.cross(look).normalize();
        return new Matrix4f().set(
                (float) right.x, (float) right.y, (float) right.z, 0,
                (float) up.x, (float) up.y, (float) up.z, 0,
                (float) -look.x, (float) -look.y, (float) -look.z, 0,
                0, 0, 0, 1);
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderLivingEvent.Post<?, ?, ?> event) {
        var state = event.getRenderState();
        AbstractClientPlayer player = activePlayer(state);
        if (player == null) return;
        var weapon = player.getMainHandItem();
        var look = player.getViewVector(1.0F).normalize();
        var right = FirearmTrajectory.viewRight(player, look);
        double barrelLength = FirearmTrajectory.profile(weapon).forward() - 0.35D;
        Vec3 offset = FirearmTrajectory.muzzle(player, weapon).subtract(player.position()).add(look.scale(-barrelLength));
        // Post is after LivingEntityRenderer restores the entity-root pose. Do not inherit arm/display rotations.
        var poses = event.getPoseStack();
        poses.pushPose();
        poses.translate(offset.x, offset.y, offset.z);
        poses.mulPose(barrelBasis(right, look));
        ItemStackRenderState item = new ItemStackRenderState();
        Minecraft.getInstance().getItemModelResolver().updateForLiving(item, weapon, ItemDisplayContext.NONE, player);
        item.submit(poses, event.getSubmitNodeCollector(), state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poses.popPose();
    }
}
