package com.yichede.yichederrpg.warship.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.yichede.yichederrpg.warship.SpiritWarshipEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.RenderShape;
import java.util.*;

public final class SpiritWarshipRenderer extends EntityRenderer<SpiritWarshipEntity,SpiritWarshipRenderState> {
    private static final Map<SpiritWarshipEntity,HullCache> CACHES=new WeakHashMap<>();
    private static Object modelSet;
    private static boolean lastAO,lastLeaves;
    private static final class HullCache {
        final Map<Long,CachedSection> sections=new HashMap<>();
        final WarshipRenderPolicy.Budget budget=new WarshipRenderPolicy.Budget();
        int width,depth;
    }
    private record CachedSection(Map<BlockPos,SpiritWarshipEntity.ClientRenderBlock> source,
            Collection<SpiritWarshipRenderState.Entry> entries,WarshipSectionMesh mesh,long lightTick,
            WarshipSectionMesh.GeometryCache geometry) {}
    public static void clientTick() {
        var level=Minecraft.getInstance().level;
        CACHES.keySet().removeIf(ship->ship.isRemoved()||ship.level()!=level);
    }
    public SpiritWarshipRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=0;CACHES.clear();}
    @Override public SpiritWarshipRenderState createRenderState(){return new SpiritWarshipRenderState();}

    @Override public void submit(SpiritWarshipRenderState state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera) {
        pose.pushPose();pose.rotateDegrees(Axis.YP, -state.yRot);
        for(var section:state.sections) {
            if(camera.initialized&&!camera.cullFrustum.isVisible(section.bounds()))continue;
            boolean batch=state.outlineColor==0&&section.mesh()!=null;
            if(batch)section.mesh().submit(pose,collector);
            for(var entry:batch?section.mesh().fallback():section.entries()) {
                BlockPos p=entry.geometry().localPos();
                pose.pushPose();pose.translate(p.getX()-state.width/2.0,p.getY(),p.getZ()-state.depth/2.0);
                collector.submitMovingBlock(pose,entry.blockState(),state.outlineColor);pose.popPose();
            }
        }
        pose.popPose();super.submit(state,pose,collector,camera);
    }

    @Override public void extractRenderState(SpiritWarshipEntity entity,SpiritWarshipRenderState state,float partialTicks) {
        super.extractRenderState(entity,state,partialTicks);
        Minecraft mc=Minecraft.getInstance();
        Object models=mc.getModelManager().getBlockStateModelSet();
        boolean ao=mc.options.ambientOcclusion().get(),leaves=mc.options.cutoutLeaves().get();
        if(modelSet!=models||ao!=lastAO||leaves!=lastLeaves){CACHES.clear();modelSet=models;lastAO=ao;lastLeaves=leaves;}
        state.width=entity.shipWidth();state.depth=entity.shipDepth();state.yRot=entity.getYRot();
        ClientLevel level=(ClientLevel)entity.level();
        long tick=level.getGameTime();
        var camera=mc.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
        HullCache cache=CACHES.computeIfAbsent(entity,k->new HullCache());
        if(cache.width!=state.width||cache.depth!=state.depth) {
            cache.sections.clear();cache.width=state.width;cache.depth=state.depth;
        }
        var sections=entity.clientRenderSections();
        cache.sections.keySet().retainAll(sections.keySet());
        state.sections.clear();
        double a=Math.toRadians(-state.yRot),c=Math.cos(a),s=Math.sin(a);
        // Oldest lighting first, so a small budget cannot starve the back of a large ship.
        var order=new ArrayList<>(sections.entrySet());
        order.sort(Comparator.comparingLong(e->{var old=cache.sections.get(e.getKey());return old==null?Long.MIN_VALUE:old.lightTick();}));
        for(var section:order) {
            BlockPos grid=BlockPos.of(section.getKey());
            var bounds=WarshipRenderPolicy.worldBounds(grid.getX(),grid.getY(),grid.getZ(),state.width,state.depth,state.x,state.y,state.z,state.yRot);
            if(camera.initialized&&!camera.cullFrustum.isVisible(bounds))continue;
            var previous=cache.sections.get(section.getKey());
            boolean dirty=previous==null||previous.source()!=section.getValue();
            boolean refresh=dirty||(WarshipRenderPolicy.due(tick,previous.lightTick())&&cache.budget.take(tick,section.getValue().size()));
            if(refresh) {
                List<SpiritWarshipRenderState.Entry> entries=new ArrayList<>();
                for(var block:section.getValue().entrySet()) {
                    if(block.getValue().state().getRenderShape()!=RenderShape.MODEL)continue;
                    BlockPos p=block.getKey();
                    double lx=p.getX()+.5-state.width/2.0,lz=p.getZ()+.5-state.depth/2.0;
                    BlockPos world=BlockPos.containing(entity.getX()+lx*c-lz*s,entity.getY()+p.getY()+.5,entity.getZ()+lx*s+lz*c);
                    MovingBlockRenderState moving=new MovingBlockRenderState();
                    moving.randomSeedPos=p;moving.blockPos=world;moving.blockState=block.getValue().state();
                    moving.biome=level.getBiome(world);moving.cardinalLighting=level.cardinalLighting();moving.lightEngine=level.getLightEngine();
                    entries.add(new SpiritWarshipRenderState.Entry(new SpiritWarshipRenderState.Geometry(p,block.getValue()),moving));
                }
                var immutable=List.copyOf(entries);
                var geometry=previous==null?new WarshipSectionMesh.GeometryCache():previous.geometry();
                if(dirty)geometry.retain(section.getValue().keySet());
                previous=new CachedSection(section.getValue(),immutable,WarshipSectionMesh.bake(immutable,state.width,state.depth,geometry),tick,geometry);
                cache.sections.put(section.getKey(),previous);
            }
            state.sections.add(new SpiritWarshipRenderState.Section(bounds,previous.entries(),previous.mesh()));
        }
    }
}
