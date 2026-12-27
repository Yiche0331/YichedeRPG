package com.yichede.yichederrpg.blockentity;

import com.yichede.yichederrpg.menu.HerbEssenceExtractorMenu;
import com.yichede.yichederrpg.hubraid.HubRaidManager;
import com.yichede.yichederrpg.registry.ModBlockEntities;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.spiritpool.HubSpiritPoolSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;

@SuppressWarnings({"null", "MissingNullability"})
public class HerbEssenceExtractorBlockEntity extends com.yichede.yichederrpg.machine.SpiritMachineBlockEntity implements WorldlyContainer {
    public static final int INPUT_START = 0;
    public static final int INPUT_COUNT = 6;
    public static final int SLOT_OUTPUT = INPUT_START + INPUT_COUNT;
    public static final int SLOT_FUEL = SLOT_OUTPUT + 1;
    public static final int SLOT_COUNT = SLOT_FUEL + 1;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_FUEL = 3;
    public static final int DATA_MAX_FUEL = 4;
    public static final int DATA_COUNT = 5;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_EXTRACTING = 1;
    public static final int STATUS_MISSING_HERBS = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_MISSING_FUEL = 4;

    private static final int LOCAL_FUEL_EXTRACT_TICKS = 100;
    private static final int SHARED_POOL_EXTRACT_TICKS = 250;
    private static final int HERBS_PER_ESSENCE = 16;
    private static final int WHEAT_PER_POWDER = 4;
    private static final int POTATOES_PER_GEL = 4;
    private static final int CARROTS_PER_EXTRACT = 12;
    private static final int SHARED_FUEL_REQUEST_TICKS = 200;
    private static final int INVENTORY_VERSION = 2;
    private static final int LEGACY_SLOT_OUTPUT = 4;
    private static final int LEGACY_SLOT_FUEL = 5;
    private static final int[] INPUT_SLOTS = new int[]{0, 1, 2, 3, 4, 5};
    private static final int[] OUTPUT_SLOTS = new int[]{SLOT_OUTPUT};
    private static final int[] INSERT_SLOTS = new int[]{0, 1, 2, 3, 4, 5, SLOT_FUEL};

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private int progress;
    private int status = STATUS_IDLE;
    private int fuelTicks;
    private int maxFuelTicks;
    private int activeExtractTicks = LOCAL_FUEL_EXTRACT_TICKS;

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> activeExtractTicks;
                case DATA_STATUS -> status;
                case DATA_FUEL -> fuelTicks;
                case DATA_MAX_FUEL -> maxFuelTicks;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case DATA_PROGRESS -> progress = value;
                case DATA_STATUS -> status = value;
                case DATA_FUEL -> fuelTicks = value;
                case DATA_MAX_FUEL -> maxFuelTicks = value;
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public HerbEssenceExtractorBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.HERB_ESSENCE_EXTRACTOR.get(), pos, blockState);
    }

    @Override public String machineModelId(){return "herb_essence_extractor";}

    public static void serverTick(Level level, BlockPos pos, BlockState state, HerbEssenceExtractorBlockEntity extractor) {
        if (level.isClientSide()) return;
        extractor.beginVisualTick();
        if (extractor.tickExtraction()) {
            setChanged(level, pos, state);
        }
        extractor.finishVisualTick();
    }

    public ContainerData dataAccess() {
        return dataAccess;
    }

    public static boolean isExtractableHerb(ItemStack stack) {
        return isAlchemyHerb(stack)
                || stack.is(Items.WHEAT)
                || stack.is(Items.POTATO)
                || stack.is(Items.CARROT);
    }

    private static boolean isAlchemyHerb(ItemStack stack) {
        return stack.is(ModItems.BLOODBUD_HERB.get())
                || stack.is(ModItems.MANADEW_FLOWER.get())
                || stack.is(ModItems.WINDBREATH_HERB.get())
                || stack.is(ModItems.SPIRITROOT_HERB.get())
                || stack.is(ModItems.EMBERCAP_FUNGUS.get())
                || stack.is(ModItems.FROSTLOTUS_FLOWER.get())
                || stack.is(ModItems.THUNDERVEIN_HERB.get())
                || stack.is(ModItems.MOONSHADE_LEAF.get())
                || stack.is(ModItems.SUNFLARE_BLOSSOM.get())
                || stack.is(ModItems.EARTHMARROW_ROOT.get())
                || stack.is(ModItems.JADEHEART_HERB.get())
                || stack.is(ModItems.SOULBLOOM_ORCHID.get());
    }

    public static boolean isFuel(ItemStack stack) {
        return SpiritStoneItem.fuelTicks(stack) > 0;
    }

    private boolean tickExtraction() {
        int oldProgress = progress;
        int oldStatus = status;
        int oldFuelTicks = fuelTicks;
        int oldMaxFuelTicks = maxFuelTicks;
        int oldActiveExtractTicks = activeExtractTicks;

        ExtractionRecipe recipe = currentRecipe();
        if (recipe == null) {
            resetProgress(STATUS_MISSING_HERBS);
            return changed(oldProgress, oldStatus, oldFuelTicks, oldMaxFuelTicks, oldActiveExtractTicks);
        }
        if (!canOutput(recipe.outputItem())) {
            resetProgress(STATUS_OUTPUT_FULL);
            return changed(oldProgress, oldStatus, oldFuelTicks, oldMaxFuelTicks, oldActiveExtractTicks);
        }
        if (!ensureFuel()) {
            resetProgress(STATUS_MISSING_FUEL);
            return changed(oldProgress, oldStatus, oldFuelTicks, oldMaxFuelTicks, oldActiveExtractTicks);
        }

        status = STATUS_EXTRACTING;
        if (!HubRaidManager.canAdvanceSpiritPoweredWork(level, worldPosition)) {
            return changed(oldProgress, oldStatus, oldFuelTicks, oldMaxFuelTicks, oldActiveExtractTicks);
        }
        recordWork();
        progress++;
        consumeFuelTick();
        if (level instanceof ServerLevel serverLevel && progress % 20 == 0) {
            BlockPos pos = getBlockPos();
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    pos.getX() + 0.5D, pos.getY() + 0.95D, pos.getZ() + 0.5D,
                    3, 0.25D, 0.15D, 0.25D, 0.01D);
        }

        if (progress >= activeExtractTicks) {
            consumeIngredients(recipe);
            addOutput(recipe.outputItem());
            progress = 0;
            if (level != null) {
                level.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.55F, 1.25F);
            }
        }
        return changed(oldProgress, oldStatus, oldFuelTicks, oldMaxFuelTicks, oldActiveExtractTicks);
    }

    private void resetProgress(int newStatus) {
        progress = 0;
        status = newStatus;
    }

    private boolean changed(int oldProgress, int oldStatus, int oldFuelTicks, int oldMaxFuelTicks, int oldActiveExtractTicks) {
        return oldProgress != progress
                || oldStatus != status
                || oldFuelTicks != fuelTicks
                || oldMaxFuelTicks != maxFuelTicks
                || oldActiveExtractTicks != activeExtractTicks;
    }

    private boolean ensureFuel() {
        if (fuelTicks > 0) {
            return true;
        }
        ItemStack fuel = items.get(SLOT_FUEL);
        int burnTicks = SpiritStoneItem.fuelTicks(fuel);
        if (burnTicks > 0) {
            fuel.shrink(1);
            fuelTicks = burnTicks;
            maxFuelTicks = burnTicks;
            if (progress <= 0) {
                activeExtractTicks = LOCAL_FUEL_EXTRACT_TICKS;
            }
            return true;
        }

        if (level != null) {
            int sharedFuel = HubSpiritPoolSavedData.extractFuel(level, SHARED_FUEL_REQUEST_TICKS);
            if (sharedFuel > 0) {
                fuelTicks = sharedFuel;
                maxFuelTicks = sharedFuel;
                if (progress <= 0) {
                    activeExtractTicks = SHARED_POOL_EXTRACT_TICKS;
                }
                return true;
            }
        }
        maxFuelTicks = 0;
        if (progress <= 0) {
            activeExtractTicks = LOCAL_FUEL_EXTRACT_TICKS;
        }
        return false;
    }

    private void consumeFuelTick() {
        if (fuelTicks > 0) {
            fuelTicks--;
        }
        if (fuelTicks <= 0 && items.get(SLOT_FUEL).isEmpty()) {
            maxFuelTicks = 0;
        }
    }

    @Nullable
    private ExtractionRecipe currentRecipe() {
        ExtractionRecipe firstReady = null;
        for (ExtractionRecipe recipe : new ExtractionRecipe[]{
                new ExtractionRecipe(Items.WHEAT, WHEAT_PER_POWDER, ModItems.WHEAT_SPIRIT_POWDER.get()),
                new ExtractionRecipe(Items.POTATO, POTATOES_PER_GEL, ModItems.POTATO_STARCH_GEL.get()),
                new ExtractionRecipe(Items.CARROT, CARROTS_PER_EXTRACT, ModItems.BRIGHT_EYE_EXTRACT.get()),
                new ExtractionRecipe(null, HERBS_PER_ESSENCE, ModItems.HERB_ESSENCE.get())
        }) {
            if (!hasIngredients(recipe)) {
                continue;
            }
            if (firstReady == null) {
                firstReady = recipe;
            }
            if (canOutput(recipe.outputItem())) {
                return recipe;
            }
        }
        return firstReady;
    }

    private boolean hasIngredients(ExtractionRecipe recipe) {
        return matchingIngredientCount(recipe) >= recipe.inputCount();
    }

    private int matchingIngredientCount(ExtractionRecipe recipe) {
        int count = 0;
        for (int i = INPUT_START; i < INPUT_START + INPUT_COUNT; i++) {
            ItemStack stack = items.get(i);
            if (recipe.matches(stack)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private void consumeIngredients(ExtractionRecipe recipe) {
        int remaining = recipe.inputCount();
        for (int i = INPUT_START; i < INPUT_START + INPUT_COUNT && remaining > 0; i++) {
            ItemStack stack = items.get(i);
            if (!recipe.matches(stack)) {
                continue;
            }
            int used = Math.min(remaining, stack.getCount());
            stack.shrink(used);
            remaining -= used;
        }
    }

    private boolean canOutput(Item outputItem) {
        ItemStack output = items.get(SLOT_OUTPUT);
        return output.isEmpty()
                || (output.is(outputItem) && output.getCount() < output.getMaxStackSize());
    }

    private void addOutput(Item outputItem) {
        ItemStack output = items.get(SLOT_OUTPUT);
        if (output.isEmpty()) {
            items.set(SLOT_OUTPUT, new ItemStack(outputItem));
        } else {
            output.grow(1);
        }
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.yichederrpg.herb_essence_extractor");
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public int getContainerSize() {
        return SLOT_COUNT;
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new HerbEssenceExtractorMenu(id, inventory, this, dataAccess);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        boolean legacyInventory = input.getInt("InventoryVersion").orElse(0) < INVENTORY_VERSION;
        ContainerHelper.loadAllItems(input, items);
        if (legacyInventory) {
            ItemStack legacyOutput = items.get(LEGACY_SLOT_OUTPUT);
            ItemStack legacyFuel = items.get(LEGACY_SLOT_FUEL);
            items.set(LEGACY_SLOT_OUTPUT, ItemStack.EMPTY);
            items.set(LEGACY_SLOT_FUEL, ItemStack.EMPTY);
            if (!legacyOutput.isEmpty()) {
                items.set(SLOT_OUTPUT, legacyOutput);
            }
            if (!legacyFuel.isEmpty()) {
                items.set(SLOT_FUEL, legacyFuel);
            }
        }
        progress = input.getIntOr("Progress", 0);
        status = input.getIntOr("Status", STATUS_IDLE);
        fuelTicks = input.getIntOr("FuelTicks", 0);
        maxFuelTicks = input.getIntOr("MaxFuelTicks", 0);
        activeExtractTicks = normalizeExtractTicks(input.getInt("ActiveExtractTicks")
                .orElse(LOCAL_FUEL_EXTRACT_TICKS));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("InventoryVersion", INVENTORY_VERSION);
        output.putInt("Progress", progress);
        output.putInt("Status", status);
        output.putInt("FuelTicks", fuelTicks);
        output.putInt("MaxFuelTicks", maxFuelTicks);
        output.putInt("ActiveExtractTicks", activeExtractTicks);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_FUEL) {
            return isFuel(stack);
        }
        return slot >= INPUT_START && slot < INPUT_START + INPUT_COUNT && isExtractableHerb(stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? OUTPUT_SLOTS : INSERT_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) {
        return slot != SLOT_OUTPUT && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return slot == SLOT_OUTPUT;
    }



    private static int normalizeExtractTicks(int ticks) {
        return ticks == SHARED_POOL_EXTRACT_TICKS ? SHARED_POOL_EXTRACT_TICKS : LOCAL_FUEL_EXTRACT_TICKS;
    }



    private record ExtractionRecipe(@Nullable Item inputItem, int inputCount, Item outputItem) {
        private boolean matches(ItemStack stack) {
            return inputItem == null ? isAlchemyHerb(stack) : stack.is(inputItem);
        }
    }
}
