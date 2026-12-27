package com.yichede.yichederrpg.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public abstract class RpgScreenBridge extends Screen {
    protected RpgScreenBridge(Component title) {
        super(title);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        this.render(new GuiGraphics(graphics), graphics.mouseX(), graphics.mouseY(), graphics.partialTicks());
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics.extractor());
    }

    protected void renderWidgets(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics.extractor());
    }

    protected void renderTransparentBackground(GuiGraphics graphics) {
        this.extractTransparentBackground(graphics.extractor());
    }
}
