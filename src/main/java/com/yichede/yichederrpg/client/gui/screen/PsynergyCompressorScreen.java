package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.SpiritWorkshopScreen;
import com.yichede.yichederrpg.storage.PsynergyCompressorBlockEntity;
import com.yichede.yichederrpg.storage.PsynergyCompressorMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

@SuppressWarnings({"null", "MissingNullability"})
public class PsynergyCompressorScreen extends SpiritWorkshopScreen<PsynergyCompressorMenu> {
    private static final int BG = 0xFF1F2630;
    private static final int PANEL = 0xFF344151;
    private static final int PANEL_SOFT = 0xFF485B70;
    private static final int BORDER_DARK = 0xFF0D1118;
    private static final int BORDER_LIGHT = 0xFF7EA6B8;
    private static final int SLOT_BG = 0xFF25303C;
    private static final int TEXT = 0xFFE7F5FF;
    private static final int TEXT_MUTED = 0xFF9FB5C3;
    private static final int TEXT_GOOD = 0xFF70D782;
    private static final int TEXT_WARN = 0xFFE3BE55;
    private static final int TEXT_BAD = 0xFFFF7A6C;
    private static final int PLAYER_INVENTORY_X = 35;
    private static final int PLAYER_INVENTORY_Y = 122;
    private static final int HOTBAR_Y = 180;

    public PsynergyCompressorScreen(PsynergyCompressorMenu menu, Inventory inventory, Component title) {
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

        drawPanel(graphics, x + 12, y + 20, 42, 92);
        drawPanel(graphics, x + 56, y + 20, 92, 92);
        drawPanel(graphics, x + 154, y + 20, 66, 92);
        drawSlot(graphics, x + 22, y + 50);
        drawSlot(graphics, x + 22, y + 86);
        drawEnergyBar(graphics, x + 43, y + 86, 6, 18, menu.fuelHeight(16));
        for (int row = 0; row < 2; row++) {
            for (int column = 0; column < 4; column++) {
                drawSlot(graphics, x + 57 + column * 18, y + 41 + row * 18);
            }
        }
        drawSlot(graphics, x + 173, y + 50);
        drawProgressBar(graphics, x + 158, y + 59, 13, 5, menu.progressWidth(11));
        drawPlayerInventorySlots(graphics, x + PLAYER_INVENTORY_X - 1, y + PLAYER_INVENTORY_Y - 1, 3);
        drawPlayerInventorySlots(graphics, x + PLAYER_INVENTORY_X - 1, y + HOTBAR_Y - 1, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, TEXT, false);
        drawCentered(graphics, Component.translatable("screen.yichederrpg.psynergy_compressor.template"), 33, 26, TEXT_MUTED);
        drawCentered(graphics, Component.translatable("screen.yichederrpg.psynergy_compressor.energy"), 33, 73, TEXT_MUTED);
        drawCentered(graphics, Component.translatable("screen.yichederrpg.psynergy_compressor.materials"), 102, 26, TEXT_MUTED);
        drawCentered(graphics, Component.translatable("screen.yichederrpg.psynergy_compressor.output"), 187, 26, TEXT_MUTED);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.psynergy_compressor.status"), 61, 93, TEXT_MUTED, false);
        graphics.drawString(font, statusText(), 103, 93, statusColor(), false);
        graphics.drawString(font, playerInventoryTitle, PLAYER_INVENTORY_X, 113, TEXT, false);
    }

    private Component statusText() {
        return switch (menu.status()) {
            case PsynergyCompressorBlockEntity.STATUS_COMPRESSING ->
                    Component.translatable("screen.yichederrpg.psynergy_compressor.compressing");
            case PsynergyCompressorBlockEntity.STATUS_MISSING_MATERIALS ->
                    Component.translatable("screen.yichederrpg.psynergy_compressor.need_materials");
            case PsynergyCompressorBlockEntity.STATUS_NO_RECIPE ->
                    Component.translatable("screen.yichederrpg.psynergy_compressor.no_recipe");
            case PsynergyCompressorBlockEntity.STATUS_OUTPUT_FULL ->
                    Component.translatable("screen.yichederrpg.psynergy_compressor.output_full");
            case PsynergyCompressorBlockEntity.STATUS_MISSING_FUEL ->
                    Component.translatable("screen.yichederrpg.psynergy_compressor.need_energy");
            default -> Component.translatable("screen.yichederrpg.psynergy_compressor.idle");
        };
    }

    private int statusColor() {
        return switch (menu.status()) {
            case PsynergyCompressorBlockEntity.STATUS_COMPRESSING -> TEXT_GOOD;
            case PsynergyCompressorBlockEntity.STATUS_MISSING_MATERIALS -> TEXT_WARN;
            case PsynergyCompressorBlockEntity.STATUS_NO_RECIPE,
                 PsynergyCompressorBlockEntity.STATUS_OUTPUT_FULL -> TEXT_BAD;
            case PsynergyCompressorBlockEntity.STATUS_MISSING_FUEL -> TEXT_WARN;
            default -> TEXT_MUTED;
        };
    }












}
