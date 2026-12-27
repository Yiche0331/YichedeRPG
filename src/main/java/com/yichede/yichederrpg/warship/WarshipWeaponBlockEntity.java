package com.yichede.yichederrpg.warship;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;

@SuppressWarnings({"null", "MissingNullability"})
public final class WarshipWeaponBlockEntity extends BaseContainerBlockEntity
        implements WorldlyContainer, GeoBlockEntity {
    private static final RawAnimation IDLE =
            RawAnimation.begin().thenLoop("animation.yichederrpg.warship_weapon.idle");
    private static final RawAnimation FIRE =
            RawAnimation.begin().thenPlay("animation.yichederrpg.warship_weapon.fire");
    private static final int[] SLOT = {0};

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);

    public WarshipWeaponBlockEntity(BlockPos pos, BlockState state) {
        super(WarshipContent.WEAPON_BLOCK_ENTITY.get(), pos, state);
    }

    public WarshipWeaponType weaponType() {
        return getBlockState().getBlock() instanceof WarshipWeaponBlock weapon
                ? weapon.type() : WarshipWeaponType.PULSE_CANNON;
    }

    public int ammoCount() {
        return items.getFirst().getCount();
    }

    public boolean insertOneAmmo(ItemStack held) {
        WarshipWeaponType type = weaponType();
        if (!type.requiresAmmo() || held.isEmpty() || !held.is(type.ammoItem())) {
            return false;
        }
        ItemStack stored = items.getFirst();
        if (stored.isEmpty()) {
            items.set(0, held.copyWithCount(1));
        } else if (ItemStack.isSameItemSameComponents(stored, held)
                && stored.getCount() < stored.getMaxStackSize()) {
            stored.grow(1);
        } else {
            return false;
        }
        held.shrink(1);
        setChanged();
        return true;
    }

    public boolean consumeAmmo() {
        WarshipWeaponType type = weaponType();
        if (!type.requiresAmmo()) {
            return true;
        }
        ItemStack stored = items.getFirst();
        if (stored.isEmpty() || !stored.is(type.ammoItem())) {
            return false;
        }
        stored.shrink(1);
        if (stored.isEmpty()) {
            items.set(0, ItemStack.EMPTY);
        }
        setChanged();
        return true;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.yichederrpg.warship_" + weaponType().id());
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
        return 1;
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return null;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 && weaponType().requiresAmmo() && stack.is(weaponType().ammoItem());
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOT;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction direction) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return slot == 0;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(1, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 0, state -> state.setAndContinue(IDLE))
                .triggerableAnim("fire", FIRE));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
