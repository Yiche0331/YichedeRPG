package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.api.skill.SkillType;
import com.yichede.yichederrpg.network.packet.ForgetLearnedSkillPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.skill.client.SkillClientData;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import com.yichede.yichederrpg.client.gui.RpgScreenBridge;
import net.minecraft.network.chat.Component;

public class SkillForgetSelectionScreen extends RpgScreenBridge {
    private static final int PANEL = 0xEE171B22;
    private static final int PANEL_INNER = 0xF0E7D6B5;
    private static final int TEXT_DARK = 0xFF21170D;
    private static final int TEXT_MUTED = 0xFF5F5142;
    private static final int TEXT_WARN = 0xFF9B2B20;

    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int listX;
    private int listY;
    private int listW;
    private int visibleRows;
    private int scrollOffset;
    private int maxScroll;

    public SkillForgetSelectionScreen() {
        super(Component.translatable("screen.yichederrpg.skill_forget_select.title"));
    }

    @Override
    protected void init() {
        rebuildWidgets();
    }

    @Override
    protected void rebuildWidgets() {
        this.clearWidgets();
        computeLayout();
        rebuildListButtons();
        this.addRenderableWidget(Button.builder(Component.translatable("gui.yichederrpg.close"), b -> this.onClose())
                .bounds(panelX + panelW / 2 - 45, panelY + panelH - 30, 90, 20)
                .build());
    }

    private void computeLayout() {
        panelW = Math.max(340, Math.min(540, this.width - 32));
        panelH = Math.max(240, Math.min(390, this.height - 32));
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
        listX = panelX + 20;
        listY = panelY + 58;
        listW = panelW - 40;
        visibleRows = Math.max(4, (panelH - 112) / 30);
        maxScroll = Math.max(0, entries().size() - visibleRows);
        scrollOffset = clamp(scrollOffset, 0, maxScroll);
    }

    private void rebuildListButtons() {
        List<Entry> entries = entries();
        int end = Math.min(entries.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < end; i++) {
            Entry entry = entries.get(i);
            int y = listY + (i - scrollOffset) * 30;
            this.addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.skill_forget_select.forget"), b -> forget(entry))
                    .bounds(listX + listW - 78, y + 5, 68, 18)
                    .build());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderTransparentBackground(graphics);
        computeLayout();
        drawPanel(graphics, panelX, panelY, panelW, panelH);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, panelY + 12, TEXT_DARK);
        graphics.drawCenteredString(this.font, Component.translatable("screen.yichederrpg.skill_forget_select.warning"),
                this.width / 2, panelY + 30, TEXT_WARN);

        List<Entry> entries = entries();
        if (entries.isEmpty()) {
            graphics.drawCenteredString(this.font, Component.translatable("screen.yichederrpg.skill_forget_select.empty"),
                    this.width / 2, listY + 38, TEXT_MUTED);
        }

        int end = Math.min(entries.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < end; i++) {
            Entry entry = entries.get(i);
            int row = i - scrollOffset;
            int y = listY + row * 30;
            graphics.fill(listX, y, listX + listW, y + 26, row % 2 == 0 ? 0x33FFFFFF : 0x22000000);
            graphics.drawString(this.font, entry.name(), listX + 8, y + 5, TEXT_DARK, false);
            Component info = Component.translatable("screen.yichederrpg.skill_forget_select.info",
                    entry.level(), typeName(entry.type()));
            graphics.drawString(this.font, info, listX + 8, y + 16, TEXT_MUTED, false);
        }

        if (maxScroll > 0) {
            Component page = Component.translatable("screen.yichederrpg.skill_forget_select.page", scrollOffset + 1, maxScroll + 1);
            graphics.drawString(this.font, page, panelX + panelW - 20 - this.font.width(page), panelY + panelH - 44, TEXT_MUTED, false);
        }
        renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX >= listX && mouseX <= listX + listW && mouseY >= listY && mouseY <= listY + visibleRows * 30) {
            int next = clamp(scrollOffset - (int) Math.signum(scrollY), 0, maxScroll);
            if (next != scrollOffset) {
                scrollOffset = next;
                rebuildWidgets();
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void forget(Entry entry) {
        RpgNetworkBridge.sendToServer(new ForgetLearnedSkillPacket(entry.skillId()));
        this.onClose();
    }

    private List<Entry> entries() {
        List<Entry> entries = new ArrayList<>();
        for (var learned : SkillClientData.getLearnedSkills().entrySet()) {
            String skillId = learned.getKey();
            Skill skill = RPGSystemAPI.getSkillAPI().flatMap(api -> api.getSkill(skillId)).orElse(null);
            Component name = skill != null ? skill.getDisplayName() : skillName(skillId);
            SkillType type = skill != null ? skill.getType() : SkillType.PASSIVE;
            entries.add(new Entry(skillId, learned.getValue(), name, type));
        }
        entries.sort(Comparator.comparing(entry -> entry.name().getString()));
        return entries;
    }

    private Component skillName(String skillId) {
        int colon = skillId.indexOf(':');
        String path = colon >= 0 ? skillId.substring(colon + 1) : skillId;
        return Component.translatable("skill.yichederrpg." + path);
    }

    private Component typeName(SkillType type) {
        return type == SkillType.ACTIVE
                ? Component.translatable("screen.yichederrpg.skill_forget_select.type.active")
                : Component.translatable("screen.yichederrpg.skill_forget_select.type.passive");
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

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private record Entry(String skillId, int level, Component name, SkillType type) {
    }
}
