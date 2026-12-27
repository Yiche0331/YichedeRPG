package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.client.RpgClientBridge;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.RpgScreenBridge;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public final class SupplyManagerScreen extends RpgScreenBridge {
    private static final int PANEL = 0xF0181D22;
    private static final int PANEL_INNER = 0xF02A343B;
    private static final int TEXT_MAIN = 0xFFF4F7F8;
    private static final int TEXT_MUTED = 0xFFB7C3C8;
    private int panelX;
    private int panelY;

    public SupplyManagerScreen() {
        super(Component.translatable("screen.yichederrpg.supply_manager.title"));
    }

    @Override
    protected void init() {
        clearWidgets();
        panelX = (width - 320) / 2;
        panelY = (height - 184) / 2;
        addRenderableWidget(Button.builder(
                        Component.translatable("screen.yichederrpg.supply_manager.guard_exchange"),
                        ignored -> RpgClientBridge.setScreen(new IslandGuardMedalExchangeScreen(this)))
                .bounds(panelX + 36, panelY + 68, 248, 24)
                .build());
        addRenderableWidget(Button.builder(
                        Component.translatable("screen.yichederrpg.supply_manager.world_boss_exchange"),
                        ignored -> RpgClientBridge.setScreen(new WorldBossEquipmentExchangeScreen(this)))
                .bounds(panelX + 36, panelY + 100, 248, 24)
                .build());
        addRenderableWidget(Button.builder(
                        Component.translatable("screen.yichederrpg.supply_manager.close"),
                        ignored -> onClose())
                .bounds(panelX + 110, panelY + 146, 100, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        renderTransparentBackground(graphics);
        graphics.fill(panelX, panelY, panelX + 320, panelY + 184, PANEL);
        graphics.fill(panelX + 2, panelY + 2, panelX + 318, panelY + 182, PANEL_INNER);
        graphics.fill(panelX + 2, panelY + 2, panelX + 318, panelY + 5, 0xFFCCA94A);
        graphics.drawCenteredString(font, title, width / 2, panelY + 18, TEXT_MAIN);
        graphics.drawCenteredString(font,
                Component.translatable("screen.yichederrpg.supply_manager.description"),
                width / 2, panelY + 42, TEXT_MUTED);
        renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }
}
