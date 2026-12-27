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
    private static final WarshipRenderPolicy.FrameLane BUILDS = new WarshipRenderPolicy.FrameLane(WarshipRenderPolicy.BUILD_PER_FRAME);
    private static final WarshipRenderPolicy.FrameLane LIGHTS = new WarshipRenderPolicy.FrameLane(WarshipRenderPolicy.LIGHT_PER_FRAME);
    private static long frame;
    static void beginFrame() {
        frame++;
        BUILDS.begin();
        LIGHTS.begin();
    }

    private static Object modelSet;
    private static boolean lastAO,lastLeaves;
    private static final class HullCache {
        final Map<Long,CachedSection> sections=new HashMap<>();
        final WarshipRenderPolicy.Budget budget=new WarshipRenderPolicy.Budget();
        final WarshipRenderPolicy.SectionWait edits = new WarshipRenderPolicy.SectionWait();
        int width,depth;
    }
    private record CachedSection(Map<BlockPos,SpiritWarshipEntity.ClientRenderBlock> source,
            Collection<SpiritWarshipRenderState.Entry> entries,WarshipSectionMesh mesh,long lightTick,
            WarshipSectionMesh.GeometryCache geometry) {}
    public static void clientTick() {
        var level=Minecraft.getInstance().level;
        CACHES.keySet().removeIf(ship -> {
            if (!ship.isRemoved() && ship.level() == level) return false;
            BUILDS.forget(ship.getId());
            LIGHTS.forget(ship.getId());
            return true;
        });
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
            cache.sections.clear();cache.edits.clear();cache.width=state.width;cache.depth=state.depth;
        }
        var sections=entity.clientRenderSections();
        cache.sections.keySet().retainAll(sections.keySet());
        cache.edits.retain(sections.keySet());
        state.sections.clear();
        double a=Math.toRadians(-state.yRot),c=Math.cos(a),s=Math.sin(a);
        record Visible(long key, Map<BlockPos,SpiritWarshipEntity.ClientRenderBlock> source,
                       net.minecraft.world.phys.AABB bounds, CachedSection old, double distance, long since) {
            boolean dirty() { return old == null || old.source() != source; }
        }
        var order = new ArrayList<Visible>();
        for (var section : sections.entrySet()) {
            BlockPos grid=BlockPos.of(section.getKey());
            var bounds=WarshipRenderPolicy.worldBounds(grid.getX(),grid.getY(),grid.getZ(),state.width,state.depth,state.x,state.y,state.z,state.yRot);
            if(camera.initialized&&!camera.cullFrustum.isVisible(bounds))continue;
            order.add(new Visible(section.getKey(), section.getValue(), bounds, cache.sections.get(section.getKey()),
                    camera.initialized ? bounds.distanceToSqr(camera.pos) : 0.0, cache.edits.since(section.getKey())));
        }
        order.sort(Comparator.comparingInt((Visible v) -> v.dirty() ? 0 : 1)
                .thenComparingLong(v -> v.dirty() ? v.since() : Long.MAX_VALUE)
                .thenComparingDouble(v -> v.dirty() ? v.distance() : v.old().lightTick()));
        for (Visible section : order) {
            var previous = section.old();
            boolean dirty = section.dirty();
            int cost = section.source().size();
            boolean refresh = dirty ? BUILDS.take(entity.getId(), cost)
                    : WarshipRenderPolicy.due(tick, previous.lightTick()) && cache.budget.fits(tick, cost)
                    && LIGHTS.take(entity.getId(), cost) && cache.budget.take(tick, cost);
            if (dirty && !refresh) cache.edits.deferred(section.key(), frame);
            else if (section.since() != Long.MAX_VALUE) cache.edits.completed(section.key());
            // Defer only presentation. Retain the last immutable section until the new mesh is ready.
            if (!refresh && previous == null) continue;
            if(refresh) {
                List<SpiritWarshipRenderState.Entry> entries=new ArrayList<>();
                for(var block:section.source().entrySet()) {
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
                if(dirty)geometry.retain(section.source().keySet());
                previous=new CachedSection(section.source(),immutable,WarshipSectionMesh.bake(immutable,state.width,state.depth,geometry),tick,geometry);
                cache.sections.put(section.key(),previous);
            }
            state.sections.add(new SpiritWarshipRenderState.Section(section.bounds(),previous.entries(),previous.mesh()));
        }
    }
}
