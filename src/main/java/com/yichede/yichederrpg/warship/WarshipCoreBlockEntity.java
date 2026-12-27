package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.machine.SpiritMachineFluidTank;
import com.yichede.yichederrpg.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@SuppressWarnings({"null", "MissingNullability"})
public final class WarshipCoreBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int BASE_FLUID_CAPACITY = 500_000;
    public static final int BASE_FUEL_SLOTS = 9;
    public static final int SLOTS_PER_RACK = 9;
    public static final int MAX_RACKS = 4;
    public static final int MAX_FUEL_SLOTS = BASE_FUEL_SLOTS + SLOTS_PER_RACK * MAX_RACKS;
    public static final int MAX_TANKS = 8;
    public static final int FLUID_PER_ENERGY = 10;

    public static final int DATA_FLUID = 0;
    public static final int DATA_CAPACITY = 1;
    public static final int DATA_ACTIVE_SLOTS = 2;
    public static final int DATA_TANKS = 3;
    public static final int DATA_RACKS = 4;
    public static final int DATA_PRIORITY = 5;
    public static final int DATA_MASS = 6;
    public static final int DATA_THRUST = 7;
    public static final int DATA_REQUIRED_THRUST = 8;
    public static final int DATA_ENGINES = 9;
    public static final int DATA_ENERGY = 10;
    public static final int DATA_SCAN_STATUS = 11;
    public static final int DATA_HAS_ISSUE = 12;
    public static final int DATA_ISSUE_X = 13;
    public static final int DATA_ISSUE_Y = 14;
    public static final int DATA_ISSUE_Z = 15;
    public static final int DATA_STATE = 16, DATA_INTEGRITY = 17, DATA_MAX_INTEGRITY = 18,
            DATA_SHIELD = 19, DATA_MAX_SHIELD = 20, DATA_FLIGHT_DRAW = 21, DATA_BOOST_DRAW = 22,
            DATA_SHIELD_DRAW = 23, DATA_WEAPON_DRAW = 24, DATA_USABLE_ENERGY = 25, DATA_ENDURANCE = 26,
            DATA_REPORT_COUNT = 27, DATA_REPORT_INDEX = 28, DATA_REPORT_STATUS = 29, DATA_REPORT_LAYER = 30,
            DATA_REPORT_X = 31, DATA_REPORT_Y = 32, DATA_REPORT_Z = 33, DATA_REPORT_BLOCK = 34;
    public static final int DATA_COUNT = 35;
    private final int[] telemetry = new int[11];
    private List<WarshipScanResult.Issue> diagnostics = List.of();
    public List<WarshipScanResult.Issue> diagnostics() { return diagnostics; }
    public void updateTelemetry(int state, int integrity, int maximum, int shield, int maxShield,
            WarshipEnergyMonitor monitor, int usable, int mass, int thrust, int engines, List<WarshipScanResult.Issue> report) {
        int[] values = {state, integrity, maximum, shield, maxShield, monitor.rate(0), monitor.rate(1),
                monitor.rate(2), monitor.rate(3), usable, WarshipOperationalRules.enduranceSeconds(usable, monitor.total())};
        System.arraycopy(values, 0, telemetry, 0, values.length);
        lastMass = mass; lastThrust = thrust; lastEngineCount = engines;
        lastRequiredThrust = (int) Math.ceil(mass * WarshipConstants.MIN_THRUST_RATIO);
        diagnostics = List.copyOf(report);
    }

    private NonNullList<ItemStack> fuelItems = NonNullList.withSize(MAX_FUEL_SLOTS, ItemStack.EMPTY);
    private final SpiritMachineFluidTank coreTank = new SpiritMachineFluidTank(
            1, BASE_FLUID_CAPACITY,
            (slot, fluid) -> fluid == ModFluids.SPIRIT_LIQUID.get(), this::setChanged);
    private final List<BlockPos> linkedTankPositions = new ArrayList<>();
    private final ResourceHandler<FluidResource> aggregateFluid = new AggregateFluidHandler();
    private int rackCount;
    private WarshipFuelPriority fuelPriority = WarshipFuelPriority.FLUID_FIRST;
    private UUID previewOwner;
    private long previewFingerprint;
    private long previewExpiresAt;
    private UUID attachedShipId;
    private int lastMass;
    private int lastThrust;
    private int lastRequiredThrust;
    private int lastEngineCount;
    private int activeEnergyBuffer;
    private int lastScanStatus = -1;
    private BlockPos lastIssuePos;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (index == DATA_USABLE_ENERGY && attachedShipId == null) return usableEnergyUnits();
            if (index >= DATA_STATE && index <= DATA_ENDURANCE) return telemetry[index - DATA_STATE];
            return switch (index) {
                case DATA_FLUID -> totalFluid();
                case DATA_CAPACITY -> totalFluidCapacity();
                case DATA_ACTIVE_SLOTS -> activeFuelSlots();
                case DATA_TANKS -> linkedTankPositions.size();
                case DATA_RACKS -> rackCount;
                case DATA_PRIORITY -> fuelPriority.ordinal();
                case DATA_MASS -> lastMass;
                case DATA_THRUST -> lastThrust;
                case DATA_REQUIRED_THRUST -> lastRequiredThrust;
                case DATA_ENGINES -> lastEngineCount;
                case DATA_SCAN_STATUS -> attachedShipId == null ? lastScanStatus : -2;
                case DATA_HAS_ISSUE -> attachedShipId == null && lastIssuePos != null ? 1 : 0;
                case DATA_ISSUE_X -> lastIssuePos == null ? 0 : lastIssuePos.getX();
                case DATA_ISSUE_Y -> lastIssuePos == null ? 0 : lastIssuePos.getY();
                case DATA_ISSUE_Z -> lastIssuePos == null ? 0 : lastIssuePos.getZ();
                case DATA_ENERGY -> (int) Math.min(Integer.MAX_VALUE,
                        (long) availableEnergyUnits() + activeEnergyBuffer);
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            if (index == DATA_PRIORITY) {
                fuelPriority = WarshipFuelPriority.byId(value);
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public WarshipCoreBlockEntity(BlockPos pos, BlockState state) {
        super(WarshipContent.CORE_BLOCK_ENTITY.get(), pos, state);
    }

    public ContainerData dataAccess() {
        return data;
    }

    public ResourceHandler<FluidResource> fluidHandler() {
        return aggregateFluid;
    }

    public int activeFuelSlots() {
        return BASE_FUEL_SLOTS + rackCount * SLOTS_PER_RACK;
    }

    public int tankCount() {
        return linkedTankPositions.size();
    }

    public int rackCount() {
        return rackCount;
    }

    public int totalFluidCapacity() {
        return BASE_FLUID_CAPACITY + linkedTankPositions.size() * WarshipFuelTankBlockEntity.CAPACITY;
    }

    public int totalFluid() {
        long total = coreTank.getAmountAsLong(0);
        for (WarshipFuelTankBlockEntity tank : linkedTanks()) {
            total += tank.localTank().getAmountAsLong(0);
        }
        return (int) Math.min(Integer.MAX_VALUE, total);
    }

    public int availableEnergyUnits() {
        long total = totalFluid() / FLUID_PER_ENERGY;
        for (int slot = 0; slot < activeFuelSlots(); slot++) {
            ItemStack stack = fuelItems.get(slot);
            total += (long) SpiritStoneItem.fuelTicks(stack) * stack.getCount();
        }
        return (int) Math.min(Integer.MAX_VALUE, total);
    }

    public boolean hasFuel() {
        return usableEnergyUnits() > 0;
    }

    public int usableEnergyUnits() {
        if (fuelPriority == WarshipFuelPriority.FLUID_ONLY) return totalFluid() / FLUID_PER_ENERGY;
        if (fuelPriority == WarshipFuelPriority.STONE_ONLY) {
            long energy = 0;
            for (int slot = 0; slot < activeFuelSlots(); slot++)
                energy += (long) SpiritStoneItem.fuelTicks(fuelItems.get(slot)) * fuelItems.get(slot).getCount();
            return (int) Math.min(Integer.MAX_VALUE, energy);
        }
        return availableEnergyUnits();
    }

    public int provideEnergy(int requested) {
        int target = Math.max(1, requested);
        int provided = switch (fuelPriority) {
            case FLUID_FIRST -> {
                int fluid = consumeFluidEnergy(target);
                yield fluid > 0 ? fluid : consumeOneStone();
            }
            case STONE_FIRST -> {
                int stone = consumeOneStone();
                yield stone > 0 ? stone : consumeFluidEnergy(target);
            }
            case FLUID_ONLY -> consumeFluidEnergy(target);
            case STONE_ONLY -> consumeOneStone();
        };
        if (provided > 0) {
            setChanged();
        }
        return provided;
    }

    public boolean insertOneStone(ItemStack held) {
        if (SpiritStoneItem.fuelTicks(held) <= 0) {
            return false;
        }
        for (int slot = 0; slot < activeFuelSlots(); slot++) {
            ItemStack current = fuelItems.get(slot);
            if (current.isEmpty()) {
                fuelItems.set(slot, held.copyWithCount(1));
                held.shrink(1);
                setChanged();
                return true;
            }
            if (ItemStack.isSameItemSameComponents(current, held)
                    && current.getCount() < current.getMaxStackSize()) {
                current.grow(1);
                held.shrink(1);
                setChanged();
                return true;
            }
        }
        return false;
    }

    private int consumeOneStone() {
        for (int slot = 0; slot < activeFuelSlots(); slot++) {
            ItemStack stack = fuelItems.get(slot);
            int energy = SpiritStoneItem.fuelTicks(stack);
            if (energy > 0) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    fuelItems.set(slot, ItemStack.EMPTY);
                }
                return energy;
            }
        }
        return 0;
    }

    private int consumeFluidEnergy(int requested) {
        int energy = Math.min(requested, totalFluid() / FLUID_PER_ENERGY);
        int remainingMb = energy * FLUID_PER_ENERGY;
        if (remainingMb <= 0) {
            return 0;
        }
        FluidResource spiritLiquid = FluidResource.of(ModFluids.SPIRIT_LIQUID.get());
        try (Transaction transaction = Transaction.openRoot()) {
            remainingMb -= coreTank.extract(0, spiritLiquid, remainingMb, transaction);
            for (WarshipFuelTankBlockEntity tank : linkedTanks()) {
                if (remainingMb <= 0) {
                    break;
                }
                remainingMb -= tank.localTank().extract(0, spiritLiquid, remainingMb, transaction);
            }
            if (remainingMb == 0) {
                transaction.commit();
                return energy;
            }
        }
        return 0;
    }

    public void configureModules(List<BlockPos> tanks, int racks) {
        List<BlockPos> normalizedTanks = tanks == null ? List.of() : tanks.stream()
                .distinct().limit(MAX_TANKS).map(BlockPos::immutable).toList();
        int normalizedRacks = Math.max(0, Math.min(MAX_RACKS, racks));
        if (linkedTankPositions.equals(normalizedTanks) && rackCount == normalizedRacks) {
            for (WarshipFuelTankBlockEntity tank : linkedTanks()) {
                tank.linkTo(worldPosition);
            }
            return;
        }
        for (WarshipFuelTankBlockEntity tank : linkedTanks()) {
            tank.linkTo(null);
        }
        linkedTankPositions.clear();
        linkedTankPositions.addAll(normalizedTanks);
        rackCount = normalizedRacks;
        for (WarshipFuelTankBlockEntity tank : linkedTanks()) {
            tank.linkTo(worldPosition);
        }
        setChanged();
    }

    public boolean canReduceTo(int tanks, int racks) {
        int remainingCapacity = BASE_FLUID_CAPACITY
                + Math.max(0, Math.min(MAX_TANKS, tanks)) * WarshipFuelTankBlockEntity.CAPACITY;
        if (totalFluid() > remainingCapacity) {
            return false;
        }
        return compactedFuel(racks) != null;
    }

    private List<ItemStack> compactedFuel(int racks) {
        int slots = BASE_FUEL_SLOTS + Math.max(0, Math.min(MAX_RACKS, racks)) * SLOTS_PER_RACK;
        return WarshipRefitRules.compact(fuelItems, slots, getMaxStackSize());
    }

    public boolean compactFuelForRacks(int racks) {
        List<ItemStack> packed = compactedFuel(racks);
        if (packed == null) return false;
        for (int slot = 0; slot < fuelItems.size(); slot++)
            fuelItems.set(slot, slot < packed.size() ? packed.get(slot) : ItemStack.EMPTY);
        setChanged();
        return true;
    }

    public boolean evacuateTank(BlockPos targetPos) {
        if (level == null || !(level.getBlockEntity(targetPos) instanceof WarshipFuelTankBlockEntity target)) {
            return true;
        }
        int amount = target.amount();
        if (amount <= 0) {
            return true;
        }
        FluidResource spiritLiquid = FluidResource.of(ModFluids.SPIRIT_LIQUID.get());
        try (Transaction transaction = Transaction.openRoot()) {
            int extracted = target.localTank().extract(0, spiritLiquid, amount, transaction);
            int remaining = extracted;
            remaining -= coreTank.insert(0, spiritLiquid, remaining, transaction);
            for (WarshipFuelTankBlockEntity tank : linkedTanks()) {
                if (remaining <= 0) {
                    break;
                }
                if (tank.getBlockPos().equals(targetPos)) {
                    continue;
                }
                remaining -= tank.localTank().insert(0, spiritLiquid, remaining, transaction);
            }
            if (remaining == 0) {
                transaction.commit();
                setChanged();
                return true;
            }
        }
        return false;
    }

    private List<WarshipFuelTankBlockEntity> linkedTanks() {
        List<WarshipFuelTankBlockEntity> tanks = new ArrayList<>(linkedTankPositions.size());
        if (level == null) {
            return tanks;
        }
        for (BlockPos pos : linkedTankPositions) {
            if (level.getBlockEntity(pos) instanceof WarshipFuelTankBlockEntity tank) {
                tanks.add(tank);
            }
        }
        return tanks;
    }

    public void updateScanStatus(WarshipScanResult scan) {
        if (scan == null) {
            return;
        }
        lastMass = scan.mass();
        lastThrust = scan.thrust();
        lastRequiredThrust = (int) Math.ceil(scan.mass() * WarshipConstants.MIN_THRUST_RATIO);
        lastEngineCount = scan.engineCount();
        lastScanStatus = scan.status().ordinal();
        lastIssuePos = scan.issuePos();
        diagnostics = scan.issues();
        telemetry[DATA_STATE - DATA_STATE] = -1;
        telemetry[DATA_USABLE_ENERGY - DATA_STATE] = usableEnergyUnits();
        telemetry[DATA_ENDURANCE - DATA_STATE] = -1;
    }

    public void cycleFuelPriority() {
        fuelPriority = fuelPriority.next();
        setChanged();
    }

    public void setActiveEnergyBuffer(int activeEnergyBuffer) {
        this.activeEnergyBuffer = Math.max(0, activeEnergyBuffer);
    }

    public WarshipFuelPriority fuelPriority() {
        return fuelPriority;
    }

    public void rememberPreview(UUID owner, long fingerprint, long expiresAt) {
        previewOwner = owner;
        previewFingerprint = fingerprint;
        previewExpiresAt = expiresAt;
        setChanged();
    }

    public boolean consumesMatchingPreview(UUID owner, long fingerprint, long gameTime) {
        boolean matches = owner.equals(previewOwner)
                && previewFingerprint == fingerprint
                && gameTime <= previewExpiresAt;
        if (matches) {
            clearPreview();
        }
        return matches;
    }

    public boolean hasMatchingPreview(UUID owner, long fingerprint, long gameTime) {
        return owner.equals(previewOwner)
                && previewFingerprint == fingerprint
                && gameTime <= previewExpiresAt;
    }

    public void clearPreview() {
        previewOwner = null;
        previewFingerprint = 0L;
        previewExpiresAt = 0L;
        setChanged();
    }

    public UUID attachedShipId() {
        return attachedShipId;
    }

    public void setAttachedShipId(UUID attachedShipId) {
        if (java.util.Objects.equals(this.attachedShipId, attachedShipId)) {
            return;
        }
        this.attachedShipId = attachedShipId;
        setChanged();
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.yichederrpg.spirit_warship_core");
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return fuelItems;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        fuelItems = items;
    }

    @Override
    public int getContainerSize() {
        return MAX_FUEL_SLOTS;
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new WarshipCoreMenu(id, inventory, this, data);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot >= 0 && slot < activeFuelSlots() && SpiritStoneItem.fuelTicks(stack) > 0;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        int[] slots = new int[activeFuelSlots()];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = i;
        }
        return slots;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return slot >= 0 && slot < activeFuelSlots();
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        fuelItems = NonNullList.withSize(MAX_FUEL_SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, fuelItems);
        coreTank.deserialize(input.childOrEmpty("Fluid"));
        fuelPriority = WarshipFuelPriority.byId(input.getIntOr("FuelPriority", 0));
        previewOwner = input.read("PreviewOwner", UUIDUtil.CODEC).orElse(null);
        previewFingerprint = input.getLongOr("PreviewFingerprint", 0L);
        previewExpiresAt = input.getLongOr("PreviewExpiresAt", 0L);
        attachedShipId = input.read("AttachedShip", UUIDUtil.CODEC).orElse(null);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, fuelItems);
        coreTank.serialize(output.child("Fluid"));
        output.putInt("FuelPriority", fuelPriority.ordinal());
        if (previewOwner != null) {
            output.store("PreviewOwner", UUIDUtil.CODEC, previewOwner);
        }
        output.putLong("PreviewFingerprint", previewFingerprint);
        output.putLong("PreviewExpiresAt", previewExpiresAt);
        if (attachedShipId != null) {
            output.store("AttachedShip", UUIDUtil.CODEC, attachedShipId);
        }
    }

    private ResourceHandler<FluidResource> handlerAt(int slot) {
        if (slot == 0) {
            return coreTank;
        }
        List<WarshipFuelTankBlockEntity> tanks = linkedTanks();
        int tankIndex = slot - 1;
        return tankIndex >= 0 && tankIndex < tanks.size() ? tanks.get(tankIndex).localTank() : null;
    }

    private final class AggregateFluidHandler implements ResourceHandler<FluidResource> {
        @Override
        public int size() {
            return 1 + linkedTanks().size();
        }

        @Override
        public FluidResource getResource(int slot) {
            ResourceHandler<FluidResource> handler = handlerAt(slot);
            return handler == null ? FluidResource.EMPTY : handler.getResource(0);
        }

        @Override
        public long getAmountAsLong(int slot) {
            ResourceHandler<FluidResource> handler = handlerAt(slot);
            return handler == null ? 0L : handler.getAmountAsLong(0);
        }

        @Override
        public long getCapacityAsLong(int slot, FluidResource resource) {
            ResourceHandler<FluidResource> handler = handlerAt(slot);
            return handler == null ? 0L : handler.getCapacityAsLong(0, resource);
        }

        @Override
        public boolean isValid(int slot, FluidResource resource) {
            ResourceHandler<FluidResource> handler = handlerAt(slot);
            return handler != null && handler.isValid(0, resource);
        }

        @Override
        public int insert(int slot, FluidResource resource, int amount, TransactionContext transaction) {
            ResourceHandler<FluidResource> handler = handlerAt(slot);
            return handler == null ? 0 : handler.insert(0, resource, amount, transaction);
        }

        @Override
        public int extract(int slot, FluidResource resource, int amount, TransactionContext transaction) {
            ResourceHandler<FluidResource> handler = handlerAt(slot);
            return handler == null ? 0 : handler.extract(0, resource, amount, transaction);
        }
    }

    private static final class UUIDUtil {
        private static final com.mojang.serialization.Codec<UUID> CODEC =
                com.mojang.serialization.Codec.STRING.xmap(UUID::fromString, UUID::toString);
    }
}
