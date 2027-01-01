package com.yichede.yichederrpg.blockentity;

import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.menu.SpiritPoolMenu;
import com.yichede.yichederrpg.experience.ExperienceBalance;
import com.yichede.yichederrpg.registry.ModBlockEntities;
import com.yichede.yichederrpg.hubraid.HubRaidManager;
import com.yichede.yichederrpg.spiritpool.HubSpiritPoolSavedData;
import com.yichede.yichederrpg.spiritpool.SpiritPoolVisuals;
import net.minecraft.ChatFormatting;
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
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritPoolBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_COUNT = 1;

    public static final int DATA_LIQUID = 0;
    public static final int DATA_CAPACITY = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_LEVEL = 3;
    public static final int DATA_SHARED_FUEL_COST_PERCENT = 4;
    public static final int DATA_CULTIVATION_COST = 5;
    public static final int DATA_CULTIVATION_REWARD = 6;
    public static final int DATA_SURPLUS_ACTIVE = 7;
    public static final int DATA_PASSIVE_GAIN = 8;
    public static final int DATA_UPGRADE_MATERIAL_TYPE = 9;
    public static final int DATA_UPGRADE_MATERIAL_PROGRESS = 10;
    public static final int DATA_UPGRADE_MATERIAL_REQUIRED = 11;
    public static final int DATA_TOTAL_INFUSED = 12;
    public static final int DATA_NEXT_REQUIRED_TOTAL_INFUSED = 13;
    public static final int DATA_COUNT = 14;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_LIQUEFYING = 1;
    public static final int STATUS_FULL = 2;
    public static final int STATUS_NEED_STONE = 3;
    public static final int STATUS_UPGRADING = 4;
    public static final int STATUS_NEED_UPGRADE_MATERIAL = 5;

    private static final int[] INPUT_SLOTS = new int[]{SLOT_INPUT};
    private static final int[] NO_SLOTS = new int[0];
    private static final int CULTIVATION_INTERVAL_TICKS = 100;
    private static final int PASSIVE_GENERATION_INTERVAL_TICKS = 1_200;
    private static final long STATUS_NOTICE_COOLDOWN_TICKS = 200L;

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private int status = STATUS_IDLE;
    private long lastFullNoticeGameTime;
    private long lastNeedStoneNoticeGameTime;
    private long lastCultivationPausedNoticeGameTime;
    private long lastUpgradeNoticeGameTime;

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            HubSpiritPoolSavedData data = currentData();
            return switch (index) {
                case DATA_LIQUID -> data.liquid();
                case DATA_CAPACITY -> data.capacity();
                case DATA_STATUS -> status;
                case DATA_LEVEL -> data.level();
                case DATA_SHARED_FUEL_COST_PERCENT -> data.sharedFuelCostPercent();
                case DATA_CULTIVATION_COST -> data.cultivationLiquidCost();
                case DATA_CULTIVATION_REWARD -> HubRaidManager.adjustedSpiritPoolOutput(level, data.cultivationExperienceReward());
                case DATA_SURPLUS_ACTIVE -> data.surplusActive() ? 1 : 0;
                case DATA_PASSIVE_GAIN -> isMirror() ? 0 : HubRaidManager.adjustedSpiritPoolOutput(level, data.passiveLiquidPerMinute());
                case DATA_UPGRADE_MATERIAL_TYPE -> data.upgradeMaterialType();
                case DATA_UPGRADE_MATERIAL_PROGRESS -> data.upgradeMaterialProgress();
                case DATA_UPGRADE_MATERIAL_REQUIRED -> data.upgradeMaterialRequired();
                case DATA_TOTAL_INFUSED -> data.totalInfused();
                case DATA_NEXT_REQUIRED_TOTAL_INFUSED -> data.nextRequiredTotalInfused();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            if (index == DATA_STATUS) {
                status = value;
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public SpiritPoolBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.SPIRIT_POOL.get(), pos, blockState);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritPoolBlockEntity pool) {
        if (level.isClientSide() || ModDimensions.isRPGHubMirror(level)) {
            return;
        }
        if (pool.tickPool()) {
            setChanged(level, pos, state);
        }
    }

    public ContainerData dataAccess() {
        return dataAccess;
    }

    public static boolean isFuel(ItemStack stack) {
        return SpiritStoneItem.fuelTicks(stack) > 0;
    }

    private boolean tickPool() {
        int oldStatus = status;
        if (!(level instanceof ServerLevel serverLevel)) {
            status = STATUS_IDLE;
            return oldStatus != status;
        }

        long gameTime = serverLevel.getGameTime();
        if (gameTime % 40L == 0L) {
            SpiritPoolVisuals.update(serverLevel);
        }

        HubSpiritPoolSavedData data = HubSpiritPoolSavedData.get(serverLevel);
        boolean passiveGenerated = false;
        if (gameTime % PASSIVE_GENERATION_INTERVAL_TICKS == 0L) {
            passiveGenerated = data.generatePassiveLiquid(serverLevel);
            if (passiveGenerated) {
                serverLevel.sendParticles(ParticleTypes.GLOW,
                        worldPosition.getX() + 0.5D, worldPosition.getY() + 1.1D, worldPosition.getZ() + 0.5D,
                        10, 0.38D, 0.12D, 0.38D, 0.01D);
            }
        }
        if (gameTime % CULTIVATION_INTERVAL_TICKS == 0L) {
            rewardPlayersCultivatingInPool(serverLevel, data);
        }

        ItemStack input = items.get(SLOT_INPUT);
        int liquidValue = SpiritStoneItem.liquidValue(input);
        if (input.isEmpty()) {
            status = data.liquid() > 0 ? STATUS_IDLE : STATUS_NEED_STONE;
            if (status == STATUS_NEED_STONE) {
                maybeNotifyNeedStone(serverLevel);
            }
            return passiveGenerated || oldStatus != status;
        }
        if (liquidValue <= 0) {
            status = STATUS_NEED_STONE;
            maybeNotifyNeedStone(serverLevel);
            return passiveGenerated || oldStatus != status;
        }

        if (data.canAcceptUpgradeMaterial(input)) {
            int oldLevel = data.level();
            int materialType = data.upgradeMaterialType();
            Component materialName = input.getHoverName();
            data.addUpgradeMaterial(serverLevel, input);
            status = STATUS_UPGRADING;
            notifyUpgradeMaterial(serverLevel, materialName, data.upgradeMaterialProgress(), data.upgradeMaterialRequired());
            if (data.level() > oldLevel) {
                notifyLevelUp(serverLevel, data);
            }
            playInfusionEffects(serverLevel, materialType == HubSpiritPoolSavedData.UPGRADE_MATERIAL_PEAK_SPIRIT_STONE
                    || materialType == HubSpiritPoolSavedData.UPGRADE_MATERIAL_HEAVENLY_SPIRIT_STONE);
            return true;
        }
        if (!data.canAcceptFull(liquidValue)) {
            if (data.upgradeMaterialType() != HubSpiritPoolSavedData.UPGRADE_MATERIAL_NONE) {
                status = STATUS_NEED_UPGRADE_MATERIAL;
                maybeNotifyUpgradeRequirement(serverLevel, data);
            } else {
                status = STATUS_FULL;
                maybeNotifyFull(serverLevel);
            }
            return passiveGenerated || oldStatus != status;
        }

        int oldLevel = data.level();
        input.shrink(1);
        data.addLiquid(serverLevel, liquidValue);
        status = STATUS_LIQUEFYING;
        if (data.level() > oldLevel) {
            notifyLevelUp(serverLevel, data);
        }
        playInfusionEffects(serverLevel, false);
        return true;
    }

    private void rewardPlayersCultivatingInPool(ServerLevel level, HubSpiritPoolSavedData data) {
        AABB poolArea = new AABB(
                worldPosition.getX() - 3.0D, worldPosition.getY() + 1.0D, worldPosition.getZ() - 3.0D,
                worldPosition.getX() + 4.0D, worldPosition.getY() + 3.0D, worldPosition.getZ() + 4.0D
        );
        int liquidCost = data.cultivationLiquidCost();
        int experienceReward = HubRaidManager.adjustedSpiritPoolOutput(level, data.cultivationExperienceReward());
        boolean rewarded = false;
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, poolArea, player -> !player.isSpectator())) {
            // Full breakthrough reserve / level 500 / disabled rewards must not burn cultivation fuel.
            if (ExperienceBalance.previewReward(player, experienceReward) <= 0) continue;
            if (!data.consumeLiquid(level, liquidCost)) {
                maybeNotifyCultivationPaused(level);
                break;
            }
            int actualExperience = ExperienceBalance.grantExperienceAndGetActual(player, experienceReward);
            rewarded = true;
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.spirit_pool.cultivation",
                    actualExperience, liquidCost).withStyle(ChatFormatting.AQUA), true);
            level.sendParticles(ParticleTypes.ENCHANT,
                    player.getX(), player.getY() + 0.8D, player.getZ(),
                    10, 0.28D, 0.35D, 0.28D, 0.02D);
        }
        if (rewarded) {
            level.playSound(null, worldPosition, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.35F, 1.55F);
        }
    }

    private void maybeNotifyFull(ServerLevel level) {
        long gameTime = level.getGameTime();
        if (gameTime - lastFullNoticeGameTime < STATUS_NOTICE_COOLDOWN_TICKS) {
            return;
        }
        lastFullNoticeGameTime = gameTime;
        notifyNearby(level, Component.translatable("message.yichederrpg.spirit_pool.full").withStyle(ChatFormatting.RED), true);
    }

    private void maybeNotifyNeedStone(ServerLevel level) {
        long gameTime = level.getGameTime();
        if (gameTime - lastNeedStoneNoticeGameTime < STATUS_NOTICE_COOLDOWN_TICKS) {
            return;
        }
        lastNeedStoneNoticeGameTime = gameTime;
        notifyNearby(level, Component.translatable("message.yichederrpg.spirit_pool.need_stone").withStyle(ChatFormatting.YELLOW), true);
    }

    private void maybeNotifyCultivationPaused(ServerLevel level) {
        long gameTime = level.getGameTime();
        if (gameTime - lastCultivationPausedNoticeGameTime < STATUS_NOTICE_COOLDOWN_TICKS) {
            return;
        }
        lastCultivationPausedNoticeGameTime = gameTime;
        notifyNearby(level, Component.translatable("message.yichederrpg.spirit_pool.cultivation_paused")
                .withStyle(ChatFormatting.RED), true);
    }

    private void maybeNotifyUpgradeRequirement(ServerLevel level, HubSpiritPoolSavedData data) {
        long gameTime = level.getGameTime();
        if (gameTime - lastUpgradeNoticeGameTime < STATUS_NOTICE_COOLDOWN_TICKS) {
            return;
        }
        lastUpgradeNoticeGameTime = gameTime;
        notifyNearby(level, Component.translatable("message.yichederrpg.spirit_pool.upgrade_required",
                upgradeMaterialName(data.upgradeMaterialType()), data.upgradeMaterialProgress(), data.upgradeMaterialRequired())
                .withStyle(ChatFormatting.YELLOW), true);
    }

    private void notifyUpgradeMaterial(ServerLevel level, Component materialName, int progress, int required) {
        notifyNearby(level, Component.translatable("message.yichederrpg.spirit_pool.upgrade_material",
                materialName, progress, required).withStyle(ChatFormatting.GOLD), true);
    }

    private void notifyLevelUp(ServerLevel level, HubSpiritPoolSavedData data) {
        notifyNearby(level,
                Component.translatable("message.yichederrpg.spirit_pool.level_up", data.level(), data.capacity())
                        .withStyle(ChatFormatting.GOLD),
                false);
        HubRaidManager.forceRaidFromSpiritPoolUpgrade(level, data.level());
    }

    private Component upgradeMaterialName(int materialType) {
        return switch (materialType) {
            case HubSpiritPoolSavedData.UPGRADE_MATERIAL_HIGH_SPIRIT_STONE ->
                    Component.translatable("item.yichederrpg.high_spirit_stone");
            case HubSpiritPoolSavedData.UPGRADE_MATERIAL_PEAK_SPIRIT_STONE ->
                    Component.translatable("item.yichederrpg.peak_spirit_stone");
            case HubSpiritPoolSavedData.UPGRADE_MATERIAL_HEAVENLY_SPIRIT_STONE ->
                    Component.translatable("item.yichederrpg.heavenly_spirit_stone");
            default -> Component.translatable("screen.yichederrpg.spirit_pool.upgrade_none");
        };
    }

    private void playInfusionEffects(ServerLevel level, boolean major) {
        level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS,
                major ? 1.0F : 0.75F, major ? 1.25F : 0.8F);
        level.sendParticles(major ? ParticleTypes.END_ROD : ParticleTypes.ENCHANT,
                worldPosition.getX() + 0.5D, worldPosition.getY() + 1.1D, worldPosition.getZ() + 0.5D,
                major ? 32 : 18, 0.45D, 0.18D, 0.45D, major ? 0.03D : 0.02D);
    }

    private void notifyNearby(ServerLevel level, Component message, boolean actionBar) {
        AABB noticeArea = new AABB(
                worldPosition.getX() - 7.0D, worldPosition.getY() - 1.0D, worldPosition.getZ() - 7.0D,
                worldPosition.getX() + 8.0D, worldPosition.getY() + 5.0D, worldPosition.getZ() + 8.0D
        );
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, noticeArea, player -> !player.isSpectator())) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, message, actionBar);
        }
    }

    private HubSpiritPoolSavedData currentData() {
        if (level instanceof ServerLevel serverLevel) {
            return HubSpiritPoolSavedData.get(serverLevel);
        }
        return new HubSpiritPoolSavedData();
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.yichederrpg.spirit_pool_core");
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
        return new SpiritPoolMenu(id, inventory, this, dataAccess);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        status = input.getIntOr("Status", STATUS_IDLE);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("Status", status);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == SLOT_INPUT && !isMirror() && isFuel(stack);
    }

    private boolean isMirror() {
        return level != null && ModDimensions.isRPGHubMirror(level);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return isMirror() ? NO_SLOTS : INPUT_SLOTS;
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
