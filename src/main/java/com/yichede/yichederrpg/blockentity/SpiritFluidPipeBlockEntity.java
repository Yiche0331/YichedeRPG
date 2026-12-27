package com.yichede.yichederrpg.blockentity;

import com.yichede.yichederrpg.machine.FluidSideMode;
import com.yichede.yichederrpg.machine.PipeFlowPulse;
import com.yichede.yichederrpg.machine.PipeNetworkAPI;
import com.yichede.yichederrpg.registry.ModBlockEntities;
import com.yichede.yichederrpg.registry.ModFluids;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import org.jspecify.annotations.Nullable;

public class SpiritFluidPipeBlockEntity extends BlockEntity {
    private static final String FLOW_COLOR_TAG = "FlowColor";
    private static final int WATER_COLOR = 0xFF3DADF2;
    private static final int LAVA_COLOR = 0xFFFF7628;
    private static final int SPIRIT_COLOR = 0xFF55E7D5;
    private static final int OTHER_FLUID_COLOR = 0xFF9E72E8;
    private final FluidSideMode[] sideModes = new FluidSideMode[6];
    private int flowColor;
    private PipeFlowPulse flow;

    public SpiritFluidPipeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPIRIT_FLUID_PIPE.get(), pos, state);
        java.util.Arrays.fill(sideModes, FluidSideMode.AUTO);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritFluidPipeBlockEntity pipe) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        pipe.tickFlowVisibility(serverLevel);
        if (serverLevel.getGameTime() % 10L == 0L) {
            PipeNetworkAPI.current().ifPresent(pipes -> pipes.tick(serverLevel, pos));
        }
    }

    public FluidSideMode sideMode(Direction side) {
        return sideModes[side.ordinal()];
    }

    public FluidSideMode cycleSideMode(Direction side, boolean reverse) {
        FluidSideMode current = sideMode(side);
        FluidSideMode next = reverse ? current.previous() : current.next();
        sideModes[side.ordinal()] = next;
        setChanged();
        if (level instanceof ServerLevel serverLevel) PipeNetworkAPI.current().ifPresent(pipes -> pipes.invalidate(serverLevel, worldPosition));
        return next;
    }

    public int flowColor() {
        return flowColor;
    }

    public void showFlow(FluidResource resource) {
        if (resource == null || resource.isEmpty() || level == null) return;
        var single = new PipeFlowPulse();
        single.refresh(resource.getFluid(), level.getGameTime());
        showFlow(resource, single);
    }

    public void showFlow(FluidResource resource, PipeFlowPulse pulse) {
        if (resource == null || resource.isEmpty()) return;
        int newColor = colorFor(resource.getFluid());
        boolean needsSync = flowColor != newColor;
        flowColor = newColor;
        flow = pulse;
        if (needsSync && level instanceof ServerLevel serverLevel) {
            syncFlowState(serverLevel);
        }
    }

    private void tickFlowVisibility(ServerLevel level) {
        if (flow == null || flow.visible(level.getGameTime())) return;
        flow = null;
        if (flowColor != 0) {
            flowColor = 0;
            syncFlowState(level);
        }
    }

    private static int colorFor(Fluid fluid) {
        if (fluid == Fluids.WATER) return WATER_COLOR;
        if (fluid == Fluids.LAVA) return LAVA_COLOR;
        if (fluid == ModFluids.SPIRIT_LIQUID.get()) {
            return SPIRIT_COLOR;
        }
        return OTHER_FLUID_COLOR;
    }

    private void syncFlowState(ServerLevel level) {
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putInt(FLOW_COLOR_TAG, flowColor);
        return tag;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        flowColor = input.getIntOr(FLOW_COLOR_TAG, 0);
        for (Direction side : Direction.values()) {
            sideModes[side.ordinal()] = FluidSideMode.byId(
                    input.getIntOr("FluidSide" + side.getName(), FluidSideMode.AUTO.ordinal()), FluidSideMode.AUTO);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        for (Direction side : Direction.values()) {
            output.putInt("FluidSide" + side.getName(), sideMode(side).ordinal());
        }
    }
}
