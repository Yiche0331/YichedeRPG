package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.network.packet.OpenSpiritVeinRecordBookPacket;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.input.MouseButtonEvent;
import com.yichede.yichederrpg.client.gui.RpgScreenBridge;
import net.minecraft.network.chat.Component;

import java.util.List;

public class SpiritVeinRecordBookScreen extends RpgScreenBridge {
    private static final int BOOK_BG = 0xFFE7D1A2;
    private static final int PAGE_BG = 0xFFFFE6B6;
    private static final int PAGE_ALT = 0xFFECD3A1;
    private static final int BORDER_DARK = 0xFF3B2711;
    private static final int BORDER_MID = 0xFF7B5424;
    private static final int BORDER_LIGHT = 0xFFFFF1C7;
    private static final int TEXT_DARK = 0xFF1D1206;
    private static final int TEXT_MUTED = 0xFF5D4524;
    private static final int TEXT_GOLD = 0xFF87550D;
    private static final int TEXT_RED = 0xFF9B3024;
    private static final int MAP_BG = 0xFFF1D8A8;
    private static final int MAP_GRID = 0x88B89A61;
    private static final int MAP_RING = 0x77986E35;
    private static final int MAP_RUNE = 0x6687550D;
    private static final int MAP_FLOW = 0xFF2ADBD2;
    private static final int MAP_FLOW_GLOW = 0x884AC8D0;
    private static final int SELECTED = 0xFFB7E0D3;
    private static final int ROW_HEIGHT = 36;
    private static final double MIN_MAP_RADIUS = 128.0D;
    private static final double MAX_MAP_RADIUS = 512.0D;

    private final boolean originValid;
    private final double originX;
    private final double originZ;
    private final List<OpenSpiritVeinRecordBookPacket.Entry> entries;

    private int bookX;
    private int bookY;
    private int bookW;
    private int bookH;
    private int leftX;
    private int rightX;
    private int pageY;
    private int pageW;
    private int pageH;
    private int listX;
    private int listY;
    private int listW;
    private int visibleRows;
    private int scrollOffset;
    private int selectedIndex;

    public SpiritVeinRecordBookScreen(OpenSpiritVeinRecordBookPacket packet) {
        super(Component.translatable("screen.yichederrpg.spirit_vein_record_book.title"));
        this.originValid = packet.originValid();
        this.originX = packet.originX();
        this.originZ = packet.originZ();
        this.entries = List.copyOf(packet.entries());
        this.selectedIndex = this.entries.isEmpty() ? -1 : 0;
    }

    @Override
    protected void init() {
        computeLayout();
        this.clearWidgets();
        this.addRenderableWidget(Button.builder(Component.translatable("gui.yichederrpg.close"), b -> this.onClose())
                .bounds(bookX + bookW / 2 - 42, bookY + bookH - 26, 84, 18)
                .build());
    }

    private void computeLayout() {
        bookW = Math.min(560, Math.max(360, this.width - 24));
        bookH = Math.min(344, Math.max(260, this.height - 24));
        bookX = (this.width - bookW) / 2;
        bookY = (this.height - bookH) / 2;
        pageY = bookY + 28;
        pageH = bookH - 64;
        pageW = (bookW - 50) / 2;
        leftX = bookX + 18;
        rightX = bookX + bookW / 2 + 7;
        listX = leftX + 12;
        listY = pageY + 34;
        listW = pageW - 30;
        visibleRows = Math.max(4, (pageH - 46) / ROW_HEIGHT);
        scrollOffset = Math.clamp(scrollOffset, 0, maxScroll());
        selectedIndex = entries.isEmpty() ? -1 : Math.clamp(selectedIndex, 0, entries.size() - 1);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderTransparentBackground(graphics);
        graphics.fill(0, 0, this.width, this.height, 0x88000000);
        computeLayout();
        drawBook(graphics);
        renderRecordList(graphics, mouseX, mouseY);
        renderMap(graphics);
        renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }

    private void drawBook(GuiGraphics graphics) {
        graphics.fill(bookX, bookY, bookX + bookW, bookY + bookH, BORDER_DARK);
        graphics.fill(bookX + 1, bookY + 1, bookX + bookW - 1, bookY + bookH - 1, BORDER_MID);
        graphics.fill(bookX + 3, bookY + 3, bookX + bookW - 3, bookY + bookH - 3, BOOK_BG);
        drawPage(graphics, leftX, pageY, pageW, pageH);
        drawPage(graphics, rightX, pageY, pageW, pageH);

        int seamX = bookX + bookW / 2;
        graphics.fill(seamX - 2, bookY + 12, seamX + 2, bookY + bookH - 14, 0xFF8B6532);
        graphics.fill(seamX - 1, bookY + 12, seamX + 1, bookY + bookH - 14, BOOK_BG);
        drawCentered(graphics, this.title, bookX + bookW / 2, bookY + 10, TEXT_DARK);
        drawCentered(graphics, Component.translatable("screen.yichederrpg.spirit_vein_record_book.records"), leftX + pageW / 2, pageY + 12, TEXT_GOLD);
        drawCentered(graphics, Component.translatable("screen.yichederrpg.spirit_vein_record_book.map"), rightX + pageW / 2, pageY + 12, TEXT_GOLD);
    }

    private void drawPage(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, BORDER_DARK);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, PAGE_BG);
        graphics.fill(x + 2, y + 2, x + width - 2, y + 13, BORDER_LIGHT);
        graphics.fill(x + 2, y + height - 2, x + width - 2, y + height - 1, PAGE_ALT);
    }

    private void renderRecordList(GuiGraphics graphics, int mouseX, int mouseY) {
        if (entries.isEmpty()) {
            drawCentered(graphics, Component.translatable("screen.yichederrpg.spirit_vein_record_book.empty"),
                    leftX + pageW / 2, pageY + pageH / 2 - 6, TEXT_MUTED);
            return;
        }

        int listBottom = listY + visibleRows * ROW_HEIGHT;
        graphics.enableScissor(listX - 2, listY - 2, listX + listW + 4, listBottom + 2);
        for (int row = 0; row < visibleRows; row++) {
            int index = scrollOffset + row;
            if (index >= entries.size()) {
                break;
            }
            OpenSpiritVeinRecordBookPacket.Entry entry = entries.get(index);
            int y = listY + row * ROW_HEIGHT;
            boolean selected = index == selectedIndex;
            boolean hovered = mouseX >= listX && mouseX <= listX + listW && mouseY >= y && mouseY < y + ROW_HEIGHT;
            int rowColor = selected ? SELECTED : hovered ? 0xFFFFEFC8 : (row % 2 == 0 ? 0xFFF7DDAA : 0xFFF0D3A0);
            graphics.fill(listX, y, listX + listW, y + ROW_HEIGHT - 4, selected ? entry.color() : 0xFFC9A46B);
            graphics.fill(listX + 1, y + 1, listX + listW - 1, y + ROW_HEIGHT - 5, rowColor);
            graphics.fill(listX + 2, y + 2, listX + 6, y + ROW_HEIGHT - 6, entry.color());
            drawTierGlyph(graphics, listX + 16, y + 13, entry, selected, 4);

            String title = shorten(entry.tierName() + "  " + entry.x() + ", " + entry.y() + ", " + entry.z(), listW - 34);
            graphics.drawString(this.font, title, listX + 26, y + 5, selected ? TEXT_DARK : entry.color(), false);
            double baseX = mapBaseX();
            double baseZ = mapBaseZ();
            int distance = (int) Math.round(Math.sqrt(distanceSqr(baseX, baseZ, entry.x(), entry.z())));
            String detail = Component.translatable("screen.yichederrpg.spirit_vein_record_book.row_detail",
                    distance, entry.auraPercent(), entry.stability()).getString();
            graphics.drawString(this.font, shorten(detail, listW - 34), listX + 26, y + 19, TEXT_MUTED, false);
        }
        graphics.disableScissor();
        drawScrollbar(graphics);
    }

    private void drawScrollbar(GuiGraphics graphics) {
        int maxScroll = maxScroll();
        if (maxScroll <= 0) {
            return;
        }
        int trackX = listX + listW + 5;
        int trackY = listY;
        int trackH = visibleRows * ROW_HEIGHT - 3;
        graphics.fill(trackX, trackY, trackX + 4, trackY + trackH, BORDER_DARK);
        graphics.fill(trackX + 1, trackY + 1, trackX + 3, trackY + trackH - 1, 0xFFC9A46B);
        int thumbH = Math.max(18, trackH * visibleRows / entries.size());
        int thumbY = trackY + (trackH - thumbH) * scrollOffset / maxScroll;
        graphics.fill(trackX, thumbY, trackX + 4, thumbY + thumbH, 0xFF6E4C1F);
    }

    private void renderMap(GuiGraphics graphics) {
        int mapX = rightX + 18;
        int mapY = pageY + 38;
        int mapW = pageW - 36;
        int mapH = pageH - 74;
        graphics.fill(mapX - 2, mapY - 2, mapX + mapW + 2, mapY + mapH + 2, BORDER_DARK);
        graphics.fill(mapX - 1, mapY - 1, mapX + mapW + 1, mapY + mapH + 1, BORDER_MID);
        graphics.fill(mapX, mapY, mapX + mapW, mapY + mapH, MAP_BG);
        drawStarChartBackground(graphics, mapX, mapY, mapW, mapH);

        for (int x = mapX + 24; x < mapX + mapW; x += 24) {
            graphics.fill(x, mapY, x + 1, mapY + mapH, MAP_GRID);
        }
        for (int y = mapY + 24; y < mapY + mapH; y += 24) {
            graphics.fill(mapX, y, mapX + mapW, y + 1, MAP_GRID);
        }

        drawCentered(graphics, Component.literal("N"), mapX + mapW / 2, mapY + 5, TEXT_MUTED);
        drawCentered(graphics, Component.literal("S"), mapX + mapW / 2, mapY + mapH - 12, TEXT_MUTED);
        graphics.drawString(this.font, "W", mapX + 5, mapY + mapH / 2 - 4, TEXT_MUTED, false);
        graphics.drawString(this.font, "E", mapX + mapW - 12, mapY + mapH / 2 - 4, TEXT_MUTED, false);

        if (entries.isEmpty()) {
            drawCentered(graphics, Component.translatable("screen.yichederrpg.spirit_vein_record_book.no_record"),
                    mapX + mapW / 2, mapY + mapH / 2 - 4, TEXT_MUTED);
            return;
        }

        OpenSpiritVeinRecordBookPacket.Entry selected = entries.get(selectedIndex);
        double baseX = mapBaseX();
        double baseZ = mapBaseZ();
        double radius = mapRadius(baseX, baseZ, selected);
        int centerX = mapX + mapW / 2;
        int centerZ = mapY + mapH / 2;

        drawPlayerSigil(graphics, centerX, centerZ);

        MapPoint selectedPoint = mapPoint(mapX, mapY, mapW, mapH, baseX, baseZ, radius, selected);
        drawAuraFlow(graphics, centerX, centerZ, selectedPoint.x(), selectedPoint.y());

        for (int i = 0; i < entries.size(); i++) {
            OpenSpiritVeinRecordBookPacket.Entry entry = entries.get(i);
            MapPoint point = mapPoint(mapX, mapY, mapW, mapH, baseX, baseZ, radius, entry);
            if (point.edge()) {
                drawBoundaryArrow(graphics, point.x(), point.y(), point.dx(), point.dz(), entry.color());
            } else {
                drawTierGlyph(graphics, point.x(), point.y(), entry, i == selectedIndex, i == selectedIndex ? 5 : 3);
            }
        }

        if (selectedPoint.edge()) {
            drawBoundaryArrow(graphics, selectedPoint.x(), selectedPoint.y(), selectedPoint.dx(), selectedPoint.dz(), selected.color());
        } else {
            drawTierGlyph(graphics, selectedPoint.x(), selectedPoint.y(), selected, true, 5);
        }

        int infoY = mapY + mapH + 8;
        String selectedText = Component.translatable("screen.yichederrpg.spirit_vein_record_book.selected",
                selected.tierName(), selected.x(), selected.y(), selected.z()).getString();
        graphics.drawString(this.font, shorten(selectedText, mapW), mapX, infoY, TEXT_DARK, false);
        int distance = (int) Math.round(Math.sqrt(distanceSqr(baseX, baseZ, selected.x(), selected.z())));
        String distanceText = Component.translatable("screen.yichederrpg.spirit_vein_record_book.distance", distance).getString();
        graphics.drawString(this.font, shorten(distanceText, mapW), mapX, infoY + 12, originValid ? TEXT_MUTED : TEXT_RED, false);
        if (!originValid) {
            String noOriginText = Component.translatable("screen.yichederrpg.spirit_vein_record_book.no_origin").getString();
            graphics.drawString(this.font, shorten(noOriginText, mapW), mapX, infoY + 24, TEXT_RED, false);
        }
    }

    private void drawStarChartBackground(GuiGraphics graphics, int x, int y, int width, int height) {
        int centerX = x + width / 2;
        int centerY = y + height / 2;
        drawEllipse(graphics, centerX, centerY, width / 5, height / 5, MAP_RING);
        drawEllipse(graphics, centerX, centerY, width / 3, height / 3, MAP_RING);
        drawEllipse(graphics, centerX, centerY, width / 2 - 12, height / 2 - 12, MAP_RING);
        drawDottedLine(graphics, centerX, y + 10, centerX, y + height - 10, MAP_RUNE, 3);
        drawDottedLine(graphics, x + 10, centerY, x + width - 10, centerY, MAP_RUNE, 3);
        drawDottedLine(graphics, x + 22, y + 22, x + width - 22, y + height - 22, MAP_RUNE, 6);
        drawDottedLine(graphics, x + width - 22, y + 22, x + 22, y + height - 22, MAP_RUNE, 6);
        drawRuneTick(graphics, centerX, y + 18);
        drawRuneTick(graphics, centerX, y + height - 20);
        drawRuneTick(graphics, x + 20, centerY);
        drawRuneTick(graphics, x + width - 22, centerY);
    }

    private void drawRuneTick(GuiGraphics graphics, int x, int y) {
        graphics.fill(x - 1, y - 4, x + 2, y + 5, MAP_RUNE);
        graphics.fill(x - 4, y - 1, x + 5, y + 2, MAP_RUNE);
    }

    private void drawPlayerSigil(GuiGraphics graphics, int x, int y) {
        graphics.fill(x - 4, y - 4, x + 5, y + 5, 0xFF1A3348);
        graphics.fill(x - 2, y - 2, x + 3, y + 3, 0xFFBFEFFF);
        graphics.fill(x - 1, y - 5, x + 2, y - 3, 0xFF2ADBD2);
        graphics.fill(x - 1, y + 4, x + 2, y + 6, 0xFF2ADBD2);
        graphics.fill(x - 5, y - 1, x - 3, y + 2, 0xFF2ADBD2);
        graphics.fill(x + 4, y - 1, x + 6, y + 2, 0xFF2ADBD2);
    }

    private void drawTierGlyph(GuiGraphics graphics, int x, int y, OpenSpiritVeinRecordBookPacket.Entry entry, boolean selected, int size) {
        int outline = selected ? 0xFF0D0A04 : 0xFF2A1A08;
        if (selected) {
            drawDiamond(graphics, x, y, size + 3, 0xCCF7E7A4);
        }
        drawDiamond(graphics, x, y, size + 1, outline);
        drawDiamond(graphics, x, y, size, entry.color());
        graphics.fill(x - 1, y - 1, x + 2, y + 2, 0xFFE8FFF8);
        switch (entry.tierId()) {
            case "mid" -> {
                graphics.fill(x - size, y, x + size + 1, y + 1, 0xFFE8FFF8);
                graphics.fill(x, y - size, x + 1, y + size + 1, 0xFFE8FFF8);
            }
            case "high" -> {
                graphics.fill(x - size - 1, y - 1, x + size + 2, y + 2, 0xFFE8FFF8);
                graphics.fill(x - 1, y - size - 1, x + 2, y + size + 2, 0xFFE8FFF8);
            }
            case "peak" -> {
                drawDiamond(graphics, x, y, Math.max(1, size - 2), 0xFFFFF0A8);
                graphics.fill(x - size - 2, y - size - 2, x - size, y - size, 0xFFFFF0A8);
                graphics.fill(x + size, y + size, x + size + 2, y + size + 2, 0xFFFFF0A8);
            }
            case "heavenly" -> {
                graphics.fill(x - size - 2, y, x + size + 3, y + 1, 0xFFFFE5F4);
                graphics.fill(x, y - size - 2, x + 1, y + size + 3, 0xFFFFE5F4);
                graphics.fill(x - size, y - size, x - size + 2, y - size + 2, 0xFFFFE5F4);
                graphics.fill(x + size - 1, y - size, x + size + 1, y - size + 2, 0xFFFFE5F4);
                graphics.fill(x - size, y + size - 1, x - size + 2, y + size + 1, 0xFFFFE5F4);
                graphics.fill(x + size - 1, y + size - 1, x + size + 1, y + size + 1, 0xFFFFE5F4);
            }
            default -> {
            }
        }
    }

    private void drawDiamond(GuiGraphics graphics, int x, int y, int size, int color) {
        for (int dy = -size; dy <= size; dy++) {
            int half = size - Math.abs(dy);
            graphics.fill(x - half, y + dy, x + half + 1, y + dy + 1, color);
        }
    }

    private void drawAuraFlow(GuiGraphics graphics, int x0, int y0, int x1, int y1) {
        drawDashedLine(graphics, x0, y0, x1, y1, MAP_FLOW_GLOW, 5, 3);
        drawDashedLine(graphics, x0, y0, x1, y1, MAP_FLOW, 3, 4);
        drawFlowArrow(graphics, x1, y1, x1 - x0, y1 - y0, MAP_FLOW);
    }

    private void drawBoundaryArrow(GuiGraphics graphics, int x, int y, double dx, double dz, int color) {
        drawFlowArrow(graphics, x, y, dx, dz, 0xFF2A1A08);
        drawFlowArrow(graphics, x, y, dx, dz, color);
    }

    private void drawFlowArrow(GuiGraphics graphics, int x, int y, double dx, double dz, int color) {
        if (Math.abs(dx) >= Math.abs(dz)) {
            int dir = dx >= 0.0D ? 1 : -1;
            for (int i = 0; i <= 5; i++) {
                int px = x - dir * i;
                graphics.fill(px, y - i, px + 1, y - i + 1, color);
                graphics.fill(px, y + i, px + 1, y + i + 1, color);
            }
        } else {
            int dir = dz >= 0.0D ? 1 : -1;
            for (int i = 0; i <= 5; i++) {
                int py = y - dir * i;
                graphics.fill(x - i, py, x - i + 1, py + 1, color);
                graphics.fill(x + i, py, x + i + 1, py + 1, color);
            }
        }
    }

    private void drawEllipse(GuiGraphics graphics, int centerX, int centerY, int radiusX, int radiusY, int color) {
        for (int degrees = 0; degrees < 360; degrees += 4) {
            double radians = Math.toRadians(degrees);
            int x = centerX + (int) Math.round(Math.cos(radians) * radiusX);
            int y = centerY + (int) Math.round(Math.sin(radians) * radiusY);
            graphics.fill(x, y, x + 1, y + 1, color);
        }
    }

    private void drawDottedLine(GuiGraphics graphics, int x0, int y0, int x1, int y1, int color, int gap) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        if (steps <= 0) {
            return;
        }
        for (int i = 0; i <= steps; i++) {
            if (i % gap != 0) {
                continue;
            }
            int x = x0 + (x1 - x0) * i / steps;
            int y = y0 + (y1 - y0) * i / steps;
            graphics.fill(x, y, x + 1, y + 1, color);
        }
    }

    private void drawDashedLine(GuiGraphics graphics, int x0, int y0, int x1, int y1, int color, int dash, int gap) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        if (steps <= 0) {
            return;
        }
        int period = Math.max(1, dash + gap);
        for (int i = 0; i <= steps; i++) {
            if (i % period >= dash) {
                continue;
            }
            int x = x0 + (x1 - x0) * i / steps;
            int y = y0 + (y1 - y0) * i / steps;
            graphics.fill(x, y, x + 1, y + 1, color);
        }
    }

    private MapPoint mapPoint(int mapX, int mapY, int mapW, int mapH, double baseX, double baseZ, double radius,
            OpenSpiritVeinRecordBookPacket.Entry entry) {
        double dx = entry.x() - baseX;
        double dz = entry.z() - baseZ;
        double nx = dx / radius;
        double nz = dz / radius;
        double edgeFactor = Math.max(Math.abs(nx), Math.abs(nz));
        boolean edge = edgeFactor > 1.0D;
        if (edge) {
            nx /= edgeFactor;
            nz /= edgeFactor;
        }
        double halfW = mapW / 2.0D - 12.0D;
        double halfH = mapH / 2.0D - 12.0D;
        int px = Math.clamp((int) Math.round(mapX + mapW / 2.0D + nx * halfW), mapX + 8, mapX + mapW - 8);
        int pz = Math.clamp((int) Math.round(mapY + mapH / 2.0D + nz * halfH), mapY + 8, mapY + mapH - 8);
        return new MapPoint(px, pz, edge, dx, dz);
    }

    private double mapRadius(double baseX, double baseZ, OpenSpiritVeinRecordBookPacket.Entry selected) {
        double selectedDistance = Math.sqrt(distanceSqr(baseX, baseZ, selected.x(), selected.z()));
        return Math.clamp(selectedDistance * 1.75D, MIN_MAP_RADIUS, MAX_MAP_RADIUS);
    }

    private double mapBaseX() {
        return originValid ? originX : averageX();
    }

    private double mapBaseZ() {
        return originValid ? originZ : averageZ();
    }

    private double averageX() {
        return entries.stream().mapToInt(OpenSpiritVeinRecordBookPacket.Entry::x).average().orElse(0.0D);
    }

    private double averageZ() {
        return entries.stream().mapToInt(OpenSpiritVeinRecordBookPacket.Entry::z).average().orElse(0.0D);
    }

    private static double distanceSqr(double x1, double z1, double x2, double z2) {
        double dx = x2 - x1;
        double dz = z2 - z1;
        return dx * dx + dz * dz;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!event.isLeftMouse()) return super.mouseClicked(event, doubleClick);
        double mouseX = event.x();
        double mouseY = event.y();
        if (!entries.isEmpty() && mouseX >= listX && mouseX <= listX + listW
                && mouseY >= listY && mouseY < listY + visibleRows * ROW_HEIGHT) {
            int index = scrollOffset + (int) ((mouseY - listY) / ROW_HEIGHT);
            if (index >= 0 && index < entries.size()) {
                selectedIndex = index;
                return true;
            }
        }
        if (!entries.isEmpty() && mouseX >= listX + listW + 3 && mouseX <= listX + listW + 11
                && mouseY >= listY && mouseY <= listY + visibleRows * ROW_HEIGHT) {
            int maxScroll = maxScroll();
            if (maxScroll > 0) {
                double ratio = (mouseY - listY) / Math.max(1.0D, visibleRows * ROW_HEIGHT);
                scrollOffset = Math.clamp((int) Math.round(ratio * maxScroll), 0, maxScroll);
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX >= leftX && mouseX <= leftX + pageW && mouseY >= pageY && mouseY <= pageY + pageH) {
            int next = Math.clamp(scrollOffset - (int) Math.signum(scrollY), 0, maxScroll());
            if (next != scrollOffset) {
                scrollOffset = next;
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private int maxScroll() {
        return Math.max(0, entries.size() - visibleRows);
    }

    private String shorten(String text, int width) {
        if (this.font.width(text) <= width) {
            return text;
        }
        return this.font.plainSubstrByWidth(text, Math.max(0, width - this.font.width("..."))) + "...";
    }

    private void drawCentered(GuiGraphics graphics, Component text, int centerX, int y, int color) {
        var visual = text.getVisualOrderText();
        graphics.drawString(this.font, visual, centerX - this.font.width(visual) / 2, y, color, false);
    }

    protected void renderWidgets(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }

    private record MapPoint(int x, int y, boolean edge, double dx, double dz) {
    }
}
