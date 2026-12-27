package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.menu.SupplyTicketExchange;
import com.yichede.yichederrpg.menu.SupplyTicketMenu;
import com.yichede.yichederrpg.network.packet.ExchangeSupplyTicketPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import com.yichede.yichederrpg.client.gui.RpgContainerScreenBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class SupplyTicketScreen extends RpgContainerScreenBridge<SupplyTicketMenu> {
    private static final Component TITLE = Component.translatable("screen.yichederrpg.supply_ticket.title");
    private static final Component EXCHANGE = Component.translatable("screen.yichederrpg.supply_ticket.exchange");
    private static final int BG = 0xFFD6E2E4;
    private static final int PANEL = 0xFFAEC5CA;
    private static final int BORDER_DARK = 0xFF10232A;
    private static final int BORDER_LIGHT = 0xFFE8F5F7;
    private static final int TEXT_DARK = 0xFF102126;
    private static final int TEXT_MUTED = 0xFF42636A;
    private static final int TEXT_ACCENT = 0xFF1F6B78;
    private static final int ROW_TOP = 34;
    private static final int ROW_HEIGHT = 15;

    private final List<Button> exchangeButtons = new ArrayList<>();

    public SupplyTicketScreen(SupplyTicketMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, TITLE, 278, imageHeight());
    }

    private static int imageHeight() {
        return Math.max(126, ROW_TOP + SupplyTicketExchange.ALL.size() * ROW_HEIGHT + 12);
    }

    @Override
    protected void init() {
        super.init();
        this.exchangeButtons.clear();
        for (int i = 0; i < SupplyTicketExchange.ALL.size(); i++) {
            final int index = i;
            Button button = Button.builder(EXCHANGE, b -> sendExchange(index))
                    .bounds(this.leftPos + this.imageWidth - 62, this.topPos + ROW_TOP + i * ROW_HEIGHT - 2, 48, 14)
                    .build();
            this.exchangeButtons.add(button);
            addRenderableWidget(button);
        }
    }

    @Override
    public void containerTick() {
        super.containerTick();
        int tickets = countTickets();
        int level = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.experienceLevel : 0;
        for (int i = 0; i < this.exchangeButtons.size(); i++) {
            SupplyTicketExchange exchange = SupplyTicketExchange.byIndex(i);
            this.exchangeButtons.get(i).active = exchange != null
                    && tickets >= exchange.cost()
                    && level >= exchange.requiredLevel();
        }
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
        graphics.fill(x + 12, y + 28, x + this.imageWidth - 12, y + this.imageHeight - 12, PANEL);

        for (int i = 0; i < SupplyTicketExchange.ALL.size(); i++) {
            int rowY = y + ROW_TOP + i * ROW_HEIGHT - 4;
            if (i % 2 == 0) {
                graphics.fill(x + 16, rowY, x + this.imageWidth - 16, rowY + ROW_HEIGHT, 0x22FFFFFF);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawCenteredString(this.font, TITLE, this.imageWidth / 2, 8, TEXT_DARK);
        graphics.drawString(this.font, Component.translatable(
                "screen.yichederrpg.supply_ticket.owned",
                countTickets()
        ), 16, 20, TEXT_ACCENT, false);

        for (int i = 0; i < SupplyTicketExchange.ALL.size(); i++) {
            SupplyTicketExchange exchange = SupplyTicketExchange.ALL.get(i);
            int y = ROW_TOP + i * ROW_HEIGHT;
            Component name = Component.empty()
                    .append(exchange.displayName())
                    .append(Component.literal(" x" + exchange.count()));
            graphics.drawString(this.font, name, 20, y, TEXT_DARK, false);

            Component cost = Component.translatable("screen.yichederrpg.supply_ticket.cost", exchange.cost());
            graphics.drawString(this.font, cost, 150, y, TEXT_MUTED, false);

            if (exchange.requiredLevel() > 0) {
                Component level = Component.translatable("screen.yichederrpg.supply_ticket.level", exchange.requiredLevel())
                        .withStyle(ChatFormatting.DARK_RED);
                graphics.drawString(this.font, level, 190, y, 0xAA3333, false);
            }
        }
    }

    private int countTickets() {
        if (Minecraft.getInstance().player == null) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < Minecraft.getInstance().player.getInventory().getContainerSize(); i++) {
            ItemStack stack = Minecraft.getInstance().player.getInventory().getItem(i);
            if (stack.is(ModItems.SUPPLY_TICKET.get())) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private void sendExchange(int index) {
        if (Minecraft.getInstance().player == null || Minecraft.getInstance().getConnection() == null) {
            return;
        }
        RpgNetworkBridge.sendToServer(new ExchangeSupplyTicketPacket(index));
    }
}
