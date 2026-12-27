package com.yichede.yichederrpg.warship.client;

import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.RpgContainerScreenBridge;
import com.yichede.yichederrpg.warship.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import static com.yichede.yichederrpg.warship.WarshipCoreLayout.*;
import static com.yichede.yichederrpg.warship.WarshipCoreBlockEntity.*;

public final class WarshipCoreScreen extends RpgContainerScreenBridge<WarshipCoreMenu> {
    private static final int TEXT = 0xFFE4F8FF, GOLD = 0xFFFFD77A;
    private record Hint(int x, int y, int width, Component text) {}
    private final List<Hint> hints = new ArrayList<>();
    private final List<Button> actions = new ArrayList<>();
    private final List<Button> tabs = new ArrayList<>();
    public WarshipCoreScreen(WarshipCoreMenu menu, Inventory inventory, Component title) { super(menu, inventory, title, WIDTH, HEIGHT); }
    private static Component label(String key, Object... args) { return Component.translatable("screen.yichederrpg.warship_core." + key, args); }
    private void send(int id) { if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id); }
    @Override protected void init() {
        super.init();
        actions.clear();
        tabs.clear();
        for (int i = 0; i < 4; i++) {
            final int page = i;
            Button button = Button.builder(label("tab." + i), b -> { menu.selectTab(page); send(10 + page); updateButtons(); })
                    .bounds(leftPos + 10 + i * 86, topPos + 26, 82, 18).build();
            tabs.add(button); addRenderableWidget(button);
        }
        addAction(0, RIGHT_X, BUTTON_Y, "preview");
        addAction(1, RIGHT_X + 80, BUTTON_Y, "confirm");
        addAction(2, RIGHT_X, BUTTON_Y + 22, "rescan");
        addAction(3, RIGHT_X + 80, BUTTON_Y + 22, "priority.fluid_first");
        addAction(4, RIGHT_X, BUTTON_Y, "navigation");
        addAction(5, 14, 150, "previous");
        addAction(6, 94, 150, "next");
        updateButtons();
    }
    private void addAction(int id, int x, int y, String key) {
        Button button = Button.builder(label(key), b -> send(id)).bounds(leftPos + x, topPos + y, BUTTON_WIDTH, BUTTON_HEIGHT).build();
        actions.add(button); addRenderableWidget(button);
    }
    private void updateButtons() {
        if (actions.size() != 7) return;
        int tab = menu.tab();
        for (int i = 0; i < tabs.size(); i++) tabs.get(i).active = i != tab;
        actions.get(0).setVisible(tab == 3);
        actions.get(1).setVisible(tab == 3);
        actions.get(0).active = actions.get(1).active = menu.scanStatus() != -2;
        actions.get(2).setVisible(tab == 2 || tab == 3);
        actions.get(3).setVisible(tab == 1);
        actions.get(3).setMessage(label("priority." + WarshipFuelPriority.byId(menu.priorityId()).name().toLowerCase(Locale.ROOT)));
        actions.get(4).setVisible(tab == 0);
        actions.get(4).active = menu.scanStatus() == -2;
        actions.get(5).setVisible(tab == 2 || tab == 3);
        actions.get(6).setVisible(tab == 2 || tab == 3);
        actions.get(5).active = menu.telemetry(DATA_REPORT_INDEX) > 0;
        actions.get(6).active = menu.telemetry(DATA_REPORT_INDEX) + 1 < menu.telemetry(DATA_REPORT_COUNT);
    }
    @Override protected void containerTick() { super.containerTick(); updateButtons(); }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick); hints.clear();
        super.render(graphics, mouseX, mouseY, partialTick); renderTooltip(graphics, mouseX, mouseY);
        for (Hint hint : hints) if (mouseX >= leftPos + hint.x && mouseX < leftPos + hint.x + hint.width
                && mouseY >= topPos + hint.y && mouseY < topPos + hint.y + 10) {
            graphics.renderTooltip(font, hint.text, mouseX, mouseY); break;
        }
    }
    @Override protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF111A22);
        g.fill(x, y, x + imageWidth, y + 1, 0xFF55DDEE);
        g.fill(x + 8, y + 50, x + 182, y + 176, 0xFF22313D);
        g.fill(x + 186, y + 50, x + 352, y + 176, 0xFF22313D);
        g.fill(x + 8, y + 184, x + 182, y + 276, 0xFF22313D);
        if (menu.tab() == 1) for (int row = 0; row < 5; row++) for (int col = 0; col < 9; col++)
            slot(g, x + SLOT_X + col * 18, y + FUEL_Y + row * 18, col + row * 9 < menu.activeFuelSlots());
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            slot(g, x + SLOT_X + col * 18, y + INVENTORY_Y + row * 18, true);
        for (int col = 0; col < 9; col++) slot(g, x + SLOT_X + col * 18, y + HOTBAR_Y, true);
    }
    @Override protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawCenteredString(font, title, imageWidth / 2, 8, GOLD);
        line(g, playerInventoryTitle, SLOT_X, 178, 160, TEXT);
        int tab = menu.tab();
        if (tab == 0) {
            left(g, label("operation." + menu.telemetry(DATA_STATE)), 58);
            left(g, label("integrity", menu.telemetry(DATA_INTEGRITY), menu.telemetry(DATA_MAX_INTEGRITY)), 78);
            left(g, label("shield", menu.telemetry(DATA_SHIELD), menu.telemetry(DATA_MAX_SHIELD)), 98);
            left(g, label("report_count", menu.telemetry(DATA_REPORT_COUNT)), 118);
            left(g, label("overview_hint"), 142);
        } else if (tab == 1) {
            left(g, label("stones"), 52);
        } else {
            int status = menu.telemetry(DATA_REPORT_STATUS);
            int layer = menu.telemetry(DATA_REPORT_LAYER);
            left(g, label("report_page", menu.telemetry(DATA_REPORT_COUNT) == 0 ? 0 : menu.telemetry(DATA_REPORT_INDEX) + 1,
                    menu.telemetry(DATA_REPORT_COUNT)), 58);
            left(g, status >= 0 && status < WarshipScanResult.Status.values().length
                    ? label("status." + WarshipScanResult.Status.values()[status].name().toLowerCase(Locale.ROOT)) : label("report_empty"), 78);
            if (layer >= 0 && layer < WarshipScanResult.Layer.values().length)
                left(g, label("layer." + WarshipScanResult.Layer.values()[layer].name().toLowerCase(Locale.ROOT)), 92);
            if (menu.telemetry(DATA_REPORT_BLOCK) > 0)
                left(g, net.minecraft.world.level.block.Block.stateById(menu.telemetry(DATA_REPORT_BLOCK)).getBlock().getName(), 104);
            if (menu.telemetry(DATA_REPORT_COUNT) > 0) {
                left(g, label("issue", menu.telemetry(DATA_REPORT_X), menu.telemetry(DATA_REPORT_Y), menu.telemetry(DATA_REPORT_Z)), 118);
                left(g, label(menu.scanStatus() == -2 ? "local_coordinates" : "world_coordinates"), 134);
            }
        }
        if (tab == 1) {
            right(g, label("fluid_amount", menu.fluidAmount()), 58);
            right(g, label("fluid_capacity", menu.fluidCapacity()), 72);
            right(g, label("energy", menu.telemetry(DATA_USABLE_ENERGY)), 86);
            right(g, label("draw_flight", menu.telemetry(DATA_FLIGHT_DRAW), menu.telemetry(DATA_BOOST_DRAW)), 100);
            right(g, label("draw_devices", menu.telemetry(DATA_SHIELD_DRAW), menu.telemetry(DATA_WEAPON_DRAW)), 114);
            int seconds = menu.telemetry(DATA_ENDURANCE);
            right(g, seconds < 0 ? label("endurance_idle") : label("endurance", seconds), 128);
            right(g, label("reserve", WarshipOperationalRules.reserve(menu.mass())), 142);
            right(g, label("tanks_racks", menu.tankCount(), menu.rackCount()), 158);
        } else {
            right(g, label("mass", menu.mass()), 58);
            right(g, label("available_thrust", menu.thrust()), 76);
            right(g, label("required_thrust", menu.requiredThrust()), 94);
            right(g, label("engines", menu.engines()), 112);
            right(g, label("energy", menu.telemetry(DATA_USABLE_ENERGY)), 130);
            right(g, label(tab == 3 ? "build_hint" : "reserve_hint"), 152);
        }
    }
    private void left(GuiGraphics g, Component text, int y) { line(g, text, 14, y, 160, TEXT); }
    private void right(GuiGraphics g, Component text, int y) { line(g, text, RIGHT_X, y, RIGHT_WIDTH, TEXT); }
    private void line(GuiGraphics g, Component text, int x, int y, int width, int color) {
        hints.add(new Hint(x, y, width, text));
        String visible = text.getString();
        if (font.width(visible) > width) visible = font.plainSubstrByWidth(visible, width - font.width("...")) + "...";
        g.drawString(font, visible, x, y, color, false);
    }
    private static void slot(GuiGraphics g, int x, int y, boolean active) {
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF0B1116);
        g.fill(x, y, x + 16, y + 16, active ? 0xFF314653 : 0xFF171D22);
    }
}
