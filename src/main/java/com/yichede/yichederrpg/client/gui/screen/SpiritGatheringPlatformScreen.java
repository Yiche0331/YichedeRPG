package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.blockentity.SpiritGatheringPlatformBlockEntity;
import com.yichede.yichederrpg.menu.SpiritGatheringPlatformMenu;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.RpgContainerScreenBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritGatheringPlatformScreen extends RpgContainerScreenBridge<SpiritGatheringPlatformMenu> {
    private static final int BG = 0xFFE4D4AE;
    private static final int PANEL = 0xFFC3B184;
    private static final int PANEL_DARK = 0xFF6B5A3B;
    private static final int SLOT_BG = 0xFFD0BF91;
    private static final int TEXT = 0xFF352A1A;
    private static final int TEXT_MUTED = 0xFF66563A;
    private static final int TEXT_GREEN = 0xFF207A38;
    private static final int TEXT_RED = 0xFFA73225;
    private static final int TEXT_GOLD = 0xFFA16416;

    public SpiritGatheringPlatformScreen(SpiritGatheringPlatformMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, Component.translatable("screen.yichederrpg.spirit_gathering_platform.title"), 230, 166);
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
        drawPanel(graphics, x + 10, y + 18, 70, 55);
        drawPanel(graphics, x + 94, y + 18, 126, 55);
        for (int i = 0; i < SpiritGatheringPlatformBlockEntity.OUTPUT_COUNT; i++) {
            drawSlot(graphics, x + SpiritGatheringPlatformMenu.OUTPUT_SLOT_X + i * 18,
                    y + SpiritGatheringPlatformMenu.OUTPUT_SLOT_Y - 1);
        }

        int barX = x + 24;
        int barY = y + 42;
        graphics.fill(barX, barY, barX + 44, barY + 10, 0xFF3E321F);
        graphics.fill(barX + 1, barY + 1, barX + 43, barY + 9, 0xFF1A1814);
        int filled = menu.progressWidth(42);
        graphics.fill(barX + 1, barY + 1, barX + 1 + filled, barY + 9, 0xFF55BFA6);

        drawPlayerInventorySlots(graphics, x + SpiritGatheringPlatformMenu.PLAYER_INVENTORY_X - 1,
                y + SpiritGatheringPlatformMenu.PLAYER_INVENTORY_Y - 1);
        drawPlayerInventorySlots(graphics, x + SpiritGatheringPlatformMenu.PLAYER_INVENTORY_X - 1,
                y + SpiritGatheringPlatformMenu.HOTBAR_Y - 1, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, TEXT, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_gathering_platform.progress"), 16, 22, TEXT_GOLD, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_gathering_platform.output"), 145, 22, TEXT_GOLD, false);
        graphics.drawString(font, statusText(), 16, 56, statusColor(), false);
        if (menu.veinMaxAura() > 0) {
            graphics.drawString(font, Component.literal(menu.veinTier().displayName()), 101, 56, textColor(menu.veinTier().color()), false);
            graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_gathering_platform.aura", menu.auraPercent()), 101, 66, TEXT_MUTED, false);
        }
        graphics.drawString(font, playerInventoryTitle, SpiritGatheringPlatformMenu.PLAYER_INVENTORY_X, 74, TEXT, false);
    }

    private Component statusText() {
        return switch (menu.status()) {
            case SpiritGatheringPlatformBlockEntity.STATUS_GATHERING ->
                    Component.translatable("screen.yichederrpg.spirit_gathering_platform.gathering", stoneName());
            case SpiritGatheringPlatformBlockEntity.STATUS_NO_VEIN ->
                    Component.translatable("screen.yichederrpg.spirit_gathering_platform.no_vein");
            case SpiritGatheringPlatformBlockEntity.STATUS_VEIN_EXHAUSTED ->
                    Component.translatable("screen.yichederrpg.spirit_gathering_platform.vein_exhausted");
            case SpiritGatheringPlatformBlockEntity.STATUS_OUTPUT_FULL ->
                    Component.translatable("screen.yichederrpg.spirit_gathering_platform.output_full");
            case SpiritGatheringPlatformBlockEntity.STATUS_PLATFORM_LIMIT ->
                    Component.translatable("screen.yichederrpg.spirit_gathering_platform.platform_limit");
            default -> Component.translatable("screen.yichederrpg.spirit_gathering_platform.idle");
        };
    }

    private Component stoneName() {
        return switch (menu.outputTier()) {
            case LOW -> Component.translatable("screen.yichederrpg.spirit_gathering_platform.stone.low");
            case MID -> Component.translatable("screen.yichederrpg.spirit_gathering_platform.stone.mid");
            case HIGH -> Component.translatable("screen.yichederrpg.spirit_gathering_platform.stone.high");
            case PEAK -> Component.translatable("screen.yichederrpg.spirit_gathering_platform.stone.peak");
            case HEAVENLY -> Component.translatable("screen.yichederrpg.spirit_gathering_platform.stone.heavenly");
        };
    }

    private int statusColor() {
        return menu.status() == SpiritGatheringPlatformBlockEntity.STATUS_GATHERING ? TEXT_GREEN
                : menu.status() == SpiritGatheringPlatformBlockEntity.STATUS_IDLE ? TEXT_MUTED : TEXT_RED;
    }

    private static int textColor(ChatFormatting formatting) {
        return switch (formatting) {
            case BLACK -> 0xFF000000;
            case DARK_BLUE -> 0xFF0000AA;
            case DARK_GREEN -> 0xFF00AA00;
            case DARK_AQUA -> 0xFF00AAAA;
            case DARK_RED -> 0xFFAA0000;
            case DARK_PURPLE -> 0xFFAA00AA;
            case GOLD -> 0xFFFFAA00;
            case GRAY -> 0xFFAAAAAA;
            case DARK_GRAY -> 0xFF555555;
            case BLUE -> 0xFF5555FF;
            case GREEN -> 0xFF55FF55;
            case AQUA -> 0xFF55FFFF;
            case RED -> 0xFFFF5555;
            case LIGHT_PURPLE -> 0xFFFF55FF;
            case YELLOW -> 0xFFFFFF55;
            case WHITE -> 0xFFFFFFFF;
            default -> 0xFFFFFFFF;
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
