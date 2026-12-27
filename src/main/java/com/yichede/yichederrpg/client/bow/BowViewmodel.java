package com.yichede.yichederrpg.client.bow;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoObjectRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.util.GeckoLibUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import java.util.*;

/** Client-only draw-driven GeckoLib rig. Native item states remain the third-person/GUI fallback. */
public final class BowViewmodel implements GeoAnimatable {
    public static final Set<String> IDS=Set.of("starfall_hunter_bow","heavenstring_bow","frostmoon_string_bow",
            "thunderfeather_bow","bloodthorn_night_bow","void_draw_bow","miasma_vine_bow","dawnstar_piercer_bow");
    private static final Map<String,BowViewmodel> MODELS=new HashMap<>();
    private final AnimatableInstanceCache cache=GeckoLibUtil.createInstanceCache(this);
    private final GeoObjectRenderer<BowViewmodel,ItemStack,GeoRenderState> renderer;
    private BowViewmodel(String id) {
        renderer=new GeoObjectRenderer<>(new GeoModel<BowViewmodel>() {
            public Identifier getModelResource(GeoRenderState state){return resource("geo/bow/"+id);}
            public Identifier getTextureResource(GeoRenderState state){return resource("textures/item/equipment_surface/"+id+".png");}
            public Identifier getAnimationResource(BowViewmodel model){return resource("bow/viewmodel");}
        }) {
            @Override public void adjustRenderPose(RenderPassInfo<GeoRenderState> pass) { }
        };
    }
    private static Identifier resource(String path){return Identifier.fromNamespaceAndPath("yichederrpg",path);}
    public static boolean supports(ItemStack stack) {
        if(stack.isEmpty())return false;
        Identifier id=RpgRegistryBridge.itemId(stack.getItem());return id.getNamespace().equals("yichederrpg")&&IDS.contains(id.getPath());
    }
    public static void render(Minecraft mc,ItemStack stack,PoseStack poses,RenderHandEvent event,float progress,boolean drawing) {
        BowViewmodel model=MODELS.computeIfAbsent(RpgRegistryBridge.itemId(stack.getItem()).getPath(),BowViewmodel::new);
        model.renderer.performRenderPass(model,stack,poses,event.getSubmitNodeCollector(),
                mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState,event.getPackedLight(),event.getPartialTick(),
                (pass,bones)->{for(String bone:List.of("upper","lower","arrow","string_upper","string_lower"))
                    bones.ifPresent(bone,snapshot->BowDrawPose.apply(bone,snapshot,progress,drawing));});
    }
    @Override public void registerControllers(AnimatableManager.ControllerRegistrar registrar) { }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache(){return cache;}
}
