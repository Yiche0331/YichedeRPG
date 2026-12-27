package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.blockentity.SpiritVeinStabilizerBlockEntity;
import com.yichede.yichederrpg.menu.SpiritVeinStabilizerMenu;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.MachinePanelScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritVeinStabilizerScreen extends MachinePanelScreen<SpiritVeinStabilizerMenu> {
    private static final int BG = 0xFFE5D6B0;
    private static final int TEXT = 0xFF3F3524;
    private static final int TEXT_MUTED = 0xFF6F6045;
    private static final int TEXT_GREEN = 0xFF267C36;
    private static final int TEXT_RED = 0xFF9A2F25;
    private static final int TEXT_GOLD = 0xFF87550D;
    private static final int PLAYER_INVENTORY_X = 17;
    private static final int PLAYER_INVENTORY_Y = 118;
    private static final int HOTBAR_Y = 176;

    public SpiritVeinStabilizerScreen(SpiritVeinStabilizerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 196, 200, 0xFFD6C69A);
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
        graphics.fill(x, y, x + imageWidth, y + 1, 0xFFF6EBCB);
        graphics.fill(x, y + imageHeight - 1, x + imageWidth, y + imageHeight, PANEL_DARK);
        graphics.fill(x, y, x + 1, y + imageHeight, 0xFFF6EBCB);
        graphics.fill(x + imageWidth - 1, y, x + imageWidth, y + imageHeight, PANEL_DARK);

        drawPanel(graphics, x + 10, y + 18, 70, 64);
        drawPanel(graphics, x + 88, y + 18, 98, 64);
        drawPanel(graphics, x + 8, y + 86, 180, 20);

        drawSlot(graphics, x + 41, y + 42);
        drawBar(graphics, x + 92, y + 43, 72, 10, menu.progressWidth(70), 0xFF65BFD2);
        drawBar(graphics, x + 92, y + 61, 72, 8, menu.stabilityWidth(70), 0xFF7FCC74);

        drawPlayerInventorySlots(graphics, x + PLAYER_INVENTORY_X - 1, y + PLAYER_INVENTORY_Y - 1);
        drawPlayerInventorySlots(graphics, x + PLAYER_INVENTORY_X - 1, y + HOTBAR_Y - 1, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, TEXT, false);
        drawCentered(graphics, Component.translatable("screen.yichederrpg.spirit_vein_stabilizer.powder"), 45, 24, TEXT_GOLD);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_vein_stabilizer.charges",
                menu.charges()), 92, 31, TEXT_MUTED, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_vein_stabilizer.stability",
                menu.stability()), 92, 72, TEXT_MUTED, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_vein_stabilizer.status"), 15, 92, TEXT_MUTED, false);
        graphics.drawString(font, statusText(), 46, 92, statusColor(), false);
        graphics.drawString(font, playerInventoryTitle, PLAYER_INVENTORY_X, 109, TEXT, false);
    }

    private Component statusText() {
        return switch (menu.status()) {
            case SpiritVeinStabilizerBlockEntity.STATUS_TUNING ->
                    Component.translatable("screen.yichederrpg.spirit_vein_stabilizer.tuning");
            case SpiritVeinStabilizerBlockEntity.STATUS_NO_VEIN ->
                    Component.translatable("screen.yichederrpg.spirit_vein_stabilizer.no_vein");
            case SpiritVeinStabilizerBlockEntity.STATUS_STABLE ->
                    Component.translatable("screen.yichederrpg.spirit_vein_stabilizer.stable");
            case SpiritVeinStabilizerBlockEntity.STATUS_NEED_POWDER ->
                    Component.translatable("screen.yichederrpg.spirit_vein_stabilizer.need_powder");
            default -> Component.translatable("screen.yichederrpg.spirit_vein_stabilizer.idle");
        };
    }

    private int statusColor() {
        return switch (menu.status()) {
            case SpiritVeinStabilizerBlockEntity.STATUS_TUNING,
                 SpiritVeinStabilizerBlockEntity.STATUS_STABLE -> TEXT_GREEN;
            case SpiritVeinStabilizerBlockEntity.STATUS_NEED_POWDER -> TEXT_GOLD;
            case SpiritVeinStabilizerBlockEntity.STATUS_NO_VEIN -> TEXT_RED;
            default -> TEXT;
        };
    }
}
