package com.yichede.yichederrpg.firearm.client;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoObjectRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.util.GeckoLibUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderHandEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Client-only GeckoLib object; native item renderer owns GUI/third-person, server owns ammo/damage. */
public final class FirearmViewmodel implements GeoAnimatable {
    public static final Set<String> IDS = Set.of("spirit_pistol", "spirit_revolver", "spirit_smg", "spirit_rifle",
            "spirit_shotgun", "spirit_sniper", "spirit_grenade_launcher", "spirit_machine_gun", "starpath_spirit_gun");
    private static final Map<String, FirearmViewmodel> MODELS = new HashMap<>();
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final GeoObjectRenderer<FirearmViewmodel, ItemStack, GeoRenderState> renderer;

    private FirearmViewmodel(String id) {
        renderer = new GeoObjectRenderer<>(new GeoModel<FirearmViewmodel>() {
            public Identifier getModelResource(GeoRenderState state) { return resource("geo/firearm/" + id); }
            public Identifier getTextureResource(GeoRenderState state) { return resource("textures/item/firearm_surface/" + id + ".png"); }
            public Identifier getAnimationResource(FirearmViewmodel model) { return resource("firearm/viewmodel"); }
        }) {
            @Override public void adjustRenderPose(RenderPassInfo<GeoRenderState> pass) {
                // Already centered exactly like the native item model. No default block-center translation.
            }
        };
    }

    private static Identifier resource(String path) { return Identifier.fromNamespaceAndPath("yichederrpg", path); }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar registrar) { }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    public static boolean render(Minecraft mc, ItemStack stack, PoseStack poses, RenderHandEvent event) {
        Identifier key = RpgRegistryBridge.itemId(stack.getItem());
        if (!key.getNamespace().equals("yichederrpg") || !IDS.contains(key.getPath())) return false;
        FirearmViewmodel model = MODELS.computeIfAbsent(key.getPath(), FirearmViewmodel::new);
        var pose = FirearmAnimationPose.sample(key.getPath(), FirearmClientState.shotAge(event.getPartialTick()),
                FirearmClientState.reloadProgress(event.getPartialTick()));
        model.renderer.performRenderPass(model, stack, poses, event.getSubmitNodeCollector(),
                mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState, event.getPackedLight(),
                event.getPartialTick(), (pass, bones) -> {
                    bones.ifPresent("root", b -> b.setRotZ(pose.roll()));
                    bones.ifPresent("action", b -> b.setTranslateZ(pose.actionZ()).setRotX(pose.actionXRotation()));
                    bones.ifPresent("magazine", b -> b.setTranslation(pose.magazineX(), pose.magazineY(), 0)
                            .setRotX(pose.magazineXRotation()));
                });
        return true;
    }
}
