package com.yichede.yichederrpg.warship.client;

import com.yichede.yichederrpg.warship.SpiritWarshipEntity;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class SpiritWarshipRenderState extends EntityRenderState {
    public final List<Section> sections = new ArrayList<>();
    public int width = 1;
    public int depth = 1;
    public float yRot;

    public record Section(AABB bounds, Collection<Entry> entries, WarshipSectionMesh mesh) {}

    public record Geometry(BlockPos localPos, SpiritWarshipEntity.ClientRenderBlock source) {
    }

    public record Entry(Geometry geometry, MovingBlockRenderState blockState) {
    }
}
