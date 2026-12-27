package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.loot.LootFilterSettings;
import com.yichede.yichederrpg.network.packet.OpenLootFilterPacket;
import com.yichede.yichederrpg.network.packet.SaveLootFilterPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import com.yichede.yichederrpg.client.gui.RpgScreenBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public class LootFilterScreen extends RpgScreenBridge {
    private static final int PANEL = 0xEE17150F;
    private static final int PANEL_INNER = 0xF0E9D4AA;
    private static final int TEXT_DARK = 0xFF21170D;
    private static final int TEXT_MUTED = 0xFF5B4B39;
    private static final int TEXT_GOLD = 0xFF8A5A10;
    private static final int TEXT_GREEN = 0xFF2F6B2F;

    private boolean enabled;
    private int minRarity;
    private boolean keepMaterials;
    private boolean keepTickets;
    private boolean keepSkillItems;
    private boolean keepFormulas;
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;

    public LootFilterScreen(OpenLootFilterPacket packet) {
        super(Component.translatable("screen.yichederrpg.loot_filter.title"));
        this.enabled = packet.enabled();
        this.minRarity = LootFilterSettings.clampRarity(packet.minRarity());
        this.keepMaterials = packet.keepMaterials();
        this.keepTickets = packet.keepTickets();
        this.keepSkillItems = packet.keepSkillItems();
        this.keepFormulas = packet.keepFormulas();
    }

    @Override
    protected void init() {
        rebuildWidgets();
    }

    @Override
    protected void rebuildWidgets() {
        this.clearWidgets();
        computeLayout();
        int buttonW = Math.min(168, panelW - 44);
        int buttonX = panelX + 22;
        int rightX = panelX + panelW - 22 - buttonW;
        int y = panelY + 48;

        addRenderableWidget(Button.builder(toggleMessage("screen.yichederrpg.loot_filter.enabled", enabled),
                        button -> {
                            enabled = !enabled;
                            rebuildWidgets();
                        })
                .bounds(buttonX, y, buttonW, 20)
                .build());

        Rarity[] rarities = Rarity.values();
        int rarityButtonW = Math.max(42, Math.min(62, (panelW - 44 - 8) / rarities.length));
        int rarityGap = 2;
        int rarityX = panelX + 22;
        int rarityY = y + 42;
        for (Rarity rarity : rarities) {
            int index = rarity.ordinal();
            Component label = index == minRarity
                    ? Component.translatable("screen.yichederrpg.loot_filter.rarity_selected", rarity.getDisplayComponent())
                    : rarity.getDisplayComponent();
            addRenderableWidget(Button.builder(label, button -> {
                        minRarity = index;
                        rebuildWidgets();
                    })
                    .bounds(rarityX + index * (rarityButtonW + rarityGap), rarityY, rarityButtonW, 20)
                    .build());
        }

        int categoryY = rarityY + 42;
        addRenderableWidget(Button.builder(toggleMessage("screen.yichederrpg.loot_filter.keep_materials", keepMaterials),
                        button -> {
                            keepMaterials = !keepMaterials;
                            rebuildWidgets();
                        })
                .bounds(buttonX, categoryY, buttonW, 20)
                .build());
        addRenderableWidget(Button.builder(toggleMessage("screen.yichederrpg.loot_filter.keep_tickets", keepTickets),
                        button -> {
                            keepTickets = !keepTickets;
                            rebuildWidgets();
                        })
                .bounds(rightX, categoryY, buttonW, 20)
                .build());
        addRenderableWidget(Button.builder(toggleMessage("screen.yichederrpg.loot_filter.keep_skill_items", keepSkillItems),
                        button -> {
                            keepSkillItems = !keepSkillItems;
                            rebuildWidgets();
                        })
                .bounds(buttonX, categoryY + 26, buttonW, 20)
                .build());
        addRenderableWidget(Button.builder(toggleMessage("screen.yichederrpg.loot_filter.keep_formulas", keepFormulas),
                        button -> {
                            keepFormulas = !keepFormulas;
                            rebuildWidgets();
                        })
                .bounds(rightX, categoryY + 26, buttonW, 20)
                .build());

        int bottomY = panelY + panelH - 28;
        addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.loot_filter.save"),
                        button -> save())
                .bounds(panelX + panelW / 2 - 108, bottomY, 96, 20)
                .build());
        addRenderableWidget(Button.builder(Component.translatable("gui.yichederrpg.close"), button -> onClose())
                .bounds(panelX + panelW / 2 + 12, bottomY, 96, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderTransparentBackground(graphics);
        drawPanel(graphics, panelX, panelY, panelW, panelH);
        drawCenteredNoShadow(graphics, this.title, this.width / 2, panelY + 13, TEXT_DARK);
        drawCenteredNoShadow(graphics, Component.translatable("screen.yichederrpg.loot_filter.subtitle"),
                this.width / 2, panelY + 29, TEXT_GOLD);
        drawNoShadow(graphics, Component.translatable("screen.yichederrpg.loot_filter.min_rarity",
                Rarity.fromIndex(minRarity).getDisplayComponent()), panelX + 22, panelY + 78, TEXT_DARK);
        drawNoShadow(graphics, Component.translatable("screen.yichederrpg.loot_filter.category_hint"),
                panelX + 22, panelY + 120, TEXT_MUTED);
        drawCenteredNoShadow(graphics, Component.translatable("screen.yichederrpg.loot_filter.item_required_note"),
                this.width / 2, panelY + panelH - 46, TEXT_GREEN);
        renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }

    private void save() {
        RpgNetworkBridge.sendToServer(new SaveLootFilterPacket(
                enabled,
                minRarity,
                keepMaterials,
                keepTickets,
                keepSkillItems,
                keepFormulas
        ));
        onClose();
    }

    private Component toggleMessage(String labelKey, boolean value) {
        return Component.translatable("screen.yichederrpg.loot_filter.toggle",
                Component.translatable(labelKey),
                Component.translatable(value ? "gui.yichederrpg.on" : "gui.yichederrpg.off"));
    }

    private void computeLayout() {
        panelW = Math.max(360, Math.min(430, this.width - 32));
        panelH = 236;
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
    }

    private void drawPanel(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, PANEL);
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, PANEL_INNER);
        graphics.fill(x + 2, y + 2, x + w - 2, y + 4, 0x80FFFFFF);
        graphics.fill(x + 2, y + h - 4, x + w - 2, y + h - 2, 0x55000000);
    }

    private void drawCenteredNoShadow(GuiGraphics graphics, Component text, int centerX, int y, int color) {
        FormattedCharSequence visual = text.getVisualOrderText();
        graphics.drawString(this.font, visual, centerX - this.font.width(visual) / 2, y, color, false);
    }

    private void drawNoShadow(GuiGraphics graphics, Component text, int x, int y, int color) {
        graphics.drawString(this.font, text.getVisualOrderText(), x, y, color, false);
    }

    protected void renderWidgets(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }
}
