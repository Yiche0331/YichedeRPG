package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.blockentity.SpiritForgingAnvilBlockEntity;
import com.yichede.yichederrpg.menu.SpiritForgingAnvilMenu;
import com.yichede.yichederrpg.network.packet.SetSpiritForgingAnvilNamePacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import com.yichede.yichederrpg.menu.SpiritWorkshopAccess;
import net.minecraft.client.input.KeyEvent;
import com.yichede.yichederrpg.client.gui.RpgContainerScreenBridge;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritForgingAnvilScreen extends RpgContainerScreenBridge<SpiritForgingAnvilMenu> {
    private static final int BG = 0xFFE5D6B0;
    private static final int PANEL = 0xFFBFAE86;
    private static final int PANEL_SOFT = 0xFFD6C69A;
    private static final int PANEL_DARK = 0xFF6B5A3B;
    private static final int SLOT_BG = 0xFFCDBB8F;
    private static final int TEXT = 0xFF3F3524;
    private static final int TEXT_MUTED = 0xFF6F6045;
    private static final int TEXT_GREEN = 0xFF267C36;
    private static final int TEXT_RED = 0xFF9A2F25;
    private static final int TEXT_GOLD = 0xFF87550D;
    private static final int TEXT_AQUA = 0xFF19868C;
    private static final int PLAYER_INVENTORY_X = 35;
    private static final int PLAYER_INVENTORY_Y = 150;
    private static final int HOTBAR_Y = 208;

    private EditBox name;
    private ItemStack lastLeftStack = ItemStack.EMPTY;
    private boolean syncingName;

    public SpiritForgingAnvilScreen(SpiritForgingAnvilMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 232, 254);
    }

    @Override
    protected void init() {
        super.init();
        Button forgingTab = Button.builder(Component.translatable("screen.yichederrpg.workshop.forging"), b -> {})
                .bounds(leftPos + 12, topPos + 230, 100, 18).build();
        forgingTab.active = false;
        addRenderableWidget(forgingTab);
        addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.workshop.tempering"), b -> {
            if (minecraft != null && minecraft.gameMode != null)
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, SpiritWorkshopAccess.TEMPERING);
        }).bounds(leftPos + 120, topPos + 230, 100, 18)
                .tooltip(Tooltip.create(Component.translatable("screen.yichederrpg.workshop.keep_items"))).build());
        name = new EditBox(font, leftPos + 24, topPos + 25, 151, 12,
                Component.translatable("screen.yichederrpg.spirit_forging_anvil.name"));
        name.setCanLoseFocus(false);
        name.setTextColor(0xFFFFFFFF);
        name.setTextColorUneditable(0xFFB8B8B8);
        name.setBordered(false);
        name.setMaxLength(50);
        name.setResponder(this::onNameChanged);
        syncNameField(true);
        addWidget(name);
        setInitialFocus(name);
    }

    @Override
    public void resize(int width, int height) {
        String value = name == null ? "" : name.getValue();
        super.resize(width, height);
        name.setValue(value);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape() && minecraft.player != null) {
            minecraft.player.closeContainer();
            return true;
        }
        return name.keyPressed(event) || name.canConsumeInput() || super.keyPressed(event);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        syncNameField(false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        name.extractRenderState(graphics.extractor());
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, BG);
        graphics.fill(x, y, x + imageWidth, y + 1, 0xFFF6EBCB);
        graphics.fill(x, y + imageHeight - 1, x + imageWidth, y + imageHeight, PANEL_DARK);
        graphics.fill(x, y, x + 1, y + imageHeight, 0xFFF6EBCB);
        graphics.fill(x + imageWidth - 1, y, x + imageWidth, y + imageHeight, PANEL_DARK);

        drawPanel(graphics, x + 12, y + 20, 168, 98);
        drawPanel(graphics, x + 184, y + 20, 40, 98);
        drawNameBox(graphics, x + 21, y + 22, 156, 16);
        drawSlot(graphics, x + 44, y + 42);
        drawSlot(graphics, x + 93, y + 42);
        drawSlot(graphics, x + 44, y + 83);
        drawSlot(graphics, x + 121, y + 83);
        drawSlot(graphics, x + 149, y + 83);
        drawSlot(graphics, x + 195, y + 42);
        drawArrow(graphics, x + 68, y + 47);
        drawArrow(graphics, x + 144, y + 47);
        drawFuelFlame(graphics, x + 21, y + 83);
        drawBar(graphics, x + 68, y + 89, 48, 7, menu.fuelWidth(46), 0xFFD0A33D);

        drawPlayerInventorySlots(graphics, x + PLAYER_INVENTORY_X - 1, y + PLAYER_INVENTORY_Y - 1);
        drawPlayerInventorySlots(graphics, x + PLAYER_INVENTORY_X - 1, y + HOTBAR_Y - 1, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, TEXT, false);
        drawCentered(graphics, Component.translatable("screen.yichederrpg.spirit_forging_anvil.left"), 53, 61, TEXT_GOLD);
        drawCentered(graphics, Component.translatable("screen.yichederrpg.spirit_forging_anvil.right"), 102, 61, TEXT_GOLD);
        drawCentered(graphics, Component.translatable("screen.yichederrpg.spirit_forging_anvil.result"), 204, 61, TEXT_GOLD);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_forging_anvil.fuel"), 20, 104, TEXT_GOLD, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_forging_anvil.stabilizing"), 116, 104, TEXT_GOLD, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_forging_anvil.high_purity"), 148, 104, TEXT_GOLD, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_forging_anvil.energy", menu.energyCost()), 14, 121, TEXT_MUTED, false);
        graphics.drawString(font, statusText(), 96, 121, statusColor(), false);
        if (menu.stabilizingCost() > 0 || menu.highPurityCost() > 0) {
            graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_forging_anvil.materials",
                    menu.stabilizingCost(), menu.highPurityCost()), 14, 130, TEXT_MUTED, false);
        }
        graphics.drawString(font, playerInventoryTitle, PLAYER_INVENTORY_X, PLAYER_INVENTORY_Y - 9, TEXT, false);
    }

    private void onNameChanged(String value) {
        if (syncingName) {
            return;
        }
        Slot slot = menu.getSlot(SpiritForgingAnvilBlockEntity.SLOT_LEFT);
        if (!slot.hasItem()) {
            return;
        }
        String nameValue = value;
        ItemStack stack = slot.getItem();
        if (!stack.has(DataComponents.CUSTOM_NAME) && value.equals(stack.getHoverName().getString())) {
            nameValue = "";
        }
        if (menu.setItemName(nameValue)) {
            RpgNetworkBridge.sendToServer(new SetSpiritForgingAnvilNamePacket(menu.containerId, nameValue));
        }
    }

    private void syncNameField(boolean force) {
        if (name == null) {
            return;
        }
        ItemStack stack = menu.getSlot(SpiritForgingAnvilBlockEntity.SLOT_LEFT).getItem();
        if (!force && ItemStack.isSameItemSameComponents(stack, lastLeftStack)
                && stack.getCount() == lastLeftStack.getCount()) {
            return;
        }
        lastLeftStack = stack.copy();
        syncingName = true;
        name.setValue(stack.isEmpty() ? "" : stack.getHoverName().getString());
        name.setEditable(!stack.isEmpty());
        syncingName = false;
        if (!stack.isEmpty()) {
            setFocused(name);
        }
    }

    private Component statusText() {
        return switch (menu.status()) {
            case SpiritForgingAnvilMenu.STATUS_READY ->
                    Component.translatable("screen.yichederrpg.spirit_forging_anvil.ready");
            case SpiritForgingAnvilMenu.STATUS_INVALID ->
                    Component.translatable("screen.yichederrpg.spirit_forging_anvil.invalid");
            case SpiritForgingAnvilMenu.STATUS_MISSING_ENERGY ->
                    Component.translatable("screen.yichederrpg.spirit_forging_anvil.need_energy");
            case SpiritForgingAnvilMenu.STATUS_MISSING_MATERIAL ->
                    Component.translatable("screen.yichederrpg.spirit_forging_anvil.need_material");
            default -> Component.translatable("screen.yichederrpg.spirit_forging_anvil.idle");
        };
    }

    private int statusColor() {
        return switch (menu.status()) {
            case SpiritForgingAnvilMenu.STATUS_READY -> TEXT_GREEN;
            case SpiritForgingAnvilMenu.STATUS_MISSING_ENERGY -> TEXT_GOLD;
            case SpiritForgingAnvilMenu.STATUS_INVALID,
                 SpiritForgingAnvilMenu.STATUS_MISSING_MATERIAL -> TEXT_RED;
            default -> TEXT_AQUA;
        };
    }

    private void drawPanel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, PANEL);
        graphics.fill(x + 1, y + 1, x + width - 1, y + 13, PANEL_SOFT);
        graphics.fill(x, y, x + width, y + 1, 0xFFE8DBB9);
        graphics.fill(x, y + height - 1, x + width, y + height, PANEL_DARK);
        graphics.fill(x, y, x + 1, y + height, 0xFFE8DBB9);
        graphics.fill(x + width - 1, y, x + width, y + height, PANEL_DARK);
    }

    private void drawNameBox(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0xFF3E321F);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF1C1A15);
    }

    private void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, PANEL_DARK);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_BG);
    }

    private void drawArrow(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y + 5, x + 18, y + 8, 0xFF6B5A3B);
        graphics.fill(x + 14, y + 2, x + 17, y + 11, 0xFF6B5A3B);
        graphics.fill(x + 17, y + 4, x + 20, y + 9, 0xFF6B5A3B);
    }

    private void drawBar(GuiGraphics graphics, int x, int y, int width, int height, int filled, int color) {
        graphics.fill(x, y, x + width, y + height, 0xFF3E321F);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF1C1A15);
        graphics.fill(x + 1, y + 1, x + 1 + filled, y + height - 1, color);
    }

    private void drawFuelFlame(GuiGraphics graphics, int x, int y) {
        graphics.fill(x + 4, y, x + 7, y + 3, 0xFF8A2519);
        graphics.fill(x + 3, y + 2, x + 8, y + 6, 0xFFC44A20);
        graphics.fill(x + 1, y + 6, x + 10, y + 12, 0xFFC44A20);
        graphics.fill(x + 2, y + 9, x + 9, y + 13, 0xFF8A2519);
        graphics.fill(x + 4, y + 4, x + 8, y + 11, 0xFFFFB52C);
        graphics.fill(x + 5, y + 6, x + 7, y + 12, 0xFFFFE58A);
    }

    private void drawCentered(GuiGraphics graphics, Component text, int centerX, int y, int color) {
        graphics.drawString(font, text, centerX - font.width(text) / 2, y, color, false);
    }

    private void drawPlayerInventorySlots(GuiGraphics graphics, int x, int y) {
        drawPlayerInventorySlots(graphics, x, y, 3);
    }

    private void drawPlayerInventorySlots(GuiGraphics graphics, int x, int y, int rows) {
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < 9; column++) {
                drawSlot(graphics, x + column * 18, y + row * 18);
            }
        }
    }
}
