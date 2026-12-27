package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.api.skill.SkillRuneDefinition;
import com.yichede.yichederrpg.api.skill.SkillType;
import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.network.packet.EquipSkillRunePacket;
import com.yichede.yichederrpg.network.packet.ResetSkillTreePacket;
import com.yichede.yichederrpg.network.packet.UnlockSkillTreeNodePacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.skill.SkillClassRequirementHelper;
import com.yichede.yichederrpg.skill.SkillWeaponRequirementHelper;
import com.yichede.yichederrpg.skill.client.SkillClientData;
import com.yichede.yichederrpg.skill.rune.SkillRuneEffectText;
import com.yichede.yichederrpg.skill.rune.SkillRuneRegistry;
import com.yichede.yichederrpg.skilltree.SkillTreeNodeType;
import com.yichede.yichederrpg.skilltree.SkillTreeManager;
import com.yichede.yichederrpg.skilltree.SkillTreeRules;
import com.yichede.yichederrpg.skilltree.client.SkillTreeClientData;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import com.yichede.yichederrpg.client.gui.RpgScreenBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class SkillTreeScreen extends RpgScreenBridge {
    private static final int PANEL = 0xEE151922;
    private static final int PANEL_INNER = 0xEE222938;
    private static final int PANEL_LINE = 0xFF5D6A7D;
    private static final int LIST_ROW = 0x55313A4A;
    private static final int LIST_ROW_ALT = 0x33313A4A;
    private static final int SELECTED = 0xAA415A78;
    private static final int TEXT_MAIN = 0xFFE7EEF7;
    private static final int TEXT_MUTED = 0xFFB6C2D1;
    private static final int TEXT_GOLD = 0xFFFFD36A;
    private static final int TEXT_LOCKED = 0xFFFF8A78;
    private static final int ROW_HEIGHT = 26;
    private static final int NODE_ROW_HEIGHT = 58;
    private static final int NODE_CARD_HEIGHT = 50;
    private static final int NODE_BUTTON_WIDTH = 116;
    private static final int NODE_BUTTON_HEIGHT = 16;
    private static final int RUNE_SECTION_COLLAPSED_HEIGHT = 42;
    private static final int RUNE_SECTION_EXPANDED_HEIGHT = 78;
    private static final int RUNE_OPTION_ROW_HEIGHT = 18;

    private String selectedSkillId;
    private FilterMode filterMode = FilterMode.ALL;
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int listX;
    private int listY;
    private int listW;
    private int listH;
    private int detailX;
    private int detailY;
    private int detailW;
    private int detailH;
    private int visibleRows;
    private int scrollOffset;
    private int maxScroll;
    private int detailInfoScrollOffset;
    private int detailInfoMaxScroll;
    private int runePickerScrollOffset;
    private int runePickerMaxScroll;
    private String expandedRunePickerSkillId = "";

    public SkillTreeScreen() {
        this("");
    }

    public SkillTreeScreen(String selectedSkillId) {
        this(selectedSkillId, FilterMode.ALL.id());
    }

    public SkillTreeScreen(String selectedSkillId, String filterId) {
        super(Component.translatable("screen.yichederrpg.skill_tree.title"));
        this.selectedSkillId = selectedSkillId == null ? "" : selectedSkillId;
        this.filterMode = FilterMode.fromId(filterId);
    }

    public String selectedSkillId() {
        return selectedSkillId;
    }

    public String filterModeId() {
        return filterMode.id();
    }

    @Override
    protected void init() {
        rebuildWidgets();
    }

    @Override
    protected void rebuildWidgets() {
        this.clearWidgets();
        List<SkillEntry> entries = learnedSkillEntries();
        computeLayout(entries.size());
        ensureSelection(entries);
        rebuildFilterButtons();
        rebuildSkillButtons(entries);
        rebuildNodeButtons(entries);
        rebuildRuneButtons(entries);
        Button reset = Button.builder(Component.translatable(
                        "screen.yichederrpg.skill_tree.reset_cost",
                        SkillTreeManager.resetScrollCost()
                ),
                        b -> RpgNetworkBridge.sendToServer(new ResetSkillTreePacket()))
                .bounds(panelX + panelW - 92, panelY + 8, 78, 20)
                .build();
        reset.active = SkillTreeClientData.spentPoints() > 0;
        this.addRenderableWidget(reset);
        this.addRenderableWidget(Button.builder(Component.translatable("gui.yichederrpg.close"), b -> this.onClose())
                .bounds(panelX + panelW / 2 - 45, panelY + panelH - 28, 90, 20)
                .build());
    }

    private void computeLayout(int entryCount) {
        panelW = Math.max(360, Math.min(700, this.width - 24));
        panelH = Math.max(260, Math.min(440, this.height - 24));
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
        listW = Math.max(138, Math.min(190, panelW / 3));
        listX = panelX + 14;
        listY = panelY + 96;
        listH = panelH - 144;
        detailX = listX + listW + 14;
        detailY = listY;
        detailW = panelX + panelW - 14 - detailX;
        detailH = listH;
        visibleRows = Math.max(4, listH / ROW_HEIGHT);
        maxScroll = Math.max(0, entryCount - visibleRows);
        scrollOffset = clamp(scrollOffset, 0, maxScroll);
    }

    private void ensureSelection(List<SkillEntry> entries) {
        if (entries.isEmpty()) {
            selectedSkillId = "";
            scrollOffset = 0;
            return;
        }
        boolean found = entries.stream().anyMatch(entry -> entry.skillId().equals(selectedSkillId));
        if (!found) {
            selectedSkillId = entries.getFirst().skillId();
            scrollOffset = 0;
            resetDetailScroll();
            return;
        }
    }

    private void rebuildFilterButtons() {
        int x = listX;
        int y = panelY + 56;
        int gap = 4;
        int buttonW = Math.max(62, (panelW - 28 - gap * (FilterMode.values().length - 1)) / FilterMode.values().length);
        for (FilterMode mode : FilterMode.values()) {
            Button button = Button.builder(Component.translatable(mode.translationKey()), b -> {
                        filterMode = mode;
                        scrollOffset = 0;
                        rebuildWidgets();
                    })
                    .bounds(x, y, buttonW, 18)
                    .build();
            button.active = mode != filterMode;
            this.addRenderableWidget(button);
            x += buttonW + gap;
        }
    }

    private void rebuildSkillButtons(List<SkillEntry> entries) {
        int end = Math.min(entries.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < end; i++) {
            SkillEntry entry = entries.get(i);
            int y = listY + (i - scrollOffset) * ROW_HEIGHT + 2;
            Button button = Button.builder(trimmed(entry.listLabel(), listW - 18), b -> {
                        selectedSkillId = entry.skillId();
                        resetDetailScroll();
                        rebuildWidgets();
                    })
                    .bounds(listX + 4, y, listW - 8, 20)
                    .build();
            button.active = !entry.skillId().equals(selectedSkillId);
            this.addRenderableWidget(button);
        }
    }

    private void resetDetailScroll() {
        detailInfoScrollOffset = 0;
        detailInfoMaxScroll = 0;
        runePickerScrollOffset = 0;
        runePickerMaxScroll = 0;
        expandedRunePickerSkillId = "";
    }

    private void rebuildNodeButtons(List<SkillEntry> entries) {
        Optional<SkillEntry> selected = selectedSkill(entries);
        if (selected.isEmpty()) {
            return;
        }
        Skill skill = RPGSystemAPI.getSkillAPI()
                .flatMap(api -> api.getSkill(selected.get().skillId()))
                .orElse(null);
        int nodeY = nodeStartY(selected.get(), skill);
        int buttonW = Math.max(82, Math.min(NODE_BUTTON_WIDTH, detailW - 40));
        for (SkillTreeNodeType type : SkillTreeNodeType.values()) {
            String nodeId = SkillTreeRules.nodeId(selectedSkillId, type);
            int rank = SkillTreeClientData.rank(nodeId);
            int y = nodeY + type.ordinal() * NODE_ROW_HEIGHT + 30;
            Button button = Button.builder(Component.translatable(
                            "screen.yichederrpg.skill_tree.rank_short",
                            rank,
                            type.maxRank()
                    ), b -> RpgNetworkBridge.sendToServer(new UnlockSkillTreeNodePacket(nodeId)))
                    .bounds(detailX + 20, y, buttonW, NODE_BUTTON_HEIGHT)
                    .build();
            button.active = canUnlock(skill, type, rank);
            this.addRenderableWidget(button);
        }
    }

    private void rebuildRuneButtons(List<SkillEntry> entries) {
        Optional<SkillEntry> selected = selectedSkill(entries);
        if (selected.isEmpty() || !hasRuneActions(selected.get().skillId())) {
            runePickerMaxScroll = 0;
            runePickerScrollOffset = 0;
            return;
        }

        String skillId = selected.get().skillId();
        int sectionY = runeSectionY();
        int buttonX = detailX + 20;
        int buttonW = Math.max(110, detailW - 40);
        if (!isRunePickerOpen(skillId)) {
            this.addRenderableWidget(Button.builder(Component.literal("\u9078\u64c7\u7b26\u6587"), b -> toggleRunePicker(skillId))
                    .bounds(buttonX, sectionY + 21, 82, 16)
                    .build());
            return;
        }

        List<RuneOption> options = runeOptions(skillId);
        int visible = runePickerVisibleRows();
        runePickerMaxScroll = Math.max(0, options.size() - visible);
        runePickerScrollOffset = clamp(runePickerScrollOffset, 0, runePickerMaxScroll);
        int end = Math.min(options.size(), runePickerScrollOffset + visible);
        for (int i = runePickerScrollOffset; i < end; i++) {
            RuneOption option = options.get(i);
            int y = sectionY + 20 + (i - runePickerScrollOffset) * RUNE_OPTION_ROW_HEIGHT;
            this.addRenderableWidget(Button.builder(trimmed(runeOptionLabel(skillId, option), buttonW - 8),
                            b -> selectRune(skillId, option.runeId()))
                    .bounds(buttonX, y, buttonW, 16)
                    .build());
        }
    }

    private boolean canUnlock(Skill skill, SkillTreeNodeType type, int rank) {
        return SkillTreeClientData.totalPoints() > 0
                && SkillTreeClientData.availablePoints() > 0
                && SkillTreeRules.isNodeAvailable(skill, type)
                && rank < type.maxRank()
                && SkillClientData.hasLearned(selectedSkillId);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderTransparentBackground(graphics);
        List<SkillEntry> entries = learnedSkillEntries();
        computeLayout(entries.size());
        drawPanel(graphics, panelX, panelY, panelW, panelH);

        graphics.drawCenteredString(this.font, this.title, this.width / 2, panelY + 13, TEXT_MAIN);
        Component points = Component.translatable(
                "screen.yichederrpg.skill_tree.points",
                SkillTreeClientData.availablePoints(),
                SkillTreeClientData.totalPoints()
        );
        graphics.drawString(this.font, points, panelX + 16, panelY + 34, TEXT_GOLD, false);
        Component spent = Component.translatable(
                "screen.yichederrpg.skill_tree.spent",
                SkillTreeClientData.spentPoints()
        );
        graphics.drawString(this.font, spent, panelX + 16 + this.font.width(points) + 14, panelY + 34, TEXT_MUTED, false);
        Component progressLine = Component.translatable(
                "screen.yichederrpg.skill_tree.progress",
                currentProgressName(),
                SkillTreeClientData.classLevel()
        );
        graphics.drawString(this.font, progressLine, panelX + panelW - 16 - this.font.width(progressLine), panelY + 34, TEXT_MUTED, false);

        renderSkillList(graphics, entries);
        renderDetail(graphics, entries);
        renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }

    private void renderSkillList(GuiGraphics graphics, List<SkillEntry> entries) {
        graphics.fill(listX, listY - 18, listX + listW, listY + listH, 0x66313A4A);
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.skill_tree.learned_skills"),
                listX + 6, listY - 14, TEXT_GOLD, false);
        if (entries.isEmpty()) {
            drawWrapped(graphics, Component.translatable(SkillClientData.getLearnedSkills().isEmpty()
                            ? "screen.yichederrpg.skill_tree.no_skills"
                            : "screen.yichederrpg.skill_tree.empty_filter"),
                    listX + 8, listY + 8, listW - 16, TEXT_MUTED);
            return;
        }

        int end = Math.min(entries.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < end; i++) {
            SkillEntry entry = entries.get(i);
            int row = i - scrollOffset;
            int y = listY + row * ROW_HEIGHT;
            boolean selected = entry.skillId().equals(selectedSkillId);
            graphics.fill(listX + 2, y, listX + listW - 2, y + ROW_HEIGHT - 2,
                    selected ? SELECTED : (row % 2 == 0 ? LIST_ROW : LIST_ROW_ALT));
        }
        drawScrollbar(graphics, listX + listW - 4, listY, listH, scrollOffset, maxScroll);
    }

    private void renderDetail(GuiGraphics graphics, List<SkillEntry> entries) {
        graphics.fill(detailX, detailY - 18, detailX + detailW, detailY + detailH, 0x66313A4A);
        Optional<SkillEntry> selected = selectedSkill(entries);
        if (SkillTreeClientData.totalPoints() <= 0) {
            drawWrapped(graphics, Component.translatable("screen.yichederrpg.skill_tree.locked"),
                    detailX + 12, detailY - 11, detailW - 24, TEXT_LOCKED);
        }
        if (selected.isEmpty()) {
            drawWrapped(graphics, Component.translatable("screen.yichederrpg.skill_tree.select_skill"),
                    detailX + 12, detailY + 14, detailW - 24, TEXT_MUTED);
            return;
        }

        SkillEntry entry = selected.get();
        Skill skill = RPGSystemAPI.getSkillAPI()
                .flatMap(api -> api.getSkill(entry.skillId()))
                .orElse(null);
        renderSkillInfo(graphics, entry, skill);
        renderRuneSection(graphics, entry);

        int nodeY = nodeStartY(entry, skill);
        for (SkillTreeNodeType type : SkillTreeNodeType.values()) {
            int rowY = nodeY + type.ordinal() * NODE_ROW_HEIGHT;
            String nodeId = SkillTreeRules.nodeId(entry.skillId(), type);
            int rank = SkillTreeClientData.rank(nodeId);
            boolean nodeAvailable = SkillTreeRules.isNodeAvailable(skill, type);
            graphics.fill(detailX + 12, rowY, detailX + detailW - 12, rowY + NODE_CARD_HEIGHT,
                    nodeAvailable ? 0x553C4658 : 0x44283238);
            graphics.drawString(this.font, nodeName(skill, type),
                    detailX + 20, rowY + 6, nodeAvailable ? TEXT_GOLD : TEXT_MUTED, false);
            Component maxed = !nodeAvailable
                    ? Component.translatable("screen.yichederrpg.skill_tree.unavailable")
                    : rank >= type.maxRank()
                    ? Component.translatable("screen.yichederrpg.skill_tree.maxed")
                    : SkillTreeClientData.availablePoints() <= 0
                    ? Component.translatable("screen.yichederrpg.skill_tree.no_points_short")
                    : Component.translatable("screen.yichederrpg.skill_tree.next", effectPercent(skill, type, rank + 1));
            int statusX = detailX + detailW - 20 - this.font.width(maxed);
            graphics.drawString(this.font, trimmed(nodeAvailable ? effectLine(skill, type, rank) : unavailableLine(type),
                            Math.max(32, statusX - detailX - 28)),
                    detailX + 20, rowY + 18, nodeAvailable ? TEXT_MUTED : TEXT_LOCKED, false);
            graphics.drawString(this.font, maxed, detailX + detailW - 20 - this.font.width(maxed),
                    rowY + 18, rank >= type.maxRank() && nodeAvailable ? TEXT_GOLD : TEXT_MUTED, false);
        }
    }

    private void renderSkillInfo(GuiGraphics graphics, SkillEntry entry, Skill skill) {
        int infoTop = detailInfoTop();
        int infoBottom = detailInfoBottom();
        int infoHeight = Math.max(1, infoBottom - infoTop);
        List<DetailLine> lines = skillInfoLines(entry, skill, detailW - 28);
        int contentHeight = Math.max(10, lines.size() * 10);
        detailInfoMaxScroll = Math.max(0, contentHeight - infoHeight);
        detailInfoScrollOffset = clamp(detailInfoScrollOffset, 0, detailInfoMaxScroll);

        graphics.enableScissor(detailX + 8, infoTop, detailX + detailW - 8, infoBottom);
        int y = infoTop - detailInfoScrollOffset;
        for (DetailLine line : lines) {
            if (y + 10 >= infoTop && y <= infoBottom) {
                graphics.drawString(this.font, line.text(), detailX + 12, y, line.color(), false);
            }
            y += 10;
        }
        graphics.disableScissor();
        drawPixelScrollbar(graphics, detailX + detailW - 11, infoTop, infoHeight, detailInfoScrollOffset, detailInfoMaxScroll);
    }

    private List<DetailLine> skillInfoLines(SkillEntry entry, Skill skill, int width) {
        List<DetailLine> lines = new ArrayList<>();
        addWrappedLines(lines, entry.displayName(), width, TEXT_MAIN);
        addWrappedLines(lines, Component.translatable("screen.yichederrpg.skill_tree.learned_level", entry.level()), width, TEXT_MUTED);
        addWrappedLines(lines, skillRequirementLine(skill), width, TEXT_GOLD);
        addWrappedLines(lines, skillTreeFocusLine(skill), width, TEXT_MUTED);
        addWrappedLines(lines, entry.description(), width, TEXT_MUTED);
        return lines;
    }

    private void addWrappedLines(List<DetailLine> lines, Component component, int width, int color) {
        if (component == null || component.getString().isBlank()) {
            return;
        }
        for (FormattedCharSequence line : this.font.split(component, width)) {
            lines.add(new DetailLine(line, color));
        }
    }

    private void renderRuneSection(GuiGraphics graphics, SkillEntry entry) {
        String skillId = entry.skillId();
        int y = runeSectionY();
        int h = runeSectionHeight();
        graphics.fill(detailX + 12, y, detailX + detailW - 12, y + h, 0x55313A4A);
        graphics.drawString(this.font, Component.literal("\u6280\u80fd\u7b26\u6587"), detailX + 20, y + 5, TEXT_GOLD, false);

        List<SkillRuneDefinition> all = SkillRuneRegistry.forSkill(skillId);
        List<SkillRuneDefinition> unlocked = unlockedRuneDefinitions(skillId);
        if (all.isEmpty()) {
            graphics.drawString(this.font, Component.literal("\u6b64\u6280\u80fd\u5c1a\u672a\u8a2d\u5b9a\u7b26\u6587"),
                    detailX + 20, y + 23, TEXT_MUTED, false);
            return;
        }

        String equippedId = SkillClientData.getEquippedRune(skillId);
        SkillRuneDefinition equipped = equippedId.isBlank() ? null : SkillRuneRegistry.get(equippedId).orElse(null);
        String current = equipped == null
                ? "\u76ee\u524d\uff1a\u672a\u88dd\u5099"
                : "\u76ee\u524d\uff1a" + equipped.displayName().getString() + " Lv."
                + equipped.clampLevel(SkillClientData.getRuneLevel(equipped.stringId()));
        int currentX = detailX + 108;
        int available = unlocked.size();
        graphics.drawString(this.font, Component.literal(current + "  " + available + " / " + all.size()),
                currentX, y + 7, TEXT_MUTED, false);

        if (isRunePickerOpen(skillId)) {
            drawPixelScrollbar(graphics, detailX + detailW - 18, y + 20, h - 24,
                    runePickerScrollOffset, runePickerMaxScroll);
        } else if (available <= 0 && equipped == null) {
            graphics.drawString(this.font, Component.literal("\u5c1a\u672a\u89e3\u9396\u53ef\u88dd\u5099\u7b26\u6587"),
                    detailX + 20, y + 24, TEXT_LOCKED, false);
        } else if (equipped != null) {
            int level = equipped.clampLevel(SkillClientData.getRuneLevel(equipped.stringId()));
            graphics.drawString(this.font, trimmed(SkillRuneEffectText.currentLine(equipped, level), detailW - 128),
                    detailX + 108, y + 24, TEXT_GOLD, false);
        } else {
            graphics.drawString(this.font, Component.literal("\u5c1a\u672a\u88dd\u5099\uff0c\u9ede\u9078\u5de6\u5074\u6309\u9215\u9078\u64c7"),
                    detailX + 108, y + 24, TEXT_MUTED, false);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX >= detailX && mouseX <= detailX + detailW
                && mouseY >= detailInfoTop() && mouseY <= detailInfoBottom()
                && detailInfoMaxScroll > 0) {
            int next = clamp(detailInfoScrollOffset - (int) Math.round(scrollY * 12.0D), 0, detailInfoMaxScroll);
            if (next != detailInfoScrollOffset) {
                detailInfoScrollOffset = next;
            }
            return true;
        }
        if (isRunePickerOpen(selectedSkillId)
                && mouseX >= detailX + 12 && mouseX <= detailX + detailW - 12
                && mouseY >= runeSectionY() && mouseY <= runeSectionY() + runeSectionHeight()
                && runePickerMaxScroll > 0) {
            int next = clamp(runePickerScrollOffset - (int) Math.signum(scrollY), 0, runePickerMaxScroll);
            if (next != runePickerScrollOffset) {
                runePickerScrollOffset = next;
                rebuildWidgets();
            }
            return true;
        }
        if (mouseX >= listX && mouseX <= listX + listW && mouseY >= listY && mouseY <= listY + listH) {
            int next = clamp(scrollOffset - (int) Math.signum(scrollY), 0, maxScroll);
            if (next != scrollOffset) {
                scrollOffset = next;
                rebuildWidgets();
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private List<SkillEntry> learnedSkillEntries() {
        Optional<com.yichede.yichederrpg.api.skill.ISkillAPI> api = RPGSystemAPI.getSkillAPI();
        List<SkillEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Integer> learned : SkillClientData.getLearnedSkills().entrySet()) {
            String skillId = learned.getKey();
            Skill skill = api.flatMap(value -> value.getSkill(skillId)).orElse(null);
            SkillType type = skill == null ? SkillType.ACTIVE : skill.getType();
            int invested = investedPoints(skillId);
            boolean upgradeReady = hasAvailableUpgrade(skillId, skill);
            if (!filterMode.matches(type, upgradeReady)) {
                continue;
            }
            Component displayName = skill == null ? skillName(skillId) : skill.getDisplayName();
            Component description = skill == null
                    ? Component.empty()
                    : skill.getDescription(Math.max(1, learned.getValue()));
            entries.add(new SkillEntry(skillId, Math.max(1, learned.getValue()), type, invested, upgradeReady,
                    displayName, description));
        }
        entries.sort(Comparator
                .comparing((SkillEntry entry) -> entry.type() == SkillType.ACTIVE ? 0 : 1)
                .thenComparing(entry -> entry.displayName().getString()));
        return entries;
    }

    private int investedPoints(String skillId) {
        int total = 0;
        for (SkillTreeNodeType type : SkillTreeNodeType.values()) {
            total += SkillTreeClientData.rank(SkillTreeRules.nodeId(skillId, type));
        }
        return total;
    }

    private boolean hasAvailableUpgrade(String skillId, Skill skill) {
        if (SkillTreeClientData.totalPoints() <= 0 || SkillTreeClientData.availablePoints() <= 0) {
            return false;
        }
        for (SkillTreeNodeType type : SkillTreeNodeType.values()) {
            if (SkillTreeRules.isNodeAvailable(skill, type)
                    && SkillTreeClientData.rank(SkillTreeRules.nodeId(skillId, type)) < type.maxRank()) {
                return true;
            }
        }
        return false;
    }

    private Optional<SkillEntry> selectedSkill(List<SkillEntry> entries) {
        return entries.stream()
                .filter(entry -> entry.skillId().equals(selectedSkillId))
                .findFirst();
    }

    private boolean hasRuneActions(String skillId) {
        return skillId != null && !skillId.isBlank()
                && (!unlockedRuneDefinitions(skillId).isEmpty()
                || !SkillClientData.getEquippedRune(skillId).isBlank());
    }

    private boolean isRunePickerOpen(String skillId) {
        return skillId != null && skillId.equals(expandedRunePickerSkillId) && hasRuneActions(skillId);
    }

    private void toggleRunePicker(String skillId) {
        if (!hasRuneActions(skillId)) {
            return;
        }
        expandedRunePickerSkillId = skillId.equals(expandedRunePickerSkillId) ? "" : skillId;
        runePickerScrollOffset = 0;
        rebuildWidgets();
    }

    private void selectRune(String skillId, String runeId) {
        if (skillId == null || skillId.isBlank()) {
            return;
        }
        RpgNetworkBridge.sendToServer(new EquipSkillRunePacket(skillId, runeId == null ? "" : runeId));
        expandedRunePickerSkillId = "";
        runePickerScrollOffset = 0;
        rebuildWidgets();
    }

    private List<SkillRuneDefinition> unlockedRuneDefinitions(String skillId) {
        List<SkillRuneDefinition> result = new ArrayList<>();
        for (SkillRuneDefinition definition : SkillRuneRegistry.forSkill(skillId)) {
            if (SkillClientData.hasUnlockedRune(definition.stringId())) {
                result.add(definition);
            }
        }
        return result;
    }

    private List<RuneOption> runeOptions(String skillId) {
        List<RuneOption> options = new ArrayList<>();
        options.add(new RuneOption("", Component.literal("\u672a\u88dd\u5099")));
        for (SkillRuneDefinition definition : unlockedRuneDefinitions(skillId)) {
            int level = definition.clampLevel(SkillClientData.getRuneLevel(definition.stringId()));
            options.add(new RuneOption(definition.stringId(),
                    Component.literal(definition.displayName().getString() + " | " + SkillRuneEffectText.compact(definition, level))));
        }
        return options;
    }

    private Component runeOptionLabel(String skillId, RuneOption option) {
        boolean equipped = option.runeId().equals(SkillClientData.getEquippedRune(skillId));
        if (option.runeId().isBlank() && SkillClientData.getEquippedRune(skillId).isBlank()) {
            equipped = true;
        }
        return Component.literal((equipped ? "\u2713 " : "") + option.label().getString());
    }

    private int runePickerVisibleRows() {
        return Math.max(1, (runeSectionHeight() - 22) / RUNE_OPTION_ROW_HEIGHT);
    }

    private int detailInfoTop() {
        return detailY + 8;
    }

    private int detailInfoBottom() {
        return Math.max(detailInfoTop() + 20, runeSectionY() - 6);
    }

    private int runeSectionY() {
        return Math.max(detailY + 52, nodeStartY(null, null) - runeSectionHeight() - 6);
    }

    private int runeSectionHeight() {
        return isRunePickerOpen(selectedSkillId) ? RUNE_SECTION_EXPANDED_HEIGHT : RUNE_SECTION_COLLAPSED_HEIGHT;
    }

    private Component skillName(String skillId) {
        int colon = skillId.indexOf(':');
        String path = colon >= 0 ? skillId.substring(colon + 1) : skillId;
        return Component.translatable("skill.yichederrpg." + path);
    }

    private Component currentProgressName() {
        return PlayerClass.fromId(SkillTreeClientData.advancementStageId()).displayName();
    }

    private int nodeStartY(SkillEntry entry, Skill skill) {
        int nodesHeight = SkillTreeNodeType.values().length * NODE_ROW_HEIGHT;
        int maxY = detailY + detailH - nodesHeight - 6;
        return Math.max(detailY + 98, maxY);
    }

    private Component nodeName(Skill skill, SkillTreeNodeType type) {
        if (SkillTreeRules.usesFallbackEffect(skill, type)) {
            return Component.translatable("screen.yichederrpg.skill_tree.node.fallback." + type.id());
        }
        return Component.translatable(type.translationKey());
    }

    private Component effectLine(Skill skill, SkillTreeNodeType type, int rank) {
        if (SkillTreeRules.usesFallbackEffect(skill, type)) {
            return Component.translatable("screen.yichederrpg.skill_tree.effect.fallback", effectPercent(skill, type, rank));
        }
        return Component.translatable("screen.yichederrpg.skill_tree.effect." + type.id(), effectPercent(skill, type, rank));
    }

    private Component unavailableLine(SkillTreeNodeType type) {
        return Component.translatable("screen.yichederrpg.skill_tree.unavailable." + type.id());
    }

    private Component skillRequirementLine(Skill skill) {
        if (skill == null) {
            return Component.translatable("screen.yichederrpg.skill_tree.requirement_unknown");
        }
        return Component.translatable("screen.yichederrpg.skill_tree.requirement",
                SkillClassRequirementHelper.requirementLabel(skill),
                SkillWeaponRequirementHelper.requirementLabel(skill));
    }

    private Component skillTreeFocusLine(Skill skill) {
        if (skill == null) {
            return Component.empty();
        }
        return Component.translatable("screen.yichederrpg.skill_tree.focus",
                SkillWeaponRequirementHelper.requirementLabel(skill),
                Component.translatable(skill.getType() == com.yichede.yichederrpg.api.skill.SkillType.ACTIVE
                        ? "screen.yichederrpg.skill_tree.type.active"
                        : "screen.yichederrpg.skill_tree.type.passive"));
    }

    private int effectPercent(Skill skill, SkillTreeNodeType type, int rank) {
        double value;
        if (SkillTreeRules.usesFallbackEffect(skill, type)) {
            value = SkillTreeRules.FALLBACK_EFFECT_PER_RANK;
        } else {
            value = switch (type) {
                case POWER -> SkillTreeRules.POWER_PER_RANK;
                case COOLDOWN -> SkillTreeRules.COOLDOWN_REDUCTION_PER_RANK;
                case COST -> SkillTreeRules.COST_REDUCTION_PER_RANK;
            };
        }
        return (int) Math.round(Math.max(0, rank) * value * 100.0D);
    }

    private Component trimmed(Component component, int width) {
        String text = component.getString();
        if (this.font.width(text) <= width) {
            return Component.literal(text);
        }
        String ellipsis = "...";
        return Component.literal(this.font.plainSubstrByWidth(text, Math.max(1, width - this.font.width(ellipsis))) + ellipsis);
    }

    private int drawWrapped(GuiGraphics graphics, Component component, int x, int y, int width, int color) {
        for (FormattedCharSequence line : this.font.split(component, width)) {
            graphics.drawString(this.font, line, x, y, color, false);
            y += 10;
        }
        return y;
    }

    private int wrappedHeight(Component component, int width) {
        return Math.max(10, this.font.split(component, width).size() * 10);
    }

    private void drawScrollbar(GuiGraphics graphics, int x, int y, int h, int offset, int max) {
        if (max <= 0) {
            return;
        }
        graphics.fill(x, y, x + 2, y + h, 0x66000000);
        int thumbH = Math.max(18, h * visibleRows / (visibleRows + max));
        int thumbY = y + (h - thumbH) * offset / max;
        graphics.fill(x, thumbY, x + 2, thumbY + thumbH, TEXT_GOLD);
    }

    private void drawPixelScrollbar(GuiGraphics graphics, int x, int y, int h, int offset, int max) {
        if (max <= 0 || h <= 0) {
            return;
        }
        graphics.fill(x, y, x + 2, y + h, 0x66000000);
        int thumbH = Math.max(12, h * h / (h + max));
        int thumbY = y + (h - thumbH) * offset / max;
        graphics.fill(x, thumbY, x + 2, thumbY + thumbH, TEXT_GOLD);
    }

    private void drawPanel(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, PANEL);
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, PANEL_INNER);
        graphics.fill(x + 2, y + 2, x + w - 2, y + 4, 0x66FFFFFF);
        graphics.fill(x + 2, y + h - 4, x + w - 2, y + h - 2, 0x66000000);
        graphics.hLine(x + 12, x + w - 12, y + 77, PANEL_LINE);
        graphics.vLine(detailX - 8, listY - 18, listY + listH, PANEL_LINE);
    }

    protected void renderWidgets(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private enum FilterMode {
        ALL("all"),
        ACTIVE("active"),
        PASSIVE("passive"),
        UPGRADEABLE("upgradeable");

        private final String id;

        FilterMode(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public String translationKey() {
            return "screen.yichederrpg.skill_tree.filter." + id;
        }

        public boolean matches(SkillType skillType, boolean upgradeReady) {
            return switch (this) {
                case ALL -> true;
                case ACTIVE -> skillType == SkillType.ACTIVE;
                case PASSIVE -> skillType == SkillType.PASSIVE;
                case UPGRADEABLE -> upgradeReady;
            };
        }

        public static FilterMode fromId(String id) {
            for (FilterMode mode : values()) {
                if (mode.id.equals(id)) {
                    return mode;
                }
            }
            return ALL;
        }
    }

    private record SkillEntry(String skillId, int level, SkillType type, int investedPoints, boolean upgradeReady,
                              Component displayName, Component description) {
        private Component listLabel() {
            if (investedPoints <= 0) {
                return displayName;
            }
            return Component.translatable("screen.yichederrpg.skill_tree.skill_with_points", displayName, investedPoints);
        }
    }

    private record DetailLine(FormattedCharSequence text, int color) {
    }

    private record RuneOption(String runeId, Component label) {
    }
}
