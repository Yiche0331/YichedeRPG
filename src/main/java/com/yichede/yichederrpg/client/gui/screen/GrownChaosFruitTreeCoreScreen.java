package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.menu.GrownChaosFruitTreeCoreMenu;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import com.yichede.yichederrpg.client.gui.RpgContainerScreenBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

@SuppressWarnings({"null", "MissingNullability"})
public class GrownChaosFruitTreeCoreScreen extends RpgContainerScreenBridge<GrownChaosFruitTreeCoreMenu> {
    private static final int BG = 0xFFE5D6B0;
    private static final int PANEL = 0xFFBFAE86;
    private static final int PANEL_SOFT = 0xFFD8C89C;
    private static final int PANEL_DARK = 0xFF6B5A3B;
    private static final int SLOT_BG = 0xFFCDBB8F;
    private static final int TEXT = 0xFF3F3524;
    private static final int TEXT_MUTED = 0xFF6F6045;
    private static final int TEXT_GREEN = 0xFF267C36;
    private static final int TEXT_GOLD = 0xFF87550D;
    private static final int TEXT_RED = 0xFF9A2F25;
    private static final int PLAYER_INVENTORY_X = 75;
    private static final int PLAYER_INVENTORY_Y = 184;
    private static final int HOTBAR_Y = 242;

    private Button feedButton;
    private Button bloomButton;
    private Button saplingButton;

    public GrownChaosFruitTreeCoreScreen(GrownChaosFruitTreeCoreMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 312, 266);
    }

    @Override
    protected void init() {
        super.init();
        feedButton = Button.builder(Component.translatable("screen.yichederrpg.grown_chaos_tree.feed"),
                        button -> sendFeed())
                .bounds(leftPos + 18, topPos + 99, 36, 16)
                .build();
        addRenderableWidget(feedButton);
        bloomButton = Button.builder(Component.translatable("screen.yichederrpg.grown_chaos_tree.bloom"),
                        button -> sendBloom())
                .bounds(leftPos + 58, topPos + 99, 36, 16)
                .build();
        addRenderableWidget(bloomButton);
        saplingButton = Button.builder(Component.translatable("screen.yichederrpg.grown_chaos_tree.sapling"),
                        button -> sendSapling())
                .bounds(leftPos + 98, topPos + 99, 36, 16)
                .build();
        addRenderableWidget(saplingButton);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (feedButton != null) {
            feedButton.active = menu.canFeed();
        }
        if (bloomButton != null) {
            bloomButton.active = menu.canBloom();
        }
        if (saplingButton != null) {
            saplingButton.active = menu.canCultivateSapling();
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

        drawPanel(graphics, x + 12, y + 20, 128, 106);
        drawPanel(graphics, x + 148, y + 20, 152, 106);
        drawPanel(graphics, x + 12, y + 130, 288, 42);

        drawInputSlots(graphics, x + 49, y + 37);
        drawBar(graphics, x + 158, y + 58, 128, 10, menu.poolLiquidWidth(126), 0xFF55C8C2);
        drawBar(graphics, x + 158, y + 91, 128, 10, menu.fruitWidth(126), 0xFF8E5CE6);

        drawPlayerInventorySlots(graphics, x + PLAYER_INVENTORY_X - 1, y + PLAYER_INVENTORY_Y - 1);
        drawPlayerInventorySlots(graphics, x + PLAYER_INVENTORY_X - 1, y + HOTBAR_Y - 1, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawCenteredString(font, title, imageWidth / 2, 8, TEXT);
        drawCentered(graphics, Component.translatable("screen.yichederrpg.grown_chaos_tree.nutrient_grid"),
                76, 26, TEXT_GOLD);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.grown_chaos_tree.status"),
                158, 27, TEXT_MUTED, false);
        graphics.drawString(font, statusText(), 158, 38, statusColor(), false);
        graphics.drawString(font, Component.translatable(menu.usesAmbientAura()
                        ? "screen.yichederrpg.grown_chaos_tree.ambient_aura"
                        : menu.wild()
                                ? "screen.yichederrpg.grown_chaos_tree.vein_aura"
                                : "screen.yichederrpg.grown_chaos_tree.pool_liquid"),
                158, 49, TEXT_MUTED, false);
        graphics.drawString(font, menu.usesAmbientAura()
                        ? Component.translatable("screen.yichederrpg.grown_chaos_tree.ambient_aura_value")
                        : Component.literal(compactNumber(menu.poolLiquid()) + " / " + compactNumber(menu.poolCapacity())),
                158, 70, TEXT_MUTED, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.grown_chaos_tree.fruit_nutrients",
                compactNumber(menu.fruitNutrients()), compactNumber(menu.requiredFruitNutrients())), 158, 103, TEXT_MUTED, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.grown_chaos_tree.fruit_hint"),
                158, 115, TEXT_GOLD, false);
        Component lastFruits = Component.translatable("screen.yichederrpg.grown_chaos_tree.last_fruits",
                menu.lastFruitCount());
        graphics.drawString(font, lastFruits, 286 - font.width(lastFruits), 49, TEXT_GOLD, false);
        Component upkeep = menu.usesAmbientAura()
                ? Component.translatable("screen.yichederrpg.grown_chaos_tree.wild_ambient_upkeep",
                        menu.upkeepIntervalSeconds(), menu.upkeepNutrientGain())
                : Component.translatable(menu.wild()
                                ? "screen.yichederrpg.grown_chaos_tree.wild_upkeep"
                                : "screen.yichederrpg.grown_chaos_tree.upkeep",
                        menu.upkeepIntervalSeconds(), menu.upkeepLiquidCost(), menu.upkeepNutrientGain());
        graphics.drawString(font, upkeep, 20, 136, TEXT_MUTED, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.grown_chaos_tree.sapling_cost_nutrients",
                compactNumber(menu.requiredSaplingNutrients())), 20, 146, TEXT_MUTED, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.grown_chaos_tree.sapling_cost_materials",
                        menu.requiredSaplingDaoFruits(), menu.requiredSaplingChaosEssence(),
                        menu.requiredSaplingHighPurityPowder()),
                20, 156, TEXT_MUTED, false);
        graphics.drawString(font, playerInventoryTitle, PLAYER_INVENTORY_X, 175, TEXT, false);
    }

    private void sendFeed() {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, GrownChaosFruitTreeCoreMenu.BUTTON_FEED);
        }
    }

    private void sendBloom() {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, GrownChaosFruitTreeCoreMenu.BUTTON_BLOOM);
        }
    }

    private void sendSapling() {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, GrownChaosFruitTreeCoreMenu.BUTTON_CULTIVATE_SAPLING);
        }
    }

    private Component statusText() {
        if (menu.vital()) {
            return Component.translatable("screen.yichederrpg.grown_chaos_tree.vital");
        }
        return Component.translatable(menu.wild()
                ? "screen.yichederrpg.grown_chaos_tree.no_vein_aura"
                : "screen.yichederrpg.grown_chaos_tree.low_vitality");
    }

    private int statusColor() {
        return menu.vital() ? TEXT_GREEN : TEXT_RED;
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

    private void drawPanel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, PANEL);
        graphics.fill(x + 1, y + 1, x + width - 1, y + 13, PANEL_SOFT);
        graphics.fill(x, y, x + width, y + 1, 0xFFE8DBB9);
        graphics.fill(x, y + height - 1, x + width, y + height, PANEL_DARK);
        graphics.fill(x, y, x + 1, y + height, 0xFFE8DBB9);
        graphics.fill(x + width - 1, y, x + width, y + height, PANEL_DARK);
    }

    private void drawBar(GuiGraphics graphics, int x, int y, int width, int height, int filled, int color) {
        graphics.fill(x, y, x + width, y + height, 0xFF3E321F);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF1C1A15);
        graphics.fill(x + 1, y + 1, x + 1 + filled, y + height - 1, color);
    }

    private void drawCentered(GuiGraphics graphics, Component text, int centerX, int y, int color) {
        graphics.drawString(font, text, centerX - font.width(text) / 2, y, color, false);
    }

    private void drawInputSlots(GuiGraphics graphics, int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                drawSlot(graphics, x + column * 18, y + row * 18);
            }
        }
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
