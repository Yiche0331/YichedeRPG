package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.client.RpgClientBridge;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.RpgScreenBridge;
import com.yichede.yichederrpg.network.packet.ExchangeWorldBossEquipmentPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.worldevent.WorldBossEquipmentHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class WorldBossEquipmentExchangeScreen extends RpgScreenBridge {
    private static final int PANEL = 0xF0181524;
    private static final int PANEL_INNER = 0xF0252037;
    private static final int TEXT_MAIN = 0xFFF4EEFF;
    private static final int TEXT_MUTED = 0xFFB8ACC8;
    private static final int TEXT_GOLD = 0xFFFFD767;
    private static final int TEXT_GREEN = 0xFF72E7A3;
    private static final int TEXT_RED = 0xFFFF8989;

    private final Screen parent;
    private final Button[] exchangeButtons = new Button[6];
    private boolean weapons = true;
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;

    public WorldBossEquipmentExchangeScreen(Screen parent) {
        super(Component.translatable("screen.yichederrpg.world_boss_exchange.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        rebuildWidgets();
    }

    @Override
    protected void rebuildWidgets() {
        clearWidgets();
        computeLayout();
        addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.world_boss_exchange.weapons"),
                        ignored -> switchTab(true))
                .bounds(panelX + 20, panelY + 44, 92, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.world_boss_exchange.armor"),
                        ignored -> switchTab(false))
                .bounds(panelX + 116, panelY + 44, 92, 20).build());
        for (int row = 0; row < exchangeButtons.length; row++) {
            int selectedRow = row;
            Button button = Button.builder(Component.translatable("screen.yichederrpg.world_boss_exchange.exchange"),
                            ignored -> exchange(currentOffer(selectedRow)))
                    .bounds(panelX + panelW - 82, panelY + 78 + row * 42, 58, 20)
                    .build();
            exchangeButtons[row] = button;
            addRenderableWidget(button);
        }
        addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.world_boss_exchange.close"),
                        ignored -> onClose())
                .bounds(panelX + panelW / 2 - 45, panelY + panelH - 28, 90, 20).build());
        refreshButtons();
    }

    @Override
    public void tick() {
        super.tick();
        refreshButtons();
    }

    @Override
    public void onClose() {
        RpgClientBridge.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        renderTransparentBackground(graphics);
        drawPanel(graphics);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, panelY + 13, TEXT_MAIN);
        int marks = ownedMarks();
        graphics.drawString(this.font,
                Component.translatable("screen.yichederrpg.world_boss_exchange.marks", marks),
                panelX + 222, panelY + 50, TEXT_GOLD, false);
        int rows = weapons ? 6 : 4;
        for (int row = 0; row < rows; row++) {
            drawOffer(graphics, currentOffer(row), panelY + 70 + row * 42, marks);
        }
        renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }

    private void drawOffer(GuiGraphics graphics, int offer, int y, int marks) {
        int rowX = panelX + 18;
        int rowW = panelW - 36;
        graphics.fill(rowX, y, rowX + rowW, y + 36, offer % 2 == 0 ? 0x303F2E59 : 0x302A5060);
        ItemStack reward = WorldBossEquipmentHelper.displayStack(offer);
        graphics.renderItem(reward, rowX + 8, y + 10);
        graphics.drawString(this.font, reward.getHoverName(), rowX + 32, y + 5, TEXT_MAIN, false);
        int cost = WorldBossEquipmentHelper.markCost(offer);
        graphics.drawString(this.font,
                Component.translatable("screen.yichederrpg.world_boss_exchange.cost", cost),
                rowX + 32, y + 20, marks >= cost ? TEXT_GREEN : TEXT_RED, false);
        int materialCount = ownedMaterial(offer);
        Item material = WorldBossEquipmentHelper.requiredMaterial(offer);
        if (material != null) {
            Component materialLine = Component.translatable("screen.yichederrpg.world_boss_exchange.material",
                    new ItemStack(material).getHoverName(), materialCount);
            graphics.drawString(this.font, materialLine, rowX + 122, y + 20,
                    materialCount > 0 ? TEXT_MUTED : TEXT_RED, false);
        }
    }

    private void refreshButtons() {
        int rows = weapons ? 6 : 4;
        int marks = ownedMarks();
        boolean creative = Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative();
        for (int row = 0; row < exchangeButtons.length; row++) {
            Button button = exchangeButtons[row];
            if (button == null) {
                continue;
            }
            button.setVisible(row < rows);
            int offer = currentOffer(row);
            button.active = row < rows && (creative
                    || marks >= WorldBossEquipmentHelper.markCost(offer) && ownedMaterial(offer) > 0);
        }
    }

    private void switchTab(boolean showWeapons) {
        weapons = showWeapons;
        refreshButtons();
    }

    private int currentOffer(int row) {
        return weapons ? row : WorldBossEquipmentHelper.ARMOR_FIRST + row;
    }

    private int ownedMarks() {
        return Minecraft.getInstance().player == null
                ? 0 : WorldBossEquipmentHelper.countMarks(Minecraft.getInstance().player);
    }

    private int ownedMaterial(int offer) {
        return Minecraft.getInstance().player == null
                ? 0 : WorldBossEquipmentHelper.countRequiredMaterial(Minecraft.getInstance().player, offer);
    }

    private void exchange(int offer) {
        RpgNetworkBridge.sendToServer(new ExchangeWorldBossEquipmentPacket(offer));
    }

    private void computeLayout() {
        panelW = Math.max(400, Math.min(470, this.width - 32));
        panelH = 354;
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
    }

    private void drawPanel(GuiGraphics graphics) {
        graphics.fill(panelX, panelY, panelX + panelW, panelY + panelH, PANEL);
        graphics.fill(panelX + 2, panelY + 2, panelX + panelW - 2, panelY + panelH - 2, PANEL_INNER);
        graphics.fill(panelX + 2, panelY + 2, panelX + panelW - 2, panelY + 4, 0x809B77C8);
        graphics.fill(panelX + 2, panelY + panelH - 4, panelX + panelW - 2, panelY + panelH - 2, 0xA0000000);
    }
}
