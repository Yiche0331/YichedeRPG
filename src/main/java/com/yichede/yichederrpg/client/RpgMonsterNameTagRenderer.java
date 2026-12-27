package com.yichede.yichederrpg.client;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.TriState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class RpgMonsterNameTagRenderer {
    private static final String RPG_MONSTER_NAME_KEY = "entity.yichederrpg.rpg_monster_name";
    private static final double MAX_VIEW_DISTANCE = 20.0D;
    private static final double MAX_VIEW_DISTANCE_SQR = MAX_VIEW_DISTANCE * MAX_VIEW_DISTANCE;

    private RpgMonsterNameTagRenderer() {
    }

    @SubscribeEvent
    public static void onCanRenderNameTag(RenderNameTagEvent.CanRender event) {
        if (!(event.getEntity() instanceof Mob mob) || !isGeneratedRpgMonsterName(event.getContent())) {
            return;
        }
        event.setCanRender(shouldRenderRpgMonsterName(mob) ? TriState.TRUE : TriState.FALSE);
    }

    private static boolean isGeneratedRpgMonsterName(Component content) {
        return content != null
                && content.getContents() instanceof TranslatableContents contents
                && RPG_MONSTER_NAME_KEY.equals(contents.getKey());
    }

    private static boolean shouldRenderRpgMonsterName(Mob mob) {
        Minecraft minecraft = Minecraft.getInstance();
        Entity camera = minecraft.getCameraEntity();
        if (camera == null || minecraft.level == null || mob.isInvisible()) {
            return false;
        }

        Vec3 eye = camera.getEyePosition(1.0F);
        Vec3 look = camera.getViewVector(1.0F).normalize();
        Vec3 target = mob.position().add(0.0D, Math.max(0.6D, mob.getBbHeight() * 0.72D), 0.0D);
        Vec3 toTarget = target.subtract(eye);
        double distanceSqr = toTarget.lengthSqr();
        if (distanceSqr <= 0.0001D || distanceSqr > MAX_VIEW_DISTANCE_SQR) {
            return false;
        }

        double forwardDistance = toTarget.dot(look);
        if (forwardDistance <= 0.0D || forwardDistance > MAX_VIEW_DISTANCE) {
            return false;
        }

        double lateralSqr = Math.max(0.0D, distanceSqr - forwardDistance * forwardDistance);
        double allowedLateral = Math.max(1.35D, 0.85D + forwardDistance * 0.13D);
        if (lateralSqr > allowedLateral * allowedLateral) {
            return false;
        }

        BlockHitResult blockHit = minecraft.level.clip(new ClipContext(
                eye, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, camera));
        return blockHit.getType() == HitResult.Type.MISS
                || blockHit.getLocation().distanceToSqr(eye) + 0.35D >= distanceSqr;
    }
}
