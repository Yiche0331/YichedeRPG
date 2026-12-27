package com.yichede.yichederrpg.blockentity;

import com.yichede.yichederrpg.machine.FluidSideMode;
import com.yichede.yichederrpg.machine.SidedFluidHandler;
import com.yichede.yichederrpg.machine.SpiritMachineFluidTank;
import com.yichede.yichederrpg.block.SpiritFluidPumpBlock;
import com.yichede.yichederrpg.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.CauldronFluidContent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import javax.annotation.Nullable;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritFluidPumpBlockEntity extends BlockEntity {
    public static final int CAPACITY = 16_000;
    private static final int PUMP_INTERVAL = 20;
    private static final int BUCKET_VOLUME = 1_000;
    private static final int ACTIVE_TICKS = 30;
    private static final int EFFECT_INTERVAL = 5;

    private final SpiritMachineFluidTank tank =
            new SpiritMachineFluidTank(1, CAPACITY, (slot, fluid) -> fluid != Fluids.EMPTY, this::setChanged);
    private final ResourceHandler<FluidResource> inputHandler = new ResourceHandler<>() {
        @Override public int size() { return tank.size(); }
        @Override public FluidResource getResource(int slot) { return tank.getResource(slot); }
        @Override public long getAmountAsLong(int slot) { return tank.getAmountAsLong(slot); }
        @Override public long getCapacityAsLong(int slot, FluidResource resource) {
            return tank.getCapacityAsLong(slot, resource);
        }
        @Override public boolean isValid(int slot, FluidResource resource) {
            return tank.isValid(slot, resource);
        }

        @Override
        public int insert(int slot, FluidResource resource, int amount,
                net.neoforged.neoforge.transfer.transaction.TransactionContext transaction) {
            int inserted = tank.insert(slot, resource, amount, transaction);
            if (inserted > 0) markActive(resource.getFluid(), getBlockState().getValue(SpiritFluidPumpBlock.FACING));
            return inserted;
        }

        @Override
        public int extract(int slot, FluidResource resource, int amount,
                net.neoforged.neoforge.transfer.transaction.TransactionContext transaction) {
            return 0;
        }
    };
    private final ResourceHandler<FluidResource> outputHandler =
            new SidedFluidHandler(tank, () -> FluidSideMode.OUTPUT);
    private int activeTicks;
    private Fluid activeFluid = Fluids.EMPTY;
    private Direction activeInputDirection = Direction.DOWN;

    public SpiritFluidPumpBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPIRIT_FLUID_PUMP.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritFluidPumpBlockEntity pump) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        pump.tickActivity(serverLevel);
        if (serverLevel.getGameTime() % PUMP_INTERVAL != 0L) return;
        Fluid pumpedFluid = pump.tryPump(serverLevel);
        if (pumpedFluid != Fluids.EMPTY) {
            pump.markActive(pumpedFluid, Direction.DOWN);
            setChanged(level, pos, state);
        }
    }

    public ResourceHandler<FluidResource> fluidHandler(@Nullable Direction side) {
        if (side == null) return tank;
        if (side != null && side == getBlockState().getValue(SpiritFluidPumpBlock.FACING)) {
            return inputHandler;
        }
        return outputHandler;
    }

    public int amount() {
        return tank.amount(0);
    }

    public Component fluidName() {
        FluidResource resource = tank.getResource(0);
        return resource.isEmpty()
                ? Component.translatable("tooltip.yichederrpg.spirit_fluid_tank.empty")
                : resource.getFluid().getDescription();
    }

    private Fluid tryPump(ServerLevel level) {
        if (tank.amount(0) >= CAPACITY) return Fluids.EMPTY;
        BlockPos sourcePos = worldPosition.below();
        BlockState sourceState = level.getBlockState(sourcePos);
        if (CauldronFluidContent.getForBlock(sourceState.getBlock()) != null) {
            FluidResource before = tank.getResource(0);
            if (pumpCauldron(level, sourcePos)) {
                FluidResource after = tank.getResource(0);
                return after.isEmpty() ? before.getFluid() : after.getFluid();
            }
        }
        return pumpWorldSource(level, sourcePos, sourceState);
    }

    private boolean pumpCauldron(ServerLevel level, BlockPos sourcePos) {
        ResourceHandler<FluidResource> source =
                level.getCapability(Capabilities.Fluid.BLOCK, sourcePos, Direction.UP);
        if (source == null) return false;
        int maxMove = Math.min(BUCKET_VOLUME, CAPACITY - tank.amount(0));
        if (maxMove <= 0) return false;
        try (Transaction transaction = Transaction.openRoot()) {
            int moved = ResourceHandlerUtil.move(source, tank, resource -> true, maxMove, transaction);
            if (moved <= 0) return false;
            transaction.commit();
            return true;
        }
    }

    private Fluid pumpWorldSource(ServerLevel level, BlockPos sourcePos, BlockState sourceState) {
        if (!(sourceState.getBlock() instanceof LiquidBlock)) return Fluids.EMPTY;
        FluidState fluidState = sourceState.getFluidState();
        if (fluidState.isEmpty() || !fluidState.isSource() || CAPACITY - tank.amount(0) < BUCKET_VOLUME) {
            return Fluids.EMPTY;
        }

        Fluid fluid = fluidState.getType();
        FluidResource resource = FluidResource.of(fluid);
        try (Transaction transaction = Transaction.openRoot()) {
            int inserted = tank.insert(0, resource, BUCKET_VOLUME, transaction);
            if (inserted != BUCKET_VOLUME) return Fluids.EMPTY;
            transaction.commit();
        }

        if (fluid != Fluids.WATER || !isInfiniteWaterSource(level, sourcePos)) {
            level.setBlockAndUpdate(sourcePos, Blocks.AIR.defaultBlockState());
        }
        return fluid;
    }

    private void markActive(Fluid fluid, Direction inputDirection) {
        if (fluid == Fluids.EMPTY) return;
        activeTicks = ACTIVE_TICKS;
        activeFluid = fluid;
        activeInputDirection = inputDirection;
        if (level instanceof ServerLevel serverLevel) setActiveState(serverLevel, true);
    }

    private void tickActivity(ServerLevel level) {
        if (activeTicks <= 0) {
            setActiveState(level, false);
            return;
        }
        if (level.getGameTime() % EFFECT_INTERVAL == 0L) spawnFlowEffects(level);
        activeTicks--;
        if (activeTicks == 0) setActiveState(level, false);
    }

    private void setActiveState(ServerLevel level, boolean active) {
        BlockState state = getBlockState();
        if (state.getValue(SpiritFluidPumpBlock.ACTIVE) == active) return;
        level.setBlock(worldPosition, state.setValue(SpiritFluidPumpBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
    }

    private void spawnFlowEffects(ServerLevel level) {
        ParticleOptions particle = flowParticle(activeFluid);
        Direction input = activeInputDirection;
        spawnDirectionalParticle(level, particle, input, true);

        for (Direction direction : Direction.values()) {
            if (direction == input || !(level.getBlockEntity(worldPosition.relative(direction))
                    instanceof SpiritFluidPipeBlockEntity)) {
                continue;
            }
            spawnDirectionalParticle(level, particle, direction, false);
        }
    }

    private void spawnDirectionalParticle(
            ServerLevel level, ParticleOptions particle, Direction direction, boolean inward) {
        double sign = inward ? -1.0D : 1.0D;
        double x = worldPosition.getX() + 0.5D + direction.getStepX() * 0.62D;
        double y = worldPosition.getY() + 0.5D + direction.getStepY() * 0.62D;
        double z = worldPosition.getZ() + 0.5D + direction.getStepZ() * 0.62D;
        level.sendParticles(particle, x, y, z, 0,
                direction.getStepX() * 0.08D * sign,
                direction.getStepY() * 0.08D * sign + 0.01D,
                direction.getStepZ() * 0.08D * sign,
                1.0D);
    }

    private static ParticleOptions flowParticle(Fluid fluid) {
        if (fluid == Fluids.WATER) return ParticleTypes.SPLASH;
        if (fluid == Fluids.LAVA) return ParticleTypes.FLAME;
        return ParticleTypes.END_ROD;
    }

    private static boolean isInfiniteWaterSource(ServerLevel level, BlockPos sourcePos) {
        int adjacentSources = 0;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            FluidState adjacent = level.getFluidState(sourcePos.relative(direction));
            if (adjacent.isSource() && adjacent.getType() == Fluids.WATER) adjacentSources++;
        }
        return adjacentSources >= 2;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        tank.deserialize(input.childOrEmpty("Fluid"));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        tank.serialize(output.child("Fluid"));
    }
}
