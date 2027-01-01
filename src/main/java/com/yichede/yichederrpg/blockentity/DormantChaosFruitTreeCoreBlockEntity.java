package com.yichede.yichederrpg.blockentity;

import com.yichede.yichederrpg.block.DormantChaosFruitTreeCoreBlock;
import com.yichede.yichederrpg.chaos.ChaosFruitTreeGenerator;
import com.yichede.yichederrpg.item.AlchemyPillItem;
import com.yichede.yichederrpg.item.ChaosGourdItem;
import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.menu.AwakenedChaosFruitTreeCoreMenu;
import com.yichede.yichederrpg.menu.DormantChaosFruitTreeCoreMenu;
import com.yichede.yichederrpg.menu.GrownChaosFruitTreeCoreMenu;
import com.yichede.yichederrpg.registry.ModBlockEntities;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.registry.ModParticles;
import com.yichede.yichederrpg.spiritpool.HubSpiritPoolSavedData;
import com.yichede.yichederrpg.spiritpool.SpiritPoolTier;
import com.yichede.yichederrpg.spiritvein.SpiritVein;
import com.yichede.yichederrpg.spiritvein.SpiritVeinSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;
import java.util.Optional;

@SuppressWarnings({"null", "MissingNullability"})
public class DormantChaosFruitTreeCoreBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int SLOT_NUTRIENT = 0;
    public static final int GROWN_INPUT_START = 0;
    public static final int GROWN_INPUT_COUNT = 9;
    public static final int SLOT_COUNT = 9;

    public static final int DATA_NUTRIENTS = 0;
    public static final int DATA_REQUIRED_NUTRIENTS = 1;
    public static final int DATA_POOL_LEVEL = 2;
    public static final int DATA_AWAKENED = 3;
    public static final int DATA_VITAL = 4;
    public static final int DATA_CULTIVATION_NUTRIENTS = 5;
    public static final int DATA_REQUIRED_CULTIVATION_NUTRIENTS = 6;
    public static final int DATA_POOL_LIQUID = 7;
    public static final int DATA_POOL_CAPACITY = 8;
    public static final int DATA_UPKEEP_INTERVAL_SECONDS = 9;
    public static final int DATA_UPKEEP_LIQUID_COST = 10;
    public static final int DATA_GROWN = 11;
    public static final int DATA_FRUIT_NUTRIENTS = 12;
    public static final int DATA_REQUIRED_FRUIT_NUTRIENTS = 13;
    public static final int DATA_LAST_FRUIT_COUNT = 14;
    public static final int DATA_WILD = 15;
    public static final int DATA_UPKEEP_NUTRIENT_GAIN = 16;
    public static final int DATA_COUNT = 17;

    public static final int REQUIRED_NUTRIENTS = 1_000;
    public static final int REQUIRED_CULTIVATION_NUTRIENTS = 5_000;
    public static final int REQUIRED_FRUIT_NUTRIENTS = 150_000;
    public static final int REQUIRED_SAPLING_NUTRIENTS = 300_000;
    public static final int REQUIRED_SAPLING_DAO_FRUITS = 1;
    public static final int REQUIRED_SAPLING_CHAOS_ESSENCE = 1;
    public static final int REQUIRED_SAPLING_HIGH_PURITY_POWDER = 64;
    public static final int WILD_REQUIRED_SAPLING_NUTRIENTS = 450_000;
    public static final int WILD_REQUIRED_SAPLING_DAO_FRUITS = 2;
    public static final int WILD_REQUIRED_SAPLING_CHAOS_ESSENCE = 2;
    public static final int WILD_REQUIRED_SAPLING_HIGH_PURITY_POWDER = 96;
    public static final int UPKEEP_INTERVAL_TICKS = 1_200;
    public static final int UPKEEP_LIQUID_COST = 200;
    public static final int UPKEEP_NUTRIENT_GAIN = 100;
    public static final int WILD_AMBIENT_NUTRIENT_GAIN = 20;
    public static final int WILD_UPKEEP_AURA_COST = 30;
    public static final double WILD_VEIN_SEARCH_RADIUS = 128.0D;
    public static final int SPIRIT_NUTRIENT_BONUS_PERCENT = 50;

    private static final int[] INSERT_SLOTS = new int[]{
            0, 1, 2, 3, 4, 5, 6, 7, 8
    };
    private static final int[] EMPTY_SLOTS = new int[0];

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private int nutrients;
    private int cultivationNutrients;
    private int fruitNutrients;
    private int lastFruitCount;
    private boolean layeredCrown;
    private int cachedPoolLevel;
    private int cachedPoolLiquid;
    private int cachedPoolCapacity;
    private long lastUpkeepGameTime;
    private String boundSpiritVeinId = "";

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_NUTRIENTS -> nutrients;
                case DATA_REQUIRED_NUTRIENTS -> REQUIRED_NUTRIENTS;
                case DATA_POOL_LEVEL -> !isWild() && level instanceof ServerLevel serverLevel
                        ? HubSpiritPoolSavedData.get(serverLevel).level()
                        : cachedPoolLevel;
                case DATA_AWAKENED -> getBlockState().getValue(DormantChaosFruitTreeCoreBlock.AWAKENED) ? 1 : 0;
                case DATA_VITAL -> getBlockState().getValue(DormantChaosFruitTreeCoreBlock.VITAL) ? 1 : 0;
                case DATA_CULTIVATION_NUTRIENTS -> cultivationNutrients;
                case DATA_REQUIRED_CULTIVATION_NUTRIENTS -> REQUIRED_CULTIVATION_NUTRIENTS;
                case DATA_POOL_LIQUID -> !isWild() && level instanceof ServerLevel serverLevel
                        ? HubSpiritPoolSavedData.get(serverLevel).liquid()
                        : cachedPoolLiquid;
                case DATA_POOL_CAPACITY -> !isWild() && level instanceof ServerLevel serverLevel
                        ? HubSpiritPoolSavedData.get(serverLevel).capacity()
                        : cachedPoolCapacity;
                case DATA_UPKEEP_INTERVAL_SECONDS -> UPKEEP_INTERVAL_TICKS / 20;
                case DATA_UPKEEP_LIQUID_COST -> isWild()
                        ? cachedPoolCapacity > 0 ? WILD_UPKEEP_AURA_COST : 0
                        : UPKEEP_LIQUID_COST;
                case DATA_GROWN -> getBlockState().getValue(DormantChaosFruitTreeCoreBlock.GROWN) ? 1 : 0;
                case DATA_FRUIT_NUTRIENTS -> fruitNutrients;
                case DATA_REQUIRED_FRUIT_NUTRIENTS -> REQUIRED_FRUIT_NUTRIENTS;
                case DATA_LAST_FRUIT_COUNT -> lastFruitCount;
                case DATA_WILD -> isWild() ? 1 : 0;
                case DATA_UPKEEP_NUTRIENT_GAIN -> isWild() && cachedPoolCapacity <= 0
                        ? WILD_AMBIENT_NUTRIENT_GAIN
                        : UPKEEP_NUTRIENT_GAIN;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case DATA_NUTRIENTS -> nutrients = value;
                case DATA_POOL_LEVEL -> cachedPoolLevel = value;
                case DATA_CULTIVATION_NUTRIENTS -> cultivationNutrients = value;
                case DATA_POOL_LIQUID -> cachedPoolLiquid = value;
                case DATA_POOL_CAPACITY -> cachedPoolCapacity = value;
                case DATA_FRUIT_NUTRIENTS -> fruitNutrients = value;
                case DATA_LAST_FRUIT_COUNT -> lastFruitCount = value;
                default -> {
                }
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public DormantChaosFruitTreeCoreBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.DORMANT_CHAOS_FRUIT_TREE_CORE.get(), pos, blockState);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DormantChaosFruitTreeCoreBlockEntity core) {
        if (!(level instanceof ServerLevel serverLevel) || !state.getValue(DormantChaosFruitTreeCoreBlock.AWAKENED)) {
            return;
        }
        long gameTime = serverLevel.getGameTime();
        if (gameTime - core.lastUpkeepGameTime < UPKEEP_INTERVAL_TICKS) {
            return;
        }
        core.lastUpkeepGameTime = gameTime;
        UpkeepResult upkeep = core.isWild()
                ? core.consumeWildVeinAura(serverLevel)
                : new UpkeepResult(core.consumePoolLiquid(serverLevel), UPKEEP_NUTRIENT_GAIN);
        core.setVital(serverLevel, state, upkeep.maintained());
        if (upkeep.maintained()) {
            if (state.getValue(DormantChaosFruitTreeCoreBlock.GROWN)) {
                core.addUpkeepFruitNutrients(upkeep.nutrientGain());
            }
            serverLevel.sendParticles(ModParticles.RPG_SPIRIT_MOTE.get(),
                    pos.getX() + 0.5D, pos.getY() + 0.9D, pos.getZ() + 0.5D,
                    12, 0.34D, 0.26D, 0.34D, 0.018D);
        } else {
            serverLevel.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.35F, 0.7F);
        }
        setChanged(level, pos, state);
    }

    private boolean consumePoolLiquid(ServerLevel level) {
        HubSpiritPoolSavedData pool = HubSpiritPoolSavedData.get(level);
        cachedPoolLevel = pool.level();
        cachedPoolLiquid = pool.liquid();
        cachedPoolCapacity = pool.capacity();
        boolean maintained = pool.consumeLiquid(level, UPKEEP_LIQUID_COST);
        cachedPoolLiquid = pool.liquid();
        return maintained;
    }

    private UpkeepResult consumeWildVeinAura(ServerLevel level) {
        SpiritVeinSavedData data = SpiritVeinSavedData.get(level);
        Optional<SpiritVein> veinOptional = boundSpiritVeinId.isBlank()
                ? bindNearestWildVein(data, level)
                : data.findById(boundSpiritVeinId);
        if (veinOptional.isEmpty() && !boundSpiritVeinId.isBlank()) {
            boundSpiritVeinId = "";
            veinOptional = bindNearestWildVein(data, level);
        }
        if (veinOptional.isEmpty()) {
            cachedPoolLevel = 0;
            cachedPoolLiquid = 0;
            cachedPoolCapacity = 0;
            return new UpkeepResult(true, WILD_AMBIENT_NUTRIENT_GAIN);
        }
        SpiritVein vein = veinOptional.get();
        data.recover(vein, level);
        cachedPoolLevel = vein.tier().ordinal() + 1;
        cachedPoolLiquid = vein.aura();
        cachedPoolCapacity = vein.tier().maxAura();
        if (vein.aura() < WILD_UPKEEP_AURA_COST) {
            return new UpkeepResult(false, 0);
        }
        boolean maintained = data.extractAura(vein, WILD_UPKEEP_AURA_COST, level) == WILD_UPKEEP_AURA_COST;
        cachedPoolLiquid = vein.aura();
        return new UpkeepResult(maintained, maintained ? UPKEEP_NUTRIENT_GAIN : 0);
    }

    private Optional<SpiritVein> bindNearestWildVein(SpiritVeinSavedData data, ServerLevel level) {
        Optional<SpiritVein> nearest = data.findNearest(level, worldPosition, WILD_VEIN_SEARCH_RADIUS);
        nearest.ifPresent(vein -> {
            boundSpiritVeinId = vein.id();
            setChanged();
        });
        return nearest;
    }

    public boolean hasLayeredCrown() {
        return layeredCrown;
    }

    public void markLayeredCrown() {
        layeredCrown = true;
        setChanged();
    }

    public boolean isWild() {
        BlockState state = getBlockState();
        return state.hasProperty(DormantChaosFruitTreeCoreBlock.WILD)
                && state.getValue(DormantChaosFruitTreeCoreBlock.WILD);
    }

    public ContainerData dataAccess() {
        return dataAccess;
    }

    private record UpkeepResult(boolean maintained, int nutrientGain) {
    }

    public int nutrients() {
        return nutrients;
    }

    public int requiredNutrients() {
        return REQUIRED_NUTRIENTS;
    }

    public boolean hasEnoughNutrients() {
        return nutrients >= REQUIRED_NUTRIENTS;
    }

    public int cultivationNutrients() {
        return cultivationNutrients;
    }

    public int requiredCultivationNutrients() {
        return REQUIRED_CULTIVATION_NUTRIENTS;
    }

    public boolean cultivationComplete() {
        return cultivationNutrients >= REQUIRED_CULTIVATION_NUTRIENTS;
    }

    public int fruitNutrients() {
        return fruitNutrients;
    }

    public int requiredFruitNutrients() {
        return REQUIRED_FRUIT_NUTRIENTS;
    }

    public int requiredSaplingNutrients() {
        return isWild() ? WILD_REQUIRED_SAPLING_NUTRIENTS : REQUIRED_SAPLING_NUTRIENTS;
    }

    public int requiredSaplingDaoFruits() {
        return isWild() ? WILD_REQUIRED_SAPLING_DAO_FRUITS : REQUIRED_SAPLING_DAO_FRUITS;
    }

    public int requiredSaplingChaosEssence() {
        return isWild() ? WILD_REQUIRED_SAPLING_CHAOS_ESSENCE : REQUIRED_SAPLING_CHAOS_ESSENCE;
    }

    public int requiredSaplingHighPurityPowder() {
        return isWild() ? WILD_REQUIRED_SAPLING_HIGH_PURITY_POWDER : REQUIRED_SAPLING_HIGH_PURITY_POWDER;
    }

    private void addUpkeepFruitNutrients(int amount) {
        int maximum = requiredSaplingNutrients();
        if (fruitNutrients >= maximum || amount <= 0) {
            return;
        }
        fruitNutrients = Math.min(maximum, fruitNutrients + amount);
    }

    public int addNutrients(ItemStack stack) {
        int value = nutrientValue(stack);
        if (value <= 0 || nutrients >= REQUIRED_NUTRIENTS) {
            return 0;
        }
        int remaining = REQUIRED_NUTRIENTS - nutrients;
        int consumed = Math.min(stack.getCount(), requiredItemCount(remaining, value));
        int accepted = Math.min(remaining, consumed * value);
        nutrients += accepted;
        stack.shrink(consumed);
        setChanged();
        return accepted;
    }

    public boolean infuseNutrient(ServerPlayer player) {
        if (getBlockState().getValue(DormantChaosFruitTreeCoreBlock.AWAKENED)) {
            return false;
        }

        if (nutrients >= REQUIRED_NUTRIENTS) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dormant_chaos_tree.nutrients_full",
                    nutrients, REQUIRED_NUTRIENTS).withStyle(ChatFormatting.AQUA), true);
            return tryAwaken(player);
        }

        ItemStack stack = items.get(SLOT_NUTRIENT);
        if (stack.isEmpty() || !isNutrientItem(stack)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dormant_chaos_tree.need_nutrients",
                    nutrients, REQUIRED_NUTRIENTS).withStyle(ChatFormatting.YELLOW), true);
            return false;
        }

        Component itemName = stack.getHoverName();
        int accepted = addNutrients(stack);
        if (accepted <= 0) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dormant_chaos_tree.nutrients_full",
                    nutrients, REQUIRED_NUTRIENTS).withStyle(ChatFormatting.AQUA), true);
            return tryAwaken(player);
        }

        if (stack.isEmpty()) {
            items.set(SLOT_NUTRIENT, ItemStack.EMPTY);
        }

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, worldPosition, SoundEvents.ROOTED_DIRT.placeSound().orElseThrow().value(), SoundSource.BLOCKS, 0.65F, 0.85F);
            serverLevel.sendParticles(ModParticles.RPG_LEAF_MOTE.get(),
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 0.85D, worldPosition.getZ() + 0.5D,
                    8, 0.28D, 0.18D, 0.28D, 0.05D);
        }

        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dormant_chaos_tree.fed",
                itemName, nutrients, REQUIRED_NUTRIENTS).withStyle(ChatFormatting.GREEN), true);
        setChanged();
        if (hasEnoughNutrients()) {
            tryAwaken(player);
        }
        return true;
    }

    public boolean cultivateAwakened(ServerPlayer player) {
        if (getBlockState().getValue(DormantChaosFruitTreeCoreBlock.GROWN)) {
            return feedGrownTree(player);
        }
        if (cultivationComplete()) {
            return tryGrowFruitTree(player);
        }
        return absorbCultivationMaterial(player);
    }

    public boolean feedGrownTree(ServerPlayer player) {
        BlockState state = getBlockState();
        if (!state.getValue(DormantChaosFruitTreeCoreBlock.GROWN)) {
            return false;
        }
        if (!state.getValue(DormantChaosFruitTreeCoreBlock.VITAL)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.grown_chaos_tree.low_vitality")
                    .withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        int maximum = requiredSaplingNutrients();
        if (fruitNutrients >= maximum) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.grown_chaos_tree.nutrients_full",
                    fruitNutrients, maximum).withStyle(ChatFormatting.AQUA), true);
            return false;
        }

        int accepted = absorbGrownInputs(maximum);
        if (accepted <= 0) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.grown_chaos_tree.need_nutrients",
                    fruitNutrients, REQUIRED_FRUIT_NUTRIENTS).withStyle(ChatFormatting.YELLOW), true);
            return false;
        }

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, worldPosition, SoundEvents.ROOTED_DIRT.placeSound().orElseThrow().value(), SoundSource.BLOCKS, 0.55F, 0.75F);
            serverLevel.sendParticles(ModParticles.RPG_LEAF_MOTE.get(),
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 1.0D, worldPosition.getZ() + 0.5D,
                    12, 0.38D, 0.25D, 0.38D, 0.05D);
        }
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.grown_chaos_tree.fed",
                accepted, fruitNutrients, REQUIRED_FRUIT_NUTRIENTS).withStyle(ChatFormatting.GREEN), true);
        setChanged();
        return true;
    }

    public boolean bloomGrownTree(ServerPlayer player) {
        BlockState state = getBlockState();
        if (!state.getValue(DormantChaosFruitTreeCoreBlock.GROWN)) {
            return false;
        }
        if (!state.getValue(DormantChaosFruitTreeCoreBlock.VITAL)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.grown_chaos_tree.low_vitality")
                    .withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        if (fruitNutrients < REQUIRED_FRUIT_NUTRIENTS) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.grown_chaos_tree.need_nutrients",
                    fruitNutrients, REQUIRED_FRUIT_NUTRIENTS).withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        return tryBloomFruits(player);
    }

    public boolean cultivateSapling(ServerPlayer player) {
        BlockState state = getBlockState();
        if (!state.getValue(DormantChaosFruitTreeCoreBlock.GROWN)) {
            return false;
        }
        if (!state.getValue(DormantChaosFruitTreeCoreBlock.VITAL)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.grown_chaos_tree.low_vitality")
                    .withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        int saplingNutrients = requiredSaplingNutrients();
        int daoFruits = requiredSaplingDaoFruits();
        int chaosEssence = requiredSaplingChaosEssence();
        int powder = requiredSaplingHighPurityPowder();
        if (fruitNutrients < saplingNutrients) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.grown_chaos_tree.need_sapling_nutrients",
                    fruitNutrients, saplingNutrients).withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        if (!hasSeedlingMaterials()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.grown_chaos_tree.need_sapling_materials",
                    daoFruits, chaosEssence, powder).withStyle(ChatFormatting.YELLOW), true);
            return false;
        }

        consumeItem(ModItems.CHAOS_DAO_FRUIT.get().asItem(), daoFruits);
        consumeItem(ModItems.UNSTABLE_CHAOS_ESSENCE.get().asItem(), chaosEssence);
        consumeItem(ModItems.HIGH_PURITY_SPIRIT_STONE_POWDER.get().asItem(), powder);
        fruitNutrients = Math.max(0, fruitNutrients - saplingNutrients);

        ItemStack sapling = new ItemStack(ModItems.CHAOS_FRUIT_TREE_SAPLING.get());
        if (!player.getInventory().add(sapling)) {
            player.drop(sapling, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.9F, 1.25F);
            serverLevel.sendParticles(ModParticles.RPG_PETAL_MOTE.get(),
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 1.1D, worldPosition.getZ() + 0.5D,
                    18, 0.4D, 0.25D, 0.4D, 0.04D);
        }
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.grown_chaos_tree.sapling_cultivated",
                fruitNutrients, saplingNutrients).withStyle(ChatFormatting.GREEN), true);
        setChanged();
        return true;
    }

    private int absorbGrownInputs(int maxNutrients) {
        if (fruitNutrients >= maxNutrients) {
            return 0;
        }
        int accepted = 0;
        for (int slot = GROWN_INPUT_START; slot < GROWN_INPUT_START + GROWN_INPUT_COUNT; slot++) {
            ItemStack stack = items.get(slot);
            if (stack.getItem() instanceof ChaosGourdItem) {
                accepted += drainGourdToFruitNutrients(stack, maxNutrients);
                continue;
            }
            int value = grownNutrientValue(stack);
            if (!stack.isEmpty() && value > 0 && !isSaplingMaterial(stack)) {
                int remaining = maxNutrients - fruitNutrients;
                int consumed = Math.min(stack.getCount(), requiredItemCount(remaining, value));
                int gained = Math.min(remaining, consumed * value);
                fruitNutrients += gained;
                accepted += gained;
                stack.shrink(consumed);
            }
            if (stack.isEmpty()) {
                items.set(slot, ItemStack.EMPTY);
            }
        }
        if (accepted > 0) {
            setChanged();
        }
        return accepted;
    }

    public boolean absorbChaosGourd(Player player, ItemStack gourd) {
        if (!(gourd.getItem() instanceof ChaosGourdItem)) {
            return false;
        }
        BlockState state = getBlockState();
        if (!state.getValue(DormantChaosFruitTreeCoreBlock.GROWN)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.chaos_gourd.tree_not_grown")
                    .withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        if (!state.getValue(DormantChaosFruitTreeCoreBlock.VITAL)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.grown_chaos_tree.low_vitality")
                    .withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        if (ChaosGourdItem.storedNutrients(gourd) <= 0) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.chaos_gourd.empty")
                    .withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        int maximum = requiredSaplingNutrients();
        if (fruitNutrients >= maximum) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.grown_chaos_tree.nutrients_full",
                    fruitNutrients, maximum).withStyle(ChatFormatting.AQUA), true);
            return false;
        }

        int accepted = drainGourdToFruitNutrients(gourd, maximum);
        if (accepted <= 0) {
            return false;
        }
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.85F, 1.35F);
            serverLevel.sendParticles(ModParticles.RPG_SPIRIT_MOTE.get(),
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 1.1D, worldPosition.getZ() + 0.5D,
                    18, 0.42D, 0.28D, 0.42D, 0.02D);
        }
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.chaos_gourd.infused",
                accepted, ChaosGourdItem.storedNutrients(gourd), ChaosGourdItem.capacity(gourd),
                fruitNutrients, maximum).withStyle(ChatFormatting.GREEN), true);
        return true;
    }

    private int drainGourdToFruitNutrients(ItemStack gourd, int maxNutrients) {
        if (!(gourd.getItem() instanceof ChaosGourdItem) || fruitNutrients >= maxNutrients) {
            return 0;
        }
        int accepted = ChaosGourdItem.removeNutrients(gourd, maxNutrients - fruitNutrients);
        if (accepted <= 0) {
            return 0;
        }
        fruitNutrients += accepted;
        setChanged();
        return accepted;
    }

    private boolean tryBloomFruits(ServerPlayer player) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        int target = 1;
        int placed = ChaosFruitTreeGenerator.spawnFruits(serverLevel, worldPosition, serverLevel.getRandom(), target);
        if (placed <= 0) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.grown_chaos_tree.no_space")
                    .withStyle(ChatFormatting.YELLOW), true);
            return true;
        }

        fruitNutrients = Math.max(0, fruitNutrients - REQUIRED_FRUIT_NUTRIENTS);
        lastFruitCount = placed;
        serverLevel.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.85F, 0.75F);
        serverLevel.sendParticles(ModParticles.RPG_GOLDEN_SPARK.get(),
                worldPosition.getX() + 0.5D, worldPosition.getY() + 7.5D, worldPosition.getZ() + 0.5D,
                42, 2.8D, 0.6D, 2.8D, 0.025D);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.grown_chaos_tree.bloomed",
                placed, fruitNutrients, REQUIRED_FRUIT_NUTRIENTS).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        setChanged();
        return true;
    }

    private boolean hasSeedlingMaterials() {
        return countSeedlingItem(ModItems.CHAOS_DAO_FRUIT.get().asItem()) >= requiredSaplingDaoFruits()
                && countSeedlingItem(ModItems.UNSTABLE_CHAOS_ESSENCE.get().asItem()) >= requiredSaplingChaosEssence()
                && countSeedlingItem(ModItems.HIGH_PURITY_SPIRIT_STONE_POWDER.get().asItem()) >= requiredSaplingHighPurityPowder();
    }

    private int countSeedlingItem(net.minecraft.world.item.Item item) {
        int count = 0;
        for (int slot = GROWN_INPUT_START; slot < GROWN_INPUT_START + GROWN_INPUT_COUNT; slot++) {
            ItemStack stack = items.get(slot);
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private void consumeItem(net.minecraft.world.item.Item item, int count) {
        int remaining = count;
        for (int slot = GROWN_INPUT_START; slot < GROWN_INPUT_START + GROWN_INPUT_COUNT && remaining > 0; slot++) {
            ItemStack stack = items.get(slot);
            if (!stack.is(item)) {
                continue;
            }
            int taken = Math.min(remaining, stack.getCount());
            stack.shrink(taken);
            remaining -= taken;
            if (stack.isEmpty()) {
                items.set(slot, ItemStack.EMPTY);
            }
        }
    }

    private boolean absorbCultivationMaterial(ServerPlayer player) {
        BlockState state = getBlockState();
        if (!state.getValue(DormantChaosFruitTreeCoreBlock.AWAKENED)) {
            return false;
        }
        if (!state.getValue(DormantChaosFruitTreeCoreBlock.VITAL)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.awakened_chaos_tree.low_vitality")
                    .withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        if (cultivationComplete()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.awakened_chaos_tree.already_complete",
                    cultivationNutrients, REQUIRED_CULTIVATION_NUTRIENTS).withStyle(ChatFormatting.AQUA), true);
            return true;
        }

        ItemStack stack = items.get(SLOT_NUTRIENT);
        if (stack.isEmpty() || !isCultivationItem(stack)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.awakened_chaos_tree.need_material",
                    cultivationNutrients, REQUIRED_CULTIVATION_NUTRIENTS).withStyle(ChatFormatting.YELLOW), true);
            return false;
        }

        Component itemName = stack.getHoverName();
        int accepted = addCultivationNutrients(stack);
        if (accepted <= 0) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.awakened_chaos_tree.already_complete",
                    cultivationNutrients, REQUIRED_CULTIVATION_NUTRIENTS).withStyle(ChatFormatting.AQUA), true);
            return true;
        }

        stack.shrink(1);
        if (stack.isEmpty()) {
            items.set(SLOT_NUTRIENT, ItemStack.EMPTY);
        }

        if (level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.65F, 1.15F);
            serverLevel.sendParticles(ModParticles.RPG_SPIRIT_MOTE.get(),
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 0.95D, worldPosition.getZ() + 0.5D,
                    12, 0.34D, 0.24D, 0.34D, 0.018D);
        }

        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.awakened_chaos_tree.cultivated",
                itemName, cultivationNutrients, REQUIRED_CULTIVATION_NUTRIENTS).withStyle(ChatFormatting.GREEN), true);
        setChanged();
        if (cultivationComplete()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.awakened_chaos_tree.cultivation_complete")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
        return true;
    }

    private boolean tryGrowFruitTree(ServerPlayer player) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        if (!cultivationComplete()) {
            return false;
        }
        BlockPos blockingPos = ChaosFruitTreeGenerator.firstBlockingPosition(serverLevel, worldPosition);
        if (blockingPos != null) {
            BlockState blockingState = serverLevel.getBlockState(blockingPos);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.awakened_chaos_tree.grow_blocked_detail",
                    blockingPos.getX(), blockingPos.getY(), blockingPos.getZ(), blockingState.getBlock().getName())
                    .withStyle(ChatFormatting.YELLOW), true);
            return true;
        }

        ChaosFruitTreeGenerator.grow(serverLevel, worldPosition, serverLevel.getRandom());
        serverLevel.playSound(null, worldPosition, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.0F, 0.85F);
        serverLevel.sendParticles(ModParticles.RPG_GOLDEN_SPARK.get(),
                worldPosition.getX() + 0.5D, worldPosition.getY() + 2.0D, worldPosition.getZ() + 0.5D,
                64, 1.2D, 1.0D, 1.2D, 0.05D);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.awakened_chaos_tree.grown")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }

    private int addCultivationNutrients(ItemStack stack) {
        int value = cultivationValue(stack);
        if (value <= 0 || cultivationNutrients >= REQUIRED_CULTIVATION_NUTRIENTS) {
            return 0;
        }
        int remaining = REQUIRED_CULTIVATION_NUTRIENTS - cultivationNutrients;
        int consumed = Math.min(stack.getCount(), requiredItemCount(remaining, value));
        int accepted = Math.min(remaining, consumed * value);
        cultivationNutrients += accepted;
        stack.shrink(consumed);
        setChanged();
        return accepted;
    }

    private static int requiredItemCount(int remaining, int valuePerItem) {
        if (remaining <= 0 || valuePerItem <= 0) {
            return 0;
        }
        return (remaining + valuePerItem - 1) / valuePerItem;
    }

    public boolean tryAwaken(ServerPlayer player) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        BlockState state = getBlockState();
        if (state.getValue(DormantChaosFruitTreeCoreBlock.AWAKENED) || !hasEnoughNutrients()) {
            return false;
        }

        HubSpiritPoolSavedData pool = HubSpiritPoolSavedData.get(serverLevel);
        if (pool.tier().level() < SpiritPoolTier.LEVEL_3.level()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dormant_chaos_tree.need_pool_max",
                    pool.level()).withStyle(ChatFormatting.YELLOW), true);
            return false;
        }

        BlockState awakened = state.setValue(DormantChaosFruitTreeCoreBlock.AWAKENED, true)
                .setValue(DormantChaosFruitTreeCoreBlock.VITAL, true);
        serverLevel.setBlock(worldPosition, awakened, 3);
        if (serverLevel.getBlockEntity(worldPosition) instanceof DormantChaosFruitTreeCoreBlockEntity awakenedCore) {
            awakenedCore.markAwakened(serverLevel, awakened);
        }
        serverLevel.playSound(null, worldPosition, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.0F, 0.75F);
        serverLevel.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.85F, 0.55F);
        serverLevel.sendParticles(ModParticles.RPG_GOLDEN_SPARK.get(),
                worldPosition.getX() + 0.5D, worldPosition.getY() + 0.85D, worldPosition.getZ() + 0.5D,
                32, 0.35D, 0.35D, 0.35D, 0.02D);
        serverLevel.sendParticles(ModParticles.RPG_ARCANE_MOTE.get(),
                worldPosition.getX() + 0.5D, worldPosition.getY() + 0.55D, worldPosition.getZ() + 0.5D,
                48, 0.45D, 0.25D, 0.45D, 0.04D);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dormant_chaos_tree.hatched")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }

    public void markAwakened(ServerLevel level, BlockState state) {
        lastUpkeepGameTime = level.getGameTime();
        setVital(level, state, true);
        setChanged(level, worldPosition, state);
    }

    private void setVital(ServerLevel level, BlockState state, boolean vital) {
        if (state.getValue(DormantChaosFruitTreeCoreBlock.VITAL) != vital) {
            level.setBlock(worldPosition, state.setValue(DormantChaosFruitTreeCoreBlock.VITAL, vital), 3);
        }
    }

    public static boolean isNutrientItem(ItemStack stack) {
        return nutrientValue(stack) > 0;
    }

    public static boolean isCultivationItem(ItemStack stack) {
        return cultivationValue(stack) > 0;
    }

    public static int cultivationValue(ItemStack stack) {
        return nutrientValue(stack);
    }

    public static int nutrientValue(ItemStack stack) {
        if (stack.is(ModItems.UNSTABLE_CHAOS_ESSENCE.get())) {
            return 240;
        }
        if (stack.is(ModItems.MUTATED_HERB_ESSENCE.get())) {
            return 160;
        }
        if (stack.is(ModItems.SPIRIT_ESSENCE.get())) {
            return 140;
        }
        if (stack.is(ModItems.FLAME_ESSENCE.get()) || stack.is(ModItems.FROST_ESSENCE.get())
                || stack.is(ModItems.THUNDER_ESSENCE.get())) {
            return 120;
        }
        if (stack.is(ModItems.PILL_GUARD_JADE.get())) {
            return 100;
        }
        if (stack.is(ModItems.HERB_ESSENCE.get()) || stack.is(ModItems.HIGH_PURITY_SPIRIT_STONE_POWDER.get())) {
            return 80;
        }
        if (stack.is(ModItems.STABILIZING_POWDER.get())) {
            return 60;
        }
        if (stack.is(ModItems.SPIRIT_STONE_POWDER.get()) || stack.is(ModItems.BRIGHT_EYE_EXTRACT.get())) {
            return 40;
        }
        if (stack.is(ModItems.WHEAT_SPIRIT_POWDER.get()) || stack.is(ModItems.POTATO_STARCH_GEL.get())) {
            return 30;
        }
        if (isHerb(stack)) {
            return 25;
        }
        return 0;
    }

    public static int grownNutrientValue(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        if (stack.getItem() instanceof ChaosGourdItem) {
            return ChaosGourdItem.storedNutrients(stack);
        }
        int specific = nutrientValue(stack);
        if (specific > 0) {
            return applySpiritNutrientBonus(stack, specific);
        }
        if (stack.is(ModItems.LOW_SPIRIT_STONE.get())) {
            return applySpiritNutrientBonus(stack, 60);
        }
        if (stack.is(ModItems.MID_SPIRIT_STONE.get())) {
            return applySpiritNutrientBonus(stack, 110);
        }
        if (stack.is(ModItems.HIGH_SPIRIT_STONE.get())) {
            return applySpiritNutrientBonus(stack, 180);
        }
        if (stack.is(ModItems.PEAK_SPIRIT_STONE.get())) {
            return applySpiritNutrientBonus(stack, 280);
        }
        if (stack.is(ModItems.HEAVENLY_SPIRIT_STONE.get())) {
            return applySpiritNutrientBonus(stack, 420);
        }
        if (stack.is(ModItems.CHAOS_DAO_FRUIT.get())) {
            return 360;
        }
        if (stack.is(Items.NETHERITE_INGOT)) {
            return 320;
        }
        if (stack.is(Items.DIAMOND) || stack.is(Items.EMERALD)) {
            return 140;
        }
        if (stack.is(Items.GOLD_INGOT)) {
            return 80;
        }
        if (stack.is(Items.IRON_INGOT) || stack.is(Items.COPPER_INGOT)) {
            return 45;
        }
        if (stack.is(Items.ROTTEN_FLESH) || stack.is(Items.BONE) || stack.is(Items.SPIDER_EYE)) {
            return 18;
        }
        if (stack.getItem() instanceof BlockItem) {
            return 8;
        }
        Rarity rarity = stack.getRarity();
        int rarityValue = switch (rarity) {
            case COMMON -> 5;
            case UNCOMMON -> 20;
            case RARE -> 60;
            case EPIC -> 120;
        };
        return applySpiritNutrientBonus(stack, rarityValue);
    }

    private static int applySpiritNutrientBonus(ItemStack stack, int baseValue) {
        if (baseValue <= 0 || !hasSpiritAura(stack)) {
            return baseValue;
        }
        return baseValue + baseValue * SPIRIT_NUTRIENT_BONUS_PERCENT / 100;
    }

    private static boolean hasSpiritAura(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof SpiritStoneItem || stack.getItem() instanceof AlchemyPillItem) {
            return true;
        }
        return stack.is(ModItems.UNSTABLE_CHAOS_ESSENCE.get())
                || stack.is(ModItems.MUTATED_HERB_ESSENCE.get())
                || stack.is(ModItems.SPIRIT_ESSENCE.get())
                || stack.is(ModItems.FLAME_ESSENCE.get())
                || stack.is(ModItems.FROST_ESSENCE.get())
                || stack.is(ModItems.THUNDER_ESSENCE.get())
                || stack.is(ModItems.HERB_ESSENCE.get())
                || stack.is(ModItems.HIGH_PURITY_SPIRIT_STONE_POWDER.get())
                || stack.is(ModItems.SPIRIT_STONE_POWDER.get())
                || stack.is(ModItems.WHEAT_SPIRIT_POWDER.get())
                || stack.is(ModItems.BRIGHT_EYE_EXTRACT.get())
                || stack.is(ModItems.STABILIZING_POWDER.get())
                || stack.is(ModItems.PILL_GUARD_JADE.get())
                || isHerb(stack);
    }

    public static boolean isSaplingMaterial(ItemStack stack) {
        return stack.is(ModItems.CHAOS_DAO_FRUIT.get())
                || stack.is(ModItems.UNSTABLE_CHAOS_ESSENCE.get())
                || stack.is(ModItems.HIGH_PURITY_SPIRIT_STONE_POWDER.get());
    }

    private static boolean isHerb(ItemStack stack) {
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

    @Override
    protected Component getDefaultName() {
        if (isWild()) {
            return Component.translatable("screen.yichederrpg.wild_chaos_tree.title");
        }
        return getBlockState().getValue(DormantChaosFruitTreeCoreBlock.AWAKENED)
                ? getBlockState().getValue(DormantChaosFruitTreeCoreBlock.GROWN)
                        ? Component.translatable("screen.yichederrpg.grown_chaos_tree.title")
                        : Component.translatable("screen.yichederrpg.awakened_chaos_tree.title")
                : Component.translatable("screen.yichederrpg.dormant_chaos_tree.title");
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
        BlockState state = getBlockState();
        if (state.getValue(DormantChaosFruitTreeCoreBlock.GROWN)) {
            return new GrownChaosFruitTreeCoreMenu(id, inventory, this, dataAccess);
        }
        return state.getValue(DormantChaosFruitTreeCoreBlock.AWAKENED)
                ? new AwakenedChaosFruitTreeCoreMenu(id, inventory, this, dataAccess)
                : new DormantChaosFruitTreeCoreMenu(id, inventory, this, dataAccess);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        nutrients = Math.max(0, Math.min(REQUIRED_NUTRIENTS, input.getIntOr("Nutrients", 0)));
        cultivationNutrients = Math.max(0, Math.min(REQUIRED_CULTIVATION_NUTRIENTS, input.getIntOr("CultivationNutrients", 0)));
        fruitNutrients = Math.max(0, input.getIntOr("FruitNutrients", 0));
        lastFruitCount = Math.max(0, input.getIntOr("LastFruitCount", 0));
        layeredCrown = input.getBooleanOr("LayeredCrown", false);
        lastUpkeepGameTime = input.getLongOr("LastUpkeepGameTime", 0L);
        cachedPoolLevel = input.getIntOr("CachedPoolLevel", 0);
        cachedPoolLiquid = input.getIntOr("CachedPoolLiquid", 0);
        cachedPoolCapacity = input.getIntOr("CachedPoolCapacity", 0);
        boundSpiritVeinId = input.getStringOr("BoundSpiritVeinId", "");
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Nutrients", nutrients);
        output.putInt("CultivationNutrients", cultivationNutrients);
        output.putInt("FruitNutrients", fruitNutrients);
        output.putInt("LastFruitCount", lastFruitCount);
        if (layeredCrown) output.putBoolean("LayeredCrown", true);
        output.putLong("LastUpkeepGameTime", lastUpkeepGameTime);
        output.putInt("CachedPoolLevel", cachedPoolLevel);
        output.putInt("CachedPoolLiquid", cachedPoolLiquid);
        output.putInt("CachedPoolCapacity", cachedPoolCapacity);
        if (!boundSpiritVeinId.isBlank()) {
            output.putString("BoundSpiritVeinId", boundSpiritVeinId);
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        boolean awakened = getBlockState().getValue(DormantChaosFruitTreeCoreBlock.AWAKENED);
        boolean grown = getBlockState().getValue(DormantChaosFruitTreeCoreBlock.GROWN);
        if (grown) {
            return slot >= GROWN_INPUT_START
                    && slot < GROWN_INPUT_START + GROWN_INPUT_COUNT
                    && grownNutrientValue(stack) > 0;
        }
        if (slot != SLOT_NUTRIENT) {
            return false;
        }
        if (awakened) {
            return !cultivationComplete() && isCultivationItem(stack);
        }
        return nutrients < REQUIRED_NUTRIENTS && isNutrientItem(stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? EMPTY_SLOTS : INSERT_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return false;
    }
}
