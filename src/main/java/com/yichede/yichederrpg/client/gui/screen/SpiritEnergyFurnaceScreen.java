package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.blockentity.SpiritEnergyFurnaceBlockEntity;
import com.yichede.yichederrpg.menu.SpiritEnergyFurnaceMenu;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.SpiritWorkshopScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritEnergyFurnaceScreen extends SpiritWorkshopScreen<SpiritEnergyFurnaceMenu> {
    private static final int BG = 0xFF142B2B;
    private static final int PANEL = 0xFF29433F;
    private static final int PANEL_SOFT = 0xFF365950;
    private static final int PANEL_DARK = 0xFF6B5A3B;
    private static final int SLOT_BG = 0xFF182C2C;
    private static final int TEXT = 0xFFE4EEE4;
    private static final int TEXT_MUTED = 0xFFAAC5B9;
    private static final int TEXT_GREEN = 0xFF7FE0AF;
    private static final int TEXT_RED = 0xFFFF9885;
    private static final int TEXT_GOLD = 0xFFE1C383;
    private static final int TEXT_AQUA = 0xFF74DCCC;
    private static final int PLAYER_INVENTORY_X = 35;
    private static final int PLAYER_INVENTORY_Y = 122;
    private static final int HOTBAR_Y = 180;

    public SpiritEnergyFurnaceScreen(SpiritEnergyFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 232, 214);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        drawWorkshopBackdrop(graphics, x, y);

        drawPanel(graphics, x + 12, y + 20, 88, 92);
        drawPanel(graphics, x + 108, y + 20, 112, 92);
        drawSlot(graphics, x + 58, y + 35);
        drawSlot(graphics, x + 58, y + 68);
        drawSlot(graphics, x + 161, y + 50);

        drawProgressBar(graphics, x + 116, y + 57, 44, 6, menu.progressWidth(42));
        drawBar(graphics, x + 116, y + 77, 70, 7, menu.fuelWidth(68), 0xFFD0A33D);
        drawFuelFlame(graphics, x + 190, y + 73);

        drawPlayerInventorySlots(graphics, x + PLAYER_INVENTORY_X - 1, y + PLAYER_INVENTORY_Y - 1);
        drawPlayerInventorySlots(graphics, x + PLAYER_INVENTORY_X - 1, y + HOTBAR_Y - 1, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, TEXT, false);
        drawCentered(graphics, Component.translatable("screen.yichederrpg.spirit_energy_furnace.input"), 67, 26, TEXT_GOLD);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_energy_furnace.fuel"), 17, 73, TEXT_GOLD, false);
        drawCentered(graphics, Component.translatable("screen.yichederrpg.spirit_energy_furnace.output"), 164, 26, TEXT_GOLD);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_energy_furnace.status"), 116, 93, TEXT_MUTED, false);
        graphics.drawString(font, statusText(), 150, 93, statusColor(), false);
        graphics.drawString(font, playerInventoryTitle, PLAYER_INVENTORY_X, 113, TEXT, false);
    }

    private Component statusText() {
        return switch (menu.status()) {
            case SpiritEnergyFurnaceBlockEntity.STATUS_SMELTING ->
                    Component.translatable("screen.yichederrpg.spirit_energy_furnace.smelting");
            case SpiritEnergyFurnaceBlockEntity.STATUS_MISSING_INPUT ->
                    Component.translatable("screen.yichederrpg.spirit_energy_furnace.need_input");
            case SpiritEnergyFurnaceBlockEntity.STATUS_NO_RECIPE ->
                    Component.translatable("screen.yichederrpg.spirit_energy_furnace.no_recipe");
            case SpiritEnergyFurnaceBlockEntity.STATUS_OUTPUT_FULL ->
                    Component.translatable("screen.yichederrpg.spirit_energy_furnace.output_full");
            case SpiritEnergyFurnaceBlockEntity.STATUS_MISSING_FUEL ->
                    Component.translatable("screen.yichederrpg.spirit_energy_furnace.need_fuel");
            default -> Component.translatable("screen.yichederrpg.spirit_energy_furnace.idle");
        };
    }

    private int statusColor() {
        return switch (menu.status()) {
            case SpiritEnergyFurnaceBlockEntity.STATUS_SMELTING -> TEXT_GREEN;
            case SpiritEnergyFurnaceBlockEntity.STATUS_MISSING_FUEL -> TEXT_GOLD;
            case SpiritEnergyFurnaceBlockEntity.STATUS_NO_RECIPE,
                 SpiritEnergyFurnaceBlockEntity.STATUS_OUTPUT_FULL -> TEXT_RED;
            default -> TEXT_AQUA;
        };
    }
















}
