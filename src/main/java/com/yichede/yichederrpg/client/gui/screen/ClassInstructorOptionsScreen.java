package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.job.ClassQuestManager;
import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.job.client.ClassQuestClientData;
import com.yichede.yichederrpg.network.packet.SelectClassInstructorActionPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import com.yichede.yichederrpg.client.gui.RpgScreenBridge;
import net.minecraft.network.chat.Component;

public class ClassInstructorOptionsScreen extends RpgScreenBridge {
    private static final int PANEL = 0xEE1E1811;
    private static final int PANEL_INNER = 0xF0E7D3AE;
    private static final int TEXT_DARK = 0xFF21170D;
    private static final int TEXT_GOLD = 0xFF8A5A10;
    private static final String[] SUPPLY_FLOWS = {"melee", "stabbing", "shooting", "firearm", "arcane"};

    private final String instructorId;
    private final PlayerClass instructorClass;
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;

    public ClassInstructorOptionsScreen(String instructorClassId) {
        super(Component.translatable("screen.yichederrpg.class_instructor_options.title"));
        this.instructorId = instructorClassId == null || instructorClassId.isBlank()
                ? ClassQuestManager.SKILL_INSTRUCTOR_NPC_TYPE
                : instructorClassId;
        this.instructorClass = PlayerClass.fromId(this.instructorId).baseClass();
    }

    @Override
    protected void init() {
        rebuildWidgets();
    }

    @Override
    protected void rebuildWidgets() {
        this.clearWidgets();
        computeLayout();
        int buttonW = 132;
        int buttonH = 22;
        int buttonX = panelX + panelW / 2 - buttonW / 2;
        int y = panelY + 58;
        this.addRenderableWidget(Button.builder(Component.translatable("life_growth.yichederrpg.title"),
                        button -> com.yichede.yichederrpg.client.RpgClientBridge.setScreen(new LifeProgressionScreen(this)))
                .bounds(buttonX, y, buttonW, buttonH)
                .build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.class_instructor_options.shop"),
                        button -> select(SelectClassInstructorActionPacket.ACTION_SHOP))
                .bounds(buttonX, y + 30, buttonW, buttonH)
                .build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.class_instructor_options.guide"),
                        button -> select(SelectClassInstructorActionPacket.ACTION_GUIDE))
                .bounds(buttonX, y + 60, buttonW, buttonH)
                .build());
        int flowButtonW = 118;
        int flowGap = 8;
        int flowStartX = panelX + panelW / 2 - flowButtonW - flowGap / 2;
        int flowY = y + 104;
        for (int i = 0; i < SUPPLY_FLOWS.length; i++) {
            String flow = SUPPLY_FLOWS[i];
            int x = flowStartX + (i % 2) * (flowButtonW + flowGap);
            int buttonY = flowY + (i / 2) * 26;
            Button supplyButton = Button.builder(
                            Component.translatable("screen.yichederrpg.class_instructor_options.supply." + flow),
                            button -> select(SelectClassInstructorActionPacket.ACTION_SUPPLY_PREFIX + flow))
                    .bounds(x, buttonY, flowButtonW, buttonH)
                    .build();
            supplyButton.active = canClaimSupply();
            this.addRenderableWidget(supplyButton);
        }
        this.addRenderableWidget(Button.builder(Component.translatable("gui.yichederrpg.close"), button -> onClose())
                .bounds(buttonX, y + 186, buttonW, buttonH)
                .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderTransparentBackground(graphics);
        drawPanel(graphics, panelX, panelY, panelW, panelH);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, panelY + 16, TEXT_DARK);
        graphics.drawCenteredString(this.font,
                Component.translatable("screen.yichederrpg.class_instructor_options.subtitle",
                        instructorDisplayName()),
                this.width / 2, panelY + 34, TEXT_GOLD);
        graphics.drawCenteredString(this.font, supplyStatus(), this.width / 2, panelY + 146, TEXT_GOLD);
        renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }

    private void computeLayout() {
        panelW = Math.max(260, Math.min(340, this.width - 32));
        panelH = 296;
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
    }

    private void select(String action) {
        RpgNetworkBridge.sendToServer(new SelectClassInstructorActionPacket(instructorId, action));
        onClose();
    }

    private Component instructorDisplayName() {
        if (ClassQuestManager.SKILL_INSTRUCTOR_NPC_TYPE.equals(instructorId)) {
            return Component.translatable("npc.yichederrpg.skill_instructor");
        }
        return instructorClass.displayName();
    }

    private boolean canClaimSupply() {
        int tier = ClassQuestClientData.getAdvancementTier();
        return tier > 0 && tier <= 3 && !ClassQuestClientData.hasClaimedStarterSupply(tier);
    }

    private Component supplyStatus() {
        int tier = ClassQuestClientData.getAdvancementTier();
        if (tier <= 0) {
            return Component.translatable("screen.yichederrpg.class_instructor_options.supply_status.locked");
        }
        String claimedFlow = ClassQuestClientData.getStarterSupplyFlow(tier);
        if (!claimedFlow.isBlank()) {
            return Component.translatable(
                    "screen.yichederrpg.class_instructor_options.supply_status.claimed",
                    Component.translatable("equipment_flow.yichederrpg." + claimedFlow)
            );
        }
        return Component.translatable("screen.yichederrpg.class_instructor_options.supply_status.available");
    }

    private void drawPanel(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, PANEL);
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, PANEL_INNER);
        graphics.fill(x + 2, y + 2, x + w - 2, y + 4, 0x80FFFFFF);
        graphics.fill(x + 2, y + h - 4, x + w - 2, y + h - 2, 0x55000000);
    }

    protected void renderWidgets(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }
}
