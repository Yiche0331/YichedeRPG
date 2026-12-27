package com.yichede.yichederrpg.blockentity;

import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.api.skill.SkillCastResult;
import com.yichede.yichederrpg.item.BlankSkillTalismanItem;
import com.yichede.yichederrpg.item.SkillTalismanItem;
import com.yichede.yichederrpg.registry.ModBlockEntities;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.ParticleTypes;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

public class SpiritTalismanAltarBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, MenuProvider {
    public static final String IMPRINT_TARGET_TAG = "yichederrpg:spirit_talisman_altar_target";
    private static final String TARGET_POS_TAG = "yichederrpg:spirit_talisman_altar_pos";
    private static final String TARGET_UUID_TAG = "ImprintTargetUuid";
    private static final int TARGET_SYNC_INTERVAL = 20;

    private static final int SLOT_TALISMAN = 0;
    private static final int SLOT_COUNT = 1;
    private static final int[] INSERT_SLOTS = {SLOT_TALISMAN};
    private static final int[] EMPTY_SLOTS = {};

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private UUID imprintTargetUuid;
    private int targetSyncTicks;

    public SpiritTalismanAltarBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.SPIRIT_TALISMAN_ALTAR.get(), pos, blockState);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpiritTalismanAltarBlockEntity altar) {
        if (level instanceof ServerLevel serverLevel) {
            altar.tickImprintTarget(serverLevel);
        }
    }

    public boolean handleUse(Player player, ItemStack held) {
        ItemStack stored = items.get(SLOT_TALISMAN);
        if (held.getItem() instanceof BlankSkillTalismanItem && stored.isEmpty()) {
            ItemStack placed = held.copyWithCount(1);
            items.set(SLOT_TALISMAN, placed);
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            setChangedAndUpdate();
            syncImprintTarget();
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.spirit_talisman_altar.placed",
                    placed.getHoverName()), true);
            return true;
        }

        if (held.isEmpty() && !stored.isEmpty()) {
            ItemStack taken = stored.copy();
            items.set(SLOT_TALISMAN, ItemStack.EMPTY);
            setChangedAndUpdate();
            syncImprintTarget();
            if (!player.addItem(taken)) {
                player.drop(taken, false, net.minecraft.util.Prediction.SERVER_ONLY);
            }
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.spirit_talisman_altar.taken",
                    taken.getHoverName()), true);
            return true;
        }

        if (stored.isEmpty()) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.spirit_talisman_altar.need_blank"), true);
        } else {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.spirit_talisman_altar.occupied",
                    stored.getHoverName()), true);
        }
        return true;
    }

    public SkillCastResult validateImprintTarget() {
        ItemStack stored = items.get(SLOT_TALISMAN);
        if (stored.isEmpty()) {
            return SkillCastResult.fail(SkillCastResult.FailReason.CANNOT_CAST,
                    Component.translatable("message.yichederrpg.spirit_talisman_altar.need_blank"));
        }
        if (!(stored.getItem() instanceof BlankSkillTalismanItem)) {
            return SkillCastResult.fail(SkillCastResult.FailReason.CANNOT_CAST,
                    Component.translatable("message.yichederrpg.spirit_talisman_altar.not_blank"));
        }
        syncImprintTarget();
        return SkillCastResult.success();
    }

    public SkillCastResult tryImprint(ServerPlayer player, Skill skill, int skillLevel) {
        SkillCastResult ready = validateImprintTarget();
        if (!ready.isSuccess()) {
            return ready;
        }

        ItemStack stored = items.get(SLOT_TALISMAN);
        BlankSkillTalismanItem blank = (BlankSkillTalismanItem) stored.getItem();

        ItemStack imprinted = SkillTalismanItem.create(blank.tier(), skill.getStringId(), skillLevel);
        items.set(SLOT_TALISMAN, imprinted);
        setChangedAndUpdate();
        syncImprintTarget();
        if (this.level instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, worldPosition, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.9F, 1.35F);
            serverLevel.sendParticles(ParticleTypes.ENCHANT,
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 0.9D, worldPosition.getZ() + 0.5D,
                    24, 0.36D, 0.22D, 0.36D, 0.12D);
            serverLevel.sendParticles(ParticleTypes.GLOW,
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 1.04D, worldPosition.getZ() + 0.5D,
                    10, 0.22D, 0.12D, 0.22D, 0.02D);
        }
        return SkillCastResult.success(Component.translatable("message.yichederrpg.spirit_talisman_altar.imprinted",
                skill.getDisplayName(), imprinted.getHoverName()));
    }

    @Nullable
    public LivingEntity getImprintTargetEntity() {
        if (!hasBlankTalisman() || !(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        return ensureImprintTarget(serverLevel);
    }

    public void removeImprintTarget() {
        if (level instanceof ServerLevel serverLevel) {
            removeImprintTarget(serverLevel);
        }
    }

    public static boolean isImprintTarget(Entity entity) {
        return entity instanceof ArmorStand
                && entity.getPersistentData().getBooleanOr(IMPRINT_TARGET_TAG, false);
    }

    public void playImprintCastFeedback(Player player, Skill skill) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        Vec3 altarCenter = Vec3.atCenterOf(worldPosition).add(0.0D, 0.45D, 0.0D);
        Vec3 casterPoint = player.getEyePosition().add(player.getViewVector(1.0F).scale(0.35D));
        SkillVisualEffects.playLine(serverLevel, SkillVisualEffects.MANA_BOLT_TRAIL, casterPoint, altarCenter, 0.8D);
        SkillVisualEffects.play(serverLevel, SkillVisualEffects.GENERIC_ENCHANT_HIT,
                altarCenter, 1.1D, 1.15F, 8);
        float pitch = 1.18F + Math.floorMod(skill.getStringId().hashCode(), 20) / 100.0F;
        serverLevel.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.75F, pitch);
        serverLevel.sendParticles(ParticleTypes.WITCH,
                worldPosition.getX() + 0.5D, worldPosition.getY() + 1.02D, worldPosition.getZ() + 0.5D,
                18, 0.28D, 0.18D, 0.28D, 0.04D);
    }

    public void dropContents(Level level, BlockPos pos) {
        Containers.dropContents(level, pos, this);
    }

    private void tickImprintTarget(ServerLevel serverLevel) {
        if (targetSyncTicks > 0) {
            targetSyncTicks--;
            return;
        }
        targetSyncTicks = TARGET_SYNC_INTERVAL;
        syncImprintTarget(serverLevel);
    }

    private void syncImprintTarget() {
        if (level instanceof ServerLevel serverLevel) {
            syncImprintTarget(serverLevel);
        }
    }

    private void syncImprintTarget(ServerLevel serverLevel) {
        if (hasBlankTalisman()) {
            ensureImprintTarget(serverLevel);
        } else {
            removeImprintTarget(serverLevel);
        }
    }

    private boolean hasBlankTalisman() {
        ItemStack stored = items.get(SLOT_TALISMAN);
        return stored.getItem() instanceof BlankSkillTalismanItem;
    }

    private ArmorStand ensureImprintTarget(ServerLevel serverLevel) {
        ArmorStand target = currentImprintTarget(serverLevel);
        if (target == null) {
            target = findNearbyImprintTarget(serverLevel);
        }
        if (target == null) {
            target = new ArmorStand(serverLevel,
                    worldPosition.getX() + 0.5D,
                    worldPosition.getY(),
                    worldPosition.getZ() + 0.5D);
            serverLevel.addFreshEntity(target);
        }
        configureImprintTarget(target);
        imprintTargetUuid = target.getUUID();
        return target;
    }

    @Nullable
    private ArmorStand currentImprintTarget(ServerLevel serverLevel) {
        if (imprintTargetUuid == null) {
            return null;
        }
        Entity entity = serverLevel.getEntity(imprintTargetUuid);
        if (entity instanceof ArmorStand stand && !stand.isRemoved()
                && isOwnedImprintTarget(stand)) {
            return stand;
        }
        imprintTargetUuid = null;
        return null;
    }

    @Nullable
    private ArmorStand findNearbyImprintTarget(ServerLevel serverLevel) {
        AABB area = new AABB(worldPosition).inflate(2.0D);
        List<ArmorStand> targets = serverLevel.getEntitiesOfClass(ArmorStand.class, area, this::isOwnedImprintTarget);
        ArmorStand first = null;
        for (ArmorStand target : targets) {
            if (first == null) {
                first = target;
            } else {
                target.discard();
            }
        }
        return first;
    }

    private void configureImprintTarget(ArmorStand target) {
        target.setPos(worldPosition.getX() + 0.5D, worldPosition.getY(), worldPosition.getZ() + 0.5D);
        target.setInvisible(true);
        target.setPermanentlyInvulnerable(true);
        target.setNoGravity(true);
        target.setSilent(true);
        target.setCustomNameVisible(false);
        target.addTag(IMPRINT_TARGET_TAG);
        target.getPersistentData().putBoolean(IMPRINT_TARGET_TAG, true);
        target.getPersistentData().putLong(TARGET_POS_TAG, worldPosition.asLong());
    }

    private boolean isOwnedImprintTarget(ArmorStand target) {
        CompoundTag data = target.getPersistentData();
        return data.getBooleanOr(IMPRINT_TARGET_TAG, false)
                && data.getLongOr(TARGET_POS_TAG, Long.MIN_VALUE) == worldPosition.asLong();
    }

    private void removeImprintTarget(ServerLevel serverLevel) {
        ArmorStand target = currentImprintTarget(serverLevel);
        if (target != null) {
            target.discard();
        }
        findNearbyImprintTarget(serverLevel);
        AABB area = new AABB(worldPosition).inflate(2.0D);
        serverLevel.getEntitiesOfClass(ArmorStand.class, area, this::isOwnedImprintTarget)
                .forEach(ArmorStand::discard);
        imprintTargetUuid = null;
    }

    private void setChangedAndUpdate() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.yichederrpg.spirit_talisman_altar");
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

    @Nullable
    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return null;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        imprintTargetUuid = input.read(TARGET_UUID_TAG, UUIDUtil.CODEC).orElse(null);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        if (imprintTargetUuid != null) {
            output.store(TARGET_UUID_TAG, UUIDUtil.CODEC, imprintTargetUuid);
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == SLOT_TALISMAN && stack.getItem() instanceof BlankSkillTalismanItem;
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
