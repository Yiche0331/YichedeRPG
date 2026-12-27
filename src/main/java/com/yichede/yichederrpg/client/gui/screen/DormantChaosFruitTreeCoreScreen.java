package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.menu.DormantChaosFruitTreeCoreMenu;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import com.yichede.yichederrpg.client.gui.MachinePanelScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

@SuppressWarnings({"null", "MissingNullability"})
public class DormantChaosFruitTreeCoreScreen extends MachinePanelScreen<DormantChaosFruitTreeCoreMenu> {
    private static final int BG = 0xFFE5D6B0;
    private static final int TEXT = 0xFF3F3524;
    private static final int TEXT_MUTED = 0xFF6F6045;
    private static final int TEXT_GREEN = 0xFF267C36;
    private static final int TEXT_GOLD = 0xFF87550D;
    private static final int TEXT_RED = 0xFF9A2F25;
    private static final int PLAYER_INVENTORY_X = 35;
    private static final int PLAYER_INVENTORY_Y = 162;
    private static final int HOTBAR_Y = 220;

    private Button infuseButton;

    public DormantChaosFruitTreeCoreScreen(DormantChaosFruitTreeCoreMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 232, 244, 0xFFD8C89C);
    }

    @Override
    protected void init() {
        super.init();
        infuseButton = Button.builder(Component.translatable("screen.yichederrpg.dormant_chaos_tree.infuse"),
                        button -> sendInfuse())
                .bounds(leftPos + 24, topPos + 70, 58, 18)
                .build();
        addRenderableWidget(infuseButton);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (infuseButton != null) {
            infuseButton.active = menu.canInfuse();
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

        drawPanel(graphics, x + 10, y + 20, 82, 72);
        drawPanel(graphics, x + 98, y + 20, 124, 72);
        drawPanel(graphics, x + 10, y + 96, 212, 54);

        drawSlot(graphics, x + 41, y + 41);
        drawBar(graphics, x + 106, y + 67, 106, 10, menu.nutrientWidth(104), 0xFF65BFD2);

        drawPlayerInventorySlots(graphics, x + PLAYER_INVENTORY_X - 1, y + PLAYER_INVENTORY_Y - 1);
        drawPlayerInventorySlots(graphics, x + PLAYER_INVENTORY_X - 1, y + HOTBAR_Y - 1, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawCenteredString(font, title, imageWidth / 2, 8, TEXT);
        drawCentered(graphics, Component.translatable("screen.yichederrpg.dormant_chaos_tree.nutrient_slot"), 51, 26, TEXT_GOLD);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.dormant_chaos_tree.status"), 106, 28, TEXT_MUTED, false);
        graphics.drawString(font, statusText(), 106, 40, statusColor(), false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.dormant_chaos_tree.nutrients",
                menu.nutrients(), menu.requiredNutrients()), 106, 56, TEXT, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.dormant_chaos_tree.pool_level",
                menu.poolLevel(), 5), 106, 81, menu.poolLevel() >= 5 ? TEXT_GREEN : TEXT_RED, false);

        graphics.drawString(font, Component.translatable("screen.yichederrpg.dormant_chaos_tree.materials"), 18, 101, TEXT_GOLD, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.dormant_chaos_tree.materials.line1"), 18, 112, TEXT_MUTED, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.dormant_chaos_tree.materials.line2"), 18, 121, TEXT_MUTED, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.dormant_chaos_tree.materials.line3"), 18, 130, TEXT_MUTED, false);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.dormant_chaos_tree.materials.line4"), 18, 139, TEXT_MUTED, false);
        graphics.drawString(font, playerInventoryTitle, PLAYER_INVENTORY_X, 153, TEXT, false);
    }

    private void sendInfuse() {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, DormantChaosFruitTreeCoreMenu.BUTTON_INFUSE);
        }
    }

    private Component statusText() {
        if (menu.awakened()) {
            return menu.vital()
                    ? Component.translatable("screen.yichederrpg.dormant_chaos_tree.awakened")
                    : Component.translatable("screen.yichederrpg.dormant_chaos_tree.low_vitality");
        }
        return Component.translatable("screen.yichederrpg.dormant_chaos_tree.sleeping");
    }

    private int statusColor() {
        if (menu.awakened()) {
            return menu.vital() ? TEXT_GREEN : TEXT_GOLD;
        }
        return TEXT_GOLD;
    }
}
