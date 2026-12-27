package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.accessory.SpaceRingMenuSlots;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.equipment.Affix;
import com.yichede.yichederrpg.api.equipment.IEquipmentAPI;
import com.yichede.yichederrpg.equipment.SpiritTemperingAffixHelper;
import com.yichede.yichederrpg.registry.ModMenuTypes;
import com.yichede.yichederrpg.blockentity.SpiritForgingAnvilBlockEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritTemperingMenu extends AbstractContainerMenu {
    public static final int SLOT_WEAPON = 0;
    public static final int SLOT_COST = 1;
    public static final int SLOT_COUNT = 2;

    public static final int PLAYER_INVENTORY_START = SLOT_COUNT;
    public static final int PLAYER_INVENTORY_END = PLAYER_INVENTORY_START + 27;
    public static final int HOTBAR_START = PLAYER_INVENTORY_END;
    public static final int HOTBAR_END = HOTBAR_START + 9;

    private final SimpleContainer container;
    private final SpiritForgingAnvilBlockEntity source;

    public SpiritTemperingMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    public SpiritTemperingMenu(int id, Inventory inventory, SpiritForgingAnvilBlockEntity source) {
        super(ModMenuTypes.SPIRIT_TEMPERING.get(), id);
        this.source = source;
        this.container = new SimpleContainer(SLOT_COUNT);
        this.container.startOpen(inventory.player);

        addSlot(new WeaponSlot(this.container, SLOT_WEAPON, 34, 48));
        addSlot(new CostSlot(this.container, SLOT_COST, 78, 48));
        addPlayerInventory(inventory);
        addSpaceRingSidebar(inventory, 252, 112);
    }

    private void addPlayerInventory(Inventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 40 + column * 18, 112 + row * 18, Slot.Section.INVENTORY));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 40 + column * 18, 170, Slot.Section.HOTBAR));
        }
    }

    private void addSpaceRingSidebar(Inventory inventory, int left, int top) {
        for (Slot slot : SpaceRingMenuSlots.create(inventory.player, left, top)) {
            addSlot(slot);
        }
    }

    public ItemStack getWeaponStack() {
        return container.getItem(SLOT_WEAPON);
    }

    public ItemStack getCostStack() {
        return container.getItem(SLOT_COST);
    }

    public void markTemperingChanged() {
        container.setChanged();
        getSlot(SLOT_WEAPON).setChanged();
        getSlot(SLOT_COST).setChanged();
        broadcastChanges();
    }

    public boolean canTemper() {
        return RPGSystemAPI.getEquipmentAPI()
                .map(api -> {
                    ItemStack weapon = getWeaponStack();
                    return SpiritTemperingAffixHelper.isSupportedWeapon(api, weapon)
                            && !SpiritTemperingAffixHelper.hasTemperingAffix(api, weapon)
                            && SpiritTemperingAffixHelper.costItemFor(api.getRarity(weapon)) != null
                            && !SpiritTemperingAffixHelper.candidatesFor(api, weapon).isEmpty()
                            && SpiritTemperingAffixHelper.hasRequiredCost(api, weapon, getCostStack());
                })
                .orElse(false);
    }

    public Component statusText() {
        return RPGSystemAPI.getEquipmentAPI()
                .map(api -> statusText(api))
                .orElse(Component.translatable("message.yichederrpg.spirit_tempering_table.unavailable"));
    }

    private Component statusText(IEquipmentAPI api) {
        ItemStack weapon = getWeaponStack();
        if (weapon.isEmpty()) {
            return Component.translatable("screen.yichederrpg.spirit_tempering.empty_weapon");
        }
        if (!SpiritTemperingAffixHelper.isSupportedWeapon(api, weapon)) {
            return Component.translatable("message.yichederrpg.spirit_tempering_table.invalid_weapon");
        }
        if (SpiritTemperingAffixHelper.hasTemperingAffix(api, weapon)) {
            return Component.translatable("message.yichederrpg.spirit_tempering_table.already_tempered");
        }

        Item costItem = SpiritTemperingAffixHelper.costItemFor(api.getRarity(weapon));
        if (costItem == null) {
            return Component.translatable("message.yichederrpg.spirit_tempering_table.rarity_too_low");
        }
        if (SpiritTemperingAffixHelper.candidatesFor(api, weapon).isEmpty()) {
            return Component.translatable("message.yichederrpg.spirit_tempering_table.no_candidate");
        }
        if (!SpiritTemperingAffixHelper.hasRequiredCost(api, weapon, getCostStack())) {
            return Component.translatable("message.yichederrpg.spirit_tempering_table.need_cost",
                    Component.translatable(costItem.getDescriptionId()));
        }
        return Component.translatable("screen.yichederrpg.spirit_tempering.ready");
    }

    public Component costText() {
        return RPGSystemAPI.getEquipmentAPI()
                .map(api -> {
                    ItemStack weapon = getWeaponStack();
                    Item costItem = SpiritTemperingAffixHelper.requiredCostItem(api, weapon);
                    if (costItem == null) {
                        return Component.translatable("screen.yichederrpg.spirit_tempering.cost_none");
                    }
                    return Component.translatable("screen.yichederrpg.spirit_tempering.cost",
                            Component.translatable(costItem.getDescriptionId()));
                })
                .orElse(Component.translatable("screen.yichederrpg.spirit_tempering.cost_unknown"));
    }

    public List<Component> previewLines() {
        return RPGSystemAPI.getEquipmentAPI()
                .map(api -> previewLines(api))
                .orElseGet(() -> List.of(Component.translatable("message.yichederrpg.spirit_tempering_table.unavailable")));
    }

    private List<Component> previewLines(IEquipmentAPI api) {
        ItemStack weapon = getWeaponStack();
        if (weapon.isEmpty()) {
            return List.of(Component.translatable("screen.yichederrpg.spirit_tempering.preview_empty"));
        }
        List<Affix> candidates = SpiritTemperingAffixHelper.candidatesFor(api, weapon);
        if (candidates.isEmpty()) {
            return List.of(Component.translatable("screen.yichederrpg.spirit_tempering.preview_none"));
        }
        List<Component> lines = new ArrayList<>();
        for (Affix affix : candidates) {
            lines.add(Component.literal("- ").append(affix.getDisplayName()));
            if (lines.size() >= 5) {
                break;
            }
        }
        return lines;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().isClientSide() || SpiritWorkshopAccess.isValid(source, player);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button != SpiritWorkshopAccess.FORGING || !(player instanceof ServerPlayer)
                || !SpiritWorkshopAccess.isValid(source, player)) return false;
        return SpiritWorkshopAccess.openPage(source, player, source);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide()) {
            clearContainer(player, container);
        }
        container.stopOpen(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index < SLOT_COUNT) {
                if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, HOTBAR_END, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (isValidWeapon(stack)) {
                if (!moveItemStackTo(stack, SLOT_WEAPON, SLOT_WEAPON + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (SpiritTemperingAffixHelper.isTemperingCostItem(stack)) {
                if (!moveItemStackTo(stack, SLOT_COST, SLOT_COST + 1, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (index < HOTBAR_START) {
                if (!moveItemStackTo(stack, HOTBAR_START, HOTBAR_END, false)) {
                    return ItemStack.EMPTY;
                }
            } else if (!moveItemStackTo(stack, PLAYER_INVENTORY_START, PLAYER_INVENTORY_END, false)) {
                return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (stack.getCount() == result.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, stack);
        }
        return result;
    }

    private static boolean isValidWeapon(ItemStack stack) {
        return RPGSystemAPI.getEquipmentAPI()
                .map(api -> SpiritTemperingAffixHelper.isSupportedWeapon(api, stack))
                .orElse(false);
    }

    private static class WeaponSlot extends Slot {
        WeaponSlot(SimpleContainer container, int slot, int x, int y) {
            super(container, slot, x, y, Slot.Section.INPUT);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return isValidWeapon(stack);
        }
    }

    private static class CostSlot extends Slot {
        CostSlot(SimpleContainer container, int slot, int x, int y) {
            super(container, slot, x, y, Slot.Section.SECOND_INPUT);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return SpiritTemperingAffixHelper.isTemperingCostItem(stack);
        }
    }
}
