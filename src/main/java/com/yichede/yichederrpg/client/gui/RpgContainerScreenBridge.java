package com.yichede.yichederrpg.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

public abstract class RpgContainerScreenBridge<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected RpgContainerScreenBridge(T menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    protected RpgContainerScreenBridge(T menu, Inventory inventory, Component title, int imageWidth, int imageHeight) {
        super(menu, inventory, title, imageWidth, imageHeight);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        this.render(new GuiGraphics(graphics), graphics.mouseX(), graphics.mouseY(), graphics.partialTicks());
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics.extractor());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        this.renderBg(new GuiGraphics(graphics), graphics.partialTicks(), graphics.mouseX(), graphics.mouseY());
    }

    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
    }

    protected void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        this.renderLabels(new GuiGraphics(graphics), graphics.mouseX(), graphics.mouseY());
    }

    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics.extractor());
    }

    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
    }
}
