package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.client.RpgClientBridge;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.RpgScreenBridge;
import com.yichede.yichederrpg.hubraid.HubRaidMedalExchange;
import com.yichede.yichederrpg.network.packet.ExchangeIslandGuardMedalPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class IslandGuardMedalExchangeScreen extends RpgScreenBridge {
    private static final int PANEL = 0xEE121A1D;
    private static final int PANEL_INNER = 0xF0223135;
    private static final int TEXT_MAIN = 0xFFE9FFFF;
    private static final int TEXT_GOLD = 0xFFFFD780;
    private static final int TEXT_GREEN = 0xFF6EE58F;
    private static final int TEXT_RED = 0xFFFF8A8A;

    private final Screen parent;
    private final Button[] exchangeButtons = new Button[3];
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;

    public IslandGuardMedalExchangeScreen(Screen parent) {
        super(Component.translatable("screen.yichederrpg.guard_medal_exchange.title"));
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
        for (int offer = 0; offer < exchangeButtons.length; offer++) {
            int selectedOffer = offer;
            Button button = Button.builder(
                            Component.translatable("screen.yichederrpg.guard_medal_exchange.exchange"),
                            ignored -> exchange(selectedOffer))
                    .bounds(panelX + panelW - 82, panelY + 62 + offer * 48, 58, 20)
                    .build();
            exchangeButtons[offer] = button;
            addRenderableWidget(button);
        }
        addRenderableWidget(Button.builder(
                        Component.translatable("screen.yichederrpg.guard_medal_exchange.close"),
                        ignored -> onClose())
                .bounds(panelX + panelW / 2 - 45, panelY + panelH - 30, 90, 20)
                .build());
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
        graphics.drawCenteredString(font, title, width / 2, panelY + 13, TEXT_MAIN);
        int owned = ownedMedals();
        graphics.drawCenteredString(font,
                Component.translatable("screen.yichederrpg.guard_medal_exchange.owned", owned),
                width / 2, panelY + 31, TEXT_GOLD);
        for (int offer = 0; offer < exchangeButtons.length; offer++) {
            drawOffer(graphics, offer, panelY + 52 + offer * 48, owned);
        }
        renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }

    private void drawOffer(GuiGraphics graphics, int offer, int y, int owned) {
        int rowX = panelX + 18;
        int rowW = panelW - 36;
        graphics.fill(rowX, y, rowX + rowW, y + 40, offer % 2 == 0 ? 0x284EE8F0 : 0x203B6670);
        ItemStack reward = HubRaidMedalExchange.reward(offer);
        graphics.renderItem(reward, rowX + 8, y + 12);
        graphics.renderItemDecorations(font, reward, rowX + 8, y + 12);
        graphics.drawString(font, reward.getHoverName(), rowX + 32, y + 7, TEXT_MAIN, false);
        int cost = HubRaidMedalExchange.medalCost(offer);
        graphics.drawString(font,
                Component.translatable("screen.yichederrpg.guard_medal_exchange.cost", cost),
                rowX + 32, y + 22, owned >= cost ? TEXT_GREEN : TEXT_RED, false);
    }

    private void refreshButtons() {
        int owned = ownedMedals();
        for (int offer = 0; offer < exchangeButtons.length; offer++) {
            if (exchangeButtons[offer] != null) {
                exchangeButtons[offer].active = owned >= HubRaidMedalExchange.medalCost(offer)
                        || Minecraft.getInstance().player != null && Minecraft.getInstance().player.isCreative();
            }
        }
    }

    private int ownedMedals() {
        return Minecraft.getInstance().player == null
                ? 0
                : HubRaidMedalExchange.countMedals(Minecraft.getInstance().player);
    }

    private void exchange(int offer) {
        RpgNetworkBridge.sendToServer(new ExchangeIslandGuardMedalPacket(offer));
    }

    private void computeLayout() {
        panelW = Math.max(300, Math.min(380, width - 32));
        panelH = 232;
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;
    }

    private void drawPanel(GuiGraphics graphics) {
        graphics.fill(panelX, panelY, panelX + panelW, panelY + panelH, PANEL);
        graphics.fill(panelX + 2, panelY + 2, panelX + panelW - 2, panelY + panelH - 2, PANEL_INNER);
        graphics.fill(panelX + 2, panelY + 2, panelX + panelW - 2, panelY + 4, 0x80FFFFFF);
        graphics.fill(panelX + 2, panelY + panelH - 4, panelX + panelW - 2, panelY + panelH - 2, 0x88000000);
    }
}
