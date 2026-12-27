package com.yichede.yichederrpg.warship.client;

import com.mojang.blaze3d.vertex.QuadInstance;
import com.yichede.yichederrpg.warship.SpiritWarshipEntity;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;
import java.util.Set;

public final class WarshipGeometryCacheTest {
    private static void check(boolean test){if(!test)throw new AssertionError("native geometry-key cache contract");}
    private static final class Model implements BlockStateModel {
        Object key="first";int collects;
        public Object createGeometryKey(BlockAndTintGetter level,BlockPos pos,BlockState state,RandomSource random){return key;}
        public void collectParts(RandomSource random,List<BlockStateModelPart> output){collects++;}
        public Material.Baked particleMaterial(){return null;}
        public int materialFlags(){return 0;}
    }
    public static void run() {
        verifyLightingSnapshot();
        var geometry=new WarshipSectionMesh.GeometryCache();var model=new Model();
        var state=new MovingBlockRenderState();state.blockState=Blocks.STONE.defaultBlockState();
        var entry=new SpiritWarshipRenderState.Entry(new SpiritWarshipRenderState.Geometry(BlockPos.ZERO,
                new SpiritWarshipEntity.ClientRenderBlock(0,0,0,state.blockState)),state);
        var first=geometry.model(entry,model);state.blockPos=new BlockPos(200,180,-200);
        check(first==geometry.model(entry,model)&&model.collects==1); // Relight/move with unchanged native key.
        model.key="changed";check(first!=geometry.model(entry,model)&&model.collects==2);
        model.key=null;check(geometry.model(entry,model)==model&&geometry.model(entry,model)==model);
        model.key="changed";geometry.model(entry,model);check(model.collects==3);
        geometry.retain(Set.of());geometry.model(entry,model);check(model.collects==4);
        var reloaded=new Model();check(geometry.model(entry,reloaded)!=model&&reloaded.collects==1);
    }

    private static void verifyLightingSnapshot() {
        var mutable = new QuadInstance();
        mutable.setColor(0xFF66DCC8);
        mutable.setOverlayCoords(23);
        for (int v = 0; v < 4; v++) {
            mutable.setBrightness(v, (short) (30 + 50 * v));
            mutable.setLightCoords(v, 16 << v);
        }
        var frozen = WarshipSectionMesh.snapshotLighting(mutable);
        mutable.setColor(-1);
        mutable.setOverlayCoords(0);
        mutable.setBrightness((short) 0);
        mutable.setLightCoords(0);
        check(frozen.getColor() == 0xFF66DCC8 && frozen.overlayCoords() == 23);
        for (int v = 0; v < 4; v++) {
            check(frozen.getBrightness(v) == 30 + 50 * v && frozen.getLightCoords(v) == (16 << v));
        }
    }
}
