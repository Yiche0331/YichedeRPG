package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.lottery.MaiLotteryManager;
import com.yichede.yichederrpg.menu.MaiLotteryMenu;
import com.yichede.yichederrpg.network.packet.ClaimMaiLotteryPacket;
import com.yichede.yichederrpg.network.packet.SubmitMaiLotteryPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import com.yichede.yichederrpg.client.gui.RpgContainerScreenBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;

public class MaiLotteryScreen extends RpgContainerScreenBridge<MaiLotteryMenu> {
    private static final Component TITLE = Component.translatable("screen.yichederrpg.mai_lottery.title");
    private static final Component CONFIRM = Component.translatable("screen.yichederrpg.mai_lottery.confirm");
    private static final Component CLEAR = Component.translatable("screen.yichederrpg.mai_lottery.clear");
    private static final Component RANDOM = Component.translatable("screen.yichederrpg.mai_lottery.random");
    private static final Component REDEEM = Component.translatable("screen.yichederrpg.mai_lottery.redeem");
    private static final Component RECYCLE = Component.translatable("screen.yichederrpg.mai_lottery.recycle");
    private static final int MAX_SELECTIONS = MaiLotteryManager.PICKS_PER_TICKET;
    private static final int BG = 0xFFE8D3A4;
    private static final int PANEL = 0xFFFFE7B7;
    private static final int BORDER_DARK = 0xFF4D2D0B;
    private static final int BORDER_LIGHT = 0xFFFFF0BE;
    private static final int GREEN = 0xFF4F7334;
    private static final int TEXT_DARK = 0xFF2A1706;
    private static final int TEXT_MUTED = 0xFF6E5730;
    private static final int TEXT_WIN = 0xFF236F2D;
    private static final int TEXT_LOSE = 0xFF8A3324;
    private static final int PRIZE_PREVIEW_WIDTH = 220;
    private static final int PRIZE_PREVIEW_LINE_HEIGHT = 9;
    private static final List<Component> PRIZE_PREVIEW_LINES = List.of(
            Component.translatable("screen.yichederrpg.mai_lottery.prize_preview_3_4"),
            Component.translatable("screen.yichederrpg.mai_lottery.prize_preview_5_6"),
            Component.translatable("screen.yichederrpg.mai_lottery.prize_preview_7_8"),
            Component.translatable("screen.yichederrpg.mai_lottery.prize_preview_9_10")
    );

    private final TreeSet<Integer> selected = new TreeSet<>();
    private final List<NumberButton> numberButtons = new ArrayList<>();
    private Button confirmButton;
    private Button redeemButton;
    private Button recycleButton;
    private boolean registeredMode;

    public MaiLotteryScreen(MaiLotteryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, TITLE, 256, 206);
    }

    @Override
    protected void init() {
        super.init();
        this.numberButtons.clear();
        this.confirmButton = null;
        this.redeemButton = null;
        this.recycleButton = null;
        this.registeredMode = !findHeldRegisteredTicket().isEmpty();

        if (this.registeredMode) {
            this.redeemButton = Button.builder(REDEEM, b -> sendClaim(ClaimMaiLotteryPacket.ACTION_REDEEM))
                    .bounds(this.leftPos + 132, this.topPos + 172, 72, 18)
                    .build();
            this.recycleButton = Button.builder(RECYCLE, b -> sendClaim(ClaimMaiLotteryPacket.ACTION_RECYCLE))
                    .bounds(this.leftPos + 52, this.topPos + 172, 72, 18)
                    .build();
            addRenderableWidget(this.recycleButton);
            addRenderableWidget(this.redeemButton);
            refreshButtons();
            return;
        }

        int startX = this.leftPos + 18;
        int startY = this.topPos + 36;
        for (int i = MaiLotteryManager.MIN_NUMBER; i <= MaiLotteryManager.MAX_NUMBER; i++) {
            final int number = i;
            int col = (i - 1) % 10;
            int row = (i - 1) / 10;
            NumberButton button = new NumberButton(startX + col * 22, startY + row * 13, 20, 12,
                    number, b -> toggle(number));
            this.numberButtons.add(button);
            addRenderableWidget(button);
        }

        this.confirmButton = Button.builder(CONFIRM, b -> submit())
                .bounds(this.leftPos + 150, this.topPos + 174, 74, 18)
                .build();
        addRenderableWidget(this.confirmButton);
        addRenderableWidget(Button.builder(CLEAR, b -> {
                    this.selected.clear();
                    refreshButtons();
                })
                .bounds(this.leftPos + 32, this.topPos + 174, 52, 18)
                .build());
        addRenderableWidget(Button.builder(RANDOM, b -> randomizeSelection())
                .bounds(this.leftPos + 92, this.topPos + 174, 52, 18)
                .build());
        refreshButtons();
    }

    @Override
    public void containerTick() {
        super.containerTick();
        refreshButtons();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.render(graphics, mouseX, mouseY, partialTicks);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        graphics.fill(x, y, x + this.imageWidth, y + this.imageHeight, BG);
        graphics.fill(x, y, x + this.imageWidth, y + 1, BORDER_LIGHT);
        graphics.fill(x, y, x + 1, y + this.imageHeight, BORDER_LIGHT);
        graphics.fill(x, y + this.imageHeight - 1, x + this.imageWidth, y + this.imageHeight, BORDER_DARK);
        graphics.fill(x + this.imageWidth - 1, y, x + this.imageWidth, y + this.imageHeight, BORDER_DARK);
        graphics.fill(x + 12, y + 30, x + this.imageWidth - 12, y + 168, PANEL);
        graphics.fill(x + 12, y + 30, x + this.imageWidth - 12, y + 31, GREEN);
        graphics.fill(x + 12, y + 167, x + this.imageWidth - 12, y + 168, GREEN);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        drawCenteredNoShadow(graphics, TITLE, this.imageWidth / 2, 8, TEXT_DARK);
        if (this.registeredMode) {
            renderRegisteredLabels(graphics);
            return;
        }
        renderSelectionLabels(graphics);
    }

    private void renderSelectionLabels(GuiGraphics graphics) {
        drawCenteredNoShadow(graphics,
                Component.translatable("screen.yichederrpg.mai_lottery.selected", this.selected.size(), MAX_SELECTIONS),
                this.imageWidth / 2, 20, GREEN);
        renderPrizePreview(graphics);
    }

    private void renderRegisteredLabels(GuiGraphics graphics) {
        ItemStack ticket = findHeldRegisteredTicket();
        if (ticket.isEmpty()) {
            drawCenteredNoShadow(graphics, Component.translatable("message.yichederrpg.mai_lottery.missing_receipt"),
                    this.imageWidth / 2, 74, TEXT_LOSE);
            return;
        }

        int drawId = MaiLotteryManager.receiptDrawId(ticket);
        List<Integer> chosen = MaiLotteryManager.receiptNumbers(ticket);
        boolean hasResult = MaiLotteryManager.receiptHasResult(ticket);
        int hits = MaiLotteryManager.receiptHits(ticket);
        Component prize = Component.translatable(MaiLotteryManager.prizeTranslationKey(hits));

        drawCenteredNoShadow(graphics,
                Component.translatable("tooltip.yichederrpg.mai_lottery.registered_draw", drawId),
                this.imageWidth / 2, 22, GREEN);
        drawLine(graphics, 42, Component.translatable(
                "screen.yichederrpg.mai_lottery.your_numbers",
                MaiLotteryManager.formatNumbers(chosen)
        ), TEXT_DARK);

        if (hasResult) {
            drawLine(graphics, 66, Component.translatable(
                    "screen.yichederrpg.mai_lottery.winning_numbers",
                    drawId,
                    MaiLotteryManager.formatNumbers(MaiLotteryManager.receiptWinningNumbers(ticket))
            ), TEXT_DARK);
            Component status = MaiLotteryManager.receiptClosed(ticket)
                    ? Component.translatable("screen.yichederrpg.mai_lottery.closed")
                    : MaiLotteryManager.isWinningHit(hits)
                        ? Component.translatable("screen.yichederrpg.mai_lottery.result_win", prize)
                        : Component.translatable("screen.yichederrpg.mai_lottery.result_lose");
            drawLine(graphics, 96, status, MaiLotteryManager.isWinningHit(hits) ? TEXT_WIN : TEXT_LOSE);
            drawLine(graphics, 120, Component.translatable(
                    "screen.yichederrpg.mai_lottery.result_numbers",
                    MaiLotteryManager.formatNumbers(MaiLotteryManager.receiptWinningNumbers(ticket))
            ), TEXT_MUTED);
            drawLine(graphics, 134, Component.translatable(
                    "screen.yichederrpg.mai_lottery.result_hits",
                    hits
            ), TEXT_MUTED);
        } else {
            drawLine(graphics, 82, Component.translatable("screen.yichederrpg.mai_lottery.waiting", drawId), TEXT_MUTED);
            drawLine(graphics, 108, Component.translatable("tooltip.yichederrpg.mai_lottery.receipt"), TEXT_MUTED);
        }
    }

    private void drawLine(GuiGraphics graphics, int y, Component text, int color) {
        drawCenteredNoShadow(graphics, text, this.imageWidth / 2, y, color);
    }

    private void renderPrizePreview(GuiGraphics graphics) {
        int y = 108;
        drawLine(graphics, y, Component.translatable("screen.yichederrpg.mai_lottery.prize_table"), GREEN);
        y += 12;
        for (Component line : PRIZE_PREVIEW_LINES) {
            y = drawWrappedCenteredNoShadow(graphics, line, this.imageWidth / 2, y,
                    PRIZE_PREVIEW_WIDTH, PRIZE_PREVIEW_LINE_HEIGHT, TEXT_MUTED);
        }
    }

    private void drawCenteredNoShadow(GuiGraphics graphics, Component text, int centerX, int y, int color) {
        var visual = text.getVisualOrderText();
        graphics.drawString(this.font, visual, centerX - this.font.width(visual) / 2, y, color, false);
    }

    private int drawWrappedCenteredNoShadow(GuiGraphics graphics, Component text, int centerX, int y,
            int maxWidth, int lineHeight, int color) {
        for (var visual : this.font.split(text, maxWidth)) {
            graphics.drawString(this.font, visual, centerX - this.font.width(visual) / 2, y, color, false);
            y += lineHeight;
        }
        return y;
    }

    private void toggle(int number) {
        if (this.selected.contains(number)) {
            this.selected.remove(number);
        } else if (this.selected.size() < MAX_SELECTIONS) {
            this.selected.add(number);
        }
        refreshButtons();
    }

    private void randomizeSelection() {
        List<Integer> pool = new ArrayList<>();
        for (int i = MaiLotteryManager.MIN_NUMBER; i <= MaiLotteryManager.MAX_NUMBER; i++) {
            pool.add(i);
        }
        Collections.shuffle(pool);
        this.selected.clear();
        for (int i = 0; i < MAX_SELECTIONS && i < pool.size(); i++) {
            this.selected.add(pool.get(i));
        }
        refreshButtons();
    }

    private void refreshButtons() {
        if (this.registeredMode) {
            ItemStack ticket = findHeldRegisteredTicket();
            boolean hasResult = !ticket.isEmpty() && MaiLotteryManager.receiptHasResult(ticket);
            boolean closed = !ticket.isEmpty() && MaiLotteryManager.receiptClosed(ticket);
            int hits = ticket.isEmpty() ? 0 : MaiLotteryManager.receiptHits(ticket);
            if (this.redeemButton != null) {
                this.redeemButton.active = hasResult && !closed && MaiLotteryManager.isWinningHit(hits);
            }
            if (this.recycleButton != null) {
                this.recycleButton.active = hasResult && !closed && !MaiLotteryManager.isWinningHit(hits);
            }
            return;
        }

        for (int i = 0; i < this.numberButtons.size(); i++) {
            NumberButton button = this.numberButtons.get(i);
            int number = button.number;
            button.setSelected(this.selected.contains(number));
            button.active = this.selected.contains(number) || this.selected.size() < MAX_SELECTIONS;
        }
        if (this.confirmButton != null) {
            this.confirmButton.active = this.selected.size() == MAX_SELECTIONS;
        }
    }

    private ItemStack findHeldRegisteredTicket() {
        if (Minecraft.getInstance().player == null) {
            return ItemStack.EMPTY;
        }
        ItemStack mainHand = Minecraft.getInstance().player.getMainHandItem();
        if (mainHand.is(ModItems.MAI_LOTTERY.get()) && MaiLotteryManager.isRegistered(mainHand)) {
            return mainHand;
        }
        ItemStack offhand = Minecraft.getInstance().player.getOffhandItem();
        if (offhand.is(ModItems.MAI_LOTTERY.get()) && MaiLotteryManager.isRegistered(offhand)) {
            return offhand;
        }
        return ItemStack.EMPTY;
    }

    private void submit() {
        if (this.selected.size() != MAX_SELECTIONS || Minecraft.getInstance().getConnection() == null) {
            return;
        }
        RpgNetworkBridge.sendToServer(new SubmitMaiLotteryPacket(List.copyOf(this.selected)));
    }

    private void sendClaim(int action) {
        ItemStack ticket = findHeldRegisteredTicket();
        if (ticket.isEmpty() || Minecraft.getInstance().getConnection() == null) {
            return;
        }
        RpgNetworkBridge.sendToServer(new ClaimMaiLotteryPacket(MaiLotteryManager.receiptTicketId(ticket), action));
    }

    private static class NumberButton extends Button {
        private static final int BUTTON_BG = 0xFFEAD6A8;
        private static final int BUTTON_HOVER_BG = 0xFFFFEFC3;
        private static final int BUTTON_DISABLED_BG = 0xFFC1AD7E;
        private static final int BUTTON_SELECTED_BG = 0xFF4F7334;
        private static final int BUTTON_SELECTED_HOVER_BG = 0xFF5E8A3F;
        private static final int BUTTON_SELECTED_TEXT = 0xFFFFFFFF;
        private static final int BUTTON_DISABLED_TEXT = 0xFF6E5730;

        private final int number;
        private boolean selected;

        private NumberButton(int x, int y, int width, int height, int number, OnPress onPress) {
            super(x, y, width, height, Component.literal(Integer.toString(number)), onPress, DEFAULT_NARRATION);
            this.number = number;
        }

        private void setSelected(boolean selected) {
            this.selected = selected;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor extractor) {
            GuiGraphics graphics = new GuiGraphics(extractor);
            boolean hovered = this.isHovered() || this.isFocused();
            int fillColor = !this.active
                    ? BUTTON_DISABLED_BG
                    : selected
                        ? hovered ? BUTTON_SELECTED_HOVER_BG : BUTTON_SELECTED_BG
                        : hovered ? BUTTON_HOVER_BG : BUTTON_BG;
            int borderColor = selected ? GREEN : BORDER_DARK;
            int textColor = !this.active
                    ? BUTTON_DISABLED_TEXT
                    : selected ? BUTTON_SELECTED_TEXT : TEXT_DARK;

            graphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), borderColor);
            graphics.fill(getX() + 1, getY() + 1, getX() + getWidth() - 1, getY() + getHeight() - 1, fillColor);

            Minecraft minecraft = Minecraft.getInstance();
            String text = Integer.toString(number);
            int textX = getX() + (getWidth() - minecraft.font.width(text)) / 2;
            int textY = getY() + 2;
            graphics.drawString(minecraft.font, text, textX, textY, textColor, false);
        }
    }
}
