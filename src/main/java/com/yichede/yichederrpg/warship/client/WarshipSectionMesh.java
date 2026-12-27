package com.yichede.yichederrpg.warship.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import java.util.*;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

/** Immutable opaque/cutout quad batches. Translucent blocks use vanilla sorting unchanged. */
public record WarshipSectionMesh(Map<RenderType,List<Quad>> batches, List<SpiritWarshipRenderState.Entry> fallback) {
    public record Quad(float x,float y,float z,BakedQuad quad,QuadInstance light) {}
    /** Native geometry keys include random/multipart/model-data dependencies. Null explicitly opts out. */
    public static final class GeometryCache {
        private record Cached(BlockStateModel source,Object key,BlockStateModel frozen) {}
        private final Map<BlockPos,Cached> blocks=new HashMap<>();
        private final RandomSource random=RandomSource.create();
        BlockStateModel model(SpiritWarshipRenderState.Entry entry,BlockStateModel source) {
            var state=entry.blockState();long seed=state.blockState.getSeed(state.randomSeedPos);
            random.setSeed(seed);
            Object key=source.createGeometryKey(state,state.blockPos,state.blockState,random);
            BlockPos pos=entry.geometry().localPos();
            if(key==null){blocks.remove(pos);return source;}
            Cached cached=blocks.get(pos);
            if(cached!=null&&cached.source()==source&&cached.key().equals(key))return cached.frozen();
            random.setSeed(seed);
            List<BlockStateModelPart> parts=new ArrayList<>();
            source.collectParts(state,state.blockPos,state.blockState,random,parts);
            var frozen=new FrozenParts(List.copyOf(parts),source.particleMaterial(state,state.blockPos,state.blockState),
                    source.materialFlags(state,state.blockPos,state.blockState));
            blocks.put(pos,new Cached(source,key,frozen));return frozen;
        }
        public void retain(Set<BlockPos> positions){blocks.keySet().retainAll(positions);}
    }
    private record FrozenParts(List<BlockStateModelPart> parts,Material.Baked particleMaterial,int materialFlags) implements BlockStateModel {
        @Override public void collectParts(RandomSource random,List<BlockStateModelPart> output){output.addAll(parts);}
    }
    // The tessellator reuses its instance. Tint is per quad; AO brightness and light are per vertex.
    static QuadInstance snapshotLighting(QuadInstance source) {
        QuadInstance copy = new QuadInstance();
        copy.setColor(source.getColor());
        copy.setOverlayCoords(source.overlayCoords());
        for (int v = 0; v < 4; v++) {
            copy.setBrightness(v, source.getBrightness(v));
            copy.setLightCoords(v, source.getLightCoords(v));
        }
        return copy;
    }
    public static WarshipSectionMesh bake(Collection<SpiritWarshipRenderState.Entry> entries,int width,int depth,GeometryCache geometry) {
        Minecraft mc=Minecraft.getInstance();
        ModelBlockRenderer renderer=new ModelBlockRenderer(mc.options.ambientOcclusion().get(),false,mc.getBlockColors());
        var models=mc.getModelManager().getBlockStateModelSet();
        Map<RenderType,List<Quad>> batches=new HashMap<>();
        List<SpiritWarshipRenderState.Entry> fallback=new ArrayList<>();
        for(var entry:entries) {
            var state=entry.blockState();
            List<Quad> opaque=new ArrayList<>(),cutout=new ArrayList<>();
            boolean[] transparent={false};
            boolean forceOpaque=ModelBlockRenderer.forceOpaque(mc.options.cutoutLeaves().get(),state.blockState);
            renderer.tesselateBlock((x,y,z,quad,instance)->{
                var layer=forceOpaque?ChunkSectionLayer.SOLID:quad.materialInfo().layer();
                if(layer==ChunkSectionLayer.TRANSLUCENT){transparent[0]=true;return;}
                var pos=entry.geometry().localPos();
                Quad q=new Quad((float)(pos.getX()-width/2.0)+x,pos.getY()+y,(float)(pos.getZ()-depth/2.0)+z,quad,snapshotLighting(instance));
                (layer==ChunkSectionLayer.SOLID?opaque:cutout).add(q);
            },0,0,0,state,state.blockPos,state.blockState,geometry.model(entry,models.get(state.blockState)),state.blockState.getSeed(state.randomSeedPos));
            if(transparent[0])fallback.add(entry);
            else{
                if(!opaque.isEmpty())batches.computeIfAbsent(RenderTypes.solidMovingBlock(),k->new ArrayList<>()).addAll(opaque);
                if(!cutout.isEmpty())batches.computeIfAbsent(RenderTypes.cutoutMovingBlock(),k->new ArrayList<>()).addAll(cutout);
            }
        }
        batches.replaceAll((type,quads)->List.copyOf(quads));
        return new WarshipSectionMesh(Map.copyOf(batches),List.copyOf(fallback));
    }
    public void submit(PoseStack pose,SubmitNodeCollector collector) {
        batches.forEach((type,quads)->collector.submitCustomGeometry(pose,type,(parent,buffer)->{
            PoseStack stack=new PoseStack();
            stack.mulPose(parent.pose());
            for(Quad q:quads) {
                stack.pushPose();stack.translate(q.x(),q.y(),q.z());
                buffer.putBakedQuad(stack.last(),q.quad(),q.light());stack.popPose();
            }
        }));
    }
}
