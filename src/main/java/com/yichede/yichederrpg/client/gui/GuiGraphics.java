package com.yichede.yichederrpg.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

import java.util.List;
import java.util.Optional;

public final class GuiGraphics {
    private final GuiGraphicsExtractor delegate;
    private final PoseAdapter pose;

    public GuiGraphics(GuiGraphicsExtractor delegate) {
        this.delegate = delegate;
        this.pose = new PoseAdapter(delegate.pose());
    }

    public GuiGraphicsExtractor extractor() {
        return this.delegate;
    }

    public int guiWidth() {
        return this.delegate.guiWidth();
    }

    public int guiHeight() {
        return this.delegate.guiHeight();
    }

    public PoseAdapter pose() {
        return this.pose;
    }

    public void fill(int x0, int y0, int x1, int y1, int color) {
        this.delegate.fill(x0, y0, x1, y1, color);
    }

    public void fill(GuiPipeline pipeline, int x0, int y0, int x1, int y1, int color) {
        this.delegate.fill(pipeline, x0, y0, x1, y1, color);
    }

    public void fillGradient(int x0, int y0, int x1, int y1, int colorFrom, int colorTo) {
        this.delegate.fillGradient(x0, y0, x1, y1, colorFrom, colorTo);
    }

    public void hLine(int minX, int maxX, int y, int color) {
        if (maxX < minX) {
            int swap = minX;
            minX = maxX;
            maxX = swap;
        }
        this.fill(minX, y, maxX + 1, y + 1, color);
    }

    public void vLine(int x, int minY, int maxY, int color) {
        if (maxY < minY) {
            int swap = minY;
            minY = maxY;
            maxY = swap;
        }
        this.fill(x, minY, x + 1, maxY + 1, color);
    }

    public void drawString(Font font, String text, int x, int y, int color) {
        this.delegate.text(font, text, x, y, color);
    }

    public void drawString(Font font, String text, int x, int y, int color, boolean dropShadow) {
        this.delegate.text(font, text, x, y, color, dropShadow);
    }

    public void drawString(Font font, Component text, int x, int y, int color) {
        this.delegate.text(font, text, x, y, color);
    }

    public void drawString(Font font, Component text, int x, int y, int color, boolean dropShadow) {
        this.delegate.text(font, text, x, y, color, dropShadow);
    }

    public void drawString(Font font, FormattedCharSequence text, int x, int y, int color) {
        this.delegate.text(font, text, x, y, color);
    }

    public void drawString(Font font, FormattedCharSequence text, int x, int y, int color, boolean dropShadow) {
        this.delegate.text(font, text, x, y, color, dropShadow);
    }

    public void drawCenteredString(Font font, String text, int centerX, int y, int color) {
        this.delegate.text(font, text, centerX - font.width(text) / 2, y, color);
    }

    public void drawCenteredString(Font font, Component text, int centerX, int y, int color) {
        this.delegate.text(font, text, centerX - font.width(text) / 2, y, color);
    }

    public void blit(Identifier texture, int x, int y, int u, int v, int width, int height) {
        this.delegate.blit(GuiPipeline.TEXTURED, texture, x, y, (float) u, (float) v, width, height, 256, 256);
    }

    public void blit(Identifier texture, int x, int y, int u, int v, int width, int height, int textureWidth, int textureHeight) {
        this.delegate.blit(GuiPipeline.TEXTURED, texture, x, y, (float) u, (float) v, width, height, textureWidth, textureHeight);
    }

    public void blit(Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight) {
        this.delegate.blit(GuiPipeline.TEXTURED, texture, x, y, u, v, width, height, textureWidth, textureHeight);
    }

    public void blit(GuiPipeline pipeline, Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight) {
        this.delegate.blit(pipeline, texture, x, y, u, v, width, height, textureWidth, textureHeight);
    }

    public void blitSprite(Identifier sprite, int x, int y, int width, int height) {
        this.delegate.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, width, height);
    }

    public void blitSprite(GuiPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
        this.delegate.blitSprite(pipeline, sprite, x, y, width, height);
    }

    public void renderItem(ItemStack stack, int x, int y) {
        this.delegate.item(stack, x, y);
    }

    public void renderFakeItem(ItemStack stack, int x, int y) {
        this.delegate.fakeItem(stack, x, y);
    }

    public void renderItemDecorations(Font font, ItemStack stack, int x, int y) {
        this.delegate.itemDecorations(font, stack, x, y);
    }

    public void renderItemDecorations(Font font, ItemStack stack, int x, int y, String countText) {
        this.delegate.itemDecorations(font, stack, x, y, countText);
    }

    public void renderTooltip(Font font, Component text, int mouseX, int mouseY) {
        this.delegate.setTooltipForNextFrame(font, text, mouseX, mouseY);
    }

    public void renderTooltip(Font font, List<Component> text, Optional<TooltipComponent> tooltipComponent, int mouseX, int mouseY) {
        this.delegate.setTooltipForNextFrame(font, text, tooltipComponent, mouseX, mouseY);
    }

    public void renderTooltip(Font font, List<? extends FormattedCharSequence> lines, int mouseX, int mouseY) {
        this.delegate.setTooltipForNextFrame(font, lines, mouseX, mouseY);
    }

    public void setTooltipForNextFrame(Component text, int mouseX, int mouseY) {
        this.delegate.setTooltipForNextFrame(text, mouseX, mouseY);
    }

    public void setTooltipForNextFrame(Font font, Component text, int mouseX, int mouseY) {
        this.delegate.setTooltipForNextFrame(font, text, mouseX, mouseY);
    }

    public void setTooltipForNextFrame(Font font, List<? extends FormattedCharSequence> lines, int mouseX, int mouseY) {
        this.delegate.setTooltipForNextFrame(font, lines, mouseX, mouseY);
    }

    public void setTooltipForNextFrame(Font font, List<Component> text, Optional<TooltipComponent> tooltipComponent, int mouseX, int mouseY) {
        this.delegate.setTooltipForNextFrame(font, text, tooltipComponent, mouseX, mouseY);
    }

    public void setTooltipForNextFrame(Font font, List<FormattedCharSequence> tooltip, ClientTooltipPositioner positioner, int x, int y, boolean replaceExisting) {
        this.delegate.setTooltipForNextFrame(font, tooltip, positioner, x, y, replaceExisting);
    }

    public void enableScissor(int minX, int minY, int maxX, int maxY) {
        this.delegate.enableScissor(minX, minY, maxX, maxY);
    }

    public void disableScissor() {
        this.delegate.disableScissor();
    }

    public static final class PoseAdapter {
        private final Matrix3x2fStack stack;

        private PoseAdapter(Matrix3x2fStack stack) {
            this.stack = stack;
        }

        public void pushPose() {
            this.stack.pushMatrix();
        }

        public void popPose() {
            this.stack.popMatrix();
        }

        public void translate(float x, float y, float z) {
            this.stack.translate(x, y);
        }

        public void translate(float x, float y) {
            this.stack.translate(x, y);
        }

        public void scale(float x, float y, float z) {
            this.stack.scale(x, y);
        }

        public void scale(float x, float y) {
            this.stack.scale(x, y);
        }
    }
}
