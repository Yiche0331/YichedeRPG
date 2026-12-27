package com.yichede.yichederrpg.blockentity;

import com.yichede.yichederrpg.alchemy.AlchemyFurnaceTier;
import com.yichede.yichederrpg.alchemy.AlchemyPillTier;
import com.yichede.yichederrpg.alchemy.AlchemyPillType;
import com.yichede.yichederrpg.alchemy.AlchemyQuality;
import com.yichede.yichederrpg.alchemy.AlchemyRecipe;
import com.yichede.yichederrpg.alchemy.AlchemyRecipeRegistry;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.block.AlchemyFurnaceBlock;
import com.yichede.yichederrpg.item.AlchemyFormulaItem;
import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.hubraid.HubRaidManager;
import com.yichede.yichederrpg.menu.AlchemyFurnaceMenu;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.registry.ModBlockEntities;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.spiritpool.HubSpiritPoolSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@SuppressWarnings({"null", "MissingNullability"})
public class AlchemyFurnaceBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, GeoBlockEntity {
    public static final int SLOT_FORMULA = 0;
    public static final int INGREDIENT_START = 1;
    public static final int MAX_INGREDIENT_SLOTS = 16;
    public static final int OPTIONAL_START = INGREDIENT_START + MAX_INGREDIENT_SLOTS;
    public static final int MAX_OPTIONAL_SLOTS = 6;
    public static final int SLOT_MAIN_OUTPUT = OPTIONAL_START + MAX_OPTIONAL_SLOTS;
    public static final int SLOT_BYPRODUCT = SLOT_MAIN_OUTPUT + 1;
    public static final int SLOT_FUEL = SLOT_BYPRODUCT + 1;
    public static final int SLOT_COUNT = SLOT_FUEL + 1;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_TIER = 2;
    public static final int DATA_INGREDIENT_SLOTS = 3;
    public static final int DATA_OPTIONAL_SLOTS = 4;
    public static final int DATA_STATUS = 5;
    public static final int DATA_MP_BOOST = 6;
    public static final int DATA_TRIBULATION_INTEGRITY = 7;
    public static final int DATA_FURNACE_DAMAGE = 8;
    public static final int DATA_FUEL = 9;
    public static final int DATA_MAX_FUEL = 10;
    public static final int DATA_COUNT = 11;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_CRAFTING = 1;
    public static final int STATUS_NO_FORMULA = 2;
    public static final int STATUS_UNSUPPORTED = 3;
    public static final int STATUS_MISSING_MATERIALS = 4;
    public static final int STATUS_OUTPUT_FULL = 5;
    public static final int STATUS_TRIBULATION = 6;
    public static final int STATUS_NO_FUEL = 7;

    private static final int[] OUTPUT_SLOTS = new int[]{SLOT_MAIN_OUTPUT, SLOT_BYPRODUCT};
    private static final int MP_TO_PROGRESS_TICKS = 6;
    private static final int SHARED_FUEL_REQUEST_TICKS = 200;
    private static final int MAX_MP_INJECT_PER_CLICK = 50;
    private static final int TRIBULATION_STRIKE_INTERVAL = 36;
    private static final int TRIBULATION_END_DELAY = 24;
    private static final double HIGH_SCATTER_DAMAGE_MAX_HEALTH_RATIO = 0.12D;
    private static final double LEGENDARY_SCATTER_DAMAGE_MAX_HEALTH_RATIO = 0.18D;
    private static final double UNSTABLE_CHAOS_EXTRA_OUTPUT_CHANCE = 0.45D;
    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("animation.yichederrpg.alchemy_furnace.idle");

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private double progress;
    private int totalTicks;
    private int mpBoostUsed;
    private String activePillId = "";
    private double activeQualityBonus;
    private double activeTribulationWard;
    private int activeGuardedStrikes;
    private boolean activeUnstableChaosEssence;
    private boolean tribulationActive;
    private int tribulationTicks;
    private int tribulationStrikesDone;
    private int tribulationTotalStrikes;
    private int tribulationIntegrity;
    private int pendingQuality;
    private int pendingPattern;
    private boolean pendingBatchEnhanced;
    private int status = STATUS_IDLE;
    private int fuelTicks;
    private int maxFuelTicks;
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> (int) Math.floor(progress);
                case DATA_TOTAL -> totalTicks;
                case DATA_TIER -> tier().ordinal();
                case DATA_INGREDIENT_SLOTS -> tier().ingredientSlots();
                case DATA_OPTIONAL_SLOTS -> tier().optionalSlots();
                case DATA_STATUS -> status;
                case DATA_MP_BOOST -> mpBoostUsed;
                case DATA_TRIBULATION_INTEGRITY -> tribulationIntegrity;
                case DATA_FURNACE_DAMAGE -> furnaceDamage();
                case DATA_FUEL -> fuelTicks;
                case DATA_MAX_FUEL -> maxFuelTicks;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case DATA_PROGRESS -> progress = value;
                case DATA_TOTAL -> totalTicks = value;
                case DATA_STATUS -> status = value;
                case DATA_MP_BOOST -> mpBoostUsed = value;
                case DATA_TRIBULATION_INTEGRITY -> tribulationIntegrity = value;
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

    public AlchemyFurnaceBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.ALCHEMY_FURNACE.get(), pos, blockState);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AlchemyFurnaceBlockEntity furnace) {
        if (level.isClientSide()) {
            return;
        }
        boolean changed = furnace.tickCrafting();
        if (changed) {
            setChanged(level, pos, state);
        }
    }

    public AlchemyFurnaceTier tier() {
        if (getBlockState().getBlock() instanceof AlchemyFurnaceBlock block) {
            return block.tier();
        }
        return AlchemyFurnaceTier.ROUGH;
    }

    public ContainerData dataAccess() {
        return dataAccess;
    }

    public int furnaceDamage() {
        BlockState state = getBlockState();
        return state.hasProperty(AlchemyFurnaceBlock.DAMAGE) ? state.getValue(AlchemyFurnaceBlock.DAMAGE) : 0;
    }

    public boolean isSlotActive(int slot) {
        if (slot == SLOT_FORMULA || slot == SLOT_MAIN_OUTPUT || slot == SLOT_BYPRODUCT || slot == SLOT_FUEL) {
            return true;
        }
        if (slot >= INGREDIENT_START && slot < OPTIONAL_START) {
            return slot - INGREDIENT_START < tier().ingredientSlots();
        }
        if (slot >= OPTIONAL_START && slot < SLOT_MAIN_OUTPUT) {
            return slot - OPTIONAL_START < tier().optionalSlots();
        }
        return false;
    }

    public boolean injectMana(ServerPlayer player) {
        if (activePillId.isBlank() || totalTicks <= 0 || progress <= 0) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("\u76ee\u524d\u6c92\u6709\u6b63\u5728\u7149\u88fd\u7684\u4e39\u85e5\u3002"), true);
            return false;
        }
        int maxBoost = (int) Math.floor(totalTicks * 0.60D);
        int remainingBoost = Math.max(0, maxBoost - mpBoostUsed);
        if (remainingBoost <= 0) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("\u6b64\u7089\u5df2\u9054\u5230\u6ce8\u5165 MP \u52a0\u901f\u4e0a\u9650\u3002"), true);
            return false;
        }
        var resourceApi = RPGSystemAPI.getResourceAPI();
        if (resourceApi.isEmpty()) {
            return false;
        }
        double currentMana = resourceApi.get().getCurrentMana(player);
        int manaToUse = Math.min(MAX_MP_INJECT_PER_CLICK, (int) Math.floor(currentMana));
        manaToUse = Math.min(manaToUse, Math.max(1, (int) Math.ceil(remainingBoost / (double) MP_TO_PROGRESS_TICKS)));
        if (manaToUse <= 0 || !resourceApi.get().consumeMana(player, manaToUse)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("MP \u4e0d\u8db3\uff0c\u7121\u6cd5\u6ce8\u5165\u3002"), true);
            return false;
        }
        int added = Math.min(remainingBoost, manaToUse * MP_TO_PROGRESS_TICKS);
        mpBoostUsed += added;
        progress = Math.min(totalTicks, progress + added);
        setChanged();
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.literal("\u5df2\u6ce8\u5165 " + manaToUse + " MP\uff0c\u7149\u88fd\u52a0\u901f\u3002"), true);
        return true;
    }

    private boolean tickCrafting() {
        if (tribulationActive) {
            return tickTribulation();
        }

        Optional<AlchemyPillType> formulaType = formulaType();
        if (formulaType.isEmpty()) {
            resetProgress(STATUS_NO_FORMULA);
            return false;
        }
        AlchemyPillType type = formulaType.get();
        if (!tier().supports(type)) {
            resetProgress(STATUS_UNSUPPORTED);
            return false;
        }
        Optional<AlchemyRecipe> recipeOptional = AlchemyRecipeRegistry.get(type);
        if (recipeOptional.isEmpty()) {
            resetProgress(STATUS_UNSUPPORTED);
            return false;
        }
        if (outputsPaused()) {
            status = STATUS_OUTPUT_FULL;
            return false;
        }

        AlchemyRecipe recipe = recipeOptional.get();
        if (activePillId.isBlank()) {
            if (!hasIngredients(recipe)) {
                resetProgress(STATUS_MISSING_MATERIALS);
                return false;
            }
            if (!ensureFuel()) {
                resetProgress(STATUS_NO_FUEL);
                return false;
            }
            if (!HubRaidManager.canAdvanceSpiritPoweredWork(level, worldPosition)) {
                boolean statusChanged = status != STATUS_CRAFTING;
                status = STATUS_CRAFTING;
                return statusChanged;
            }
            consumeIngredients(recipe);
            activePillId = type.id();
            OptionalMaterialUse optionalUse = consumeOptionalMaterials();
            activeQualityBonus = optionalUse.qualityBonus();
            activeTribulationWard = optionalUse.tribulationWard();
            activeGuardedStrikes = optionalUse.guardedStrikes();
            activeUnstableChaosEssence = optionalUse.unstableChaosEssence();
            totalTicks = Math.max(20, (int) Math.round(recipe.baseTicks() / tier().speedMultiplier()));
            progress = 1;
            consumeFuelTick();
            mpBoostUsed = 0;
            status = STATUS_CRAFTING;
            return true;
        }

        if (!activePillId.equals(type.id())) {
            status = STATUS_CRAFTING;
            return false;
        }

        if (status == STATUS_OUTPUT_FULL && progress >= totalTicks && !items.get(SLOT_MAIN_OUTPUT).isEmpty()) {
            return false;
        }

        if (!ensureFuel()) {
            status = STATUS_NO_FUEL;
            return false;
        }
        if (!HubRaidManager.canAdvanceSpiritPoweredWork(level, worldPosition)) {
            boolean statusChanged = status != STATUS_CRAFTING;
            status = STATUS_CRAFTING;
            return statusChanged;
        }
        progress += 1.0D;
        consumeFuelTick();
        status = STATUS_CRAFTING;
        if (progress >= totalTicks) {
            finishBatch(type);
        }
        return true;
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
            return true;
        }
        if (level != null) {
            int sharedFuel = HubSpiritPoolSavedData.extractFuel(level, SHARED_FUEL_REQUEST_TICKS);
            if (sharedFuel > 0) {
                fuelTicks = sharedFuel;
                maxFuelTicks = sharedFuel;
                return true;
            }
        }
        maxFuelTicks = 0;
        return false;
    }

    private void consumeFuelTick() {
        if (fuelTicks > 0) {
            fuelTicks--;
        }
        if (activeUnstableChaosEssence && fuelTicks > 0) {
            fuelTicks--;
        }
        if (fuelTicks <= 0 && items.get(SLOT_FUEL).isEmpty()) {
            maxFuelTicks = 0;
        }
    }

    private void finishBatch(AlchemyPillType type) {
        double failChance = Math.max(0.0D, tier().failureChance() - activeQualityBonus * 0.18D);
        boolean failed = level != null && level.getRandom().nextDouble() < failChance;
        if (failed) {
            addByproductOrDrop(new ItemStack(ModItems.FAILED_PILL.get()));
            addChaosInstabilityByproduct();
            damageFormula();
            clearActiveBatch();
            maybeBreakFurnace(false);
        } else {
            QualityRoll roll = rollQuality(type);
            if (shouldStartTribulation(type)) {
                startTribulation(type, roll);
                return;
            }
            ItemStack output = AlchemyRecipeRegistry.createOutput(type, roll.quality(), roll.pattern());
            if (!addToSlot(SLOT_MAIN_OUTPUT, output)) {
                status = STATUS_OUTPUT_FULL;
                return;
            }
            if (level instanceof ServerLevel serverLevel) {
                maybeAddUnstableChaosBonus(serverLevel, output);
                announceNotablePill(serverLevel, type, output, roll.batchEnhanced());
            }
            double byproductChance = Math.max(0.02D, 0.16D - activeQualityBonus * 0.10D - tier().qualityBonus() * 0.20D);
            if (level != null && level.getRandom().nextDouble() < byproductChance) {
                addByproductOrDrop(new ItemStack(ModItems.FAILED_PILL.get()));
            }
            damageFormula();
            clearActiveBatch();
        }
    }

    private boolean shouldStartTribulation(AlchemyPillType type) {
        if (level == null || type.tier().ordinal() < AlchemyPillTier.HIGH.ordinal()) {
            return false;
        }
        if (type.tier() == AlchemyPillTier.LEGENDARY) {
            return true;
        }
        return level.getRandom().nextDouble() < 0.35D;
    }

    private void startTribulation(AlchemyPillType type, QualityRoll roll) {
        tribulationActive = true;
        tribulationTicks = 0;
        tribulationStrikesDone = 0;
        tribulationTotalStrikes = type.tier() == AlchemyPillTier.LEGENDARY ? 5 : 3;
        tribulationIntegrity = 100;
        pendingQuality = roll.quality();
        pendingPattern = roll.pattern();
        pendingBatchEnhanced = roll.batchEnhanced();
        totalTicks = tribulationTotalStrikes * TRIBULATION_STRIKE_INTERVAL + TRIBULATION_END_DELAY;
        progress = 0;
        mpBoostUsed = 0;
        status = STATUS_TRIBULATION;
        if (level instanceof ServerLevel serverLevel) {
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.ALCHEMY_TRIBULATION_WARNING,
                    Vec3.atCenterOf(worldPosition).add(0.0D, 1.05D, 0.0D), 5.0D, 1.35F, totalTicks);
        }
    }

    private boolean tickTribulation() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        Optional<AlchemyPillType> typeOptional = AlchemyPillType.byId(activePillId);
        if (typeOptional.isEmpty()) {
            addByproductOrDrop(new ItemStack(ModItems.FAILED_PILL.get()));
            addChaosInstabilityByproduct();
            damageFormula();
            clearTribulation();
            clearActiveBatch();
            return true;
        }

        AlchemyPillType type = typeOptional.get();
        tribulationTicks++;
        progress = tribulationTicks;
        status = STATUS_TRIBULATION;

        if (tribulationTicks == 1) {
            notifyNearby(serverLevel, Component.literal("\u4e39\u85e5\u51fa\u4e16\uff0c\u5929\u96f7\u5c07\u81f3\uff01"));
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 1.1D, worldPosition.getZ() + 0.5D,
                    42, 0.55D, 0.45D, 0.55D, 0.08D);
        }

        int nextStrikeTick = (tribulationStrikesDone + 1) * TRIBULATION_STRIKE_INTERVAL;
        if (tribulationStrikesDone < tribulationTotalStrikes && tribulationTicks >= nextStrikeTick) {
            performTribulationStrike(serverLevel, type);
        }

        if (tribulationStrikesDone >= tribulationTotalStrikes && tribulationTicks >= totalTicks) {
            resolveTribulation(serverLevel, type);
        }
        return true;
    }

    private void performTribulationStrike(ServerLevel serverLevel, AlchemyPillType type) {
        tribulationStrikesDone++;
        Vec3 center = Vec3.atCenterOf(worldPosition).add(0.0D, 0.35D, 0.0D);
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.ALCHEMY_TRIBULATION_STRIKE,
                center.add(0.0D, 0.45D, 0.0D), 4.5D, type.tier() == AlchemyPillTier.LEGENDARY ? 1.35F : 1.15F, 18);
        spawnVisualLightning(serverLevel, center);
        serverLevel.playSound(null, worldPosition, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS, 1.4F, 1.0F);

        int rawDamage = rollTribulationDamage(serverLevel, type);
        int damage = reduceTribulationDamage(serverLevel, rawDamage);
        tribulationIntegrity = Math.max(0, tribulationIntegrity - damage);

        serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                worldPosition.getX() + 0.5D, worldPosition.getY() + 1.0D, worldPosition.getZ() + 0.5D,
                32, 0.45D, 0.55D, 0.45D, 0.12D);
        serverLevel.sendParticles(ParticleTypes.ENCHANT,
                worldPosition.getX() + 0.5D, worldPosition.getY() + 0.8D, worldPosition.getZ() + 0.5D,
                Math.max(4, tribulationIntegrity / 4), 0.45D, 0.45D, 0.45D, 0.08D);

        int scatterCount = type.tier() == AlchemyPillTier.LEGENDARY ? 3 + serverLevel.getRandom().nextInt(2) : 2;
        for (int i = 0; i < scatterCount; i++) {
            spawnScatterLightning(serverLevel, type);
        }
    }

    private int rollTribulationDamage(ServerLevel serverLevel, AlchemyPillType type) {
        if (type.tier() == AlchemyPillTier.LEGENDARY) {
            return 16 + serverLevel.getRandom().nextInt(11);
        }
        return 18 + serverLevel.getRandom().nextInt(11);
    }

    private int reduceTribulationDamage(ServerLevel serverLevel, int rawDamage) {
        double reduction = tier().qualityBonus() * 0.55D + activeTribulationWard + lightningRodReduction(serverLevel);
        if (tier().indestructible()) {
            reduction += 0.20D;
        }
        if (activeGuardedStrikes > 0) {
            activeGuardedStrikes--;
            reduction += 0.65D;
            serverLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 1.0D, worldPosition.getZ() + 0.5D,
                    18, 0.45D, 0.35D, 0.45D, 0.08D);
        }
        reduction = Math.min(0.82D, Math.max(0.0D, reduction));
        return Math.max(3, (int) Math.round(rawDamage * (1.0D - reduction)));
    }

    private double lightningRodReduction(ServerLevel serverLevel) {
        int rods = 0;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = -5; x <= 5; x++) {
            for (int y = -2; y <= 5; y++) {
                for (int z = -5; z <= 5; z++) {
                    cursor.set(worldPosition.getX() + x, worldPosition.getY() + y, worldPosition.getZ() + z);
                    if (serverLevel.getBlockState(cursor).getBlock() instanceof LightningRodBlock) {
                        rods++;
                    }
                }
            }
        }
        return Math.min(0.40D, rods * 0.08D);
    }

    private void spawnScatterLightning(ServerLevel serverLevel, AlchemyPillType type) {
        double angle = serverLevel.getRandom().nextDouble() * Math.PI * 2.0D;
        double radius = 3.0D + serverLevel.getRandom().nextDouble() * 4.0D;
        Vec3 strike = Vec3.atCenterOf(worldPosition).add(Math.cos(angle) * radius, 0.0D, Math.sin(angle) * radius);
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.ALCHEMY_TRIBULATION_SCATTER,
                strike.add(0.0D, 0.45D, 0.0D), 2.6D, 0.85F, 14);
        spawnVisualLightning(serverLevel, strike);
        serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, strike.x, strike.y + 0.35D, strike.z,
                18, 0.35D, 0.25D, 0.35D, 0.09D);

        AABB damageArea = new AABB(strike.x - 1.65D, strike.y - 1.0D, strike.z - 1.65D,
                strike.x + 1.65D, strike.y + 2.5D, strike.z + 1.65D);
        for (ServerPlayer player : serverLevel.getEntitiesOfClass(ServerPlayer.class, damageArea)) {
            if (!player.isCreative() && !player.isSpectator()) {
                double ratio = type.tier() == AlchemyPillTier.LEGENDARY
                        ? LEGENDARY_SCATTER_DAMAGE_MAX_HEALTH_RATIO
                        : HIGH_SCATTER_DAMAGE_MAX_HEALTH_RATIO;
                float damage = Math.max(1.0F, (float) (player.getMaxHealth() * ratio));
                RpgDamageBridge.hurt(player, RpgDamageBridge.lightning(serverLevel), damage);
            }
        }
    }

    private void spawnVisualLightning(ServerLevel serverLevel, Vec3 pos) {
        LightningBolt lightning = EntityTypes.LIGHTNING_BOLT.create(serverLevel, EntitySpawnReason.EVENT);
        if (lightning != null) {
            lightning.setVisualOnly(true);
            lightning.snapTo(pos);
            serverLevel.addFreshEntity(lightning);
        }
    }

    private void resolveTribulation(ServerLevel serverLevel, AlchemyPillType type) {
        boolean passed = tribulationIntegrity > 0;
        if (passed) {
            ItemStack output = AlchemyRecipeRegistry.createOutput(type, pendingQuality, pendingPattern);
            if (!addToSlot(SLOT_MAIN_OUTPUT, output)) {
                status = STATUS_OUTPUT_FULL;
                return;
            }
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.ALCHEMY_TRIBULATION_SUCCESS,
                    Vec3.atCenterOf(worldPosition).add(0.0D, 0.95D, 0.0D), 3.0D, 1.05F, 24);
            serverLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 1.0D, worldPosition.getZ() + 0.5D,
                    28, 0.45D, 0.55D, 0.45D, 0.09D);
            notifyNearby(serverLevel, Component.literal("\u96f7\u52ab\u5df2\u904e\uff0c\u4e39\u85e5\u6210\u578b\u3002"));
            maybeAddUnstableChaosBonus(serverLevel, output);
            announceNotablePill(serverLevel, type, output, pendingBatchEnhanced);
        } else {
            addByproductOrDrop(new ItemStack(ModItems.FAILED_PILL.get()));
            addChaosInstabilityByproduct();
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.ALCHEMY_TRIBULATION_FAIL,
                    Vec3.atCenterOf(worldPosition).add(0.0D, 0.95D, 0.0D), 3.0D, 1.1F, 24);
            serverLevel.sendParticles(ParticleTypes.SMOKE,
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 1.0D, worldPosition.getZ() + 0.5D,
                    34, 0.5D, 0.45D, 0.5D, 0.05D);
            notifyNearby(serverLevel, Component.literal("\u96f7\u52ab\u64ca\u6563\u85e5\u6027\uff0c\u53ea\u7559\u4e0b\u5ee2\u4e39\u3002"));
        }
        damageFormula();
        clearTribulation();
        clearActiveBatch();
        if (!passed) {
            maybeBreakFurnace(true);
        }
    }

    private void announceNotablePill(ServerLevel serverLevel, AlchemyPillType type, ItemStack output, boolean batchEnhanced) {
        int pattern = AlchemyQuality.pattern(output);
        int quality = AlchemyQuality.quality(output);
        boolean highTier = type.tier().ordinal() >= AlchemyPillTier.HIGH.ordinal();
        boolean highPattern = pattern >= 7;
        boolean notableBatch = batchEnhanced && (pattern > 0 || quality >= AlchemyQuality.PEERLESS);
        if (!highTier && !highPattern && !notableBatch) {
            return;
        }

        Vec3 center = Vec3.atCenterOf(worldPosition).add(0.0D, 1.0D, 0.0D);
        float scale = highPattern ? 1.35F : 1.08F;
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.ALCHEMY_TRIBULATION_SUCCESS,
                center, highPattern ? 5.0D : 3.6D, scale, 30);
        serverLevel.sendParticles(ParticleTypes.END_ROD,
                worldPosition.getX() + 0.5D, worldPosition.getY() + 1.15D, worldPosition.getZ() + 0.5D,
                highPattern ? 36 : 22, 0.48D, 0.45D, 0.48D, 0.035D);
        serverLevel.sendParticles(ParticleTypes.ENCHANT,
                worldPosition.getX() + 0.5D, worldPosition.getY() + 0.95D, worldPosition.getZ() + 0.5D,
                highPattern ? 58 : 34, 0.62D, 0.55D, 0.62D, 0.07D);
        serverLevel.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS,
                highPattern ? 1.05F : 0.75F, highPattern ? 1.55F : 1.35F);

        Component pillName = output.getHoverName();
        Component message = highPattern
                ? Component.literal("\u4e39\u9999\u5927\u76db\uff0c").append(pillName).append(Component.literal("\u7d50\u51fa\u9ad8\u4e39\u7d0b\uff01"))
                : Component.literal("\u4e39\u9999\u56db\u6ea2\uff0c").append(pillName).append(Component.literal("\u5df2\u6210\u3002"));
        notifyNearby(serverLevel, message);
    }

    private void notifyNearby(ServerLevel serverLevel, Component message) {
        AABB area = new AABB(worldPosition).inflate(16.0D);
        for (ServerPlayer player : serverLevel.getEntitiesOfClass(ServerPlayer.class, area)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, message, true);
        }
    }

    private void maybeBreakFurnace(boolean tribulationFailure) {
        if (!(level instanceof ServerLevel serverLevel) || tier().indestructible()) {
            return;
        }
        double chance = switch (tier()) {
            case ROUGH -> tribulationFailure ? 0.18D : 0.12D;
            case BRONZE -> tribulationFailure ? 0.12D : 0.08D;
            case BLACK_IRON -> tribulationFailure ? 0.08D : 0.05D;
            case SPIRIT -> tribulationFailure ? 0.04D : 0.025D;
            case HEAVENLY -> tribulationFailure ? 0.01D : 0.005D;
            case CHAOS -> 0.0D;
        };
        if (serverLevel.getRandom().nextDouble() < chance) {
            damageFurnace(serverLevel, tribulationFailure);
        }
    }

    private void damageFurnace(ServerLevel serverLevel, boolean severe) {
        BlockState state = getBlockState();
        if (!state.hasProperty(AlchemyFurnaceBlock.DAMAGE)) {
            serverLevel.destroyBlock(worldPosition, true);
            return;
        }

        int currentDamage = state.getValue(AlchemyFurnaceBlock.DAMAGE);
        if (currentDamage >= 3) {
            SkillVisualEffects.play(serverLevel, SkillVisualEffects.ALCHEMY_TRIBULATION_FAIL,
                    Vec3.atCenterOf(worldPosition).add(0.0D, 0.8D, 0.0D), 2.4D, 1.0F, 18);
            serverLevel.destroyBlock(worldPosition, true);
            return;
        }

        int nextDamage = currentDamage + 1;
        serverLevel.setBlock(worldPosition, state.setValue(AlchemyFurnaceBlock.DAMAGE, nextDamage), 3);
        serverLevel.playSound(null, worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS,
                severe ? 0.8F : 0.55F, severe ? 1.25F : 1.45F);
        serverLevel.sendParticles(ParticleTypes.SMOKE,
                worldPosition.getX() + 0.5D, worldPosition.getY() + 0.75D, worldPosition.getZ() + 0.5D,
                severe ? 18 : 10, 0.38D, 0.28D, 0.38D, 0.035D);
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.ALCHEMY_FURNACE_DAMAGE,
                Vec3.atCenterOf(worldPosition).add(0.0D, 0.75D, 0.0D), 1.8D, 0.7F + nextDamage * 0.12F, 16);
        notifyNearby(serverLevel, Component.literal("\u4e39\u7210\u51fa\u73fe\u88c2\u75d5\uff08" + nextDamage + "/3\uff09\u3002"));
        setChanged();
    }

    private void clearTribulation() {
        tribulationActive = false;
        tribulationTicks = 0;
        tribulationStrikesDone = 0;
        tribulationTotalStrikes = 0;
        tribulationIntegrity = 0;
        pendingQuality = 0;
        pendingPattern = 0;
        pendingBatchEnhanced = false;
    }

    private void clearActiveBatch() {
        activePillId = "";
        activeQualityBonus = 0.0D;
        activeTribulationWard = 0.0D;
        activeGuardedStrikes = 0;
        activeUnstableChaosEssence = false;
        progress = 0;
        totalTicks = 0;
        mpBoostUsed = 0;
        status = STATUS_IDLE;
    }

    private QualityRoll rollQuality(AlchemyPillType type) {
        double roll = level != null ? level.getRandom().nextDouble() : 0.0D;
        double score = roll + tier().qualityBonus() + activeQualityBonus;
        QualityRoll baseRoll;
        if (type.tier().ordinal() >= AlchemyPillTier.HIGH.ordinal() && tier().ordinal() >= AlchemyFurnaceTier.HEAVENLY.ordinal()) {
            double patternScore = score - 1.18D;
            if (patternScore > 0) {
                int pattern = Math.max(1, Math.min(9, 1 + (int) Math.floor(patternScore / 0.08D)));
                baseRoll = new QualityRoll(AlchemyQuality.PEERLESS, pattern, false);
                return applyBatchQualityBoost(type, baseRoll);
            }
        }
        if (score >= 1.05D) {
            baseRoll = new QualityRoll(AlchemyQuality.PEERLESS, 0, false);
        } else if (score >= 0.78D) {
            baseRoll = new QualityRoll(AlchemyQuality.SUPERIOR, 0, false);
        } else if (score >= 0.48D) {
            baseRoll = new QualityRoll(AlchemyQuality.GOOD, 0, false);
        } else {
            baseRoll = new QualityRoll(AlchemyQuality.MORTAL, 0, false);
        }
        return applyBatchQualityBoost(type, baseRoll);
    }

    private QualityRoll applyBatchQualityBoost(AlchemyPillType type, QualityRoll baseRoll) {
        if (level == null) {
            return baseRoll;
        }
        int queuedBatches = queuedBatchCount(type);
        if (queuedBatches < 4) {
            return baseRoll;
        }

        double chance = Math.min(0.24D,
                0.025D * (queuedBatches - 1) + activeQualityBonus * 0.20D + tier().qualityBonus() * 0.16D);
        if (level.getRandom().nextDouble() >= chance) {
            return baseRoll;
        }

        boolean canFormPattern = type.tier().ordinal() >= AlchemyPillTier.HIGH.ordinal()
                && tier().ordinal() >= AlchemyFurnaceTier.HEAVENLY.ordinal();
        if (canFormPattern) {
            if (baseRoll.pattern() > 0) {
                int bonusPattern = queuedBatches >= 12 && level.getRandom().nextDouble() < 0.35D ? 2 : 1;
                return new QualityRoll(AlchemyQuality.PEERLESS,
                        Math.min(AlchemyQuality.MAX_PATTERN, baseRoll.pattern() + bonusPattern), true);
            }
            if (baseRoll.quality() >= AlchemyQuality.PEERLESS || level.getRandom().nextDouble() < 0.40D) {
                return new QualityRoll(AlchemyQuality.PEERLESS, 1, true);
            }
        }

        int upgradedQuality = Math.min(AlchemyQuality.PEERLESS, baseRoll.quality() + 1);
        if (upgradedQuality != baseRoll.quality()) {
            return new QualityRoll(upgradedQuality, baseRoll.pattern(), true);
        }
        return baseRoll;
    }

    private int queuedBatchCount(AlchemyPillType type) {
        return AlchemyRecipeRegistry.get(type)
                .map(recipe -> 1 + craftableBatchCount(recipe))
                .orElse(1);
    }

    private int craftableBatchCount(AlchemyRecipe recipe) {
        Map<Item, Integer> counts = countIngredientSlots();
        int batches = Integer.MAX_VALUE;
        for (AlchemyRecipe.Entry entry : recipe.ingredients()) {
            batches = Math.min(batches, counts.getOrDefault(entry.item(), 0) / entry.count());
        }
        return batches == Integer.MAX_VALUE ? 0 : Math.max(0, batches);
    }

    private Optional<AlchemyPillType> formulaType() {
        ItemStack formula = items.get(SLOT_FORMULA);
        if (formula.getItem() instanceof AlchemyFormulaItem formulaItem) {
            return Optional.of(formulaItem.type());
        }
        return Optional.empty();
    }

    private boolean hasIngredients(AlchemyRecipe recipe) {
        Map<Item, Integer> counts = countIngredientSlots();
        for (AlchemyRecipe.Entry entry : recipe.ingredients()) {
            if (counts.getOrDefault(entry.item(), 0) < entry.count()) {
                return false;
            }
        }
        return true;
    }

    private Map<Item, Integer> countIngredientSlots() {
        Map<Item, Integer> counts = new HashMap<>();
        int end = INGREDIENT_START + tier().ingredientSlots();
        for (int slot = INGREDIENT_START; slot < end; slot++) {
            ItemStack stack = items.get(slot);
            if (!stack.isEmpty()) {
                counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
            }
        }
        return counts;
    }

    private void consumeIngredients(AlchemyRecipe recipe) {
        for (AlchemyRecipe.Entry entry : recipe.ingredients()) {
            int remaining = entry.count();
            int end = INGREDIENT_START + tier().ingredientSlots();
            for (int slot = INGREDIENT_START; slot < end && remaining > 0; slot++) {
                ItemStack stack = items.get(slot);
                if (stack.is(entry.item())) {
                    int taken = Math.min(remaining, stack.getCount());
                    stack.shrink(taken);
                    remaining -= taken;
                }
            }
        }
    }

    private OptionalMaterialUse consumeOptionalMaterials() {
        double bonus = 0.0D;
        double ward = 0.0D;
        int guards = 0;
        boolean unstableChaosEssence = false;
        if (consumeFirstOptional(ModItems.STABILIZING_POWDER.get())) {
            bonus += 0.12D;
            ward += 0.08D;
        }
        if (consumeFirstOptional(ModItems.PILL_GUARD_JADE.get())) {
            bonus += 0.18D;
            ward += 0.12D;
            guards++;
        }
        if (consumeFirstOptional(ModItems.SPIRIT_ESSENCE.get())) {
            bonus += 0.08D;
            ward += 0.04D;
        }
        if (consumeFirstOptional(ModItems.MUTATED_HERB_ESSENCE.get())) {
            bonus += 0.16D;
            ward += 0.06D;
        }
        if (consumeFirstOptional(ModItems.FLAME_ESSENCE.get())) {
            bonus += 0.06D;
            ward += 0.03D;
        }
        if (consumeFirstOptional(ModItems.FROST_ESSENCE.get())) {
            bonus += 0.06D;
            ward += 0.03D;
        }
        if (consumeFirstOptional(ModItems.THUNDER_ESSENCE.get())) {
            bonus += 0.06D;
            ward += 0.08D;
        }
        if (consumeFirstOptional(ModItems.UNSTABLE_CHAOS_ESSENCE.get())) {
            unstableChaosEssence = true;
        }
        return new OptionalMaterialUse(Math.min(0.42D, bonus), Math.min(0.30D, ward), guards, unstableChaosEssence);
    }

    private boolean consumeFirstOptional(Item item) {
        int end = OPTIONAL_START + tier().optionalSlots();
        for (int slot = OPTIONAL_START; slot < end; slot++) {
            ItemStack stack = items.get(slot);
            if (stack.is(item)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    private boolean outputsPaused() {
        ItemStack main = items.get(SLOT_MAIN_OUTPUT);
        ItemStack byproduct = items.get(SLOT_BYPRODUCT);
        return (!main.isEmpty() && main.getCount() >= main.getMaxStackSize())
                || byproductSlotPaused(byproduct);
    }

    private boolean byproductSlotPaused(ItemStack byproduct) {
        if (byproduct.isEmpty()) {
            return false;
        }
        boolean supportedByproduct = byproduct.is(ModItems.FAILED_PILL.get()) || byproduct.is(ModItems.PILL_ASH.get());
        return !supportedByproduct || byproduct.getCount() >= byproduct.getMaxStackSize();
    }

    private boolean addToSlot(int slot, ItemStack stack) {
        ItemStack existing = items.get(slot);
        if (existing.isEmpty()) {
            items.set(slot, stack);
            return true;
        }
        if (ItemStack.isSameItemSameComponents(existing, stack)
                && existing.getCount() + stack.getCount() <= existing.getMaxStackSize()) {
            existing.grow(stack.getCount());
            return true;
        }
        return false;
    }

    private void addByproductOrDrop(ItemStack stack) {
        if (addToSlot(SLOT_BYPRODUCT, stack)) {
            return;
        }
        dropAtFurnace(stack);
    }

    private void addChaosInstabilityByproduct() {
        if (!activeUnstableChaosEssence) {
            return;
        }
        addByproductOrDrop(new ItemStack(ModItems.PILL_ASH.get()));
    }

    private void maybeAddUnstableChaosBonus(ServerLevel serverLevel, ItemStack output) {
        if (!activeUnstableChaosEssence || serverLevel.getRandom().nextDouble() >= UNSTABLE_CHAOS_EXTRA_OUTPUT_CHANCE) {
            return;
        }
        ItemStack bonus = output.copy();
        bonus.setCount(1);
        if (!addToSlot(SLOT_MAIN_OUTPUT, bonus)) {
            dropAtFurnace(bonus);
        }
        serverLevel.sendParticles(ParticleTypes.PORTAL,
                worldPosition.getX() + 0.5D, worldPosition.getY() + 1.05D, worldPosition.getZ() + 0.5D,
                30, 0.45D, 0.35D, 0.45D, 0.08D);
        serverLevel.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 0.65F);
        notifyNearby(serverLevel, Component.translatable("message.yichederrpg.unstable_chaos_essence.bonus"));
    }

    private void dropAtFurnace(ItemStack stack) {
        if (level instanceof ServerLevel serverLevel && !stack.isEmpty()) {
            Block.popResource(serverLevel, worldPosition.above(), stack);
        }
    }

    private void damageFormula() {
        ItemStack formula = items.get(SLOT_FORMULA);
        if (formula.isEmpty() || !formula.isDamageableItem()) {
            return;
        }
        int nextDamage = formula.getDamageValue() + 1;
        if (nextDamage >= formula.getMaxDamage()) {
            items.set(SLOT_FORMULA, new ItemStack(ModItems.BROKEN_ALCHEMY_FORMULA.get()));
        } else {
            formula.setDamageValue(nextDamage);
        }
    }

    private void resetProgress(int newStatus) {
        if (!activePillId.isBlank()) {
            status = STATUS_CRAFTING;
            return;
        }
        progress = 0;
        totalTicks = 0;
        mpBoostUsed = 0;
        status = newStatus;
    }

    @Override
    protected Component getDefaultName() {
        return Component.literal(tier().displayName());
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
        return new AlchemyFurnaceMenu(id, inventory, this, dataAccess);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        progress = input.getDoubleOr("Progress", 0.0D);
        totalTicks = input.getIntOr("TotalTicks", 0);
        mpBoostUsed = input.getIntOr("MpBoostUsed", 0);
        activePillId = input.getStringOr("ActivePillId", "");
        activeQualityBonus = input.getDoubleOr("ActiveQualityBonus", 0.0D);
        activeTribulationWard = input.getDoubleOr("ActiveTribulationWard", 0.0D);
        activeGuardedStrikes = input.getIntOr("ActiveGuardedStrikes", 0);
        activeUnstableChaosEssence = input.getBooleanOr("ActiveUnstableChaosEssence", false);
        tribulationActive = input.getBooleanOr("TribulationActive", false);
        tribulationTicks = input.getIntOr("TribulationTicks", 0);
        tribulationStrikesDone = input.getIntOr("TribulationStrikesDone", 0);
        tribulationTotalStrikes = input.getIntOr("TribulationTotalStrikes", 0);
        tribulationIntegrity = input.getIntOr("TribulationIntegrity", 0);
        pendingQuality = input.getIntOr("PendingQuality", 0);
        pendingPattern = input.getIntOr("PendingPattern", 0);
        pendingBatchEnhanced = input.getBooleanOr("PendingBatchEnhanced", false);
        fuelTicks = input.getIntOr("FuelTicks", 0);
        maxFuelTicks = input.getIntOr("MaxFuelTicks", 0);
        status = input.getIntOr("Status", STATUS_IDLE);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putDouble("Progress", progress);
        output.putInt("TotalTicks", totalTicks);
        output.putInt("MpBoostUsed", mpBoostUsed);
        output.putString("ActivePillId", activePillId);
        output.putDouble("ActiveQualityBonus", activeQualityBonus);
        output.putDouble("ActiveTribulationWard", activeTribulationWard);
        output.putInt("ActiveGuardedStrikes", activeGuardedStrikes);
        output.putBoolean("ActiveUnstableChaosEssence", activeUnstableChaosEssence);
        output.putBoolean("TribulationActive", tribulationActive);
        output.putInt("TribulationTicks", tribulationTicks);
        output.putInt("TribulationStrikesDone", tribulationStrikesDone);
        output.putInt("TribulationTotalStrikes", tribulationTotalStrikes);
        output.putInt("TribulationIntegrity", tribulationIntegrity);
        output.putInt("PendingQuality", pendingQuality);
        output.putInt("PendingPattern", pendingPattern);
        output.putBoolean("PendingBatchEnhanced", pendingBatchEnhanced);
        output.putInt("FuelTicks", fuelTicks);
        output.putInt("MaxFuelTicks", maxFuelTicks);
        output.putInt("Status", status);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (!isSlotActive(slot)) {
            return false;
        }
        if (slot == SLOT_FORMULA) {
            if (tribulationActive || !activePillId.isBlank()) {
                return false;
            }
            return stack.getItem() instanceof AlchemyFormulaItem;
        }
        if (slot == SLOT_MAIN_OUTPUT || slot == SLOT_BYPRODUCT) {
            return false;
        }
        if (slot == SLOT_FUEL) {
            return SpiritStoneItem.fuelTicks(stack) > 0;
        }
        if (slot >= OPTIONAL_START && slot < SLOT_MAIN_OUTPUT) {
            return isOptionalMaterial(stack);
        }
        return !(stack.getItem() instanceof AlchemyFormulaItem);
    }

    public static boolean isOptionalMaterial(ItemStack stack) {
        return stack.is(ModItems.STABILIZING_POWDER.get())
                || stack.is(ModItems.PILL_GUARD_JADE.get())
                || stack.is(ModItems.SPIRIT_ESSENCE.get())
                || stack.is(ModItems.MUTATED_HERB_ESSENCE.get())
                || stack.is(ModItems.FLAME_ESSENCE.get())
                || stack.is(ModItems.FROST_ESSENCE.get())
                || stack.is(ModItems.THUNDER_ESSENCE.get())
                || stack.is(ModItems.UNSTABLE_CHAOS_ESSENCE.get());
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        if (side == Direction.DOWN) {
            return OUTPUT_SLOTS;
        }
        int[] slots = new int[tier().ingredientSlots() + tier().optionalSlots() + 1];
        int cursor = 0;
        for (int i = 0; i < tier().ingredientSlots(); i++) {
            slots[cursor++] = INGREDIENT_START + i;
        }
        for (int i = 0; i < tier().optionalSlots(); i++) {
            slots[cursor++] = OPTIONAL_START + i;
        }
        slots[cursor] = SLOT_FUEL;
        return slots;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) {
        return slot != SLOT_FORMULA && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return slot == SLOT_MAIN_OUTPUT || slot == SLOT_BYPRODUCT;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 0, state -> state.setAndContinue(IDLE_ANIMATION)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    private record QualityRoll(int quality, int pattern, boolean batchEnhanced) {
    }

    private record OptionalMaterialUse(double qualityBonus, double tribulationWard, int guardedStrikes, boolean unstableChaosEssence) {
    }
}
