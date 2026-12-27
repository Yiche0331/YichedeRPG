package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.menu.AwakenedChaosFruitTreeCoreMenu;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import com.yichede.yichederrpg.client.gui.MachinePanelScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

@SuppressWarnings({"null", "MissingNullability"})
public class AwakenedChaosFruitTreeCoreScreen extends MachinePanelScreen<AwakenedChaosFruitTreeCoreMenu> {
    private static final int BG = 0xFFE5D6B0;
    private static final int TEXT = 0xFF3F3524;
    private static final int TEXT_MUTED = 0xFF6F6045;
    private static final int TEXT_GREEN = 0xFF267C36;
    private static final int TEXT_GOLD = 0xFF87550D;
    private static final int TEXT_RED = 0xFF9A2F25;
    private static final int PLAYER_INVENTORY_X = 17;
    private static final int PLAYER_INVENTORY_Y = 132;
    private static final int HOTBAR_Y = 190;

    private Button cultivateButton;

    public AwakenedChaosFruitTreeCoreScreen(AwakenedChaosFruitTreeCoreMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 196, 214, 0xFFD8C89C);
    }

    @Override
    protected void init() {
        super.init();
        cultivateButton = Button.builder(Component.translatable("screen.yichederrpg.awakened_chaos_tree.cultivate"),
                        button -> sendCultivate())
                .bounds(leftPos + 25, topPos + 76, 56, 18)
                .build();
        addRenderableWidget(cultivateButton);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (cultivateButton != null) {
            cultivateButton.active = menu.canCultivate();
            cultivateButton.setMessage(Component.translatable(menu.cultivationComplete()
                    ? "screen.yichederrpg.awakened_chaos_tree.grow"
                    : "screen.yichederrpg.awakened_chaos_tree.cultivate"));
        }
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

        drawPanel(graphics, x + 10, y + 20, 82, 78);
        drawPanel(graphics, x + 100, y + 20, 86, 78);
        drawPanel(graphics, x + 10, y + 102, 176, 18);

        drawSlot(graphics, x + 41, y + 47);
        drawBar(graphics, x + 107, y + 48, 72, 9, menu.poolLiquidWidth(70), 0xFF55C8C2);
        drawBar(graphics, x + 107, y + 76, 72, 9, menu.cultivationWidth(70), 0xFF8ECF6F);

        drawPlayerInventorySlots(graphics, x + PLAYER_INVENTORY_X - 1, y + PLAYER_INVENTORY_Y - 1);
        drawPlayerInventorySlots(graphics, x + PLAYER_INVENTORY_X - 1, y + HOTBAR_Y - 1, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawCenteredString(font, Component.translatable("screen.yichederrpg.awakened_chaos_tree.title"),
                imageWidth / 2, 8, TEXT);
        drawCentered(graphics, Component.translatable("screen.yichederrpg.awakened_chaos_tree.cultivation_slot"),
                51, 26, TEXT_GOLD);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.awakened_chaos_tree.status"),
                106, 26, TEXT_MUTED, false);
        graphics.drawString(font, statusText(), 106, 36, statusColor(), false);
        graphics.drawString(font, Component.literal(liquidText()), 107, 59, TEXT_MUTED, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.awakened_chaos_tree.growth",
                menu.cultivationNutrients(), menu.requiredCultivationNutrients()), 107, 87, TEXT_MUTED, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.awakened_chaos_tree.upkeep",
                menu.upkeepIntervalSeconds(), menu.upkeepLiquidCost()), 17, 107, TEXT_MUTED, false);
        graphics.drawString(font, playerInventoryTitle, PLAYER_INVENTORY_X, 123, TEXT, false);
    }

    private void sendCultivate() {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, AwakenedChaosFruitTreeCoreMenu.BUTTON_CULTIVATE);
        }
    }

    private Component statusText() {
        if (menu.cultivationComplete()) {
            return Component.translatable("screen.yichederrpg.awakened_chaos_tree.complete");
        }
        return menu.vital()
                ? Component.translatable("screen.yichederrpg.awakened_chaos_tree.vital")
                : Component.translatable("screen.yichederrpg.awakened_chaos_tree.low_vitality");
    }

    private int statusColor() {
        if (menu.cultivationComplete()) {
            return TEXT_GREEN;
        }
        return menu.vital() ? TEXT_GREEN : TEXT_RED;
    }

    private String liquidText() {
        return compactNumber(menu.poolLiquid()) + " / " + compactNumber(menu.poolCapacity());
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
}
