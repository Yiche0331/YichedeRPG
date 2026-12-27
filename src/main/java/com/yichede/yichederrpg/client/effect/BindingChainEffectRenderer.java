package com.yichede.yichederrpg.client.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class BindingChainEffectRenderer {
    private static final int LIGHT = 0x00F000F0;
    private static final double MAX_RENDER_DISTANCE_SQR = 96.0D * 96.0D;
    private static final List<ActiveBinding> ACTIVE = new ArrayList<>();
    private static ClientLevel world;
    static void world(ClientLevel level) {
        if (world != level) { world = level; ACTIVE.clear(); }
    }
    private static final float RAD_TO_DEG = 180.0F / (float) Math.PI;
    private static final float CHAIN_BODY_SCALE = 1.30F;

    private BindingChainEffectRenderer() {
    }

    public static void show(ClientLevel level, Vec3 base, double radius, float height, Mode mode) {
        world(level);
        if (level == null || base == null) {
            return;
        }

        long now = level.getGameTime();
        ActiveBinding binding = findNear(base);
        if (mode == Mode.BREAK) {
            if (binding != null) {
                ACTIVE.remove(binding);
            }
            return;
        }

        if (binding == null) {
            if (ACTIVE.size() >= 64) ACTIVE.remove(0);
            binding = new ActiveBinding(base, now);
            ACTIVE.add(binding);
        }

        binding.base = base;
        binding.radius = Math.max(0.72D, radius);
        binding.height = Math.max(1.10D, height);

        if (mode == Mode.BURST) {
            binding.birthTick = now;
            binding.expiresAt = now + 18L;
        } else {
            binding.expiresAt = Math.max(binding.expiresAt, now + 9L);
        }
    }

    @SubscribeEvent
    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        world(Minecraft.getInstance().level);
        if (ACTIVE.isEmpty()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            ACTIVE.clear();
            return;
        }

        long now = level.getGameTime();
        float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        List<ActiveBinding> visible = new ArrayList<>();

        Iterator<ActiveBinding> iterator = ACTIVE.iterator();
        while (iterator.hasNext()) {
            ActiveBinding binding = iterator.next();
            if (now > binding.expiresAt) {
                iterator.remove();
                continue;
            }
            if (binding.base.distanceToSqr(camera) > MAX_RENDER_DISTANCE_SQR) {
                continue;
            }

            visible.add(binding);
        }

        if (!visible.isEmpty()) {
            event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(), RenderTypes.leash(), (pose, buffer) -> {
                PoseStack geometryStack = new PoseStack();
                for (ActiveBinding binding : visible) {
                    renderActiveBinding(geometryStack, buffer, camera, binding, now, partialTick);
                }
            });
        }
    }

    private static ActiveBinding findNear(Vec3 base) {
        for (ActiveBinding binding : ACTIVE) {
            if (binding.base.distanceToSqr(base) <= 0.36D) {
                return binding;
            }
        }
        return null;
    }

    private static void renderActiveBinding(PoseStack poseStack, VertexConsumer buffer, Vec3 camera,
                                            ActiveBinding binding, long now, float partialTick) {
        double appear = Math.clamp(((now - binding.birthTick) + partialTick) / 4.0D, 0.35D, 1.0D);
        double radius = binding.radius * appear;
        double height = binding.height;
        double spin = binding.anchorAngle;

        renderBodyRing(poseStack, buffer, camera, binding.base, radius * 0.42D, height * 0.30D, 12, true);
        renderBodyRing(poseStack, buffer, camera, binding.base, radius * 0.50D, height * 0.56D, 14, false);
        renderBodyRing(poseStack, buffer, camera, binding.base, radius * 0.40D, height * 0.82D, 10, false);

        int chains = 6;
        for (int i = 0; i < chains; i++) {
            double angle = spin + Math.PI * 2.0D * i / chains;
            Vec3 anchor = bindingPoint(binding.base, radius * 1.28D, 0.06D, angle);
            Vec3 ankle = bindingPoint(binding.base, radius * 0.33D, height * 0.30D, angle + Math.PI + 0.22D);
            Vec3 waist = bindingPoint(binding.base, radius * 0.43D, height * 0.56D, angle + Math.PI - 0.28D);
            Vec3 chest = bindingPoint(binding.base, radius * 0.34D, height * 0.82D, angle + Math.PI + 0.12D);

            renderAnchor(poseStack, buffer, camera, anchor, i);
            renderChain(poseStack, buffer, camera, anchor.add(0.0D, 0.11D, 0.0D), i % 2 == 0 ? waist : ankle, 0.95F, i);
            if (i % 2 == 0) {
                renderChain(poseStack, buffer, camera, waist, chest, 0.78F, i + 11);
            }
        }
    }

    private static void renderAnchor(PoseStack poseStack, VertexConsumer buffer, Vec3 camera, Vec3 pos, int index) {
        renderWorldBox(poseStack, buffer, camera, pos.add(0.0D, 0.035D, 0.0D),
                0.11F, 0.035F, 0.11F, 0xFFE6D58C, 0xFF8A7540, 0xFF251F16);

        double angle = Math.PI * 0.5D * (index % 4);
        Vec3 side = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
        Vec3 cross = new Vec3(-side.z, 0.0D, side.x);
        renderBar(poseStack, buffer, camera, pos.add(side.scale(-0.17D)).add(0.0D, 0.095D, 0.0D),
                pos.add(side.scale(0.17D)).add(0.0D, 0.095D, 0.0D), 0.025F, 0xFFFFF1B8, 0xFF9A7A37, 0xFF302515);
        renderBar(poseStack, buffer, camera, pos.add(cross.scale(-0.17D)).add(0.0D, 0.095D, 0.0D),
                pos.add(cross.scale(0.17D)).add(0.0D, 0.095D, 0.0D), 0.020F, 0xFFB8F7FF, 0xFF3F91A6, 0xFF16313B);
    }

    private static void renderBodyRing(PoseStack poseStack, VertexConsumer buffer, Vec3 camera,
                                       Vec3 base, double radius, double y, int segments, boolean heavy) {
        int count = Math.max(8, segments);
        for (int i = 0; i < count; i++) {
            double a1 = Math.PI * 2.0D * i / count;
            double a2 = Math.PI * 2.0D * (i + 0.58D) / count;
            Vec3 from = bindingPoint(base, radius, y, a1);
            Vec3 to = bindingPoint(base, radius, y, a2);
            renderBar(poseStack, buffer, camera, from, to, (heavy ? 0.027F : 0.021F) * CHAIN_BODY_SCALE,
                    heavy ? 0xFFEDE5C8 : 0xFFD7E8EA,
                    heavy ? 0xFF8D7B55 : 0xFF598A90,
                    0xFF2A2924);
        }
    }

    private static void renderChain(PoseStack poseStack, VertexConsumer buffer, Vec3 camera,
                                    Vec3 from, Vec3 to, float scale, int offset) {
        Vec3 direction = to.subtract(from);
        double length = direction.length();
        if (length <= 0.08D) {
            return;
        }

        poseStack.pushPose();
        Vec3 mid = from.add(direction.scale(0.5D));
        poseStack.translate(mid.x - camera.x, mid.y - camera.y, mid.z - camera.z);
        alignToVector(direction, poseStack);

        Matrix4f pose = poseStack.last().pose();
        int links = Math.max(3, Math.min(36, (int) Math.ceil(length / 0.145D)));
        float spacing = (float) (length / links);
        float start = (float) (-length * 0.5D);
        for (int i = 0; i < links; i++) {
            float x = start + spacing * (i + 0.5F);
            boolean flip = ((i + offset) & 1) == 0;
            addChainLink(buffer, pose, x, Math.min(0.09F, spacing * 0.43F), scale, flip);
        }

        poseStack.popPose();
    }

    private static void addChainLink(VertexConsumer buffer, Matrix4f pose, float x, float halfLength,
                                     float scale, boolean flip) {
        float visualHalfLength = halfLength * CHAIN_BODY_SCALE;
        float tube = 0.012F * scale * CHAIN_BODY_SCALE;
        float halfY = (flip ? 0.045F : 0.078F) * scale * CHAIN_BODY_SCALE;
        float halfZ = (flip ? 0.078F : 0.045F) * scale * CHAIN_BODY_SCALE;
        int top = 0xFFEDE5C8;
        int side = 0xFF8E856A;
        int shadow = 0xFF332F28;

        addBox(buffer, pose, x - visualHalfLength, x + visualHalfLength, halfY - tube, halfY + tube, -halfZ, halfZ, top, side, shadow);
        addBox(buffer, pose, x - visualHalfLength, x + visualHalfLength, -halfY - tube, -halfY + tube, -halfZ, halfZ, top, side, shadow);
        addBox(buffer, pose, x - visualHalfLength, x + visualHalfLength, -halfY, halfY, halfZ - tube, halfZ + tube, top, side, shadow);
        addBox(buffer, pose, x - visualHalfLength, x + visualHalfLength, -halfY, halfY, -halfZ - tube, -halfZ + tube, top, side, shadow);
    }

    private static void renderBar(PoseStack poseStack, VertexConsumer buffer, Vec3 camera,
                                  Vec3 from, Vec3 to, float thickness, int top, int side, int shadow) {
        Vec3 direction = to.subtract(from);
        double length = direction.length();
        if (length <= 0.02D) {
            return;
        }

        poseStack.pushPose();
        Vec3 mid = from.add(direction.scale(0.5D));
        poseStack.translate(mid.x - camera.x, mid.y - camera.y, mid.z - camera.z);
        alignToVector(direction, poseStack);
        addBox(buffer, poseStack.last().pose(), (float) (-length * 0.5D), (float) (length * 0.5D),
                -thickness, thickness, -thickness, thickness, top, side, shadow);
        poseStack.popPose();
    }

    private static void renderWorldBox(PoseStack poseStack, VertexConsumer buffer, Vec3 camera,
                                       Vec3 center, float halfX, float halfY, float halfZ,
                                       int top, int side, int shadow) {
        poseStack.pushPose();
        poseStack.translate(center.x - camera.x, center.y - camera.y, center.z - camera.z);
        addBox(buffer, poseStack.last().pose(), -halfX, halfX, -halfY, halfY, -halfZ, halfZ, top, side, shadow);
        poseStack.popPose();
    }

    private static void alignToVector(Vec3 direction, PoseStack poseStack) {
        double horizontal = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
        float yaw = (float) Mth.atan2(direction.x, direction.z) * RAD_TO_DEG;
        float pitch = (float) Mth.atan2(direction.y, horizontal) * RAD_TO_DEG;
        poseStack.rotateDegrees(Axis.YP, yaw - 90.0F);
        poseStack.rotateDegrees(Axis.ZP, pitch);
    }

    private static Vec3 bindingPoint(Vec3 base, double radius, double yOffset, double angle) {
        return base.add(Math.cos(angle) * radius, yOffset, Math.sin(angle) * radius);
    }

    private static void addBox(VertexConsumer buffer, Matrix4f pose,
                               float minX, float maxX, float minY, float maxY, float minZ, float maxZ,
                               int top, int side, int shadow) {
        addQuad(buffer, pose, minX, maxY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, minX, maxY, maxZ, top);
        addQuad(buffer, pose, minX, minY, maxZ, maxX, minY, maxZ, maxX, minY, minZ, minX, minY, minZ, shadow);
        addQuad(buffer, pose, minX, minY, minZ, maxX, minY, minZ, maxX, maxY, minZ, minX, maxY, minZ, side);
        addQuad(buffer, pose, maxX, minY, minZ, maxX, minY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, side);
        addQuad(buffer, pose, maxX, minY, maxZ, minX, minY, maxZ, minX, maxY, maxZ, maxX, maxY, maxZ, side);
        addQuad(buffer, pose, minX, minY, maxZ, minX, minY, minZ, minX, maxY, minZ, minX, maxY, maxZ, side);
    }

    private static void addQuad(VertexConsumer buffer, Matrix4f pose,
                                float x1, float y1, float z1,
                                float x2, float y2, float z2,
                                float x3, float y3, float z3,
                                float x4, float y4, float z4,
                                int color) {
        buffer.addVertex(pose, x1, y1, z1).setColor(color).setLight(LIGHT);
        buffer.addVertex(pose, x1, y1, z1).setColor(color).setLight(LIGHT);
        buffer.addVertex(pose, x2, y2, z2).setColor(color).setLight(LIGHT);
        buffer.addVertex(pose, x4, y4, z4).setColor(color).setLight(LIGHT);
        buffer.addVertex(pose, x3, y3, z3).setColor(color).setLight(LIGHT);
        buffer.addVertex(pose, x3, y3, z3).setColor(color).setLight(LIGHT);
    }

    public enum Mode {
        BURST,
        SUSTAIN,
        BREAK
    }

    private static final class ActiveBinding {
        private Vec3 base;
        private long birthTick;
        private long expiresAt;
        private final double anchorAngle;
        private double radius = 0.9D;
        private double height = 1.8D;

        private ActiveBinding(Vec3 base, long now) {
            this.base = base;
            this.birthTick = now;
            this.expiresAt = now + 10L;
            this.anchorAngle = (now % 360L) * Math.PI / 180.0D;
        }
    }
}
