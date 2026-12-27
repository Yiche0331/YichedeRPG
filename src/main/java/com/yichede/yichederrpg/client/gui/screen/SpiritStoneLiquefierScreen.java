package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.blockentity.SpiritStoneLiquefierBlockEntity;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.SpiritWorkshopScreen;
import com.yichede.yichederrpg.menu.SpiritStoneLiquefierMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.Direction;
import com.yichede.yichederrpg.machine.FluidSideMode;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritStoneLiquefierScreen extends SpiritWorkshopScreen<SpiritStoneLiquefierMenu> {
    private static final int BG = 0xFF142B2B, PANEL = 0xFF29433F, DARK = 0xFF0D1D1D, SLOT = 0xFF182C2C, TEXT = 0xFFE4EEE4;
    private final Button[] sideButtons = new Button[6];
    private final int[] previousSideModes = {-1,-1,-1,-1,-1,-1};
    public SpiritStoneLiquefierScreen(SpiritStoneLiquefierMenu menu, Inventory inventory, Component title) { super(menu, inventory, title, 232, 219); }
    @Override protected void init() {
        super.init();
        java.util.Arrays.fill(previousSideModes, -1);
        for (Direction side : Direction.values()) {
            int id = side.ordinal();
            sideButtons[id] = Button.builder(sideLabel(id), ignored -> sendSide(id))
                    .bounds(leftPos + 21 + id * 32, topPos + 96, 31, 18).build();
            addRenderableWidget(sideButtons[id]);
        }
    }
    @Override protected void containerTick() {
        super.containerTick();
        for (int side = 0; side < sideButtons.length; side++) com.yichede.yichederrpg.client.gui.FluidSideButtonSupport.update(sideButtons[side], side, menu.sideMode(side), previousSideModes, FluidSideMode.OUTPUT);
    }
    private void sendSide(int side) {
        if (minecraft != null && minecraft.gameMode != null)
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, SpiritStoneLiquefierMenu.BUTTON_SIDE_START + side);
    }
    private Component sideLabel(int sideId) { return com.yichede.yichederrpg.client.gui.FluidSideButtonSupport.label(sideId, menu.sideMode(sideId), FluidSideMode.OUTPUT); }
    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) { renderBackground(g, mouseX, mouseY, partialTick); super.render(g, mouseX, mouseY, partialTick); renderTooltip(g, mouseX, mouseY); }
    @Override protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        drawWorkshopBackdrop(g, x, y);
        drawPanel(g, x + 18, y + 22, 74, 69);
        drawPanel(g, x + 104, y + 22, 110, 73);
        drawSlot(g, x + 51, y + 51);
        drawBar(g, x + 73, y + 56, 54, 8, menu.progressWidth(52), 0xFF55C8C2);
        drawTank(g, x + 176, y + 31, 18, 52, menu.tankHeight(50), 0xFF56D9CF);
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) drawSlot(g, x + 34 + c * 18, y + 136 + r * 18);
        for (int c = 0; c < 9; c++) drawSlot(g, x + 34 + c * 18, y + 194);
    }
    @Override protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, imageWidth / 2 - font.width(title) / 2, 7, TEXT, false);
        g.drawString(font, Component.translatable("screen.yichederrpg.spirit_stone_liquefier.input"), 39, 29, TEXT, false);
        g.drawString(font, Component.translatable("screen.yichederrpg.spirit_stone_liquefier.tank"), 137, 29, TEXT, false);
        g.drawString(font, Component.literal(menu.amount() + " / " + menu.capacity() + " mB"), 105, 85, 0xFF74DCCC, false);
        g.drawString(font, statusText(), 19, 118, menu.status() == SpiritStoneLiquefierBlockEntity.STATUS_WORKING ? 0xFF7FE0AF : 0xFFFF9885, false);
        g.drawString(font, playerInventoryTitle, 35, 127, TEXT, false);
    }
    private Component statusText() { String suffix = switch (menu.status()) { case SpiritStoneLiquefierBlockEntity.STATUS_WORKING -> "working"; case SpiritStoneLiquefierBlockEntity.STATUS_TANK_FULL -> "tank_full"; case SpiritStoneLiquefierBlockEntity.STATUS_NO_STONE -> "no_stone"; default -> "idle"; }; return Component.translatable("screen.yichederrpg.spirit_stone_liquefier.status." + suffix); }
    @Override protected void renderTooltip(GuiGraphics g, int mx, int my) {
        tankTooltip(g, mx, my, 176, 31, 18, 52, Component.translatable("screen.yichederrpg.workshop.spirit_liquid"), menu.amount(), menu.capacity());
    }


}
