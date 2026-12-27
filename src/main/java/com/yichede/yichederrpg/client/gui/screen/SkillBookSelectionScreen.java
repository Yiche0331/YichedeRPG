package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.client.SkillCatalogRules;
import com.yichede.yichederrpg.client.SkillLearningTooltip;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.RpgScreenBridge;
import com.yichede.yichederrpg.network.packet.SelectSkillBookPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.registry.SkillBookVariants;
import com.yichede.yichederrpg.skill.SkillClassRequirementHelper;
import com.yichede.yichederrpg.skill.SkillLearningRules;
import com.yichede.yichederrpg.skill.client.SkillClientData;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Catalog selection acquires a book; it never bypasses the separate server learning/casting gates. */
public class SkillBookSelectionScreen extends RpgScreenBridge {
    private static final int ROW_HEIGHT = 42;
    private final List<Row> filtered = new ArrayList<>();
    private final List<Button> rowButtons = new ArrayList<>();
    private final java.util.Map<Button, String> rowSkillIds = new java.util.IdentityHashMap<>();
    private String query = "";
    private SkillCatalogRules.Type type = SkillCatalogRules.Type.ALL;
    private SkillCatalogRules.State state = SkillCatalogRules.State.ALL;
    private SkillCatalogRules.Cost cost = SkillCatalogRules.Cost.ALL;
    private EditBox search;
    private int panelX, panelY, panelW, panelH, listX, listY, listW, visibleRows, scrollOffset, maxScroll;
    private int refreshTicks;

    public SkillBookSelectionScreen() {
        super(Component.translatable("screen.yichederrpg.skill_book_select.title"));
    }
    @Override protected void init() { rebuildWidgets(); }

    @Override protected void rebuildWidgets() {
        clearWidgets(); rowButtons.clear(); rowSkillIds.clear();
        panelW = Math.min(620, Math.max(240, width - 20));
        panelH = Math.min(440, Math.max(180, height - 20));
        panelX = (width - panelW) / 2; panelY = (height - panelH) / 2;
        listX = panelX + 14; listY = panelY + 83; listW = panelW - 28;
        visibleRows = Math.max(1, (panelH - 124) / ROW_HEIGHT);
        search = new EditBox(font, listX, panelY + 29, listW, 20,
                Component.translatable("skill_catalog.yichederrpg.search"));
        search.setMaxLength(64);
        search.setHint(Component.translatable("skill_catalog.yichederrpg.search"));
        search.setValue(query);
        search.setResponder(value -> { query = value; scrollOffset = 0; refreshRows(); });
        addRenderableWidget(search);
        int filterWidth = (listW - 8) / 3;
        addRenderableWidget(Button.builder(filterLabel("type", type.name()), button -> {
            type = SkillCatalogRules.Type.values()[(type.ordinal() + 1) % SkillCatalogRules.Type.values().length];
            button.setMessage(filterLabel("type", type.name())); scrollOffset = 0; refreshRows();
        }).bounds(listX, panelY + 55, filterWidth, 20).build());
        addRenderableWidget(Button.builder(filterLabel("state", state.name()), button -> {
            state = SkillCatalogRules.State.values()[(state.ordinal() + 1) % SkillCatalogRules.State.values().length];
            button.setMessage(filterLabel("state", state.name())); scrollOffset = 0; refreshRows();
        }).bounds(listX + filterWidth + 4, panelY + 55, filterWidth, 20).build());
        addRenderableWidget(Button.builder(filterLabel("cost", cost.name()), button -> {
            cost = SkillCatalogRules.Cost.values()[(cost.ordinal() + 1) % SkillCatalogRules.Cost.values().length];
            button.setMessage(filterLabel("cost", cost.name())); scrollOffset = 0; refreshRows();
        }).bounds(listX + (filterWidth + 4) * 2, panelY + 55, listW - (filterWidth + 4) * 2, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.yichederrpg.close"), button -> onClose())
                .bounds(panelX + panelW - 94, panelY + panelH - 29, 80, 20).build());
        refreshRows();
    }
    private static Component filterLabel(String group, String value) {
        return Component.translatable("skill_catalog.yichederrpg." + group + "." + value.toLowerCase(Locale.ROOT));
    }
    private void refreshRows() {
        String focusedSkill = rowSkillIds.get(getFocused());
        for (Button button : rowButtons) removeWidget(button);
        rowButtons.clear(); rowSkillIds.clear(); filtered.clear();
        if (minecraft == null || minecraft.player == null) return;
        for (var entry : SkillBookVariants.all()) {
            Skill skill = RPGSystemAPI.getSkillAPI().flatMap(api -> api.getSkill(entry.skillId())).orElse(null);
            if (skill == null) continue;
            int level = Math.max(1, Math.min(skill.getMaxLevel(), SkillClientData.getLevel(entry.skillId())));
            int mana = Math.max(0, skill.getManaCost(level)), stamina = Math.max(0, skill.getStaminaCost(level));
            boolean learned = SkillClientData.getLevel(entry.skillId()) > 0;
            boolean learnable = SkillClassRequirementHelper.canLearn(minecraft.player, skill);
            String searchable = skill.getDisplayName().getString() + " " + skill.getStringId();
            if (SkillCatalogRules.matches(query, searchable, skill.getType(), learned, learnable, mana, stamina, type, state, cost))
                filtered.add(new Row(entry, skill, learned, learnable, level, mana, stamina));
        }
        filtered.sort(Comparator.comparingInt((Row row) -> SkillLearningRules.level(row.entry.skillId()))
                .thenComparing(row -> row.entry.skillId()));
        maxScroll = Math.max(0, filtered.size() - visibleRows);
        scrollOffset = Math.clamp(scrollOffset, 0, maxScroll);
        for (int index = scrollOffset; index < Math.min(filtered.size(), scrollOffset + visibleRows); index++) {
            Row row = filtered.get(index);
            Button button = Button.builder(Component.translatable("screen.yichederrpg.skill_book_select.choose"), ignored -> {
                RpgNetworkBridge.sendToServer(new SelectSkillBookPacket(row.entry.skillId()));
                onClose();
            }).bounds(listX + listW - 72, listY + (index - scrollOffset) * ROW_HEIGHT + 10, 66, 20).build();
            button.setTooltip(Tooltip.create(SkillLearningTooltip.description(row.skill).copy()
                    .append("\n").append(row.skill.getDescription(row.level))
                    .append("\n").append(Component.translatable("skill_catalog.yichederrpg.base_cost",
                            row.mana, row.stamina, String.format(Locale.ROOT, "%.1f", row.skill.getCooldown(row.level) / 20.0)))
                    .append("\n").append(Component.translatable("skill_learning.yichederrpg.acquire_only"))));
            rowButtons.add(addRenderableWidget(button));
            rowSkillIds.put(button, row.entry.skillId());
        }
        if (focusedSkill != null) {
            Button replacement = rowButtons.stream()
                    .filter(button -> focusedSkill.equals(rowSkillIds.get(button))).findFirst().orElse(null);
            setFocused(replacement == null ? search : replacement);
        }
    }
    @Override public void tick() {
        super.tick();
        if (++refreshTicks >= 20) { refreshTicks = 0; refreshRows(); }
    }
    @Override public boolean isPauseScreen() { return false; }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        renderTransparentBackground(graphics);
        graphics.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xF014222A);
        graphics.fill(panelX, panelY, panelX + panelW, panelY + 2, 0xFF63CBC1);
        graphics.drawCenteredString(font, title, width / 2, panelY + 10, 0xFFF2D89F);
        int textWidth = Math.max(1, listW - 84);
        for (int index = scrollOffset; index < Math.min(filtered.size(), scrollOffset + visibleRows); index++) {
            Row row = filtered.get(index);
            int y = listY + (index - scrollOffset) * ROW_HEIGHT;
            graphics.fill(listX, y, listX + listW, y + ROW_HEIGHT - 2, index % 2 == 0 ? 0xFF20373C : 0xFF1B2E34);
            String status = row.learned ? "learned" : row.learnable ? "learnable" : "locked";
            String heading = row.skill.getDisplayName().getString() + " · "
                    + Component.translatable("skill_catalog.yichederrpg.state." + status).getString();
            graphics.drawString(font, font.plainSubstrByWidth(heading, textWidth), listX + 5, y + 4, 0xFFF2D89F, false);
            graphics.drawString(font, font.plainSubstrByWidth(SkillClassRequirementHelper.requirementLabel(row.skill).getString(), textWidth),
                    listX + 5, y + 16, row.learnable ? 0xFF90E6DA : 0xFFFF9999, false);
            Component costText = Component.translatable("skill_catalog.yichederrpg.row_cost", row.level, row.mana, row.stamina);
            graphics.drawString(font, font.plainSubstrByWidth(costText.getString(), textWidth), listX + 5, y + 28, 0xFFB6C7CC, false);
        }
        if (filtered.isEmpty()) graphics.drawString(font, Component.translatable("skill_catalog.yichederrpg.empty"),
                listX + 6, listY + 8, 0xFFB6C7CC, false);
        Component count = Component.translatable("skill_catalog.yichederrpg.count", filtered.size(),
                filtered.isEmpty() ? 0 : scrollOffset + 1, Math.min(filtered.size(), scrollOffset + visibleRows));
        graphics.drawString(font, font.plainSubstrByWidth(count.getString(), Math.max(1, listW - 88)),
                listX, panelY + panelH - 22, 0xFFB6C7CC, false);
        renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }
    @Override public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX >= listX && mouseX <= listX + listW && mouseY >= listY && mouseY <= listY + visibleRows * ROW_HEIGHT) {
            int next = Math.clamp(scrollOffset - (int) Math.signum(scrollY), 0, maxScroll);
            if (next != scrollOffset) { scrollOffset = next; refreshRows(); }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
    private record Row(SkillBookVariants.SkillBookEntry entry, Skill skill, boolean learned, boolean learnable,
                       int level, int mana, int stamina) {}
}
