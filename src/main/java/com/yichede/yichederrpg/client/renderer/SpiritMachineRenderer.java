package com.yichede.yichederrpg.client.renderer;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.yichede.yichederrpg.machine.SpiritMachineBlockEntity;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;

public final class SpiritMachineRenderer<T extends SpiritMachineBlockEntity> extends GeoBlockRenderer<T,BlockEntityRenderState>{
    public SpiritMachineRenderer(BlockEntityRendererProvider.Context context,String id){super(context,new Model<T>(id));}
    private static final class Model<T extends SpiritMachineBlockEntity> extends GeoModel<T>{
        private final Identifier geometry,texture,animation;
        Model(String id){
            geometry=Identifier.fromNamespaceAndPath("yichederrpg","geo/block/"+id);
            texture=Identifier.fromNamespaceAndPath("yichederrpg","textures/item/spirit_machine_surface/"+id+".png");
            animation=Identifier.fromNamespaceAndPath("yichederrpg","block/"+id);
        }
        @Override public Identifier getModelResource(GeoRenderState state){return geometry;}
        @Override public Identifier getTextureResource(GeoRenderState state){return texture;}
        @Override public Identifier getAnimationResource(T entity){return animation;}
    }
}
