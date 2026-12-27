package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.blockentity.SpiritPoolBlockEntity;
import com.yichede.yichederrpg.menu.SpiritPoolMenu;
import com.yichede.yichederrpg.spiritpool.HubSpiritPoolSavedData;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.RpgContainerScreenBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritPoolScreen extends RpgContainerScreenBridge<SpiritPoolMenu> {
    private static final int LIQUID_TEXT_X = 87;
    private static final int LIQUID_TEXT_MAX_WIDTH = 92;

    private static final int BG = 0xFFE2D4B2;
    private static final int PANEL = 0xFFC3B384;
    private static final int PANEL_DARK = 0xFF6B5A3B;
    private static final int SLOT_BG = 0xFFD1C191;
    private static final int TEXT = 0xFF352A1A;
    private static final int TEXT_MUTED = 0xFF66563A;
    private static final int TEXT_GREEN = 0xFF1F7C5C;
    private static final int TEXT_RED = 0xFFA73225;
    private static final int TEXT_GOLD = 0xFFA16416;

    public SpiritPoolScreen(SpiritPoolMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 196, 194);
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
        graphics.fill(x, y, x + imageWidth, y + imageHeight, BG);
        drawPanel(graphics, x + 10, y + 18, 58, 84);
        drawPanel(graphics, x + 78, y + 18, 108, 84);
        drawSlot(graphics, x + 30, y + 35);

        int barX = x + 88;
        int barY = y + 46;
        graphics.fill(barX, barY, barX + 88, barY + 11, 0xFF3E321F);
        graphics.fill(barX + 1, barY + 1, barX + 87, barY + 10, 0xFF171A18);
        graphics.fill(barX + 1, barY + 1, barX + 1 + menu.liquidWidth(86), barY + 10, 0xFF55C8C2);

        drawPlayerInventorySlots(graphics, x + 7, y + 111);
        drawPlayerInventorySlots(graphics, x + 7, y + 169, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, TEXT, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_pool.input"), 17, 22, TEXT_GOLD, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_pool.liquid"), 87, 22, TEXT_GOLD, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_pool.level", menu.level()),
                LIQUID_TEXT_X, 34, TEXT_GREEN, false);
        graphics.drawString(font, Component.literal(liquidText()), LIQUID_TEXT_X, 60, TEXT_MUTED, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_pool.machine_cost",
                menu.sharedFuelCostPercent()), LIQUID_TEXT_X, 72, menu.surplusActive() ? TEXT_GREEN : TEXT_MUTED, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_pool.passive_gain",
                menu.passiveGain()), LIQUID_TEXT_X, 82, TEXT_MUTED, false);
        drawFit(graphics, upgradeMaterialText(), LIQUID_TEXT_X, 92, LIQUID_TEXT_MAX_WIDTH, upgradeRequirementColor());
        graphics.drawString(font, statusText(), 17, 59, statusColor(), false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_pool.cultivation_title"),
                17, 70, TEXT_MUTED, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_pool.cultivation_exp",
                menu.cultivationReward()), 17, 80, TEXT_GREEN, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_pool.cultivation_cost",
                menu.cultivationCost()), 17, 90, TEXT_MUTED, false);
        graphics.drawString(font, playerInventoryTitle, 8, 102, TEXT, false);
    }

    private String liquidText() {
        String exact = menu.liquid() + " / " + menu.capacity();
        if (font.width(exact) <= LIQUID_TEXT_MAX_WIDTH) {
            return exact;
        }
        return compactNumber(menu.liquid()) + " / " + compactNumber(menu.capacity());
    }

    private static String compactNumber(int value) {
        if (value >= 1_000_000) {
            return compactNumber(value, 1_000_000, "M");
        }
        if (value >= 1_000) {
            return compactNumber(value, 1_000, "K");
        }
        return Integer.toString(value);
    }

    private static String compactNumber(int value, int unit, String suffix) {
        int whole = value / unit;
        int decimal = value * 10 / unit % 10;
        if (decimal == 0 || whole >= 10) {
            return whole + suffix;
        }
        return whole + "." + decimal + suffix;
    }

    private Component statusText() {
        return switch (menu.status()) {
            case SpiritPoolBlockEntity.STATUS_LIQUEFYING ->
                    Component.translatable("screen.yichederrpg.spirit_pool.liquefying");
            case SpiritPoolBlockEntity.STATUS_FULL ->
                    Component.translatable("screen.yichederrpg.spirit_pool.full");
            case SpiritPoolBlockEntity.STATUS_NEED_STONE ->
                    Component.translatable("screen.yichederrpg.spirit_pool.need_stone");
            case SpiritPoolBlockEntity.STATUS_UPGRADING ->
                    Component.translatable("screen.yichederrpg.spirit_pool.upgrading");
            case SpiritPoolBlockEntity.STATUS_NEED_UPGRADE_MATERIAL ->
                    Component.translatable("screen.yichederrpg.spirit_pool.need_upgrade_material");
            default -> Component.translatable("screen.yichederrpg.spirit_pool.idle");
        };
    }

    private Component upgradeMaterialText() {
        int nextRequired = menu.nextRequiredTotalInfused();
        if (nextRequired <= 0) {
            return Component.translatable("screen.yichederrpg.spirit_pool.upgrade_max");
        }
        if (menu.totalInfused() < nextRequired) {
            return Component.translatable("screen.yichederrpg.spirit_pool.upgrade_liquid",
                    compactNumber(nextRequired - menu.totalInfused()));
        }
        return switch (menu.upgradeMaterialType()) {
            case HubSpiritPoolSavedData.UPGRADE_MATERIAL_HIGH_SPIRIT_STONE ->
                    Component.translatable("screen.yichederrpg.spirit_pool.upgrade_high",
                            menu.upgradeMaterialProgress(), menu.upgradeMaterialRequired());
            case HubSpiritPoolSavedData.UPGRADE_MATERIAL_PEAK_SPIRIT_STONE ->
                    Component.translatable("screen.yichederrpg.spirit_pool.upgrade_peak",
                            menu.upgradeMaterialProgress(), menu.upgradeMaterialRequired());
            case HubSpiritPoolSavedData.UPGRADE_MATERIAL_HEAVENLY_SPIRIT_STONE ->
                    Component.translatable("screen.yichederrpg.spirit_pool.upgrade_heavenly",
                            menu.upgradeMaterialProgress(), menu.upgradeMaterialRequired());
            default -> Component.translatable("screen.yichederrpg.spirit_pool.upgrade_none");
        };
    }

    private int upgradeRequirementColor() {
        if (menu.nextRequiredTotalInfused() <= 0) {
            return TEXT_GREEN;
        }
        return menu.upgradeMaterialType() == HubSpiritPoolSavedData.UPGRADE_MATERIAL_NONE ? TEXT_MUTED : TEXT_GOLD;
    }

    private int statusColor() {
        return switch (menu.status()) {
            case SpiritPoolBlockEntity.STATUS_LIQUEFYING -> TEXT_GREEN;
            case SpiritPoolBlockEntity.STATUS_UPGRADING -> TEXT_GOLD;
            case SpiritPoolBlockEntity.STATUS_FULL,
                 SpiritPoolBlockEntity.STATUS_NEED_UPGRADE_MATERIAL,
                 SpiritPoolBlockEntity.STATUS_NEED_STONE -> TEXT_RED;
            default -> TEXT_MUTED;
        };
    }

    private void drawPanel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, PANEL);
        graphics.fill(x, y, x + width, y + 1, 0xFFE8DBB9);
        graphics.fill(x, y + height - 1, x + width, y + height, PANEL_DARK);
        graphics.fill(x, y, x + 1, y + height, 0xFFE8DBB9);
        graphics.fill(x + width - 1, y, x + width, y + height, PANEL_DARK);
    }

    private void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, PANEL_DARK);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_BG);
    }

    private void drawFit(GuiGraphics graphics, Component text, int x, int y, int width, int color) {
        graphics.drawString(font, font.plainSubstrByWidth(text.getString(), width), x, y, color, false);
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
