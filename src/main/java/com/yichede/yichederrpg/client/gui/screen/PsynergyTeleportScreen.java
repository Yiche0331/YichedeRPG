package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.RpgScreenBridge;
import com.yichede.yichederrpg.network.packet.OpenPsynergyTeleportScreenPacket;
import com.yichede.yichederrpg.network.packet.PsynergyTeleportActionPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

public class PsynergyTeleportScreen extends RpgScreenBridge {
    private static final int PANEL = 0xEE101723;
    private static final int PANEL_INNER = 0xF01B2736;
    private static final int PANEL_SOFT = 0xFF314762;
    private static final int PANEL_LINE = 0xFF75E8FF;
    private static final int SLOT_BG = 0xFF0B111A;
    private static final int TEXT = 0xFFE9F8FF;
    private static final int TEXT_MUTED = 0xFFA7BFCC;
    private static final int TEXT_AQUA = 0xFF6CE8FF;
    private static final int TEXT_GOLD = 0xFFFFD56A;
    private static final int TEXT_GREEN = 0xFF76F2A6;
    private static final int TEXT_RED = 0xFFFF8B8B;
    private static final int PAGE_SIZE = 6;

    private final OpenPsynergyTeleportScreenPacket packet;
    private int page;
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private EditBox nameInput;

    public PsynergyTeleportScreen(OpenPsynergyTeleportScreenPacket packet) {
        super(Component.translatable("screen.yichederrpg.psynergy_teleport.title"));
        this.packet = packet;
    }

    @Override
    protected void init() {
        rebuildWidgets();
    }

    @Override
    protected void rebuildWidgets() {
        clearWidgets();
        computeLayout();
        if (packet.broken()) {
            buildRepairWidgets();
        } else {
            buildTeleportWidgets();
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.yichederrpg.close"), button -> onClose())
                .bounds(panelX + panelW - 92, panelY + panelH - 28, 72, 20)
                .build());
    }

    private void buildRepairWidgets() {
        addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.psynergy_teleport.repair"),
                        button -> RpgNetworkBridge.sendToServer(new PsynergyTeleportActionPacket(
                                packet.sourcePos(), PsynergyTeleportActionPacket.ACTION_REPAIR, "")))
                .bounds(panelX + 20, panelY + panelH - 28, 110, 20)
                .build());
    }

    private void buildTeleportWidgets() {
        nameInput = new EditBox(this.font, panelX + 20, panelY + 30, panelW - 118, 20,
                Component.translatable("screen.yichederrpg.psynergy_teleport.name"));
        nameInput.setMaxLength(32);
        nameInput.setValue(packet.sourceName());
        addRenderableWidget(nameInput);
        addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.psynergy_teleport.rename"),
                        button -> rename())
                .bounds(panelX + panelW - 90, panelY + 30, 70, 20)
                .build());

        addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.psynergy_teleport.charge"),
                        button -> RpgNetworkBridge.sendToServer(new PsynergyTeleportActionPacket(
                                packet.sourcePos(), PsynergyTeleportActionPacket.ACTION_CHARGE, "")))
                .bounds(panelX + 20, panelY + panelH - 28, 116, 20)
                .build());

        List<OpenPsynergyTeleportScreenPacket.Destination> destinations = packet.destinations();
        int totalPages = totalPages();
        page = Math.max(0, Math.min(page, totalPages - 1));
        int listX = panelX + 20;
        int y = panelY + 108;
        int start = page * PAGE_SIZE;
        int end = Math.min(destinations.size(), start + PAGE_SIZE);
        for (int i = start; i < end; i++) {
            OpenPsynergyTeleportScreenPacket.Destination destination = destinations.get(i);
            int buttonY = y + (i - start) * 25;
            Button teleport = Button.builder(Component.translatable("screen.yichederrpg.psynergy_teleport.teleport"),
                            button -> teleport(destination.key()))
                    .bounds(listX + panelW - 126, buttonY - 2, 70, 20)
                    .build();
            teleport.active = packet.energy() >= destination.cost();
            addRenderableWidget(teleport);
        }
        if (totalPages > 1) {
            addRenderableWidget(Button.builder(Component.literal("<"), button -> {
                        page = Math.max(0, page - 1);
                        rebuildWidgets();
                    })
                    .bounds(panelX + panelW / 2 - 48, panelY + panelH - 28, 24, 20)
                    .build());
            addRenderableWidget(Button.builder(Component.literal(">"), button -> {
                        page = Math.min(totalPages - 1, page + 1);
                        rebuildWidgets();
                    })
                    .bounds(panelX + panelW / 2 + 24, panelY + panelH - 28, 24, 20)
                    .build());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        renderTransparentBackground(graphics);
        drawPanel(graphics, panelX, panelY, panelW, panelH);
        drawCentered(graphics, this.title, this.width / 2, panelY + 12, TEXT);
        if (packet.broken()) {
            renderRepair(graphics);
        } else {
            renderTeleport(graphics);
        }
        renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }

    private void renderRepair(GuiGraphics graphics) {
        drawCentered(graphics, Component.translatable("screen.yichederrpg.psynergy_teleport.broken_hint"),
                this.width / 2, panelY + 32, TEXT_GOLD);
        int y = panelY + 58;
        for (OpenPsynergyTeleportScreenPacket.RepairEntry entry : packet.repairEntries()) {
            boolean enough = entry.owned() >= entry.required();
            graphics.drawString(this.font, Component.translatable(entry.label()), panelX + 24, y, enough ? TEXT_GREEN : TEXT, false);
            String amount = entry.owned() + " / " + entry.required();
            graphics.drawString(this.font, Component.literal(amount), panelX + panelW - 24 - this.font.width(amount), y,
                    enough ? TEXT_GREEN : TEXT_RED, false);
            drawProgress(graphics, panelX + 24, y + 11, panelW - 48, 6, entry.owned(), entry.required(), enough);
            y += 28;
        }
    }

    private void renderTeleport(GuiGraphics graphics) {
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.psynergy_teleport.energy", packet.energy()),
                panelX + 20, panelY + 58, TEXT_AQUA, false);
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.psynergy_teleport.cost_hint"),
                panelX + 20, panelY + 72, TEXT_MUTED, false);
        hLine(graphics, panelX + 18, panelX + panelW - 19, panelY + 92, PANEL_LINE);
        if (packet.destinations().isEmpty()) {
            List<FormattedCharSequence> lines = this.font.split(
                    Component.translatable("screen.yichederrpg.psynergy_teleport.no_destination"), panelW - 40);
            int y = panelY + 110;
            for (FormattedCharSequence line : lines) {
                graphics.drawString(this.font, line, panelX + 20, y, TEXT_MUTED, false);
                y += 11;
            }
            return;
        }
        int start = page * PAGE_SIZE;
        int end = Math.min(packet.destinations().size(), start + PAGE_SIZE);
        int y = panelY + 108;
        for (int i = start; i < end; i++) {
            OpenPsynergyTeleportScreenPacket.Destination destination = packet.destinations().get(i);
            int rowY = y + (i - start) * 25;
            drawDestination(graphics, destination, panelX + 20, rowY, panelW - 42);
        }
        if (totalPages() > 1) {
            drawCentered(graphics, Component.literal((page + 1) + " / " + totalPages()),
                    this.width / 2, panelY + panelH - 23, TEXT_MUTED);
        }
    }

    private void drawDestination(GuiGraphics graphics, OpenPsynergyTeleportScreenPacket.Destination destination,
                                 int x, int y, int width) {
        int rowColor = packet.energy() >= destination.cost() ? TEXT : TEXT_MUTED;
        graphics.fill(x, y - 3, x + width, y + 19, 0x55121E2A);
        Component costLabel = Component.translatable("screen.yichederrpg.psynergy_teleport.destination_cost",
                destination.cost());
        int costRight = x + width - 90;
        int costLeft = costRight - this.font.width(costLabel);
        String shownName = fitText(destination.name(), Math.max(48, costLeft - x - 14));
        graphics.drawString(this.font, Component.literal(shownName), x + 6, y, rowColor, false);
        String meta = destination.dimensionId() + "  " + destination.pos().getX() + ", "
                + destination.pos().getY() + ", " + destination.pos().getZ();
        graphics.drawString(this.font, Component.literal(fitText(meta, width - 104)), x + 6, y + 10,
                TEXT_MUTED, false);
        graphics.drawString(this.font, costLabel, costLeft, y + 5,
                packet.energy() >= destination.cost() ? TEXT_GOLD : TEXT_RED, false);
    }

    private void teleport(String destinationKey) {
        RpgNetworkBridge.sendToServer(new PsynergyTeleportActionPacket(
                packet.sourcePos(), PsynergyTeleportActionPacket.ACTION_TELEPORT, destinationKey));
        onClose();
    }

    private void rename() {
        if (nameInput == null) {
            return;
        }
        RpgNetworkBridge.sendToServer(new PsynergyTeleportActionPacket(
                packet.sourcePos(), PsynergyTeleportActionPacket.ACTION_RENAME, nameInput.getValue()));
    }

    private String fitText(String text, int width) {
        if (this.font.width(text) <= width) {
            return text;
        }
        String ellipsis = "...";
        return this.font.plainSubstrByWidth(text, Math.max(1, width - this.font.width(ellipsis))) + ellipsis;
    }

    private int totalPages() {
        return Math.max(1, (packet.destinations().size() + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    private void computeLayout() {
        panelW = Math.max(360, Math.min(456, this.width - 32));
        panelH = packet.broken() ? 236 : 310;
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
    }

    private void drawPanel(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, PANEL);
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, PANEL_INNER);
        graphics.fill(x + 2, y + 2, x + w - 2, y + 22, PANEL_SOFT);
        graphics.fill(x, y, x + w, y + 1, PANEL_LINE);
        graphics.fill(x, y, x + 1, y + h, PANEL_LINE);
        graphics.fill(x + w - 1, y, x + w, y + h, 0xFF05080D);
        graphics.fill(x, y + h - 1, x + w, y + h, 0xFF05080D);
    }

    private void drawProgress(GuiGraphics graphics, int x, int y, int width, int height, int value, int max, boolean complete) {
        graphics.fill(x, y, x + width, y + height, SLOT_BG);
        int filled = max <= 0 ? 0 : Math.max(0, Math.min(width - 2, (width - 2) * Math.min(value, max) / max));
        graphics.fill(x + 1, y + 1, x + 1 + filled, y + height - 1, complete ? 0xFF70F2A4 : 0xFFFFC764);
    }

    private void drawCentered(GuiGraphics graphics, Component text, int centerX, int y, int color) {
        FormattedCharSequence visual = text.getVisualOrderText();
        graphics.drawString(this.font, visual, centerX - this.font.width(visual) / 2, y, color, false);
    }

    private void hLine(GuiGraphics graphics, int x1, int x2, int y, int color) {
        graphics.fill(x1, y, x2 + 1, y + 1, color);
    }
}
