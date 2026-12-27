package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.blockentity.HerbEssenceExtractorBlockEntity;
import com.yichede.yichederrpg.menu.HerbEssenceExtractorMenu;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.SpiritWorkshopScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

@SuppressWarnings({"null", "MissingNullability"})
public class HerbEssenceExtractorScreen extends SpiritWorkshopScreen<HerbEssenceExtractorMenu> {
    private static final int BG = 0xFF142B2B;
    private static final int TEXT = 0xFFE4EEE4;
    private static final int TEXT_MUTED = 0xFFAAC5B9;
    private static final int TEXT_GREEN = 0xFF7FE0AF;
    private static final int TEXT_RED = 0xFFFF9885;
    private static final int INVENTORY_X = 17;
    private static final int INVENTORY_Y = 118;
    private static final int HOTBAR_Y = 176;

    public HerbEssenceExtractorScreen(HerbEssenceExtractorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 196, 200);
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

        drawPanel(graphics, x + 8, y + 18, 82, 64);
        drawPanel(graphics, x + 94, y + 18, 50, 64);
        drawPanel(graphics, x + 148, y + 18, 40, 64);
        drawPanel(graphics, x + 8, y + 86, 180, 20);

        drawSlot(graphics, x + 21, y + 36);
        drawSlot(graphics, x + 39, y + 36);
        drawSlot(graphics, x + 57, y + 36);
        drawSlot(graphics, x + 21, y + 54);
        drawSlot(graphics, x + 39, y + 54);
        drawSlot(graphics, x + 57, y + 54);
        drawSlot(graphics, x + 158, y + 37);
        drawSlot(graphics, x + 122, y + 62);

        int barX = x + 101;
        int barY = y + 40;
        drawBar(graphics, barX, barY, 36, 9, menu.progressWidth(34), 0xFF5BAE5B);

        int fuelX = x + 101;
        int fuelY = y + 55;
        drawBar(graphics, fuelX, fuelY, 36, 6, menu.fuelWidth(34), 0xFF67C8B5);

        drawPlayerInventorySlots(graphics, x + INVENTORY_X - 1, y + INVENTORY_Y - 1);
        drawPlayerInventorySlots(graphics, x + INVENTORY_X - 1, y + HOTBAR_Y - 1, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, TEXT, false);
        drawCentered(graphics, Component.translatable("screen.yichederrpg.herb_essence_extractor.input"), 49, 24, TEXT_MUTED);
        drawCentered(graphics, Component.literal("萃取"), 119, 24, TEXT_MUTED);
        drawCentered(graphics, Component.translatable("screen.yichederrpg.herb_essence_extractor.output"), 168, 24, TEXT_MUTED);

        graphics.drawString(font, Component.translatable("screen.yichederrpg.herb_essence_extractor.fuel"), 101, 69, TEXT_MUTED, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.herb_essence_extractor.status"), 15, 92, TEXT_MUTED, false);
        graphics.drawString(font, statusText(), 46, 92, statusColor(), false);
        graphics.drawString(font, playerInventoryTitle, INVENTORY_X, 109, TEXT, false);
    }

    private Component statusText() {
        return switch (menu.status()) {
            case HerbEssenceExtractorBlockEntity.STATUS_EXTRACTING ->
                    Component.translatable("screen.yichederrpg.herb_essence_extractor.extracting");
            case HerbEssenceExtractorBlockEntity.STATUS_OUTPUT_FULL ->
                    Component.translatable("screen.yichederrpg.herb_essence_extractor.output_full");
            case HerbEssenceExtractorBlockEntity.STATUS_MISSING_HERBS ->
                    Component.translatable("screen.yichederrpg.herb_essence_extractor.need_herbs");
            case HerbEssenceExtractorBlockEntity.STATUS_MISSING_FUEL ->
                    Component.translatable("screen.yichederrpg.herb_essence_extractor.need_fuel");
            default -> Component.translatable("screen.yichederrpg.herb_essence_extractor.idle");
        };
    }

    private int statusColor() {
        return switch (menu.status()) {
            case HerbEssenceExtractorBlockEntity.STATUS_EXTRACTING -> TEXT_GREEN;
            case HerbEssenceExtractorBlockEntity.STATUS_MISSING_HERBS,
                 HerbEssenceExtractorBlockEntity.STATUS_MISSING_FUEL,
                 HerbEssenceExtractorBlockEntity.STATUS_OUTPUT_FULL -> TEXT_RED;
            default -> TEXT;
        };
    }
}
