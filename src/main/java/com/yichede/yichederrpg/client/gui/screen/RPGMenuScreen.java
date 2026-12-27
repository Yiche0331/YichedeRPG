package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.accessory.AccessoryEffectHelper;
import com.yichede.yichederrpg.api.quest.Quest;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.api.skill.SkillType;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.attribute.client.AttributeClientData;
import com.yichede.yichederrpg.client.SkillHotbarModeClient;
import com.yichede.yichederrpg.equipment.BowDrawSpeedHelper;
import com.yichede.yichederrpg.job.client.ClassProgressText;
import com.yichede.yichederrpg.network.packet.AllocatePointPacket;
import com.yichede.yichederrpg.network.packet.EquipSkillPacket;
import com.yichede.yichederrpg.network.packet.UpgradeSkillPacket;
import com.yichede.yichederrpg.network.packet.quest.TutorialQuestActionPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import com.yichede.yichederrpg.quest.client.QuestClientData;
import com.yichede.yichederrpg.quest.TutorialQuestManager;
import com.yichede.yichederrpg.skill.SkillClassRequirementHelper;
import com.yichede.yichederrpg.skill.SkillAvailabilityHelper;
import com.yichede.yichederrpg.skill.SkillContainer;
import com.yichede.yichederrpg.skill.SkillEssenceRules;
import com.yichede.yichederrpg.skill.SkillUpgradeRules;
import com.yichede.yichederrpg.skill.SkillWeaponRequirementHelper;
import com.yichede.yichederrpg.skill.client.SkillClientData;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import com.yichede.yichederrpg.client.gui.RpgScreenBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RPGMenuScreen extends RpgScreenBridge {

    private static final int PANEL = 0xEE1F1A16;
    private static final int PANEL_INNER = 0xF0E4D0AA;
    private static final int PANEL_LINE = 0xFF5A3B1E;
    private static final int TEXT_DARK = 0xFF21170D;
    private static final int TEXT_MUTED = 0xFF5F5142;
    private static final int TEXT_BLUE = 0xFF1E6F94;
    private static final int TEXT_GOLD = 0xFF8A5A10;
    private static final int TEXT_GREEN = 0xFF1E7A3A;
    private static final int TEXT_RED = 0xFF9C2E25;
    private static final int ROW_HEIGHT = 13;
    private static final int ACTIVE_SKILL_SLOT_COUNT = SkillContainer.ACTIVE_SKILL_SLOTS;
    private static final int PASSIVE_SKILL_SLOT_COUNT = 6;
    private static final int SKILL_SLOT_HEIGHT = 22;
    private static final int SKILL_SLOT_ROW_HEIGHT = 27;
    private static final int SKILL_ACTION_ROW_HEIGHT = 16;
    private static final int SKILL_FILTER_BUTTON_HEIGHT = 14;
    private static final int SKILL_FILTER_ROW_HEIGHT = 17;

    private Page currentPage = Page.ATTRIBUTES;
    private String selectedSkillId = "";
    private int attrScrollOffset = 0;
    private int attrMaxScroll = 0;
    private int skillScrollOffset = 0;
    private int skillMaxScroll = 0;
    private final EnumSet<SkillFilter> skillFilters = EnumSet.noneOf(SkillFilter.class);
    private int activeSkillSlotScrollOffset = 0;
    private int activeSkillSlotMaxScroll = 0;
    private int passiveSkillSlotScrollOffset = 0;
    private int passiveSkillSlotMaxScroll = 0;
    private int questScrollOffset = 0;
    private int questMaxScroll = 0;
    private Component skillEquipMessage = Component.empty();
    private int skillEquipMessageColor = TEXT_MUTED;
    private String skillWidgetSignature = "";

    private Button attrTab;
    private Button skillTab;
    private Button questTab;
    private final Map<String, Button> attrPlusButtons = new HashMap<>();

    public RPGMenuScreen() {
        super(Component.translatable("screen.yichederrpg.rpg_menu.title"));
    }

    @Override
    protected void init() {
        rebuildWidgets();
    }

    @Override
    public void tick() {
        super.tick();
        if (currentPage == Page.SKILLS) {
            rebuildSkillWidgetsIfChanged();
        }
    }

    @Override
    protected void rebuildWidgets() {
        this.clearWidgets();
        attrPlusButtons.clear();

        int tabGap = this.width < 360 ? 4 : 8;
        int tabW = Math.max(60, (responsivePanelWidth(660) - tabGap * 2) / 3);
        int startX = (this.width - (tabW * 3 + tabGap * 2)) / 2;
        int tabY = tabY();

        attrTab = this.addRenderableWidget(Button.builder(Component.translatable(Page.ATTRIBUTES.titleKey), b -> switchPage(Page.ATTRIBUTES))
                .bounds(startX, tabY, tabW, 20).build());
        skillTab = this.addRenderableWidget(Button.builder(Component.translatable(Page.SKILLS.titleKey), b -> switchPage(Page.SKILLS))
                .bounds(startX + tabW + tabGap, tabY, tabW, 20).build());
        questTab = this.addRenderableWidget(Button.builder(Component.translatable(Page.QUESTS.titleKey), b -> switchPage(Page.QUESTS))
                .bounds(startX + (tabW + tabGap) * 2, tabY, tabW, 20).build());

        updateTabButtons();

        if (currentPage == Page.ATTRIBUTES) {
            initAttributePage();
        } else if (currentPage == Page.SKILLS) {
            initSkillPage();
        }
    }

    private void initAttributePage() {
        int panelW = responsivePanelWidth(620);
        int panelX = panelX(panelW);
        int leftX = panelX + panelPadding(panelW);
        String[] attrs = {
                AttributeTypes.STRENGTH,
                AttributeTypes.AGILITY,
                AttributeTypes.VITALITY,
                AttributeTypes.INTELLIGENCE,
                AttributeTypes.LUCK
        };

        int panelY = panelY();
        this.addRenderableWidget(Button.builder(Component.translatable("life_growth.yichederrpg.title"), b -> {
            com.yichede.yichederrpg.client.RpgClientBridge.setScreen(new LifeProgressionScreen(this));
        }).bounds(panelX + panelW - 108, panelY + 14, 94, 18).build());
        int visibleTop = panelY + 12;
        int visibleBottom = panelY + responsivePanelHeight(430) - 28;
        int y = panelY + 103 - attrScrollOffset;
        int available = AttributeClientData.getAvailablePoints();
        int plusX = Math.min(leftX + 205, panelX + Math.max(240, panelW / 2) - 28);
        for (String attrId : attrs) {
            final String id = attrId;
            if (y + 10 >= visibleTop && y <= visibleBottom) {
                Button btn = this.addRenderableWidget(Button.builder(Component.literal("+"), b -> sendAllocate(id))
                        .bounds(plusX, y - 2, 18, 12).build());
                btn.active = available > 0;
                attrPlusButtons.put(id, btn);
            }
            y += ROW_HEIGHT;
        }
    }

    private void initSkillPage() {
        int panelW = responsivePanelWidth(660);
        int panelH = responsivePanelHeight(340);
        int panelX = panelX(panelW);
        int panelY = panelY();
        int pad = panelPadding(panelW);
        int leftX = panelX + pad;
        int rightX = panelX + panelW / 2 + 12;
        int colW = Math.max(80, panelW / 2 - pad - 22);

        addSkillFilterButtons(leftX, skillFilterBarTop(panelY), colW);

        int visibleTop = skillLearnedTop(panelY, colW);
        int visibleBottom = panelY + panelH - 28;
        SkillSlotLayout slotLayout = skillSlotLayout(panelY, panelH);
        int activeViewHeight = Math.max(1, slotLayout.activeBottom() - slotLayout.activeTop());
        int passiveViewHeight = Math.max(1, slotLayout.passiveBottom() - slotLayout.passiveTop());
        activeSkillSlotMaxScroll = Math.max(0, ACTIVE_SKILL_SLOT_COUNT * SKILL_SLOT_ROW_HEIGHT - activeViewHeight);
        passiveSkillSlotMaxScroll = Math.max(0, PASSIVE_SKILL_SLOT_COUNT * SKILL_SLOT_ROW_HEIGHT - passiveViewHeight);
        activeSkillSlotScrollOffset = Math.max(0, Math.min(activeSkillSlotScrollOffset, activeSkillSlotMaxScroll));
        passiveSkillSlotScrollOffset = Math.max(0, Math.min(passiveSkillSlotScrollOffset, passiveSkillSlotMaxScroll));

        int y = visibleTop + 6 - skillScrollOffset;
        for (var entry : learnedSkillEntries()) {
            final String sid = entry.getKey();
            Skill def = RPGSystemAPI.getSkillAPI().flatMap(api -> api.getSkill(sid)).orElse(null);
            if (def == null) {
                continue;
            }
            int effectiveLevel = SkillClassRequirementHelper.effectiveLevel(com.yichede.yichederrpg.progression.LifeProgressionClient.rank(), def, entry.getValue());
            int displayLevel = effectiveLevel > 0 ? effectiveLevel : Math.max(1, Math.min(entry.getValue(), def.getMaxLevel()));
            List<FormattedCharSequence> desc = this.font.split(def.getDescription(displayLevel), colW - 12);
            List<FormattedCharSequence> costInfo = this.font.split(skillCostLine(def, displayLevel), colW - 12);
            List<FormattedCharSequence> availabilityInfo = skillAvailabilityInfo(sid, def, entry.getValue(), colW - 12);
            boolean canUpgrade = canUpgradeSkill(sid, def, entry.getValue());
            boolean selected = sid.equals(selectedSkillId);
            int actionRows = skillActionRows(sid, selected, canUpgrade, colW);
            int h = Math.max(34, 26 + desc.size() * 10 + costInfo.size() * 10 + availabilityInfo.size() * 10
                    + skillUpgradeRequirementLines(sid, def, entry.getValue()).size() * 10 + actionRows * SKILL_ACTION_ROW_HEIGHT);
            if (y + h >= visibleTop && y <= visibleBottom) {
                int selectableHeight = actionRows > 0 ? Math.max(1, h - actionRows * SKILL_ACTION_ROW_HEIGHT - 2) : h;
                this.addRenderableWidget(new InvisibleButton(leftX, y - 3, colW, selectableHeight, b -> {
                    this.selectedSkillId = sid;
                    clearSkillEquipMessage();
                    rebuildWidgets();
                }));
                int actionY = y + h - actionRows * SKILL_ACTION_ROW_HEIGHT;
                if (canUpgrade) {
                    this.addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.rpg_menu.skill_upgrade"), b -> sendUpgradePacket(sid))
                            .bounds(leftX + colW - 48, actionY, 44, 14)
                            .build());
                }
            }
            y += h + 6;
        }

        int activeY = slotLayout.activeTop() - activeSkillSlotScrollOffset;
        for (int i = 0; i < ACTIVE_SKILL_SLOT_COUNT; i++) {
            final int slot = i;
            if (activeY + SKILL_SLOT_HEIGHT >= slotLayout.activeTop() && activeY <= slotLayout.activeBottom()) {
                this.addRenderableWidget(new InvisibleButton(rightX, activeY, colW, SKILL_SLOT_HEIGHT, b -> tryEquipSkill(slot, true)));
            }
            activeY += SKILL_SLOT_ROW_HEIGHT;
        }

        int passiveY = slotLayout.passiveTop() - passiveSkillSlotScrollOffset;
        for (int i = 0; i < PASSIVE_SKILL_SLOT_COUNT; i++) {
            final int slot = i;
            if (passiveY + SKILL_SLOT_HEIGHT >= slotLayout.passiveTop() && passiveY <= slotLayout.passiveBottom()) {
                this.addRenderableWidget(new InvisibleButton(rightX, passiveY, colW, SKILL_SLOT_HEIGHT, b -> tryEquipSkill(slot, false)));
            }
            passiveY += SKILL_SLOT_ROW_HEIGHT;
        }
        skillWidgetSignature = skillWidgetSignature();
    }

    private void sendAllocate(String attrId) {
        if (this.minecraft != null && this.minecraft.getConnection() != null) {
            int available = AttributeClientData.getAvailablePoints();
            boolean shiftDown = this.minecraft.hasShiftDown();
            boolean controlDown = this.minecraft.hasControlDown();
            int amount = shiftDown ? available : controlDown ? Math.min(10, available) : 1;
            if (amount <= 0) {
                return;
            }
            RpgNetworkBridge.sendToServer(new AllocatePointPacket(attrId, amount));
        }
    }

    private void tryEquipSkill(int slot, boolean activeSlot) {
        if (selectedSkillId.isEmpty()) {
            sendEquipPacket("", slot, true, activeSlot);
            skillEquipMessage = Component.literal("\u5df2\u5378\u4e0b" + (activeSlot ? "\u4e3b\u52d5" : "\u88ab\u52d5") + "\u6280\u80fd\u6b04\u7b2c " + (slot + 1) + " \u683c");
            skillEquipMessageColor = TEXT_MUTED;
            return;
        }

        Skill selected = selectedSkillDefinition();
        if (selected == null) {
            skillEquipMessage = Component.literal("\u627e\u4e0d\u5230\u76ee\u524d\u9078\u53d6\u7684\u6280\u80fd\u8cc7\u6599");
            skillEquipMessageColor = TEXT_RED;
            return;
        }
        if (!SkillClassRequirementHelper.canUse(com.yichede.yichederrpg.progression.LifeProgressionClient.rank(), selected)) {
            skillEquipMessage = Component.translatable("message.yichederrpg.skill_stage_required",
                    SkillClassRequirementHelper.requirementLabel(selected));
            skillEquipMessageColor = TEXT_RED;
            return;
        }
        if (!selectedSkillCanEquip(activeSlot)) {
            skillEquipMessage = Component.literal("\u6b64\u6280\u80fd\u53ea\u80fd\u88dd\u5099\u5230" + skillEquipTargetName(selected) + "\u3002");
            skillEquipMessageColor = TEXT_RED;
            return;
        }

        sendEquipPacket(selectedSkillId, slot, false, activeSlot);
        skillEquipMessage = Component.literal("\u5df2\u88dd\u5099\u5230" + skillEquipTargetName(selected) + "\u7b2c " + (slot + 1) + " \u683c");
        skillEquipMessageColor = TEXT_GREEN;
    }

    private void sendEquipPacket(String skillId, int slot, boolean unequip, boolean activeSlot) {
        if (this.minecraft != null && this.minecraft.getConnection() != null) {
            RpgNetworkBridge.sendToServer(new EquipSkillPacket(skillId, slot, unequip, activeSlot));
        }
    }

    private void sendUpgradePacket(String skillId) {
        if (this.minecraft != null && this.minecraft.getConnection() != null) {
            RpgNetworkBridge.sendToServer(new UpgradeSkillPacket(skillId));
        }
    }

    private int skillActionRows(String skillId, boolean selected, boolean canUpgrade, int colW) {
        return canUpgrade ? 1 : 0;
    }

    private void rebuildSkillWidgetsIfChanged() {
        String signature = skillWidgetSignature();
        if (!signature.equals(skillWidgetSignature)) {
            rebuildWidgets();
        }
    }

    private String skillWidgetSignature() {
        StringBuilder builder = new StringBuilder();
        builder.append(this.width)
                .append('x')
                .append(this.height)
                .append('|')
                .append(com.yichede.yichederrpg.progression.LifeProgressionClient.rank().name())
                .append('|')
                .append(skillFilters);
        for (var entry : allLearnedSkillEntries()) {
            String skillId = entry.getKey();
            builder.append('|')
                    .append(skillId)
                    .append(':')
                    .append(entry.getValue())
                    .append(':')
                    .append(SkillClientData.getBooksUsed(skillId))
                    .append(':')
                    .append(SkillClientData.getUsageCount(skillId));
        }
        return builder.toString();
    }

    private List<Map.Entry<String, Integer>> learnedSkillEntries() {
        List<Map.Entry<String, Integer>> entries = allLearnedSkillEntries();
        entries.removeIf(entry -> {
            Skill skill = RPGSystemAPI.getSkillAPI().flatMap(api -> api.getSkill(entry.getKey())).orElse(null);
            return !matchesSkillFilter(entry.getKey(), skill, entry.getValue());
        });
        return entries;
    }

    private List<Map.Entry<String, Integer>> allLearnedSkillEntries() {
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(SkillClientData.getLearnedSkills().entrySet());
        entries.sort(Comparator.comparing(Map.Entry::getKey));
        return entries;
    }

    private void switchPage(Page page) {
        if (this.currentPage != page) {
            attrScrollOffset = 0;
            attrMaxScroll = 0;
            skillScrollOffset = 0;
            skillMaxScroll = 0;
            activeSkillSlotScrollOffset = 0;
            activeSkillSlotMaxScroll = 0;
            passiveSkillSlotScrollOffset = 0;
            passiveSkillSlotMaxScroll = 0;
            questScrollOffset = 0;
            questMaxScroll = 0;
            clearSkillEquipMessage();
        }
        this.currentPage = page;
        if (page == Page.SKILLS && this.minecraft != null && this.minecraft.getConnection() != null) {
            RpgNetworkBridge.sendToServer(new TutorialQuestActionPacket(TutorialQuestManager.ACTION_OPEN_SKILLS));
        }
        rebuildWidgets();
    }

    private void updateTabButtons() {
        if (attrTab != null) {
            attrTab.active = currentPage != Page.ATTRIBUTES;
        }
        if (skillTab != null) {
            skillTab.active = currentPage != Page.SKILLS;
        }
        if (questTab != null) {
            questTab.active = currentPage != Page.QUESTS;
        }
    }

    private int titleY() {
        return this.height < 260 ? 3 : 8;
    }

    private int tabY() {
        return this.height < 260 ? 16 : 22;
    }

    private int panelY() {
        return tabY() + 30;
    }

    private int responsivePanelWidth(int preferred) {
        return Math.max(1, Math.min(preferred, this.width - 24));
    }

    private int responsivePanelHeight(int preferred) {
        return Math.max(1, Math.min(preferred, this.height - panelY() - 12));
    }

    private int panelX(int panelW) {
        return (this.width - panelW) / 2;
    }

    private int panelPadding(int panelW) {
        return panelW < 420 ? 12 : 20;
    }

    private int skillFilterBarTop(int panelY) {
        return panelY + 30;
    }

    private int skillLearnedTop(int panelY, int colW) {
        return skillFilterBarTop(panelY) + skillFilterRows(colW) * SKILL_FILTER_ROW_HEIGHT + 4;
    }

    private int skillFilterRows(int colW) {
        int rows = 1;
        int usedWidth = 0;
        for (SkillFilter filter : SkillFilter.values()) {
            int buttonW = skillFilterButtonWidth(filter);
            if (usedWidth > 0 && usedWidth + 4 + buttonW > colW) {
                rows++;
                usedWidth = buttonW;
            } else {
                usedWidth = usedWidth == 0 ? buttonW : usedWidth + 4 + buttonW;
            }
        }
        return rows;
    }

    private int skillFilterButtonWidth(SkillFilter filter) {
        return Math.max(34, this.font.width(Component.translatable(filter.translationKey())) + 20);
    }

    private void addSkillFilterButtons(int leftX, int y, int colW) {
        int x = leftX;
        int rowY = y;
        for (SkillFilter filter : SkillFilter.values()) {
            int buttonW = skillFilterButtonWidth(filter);
            if (x > leftX && x + buttonW > leftX + colW) {
                x = leftX;
                rowY += SKILL_FILTER_ROW_HEIGHT;
            }
            Button button = this.addRenderableWidget(Button.builder(
                            skillFilterButtonLabel(filter),
                            b -> selectSkillFilter(filter))
                    .bounds(x, rowY, buttonW, SKILL_FILTER_BUTTON_HEIGHT)
                    .build());
            x += buttonW + 4;
        }
    }

    private Component skillFilterButtonLabel(SkillFilter filter) {
        String prefix = isSkillFilterSelected(filter) ? "* " : "  ";
        return Component.literal(prefix).append(Component.translatable(filter.translationKey()));
    }

    private boolean isSkillFilterSelected(SkillFilter filter) {
        return filter == SkillFilter.ALL ? skillFilters.isEmpty() : skillFilters.contains(filter);
    }

    private void selectSkillFilter(SkillFilter filter) {
        if (filter == SkillFilter.ALL) {
            skillFilters.clear();
        } else if (skillFilters.contains(filter)) {
            skillFilters.remove(filter);
        } else {
            skillFilters.add(filter);
        }
        skillScrollOffset = 0;
        skillMaxScroll = 0;
        clearSkillEquipMessage();
        Skill selected = selectedSkillDefinition();
        if (selected != null && !matchesSkillFilter(selectedSkillId, selected, SkillClientData.getLevel(selectedSkillId))) {
            selectedSkillId = "";
        }
        rebuildWidgets();
    }

    private boolean matchesSkillFilter(String skillId, Skill skill, int learnedLevel) {
        if (skillFilters.isEmpty()) {
            return true;
        }
        if (skill == null) {
            return false;
        }
        SkillWeaponRequirementHelper.Requirement requirement = SkillWeaponRequirementHelper.requirementFor(skill);
        Player player = this.minecraft == null ? null : this.minecraft.player;
        for (SkillFilter filter : skillFilters) {
            if (!matchesSingleSkillFilter(filter, skillId, skill, learnedLevel, requirement, player)) {
                return false;
            }
        }
        return true;
    }

    private boolean matchesSingleSkillFilter(SkillFilter filter, String skillId, Skill skill, int learnedLevel,
                                             SkillWeaponRequirementHelper.Requirement requirement, Player player) {
        return switch (filter) {
            case ALL -> true;
            case ACTIVE -> skill.getType() == SkillType.ACTIVE;
            case PASSIVE -> skill.getType() == SkillType.PASSIVE;
            case EQUIPPABLE -> SkillClassRequirementHelper.canUse(com.yichede.yichederrpg.progression.LifeProgressionClient.rank(), skill);
            case CURRENT_WEAPON -> SkillClassRequirementHelper.canUse(com.yichede.yichederrpg.progression.LifeProgressionClient.rank(), skill)
                    && SkillWeaponRequirementHelper.canUseCurrentWeapon(player, skill);
            case UNIVERSAL -> SkillClassRequirementHelper.isUniversal(skill)
                    || requirement == SkillWeaponRequirementHelper.Requirement.NONE
                    || requirement == SkillWeaponRequirementHelper.Requirement.ANY_WEAPON;
            case MELEE -> requirement == SkillWeaponRequirementHelper.Requirement.MELEE;
            case DAGGER -> requirement == SkillWeaponRequirementHelper.Requirement.DAGGER;
            case RANGED -> requirement == SkillWeaponRequirementHelper.Requirement.RANGED;
            case STAFF -> requirement == SkillWeaponRequirementHelper.Requirement.STAFF;
            case FIREARM -> requirement == SkillWeaponRequirementHelper.Requirement.FIREARM;
            case UPGRADEABLE -> canUpgradeSkill(skillId, skill, learnedLevel);
        };
    }

    private SkillSlotLayout skillSlotLayout(int panelY, int panelH) {
        int contentTop = panelY + 36;
        int contentBottom = panelY + panelH - 28;
        int titleGap = 8;
        int passiveTitleHeight = 14;
        int listSpace = Math.max(2, contentBottom - contentTop - titleGap - passiveTitleHeight);
        int activeHeight = Math.max(1, listSpace / 2);
        int activeTop = contentTop;
        int activeBottom = activeTop + activeHeight;
        int passiveTitleY = activeBottom + titleGap;
        int passiveTop = passiveTitleY + passiveTitleHeight;
        int passiveBottom = Math.max(passiveTop + 1, contentBottom);
        return new SkillSlotLayout(activeTop, activeBottom, passiveTitleY, passiveTop, passiveBottom);
    }

    private void drawScrollbar(GuiGraphics graphics, int x, int y, int height, int scrollOffset, int maxScroll) {
        if (maxScroll <= 0 || height <= 0) {
            return;
        }
        graphics.fill(x, y, x + 4, y + height, 0x33000000);
        int thumbHeight = Math.max(18, height * height / (height + maxScroll));
        int thumbTravel = Math.max(1, height - thumbHeight);
        int thumbY = y + scrollOffset * thumbTravel / maxScroll;
        graphics.fill(x, thumbY, x + 4, thumbY + thumbHeight, 0xAA5A3B1E);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderTransparentBackground(graphics);

        graphics.drawCenteredString(this.font, Component.translatable("screen.yichederrpg.rpg_menu.page_title", Component.translatable(currentPage.titleKey)), this.width / 2, 8, 0xFFFFFFFF);
        if (currentPage == Page.ATTRIBUTES) {
            renderAttributesPage(graphics);
        } else if (currentPage == Page.SKILLS) {
            renderSkillsPage(graphics);
        } else {
            renderQuestsPage(graphics);
        }

        renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }

    private void renderAttributesPage(GuiGraphics graphics) {
        int panelW = responsivePanelWidth(620);
        int panelH = responsivePanelHeight(430);
        int panelX = panelX(panelW);
        int panelY = panelY();
        drawPanel(graphics, panelX, panelY, panelW, panelH);

        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }

        int pad = panelPadding(panelW);
        int leftX = panelX + pad;
        int rightX = panelX + panelW / 2 + 12;
        int contentTop = panelY + 8;
        int contentBottom = panelY + panelH - 28;
        int startY = panelY + 22 - attrScrollOffset;

        graphics.enableScissor(panelX + 6, contentTop, panelX + panelW - 10, contentBottom);
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.rpg_menu.character_info"), leftX, startY, TEXT_BLUE, false);
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.rpg_menu.player", player.getName()), leftX, startY + 16, TEXT_DARK, false);
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.rpg_menu.level", ClassProgressText.levelDisplay(player.experienceLevel)), leftX, startY + 29, TEXT_DARK, false);
        Component className = Component.translatable(com.yichede.yichederrpg.progression.LifeProgressionClient.rank().translationKey());
        graphics.drawString(this.font, Component.translatable("life_growth.yichederrpg.rank_label", className), leftX, startY + 42, TEXT_DARK, false);

        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.rpg_menu.base_attributes"), leftX, startY + 65, TEXT_BLUE, false);
        int y = startY + 81;
        y = drawStatRow(graphics, leftX, y, "力量 (STR)", AttributeClientData.get(AttributeTypes.STRENGTH), 120);
        y = drawStatRow(graphics, leftX, y, "敏捷 (AGI)", AttributeClientData.get(AttributeTypes.AGILITY), 120);
        y = drawStatRow(graphics, leftX, y, "體力 (VIT)", AttributeClientData.get(AttributeTypes.VITALITY), 120);
        y = drawStatRow(graphics, leftX, y, "智力 (INT)", AttributeClientData.get(AttributeTypes.INTELLIGENCE), 120);
        drawStatRow(graphics, leftX, y, "幸運 (LUK)", AttributeClientData.get(AttributeTypes.LUCK), 120);

        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.rpg_menu.derived_attributes"), rightX, startY + 65, TEXT_GOLD, false);
        int derivedY = startY + 81;
        derivedY = drawStatRow(graphics, rightX, derivedY, "最大生命", AttributeClientData.get(AttributeTypes.MAX_HEALTH), 125);
        derivedY = drawStatRow(graphics, rightX, derivedY, "最大魔力", AttributeClientData.get(AttributeTypes.MAX_MANA), 125);
        derivedY = drawStatRow(graphics, rightX, derivedY, "最大耐力", AttributeClientData.get(AttributeTypes.MAX_STAMINA), 125);
        derivedY = drawStatRow(graphics, rightX, derivedY, "物理攻擊", AttributeClientData.get(AttributeTypes.PHYSICAL_ATTACK), 125);
        derivedY = drawStatRow(graphics, rightX, derivedY, "魔法攻擊", AttributeClientData.get(AttributeTypes.MAGIC_ATTACK), 125);
        derivedY = drawStatRow(graphics, rightX, derivedY, "物理防禦", AttributeClientData.get(AttributeTypes.DEFENSE), 125);
        derivedY = drawStatRow(graphics, rightX, derivedY, "魔法防禦", AttributeClientData.get(AttributeTypes.MAGIC_DEFENSE), 125);
        derivedY = drawStatRowPercent(graphics, rightX, derivedY, "攻擊速度", AttributeClientData.get(AttributeTypes.ATTACK_SPEED), 125);
        double bowDrawSpeed = BowDrawSpeedHelper.clampTotalPercent(
                AttributeClientData.get(AttributeTypes.BOW_DRAW_SPEED)
                        + AccessoryEffectHelper.getBowDrawSpeedBonusPercent(player));
        derivedY = drawStatRowPercent(graphics, rightX, derivedY,
                Component.translatable("attribute.yichederrpg.bow_draw_speed").getString(), bowDrawSpeed, 125);
        derivedY = drawStatRowPercent(graphics, rightX, derivedY, "移動速度", AttributeClientData.get(AttributeTypes.MOVE_SPEED), 125);
        derivedY = drawStatRowPercent(graphics, rightX, derivedY, "暴擊率", AttributeClientData.get(AttributeTypes.CRIT_RATE), 125);
        derivedY = drawStatRowPercent(graphics, rightX, derivedY, "暴擊傷害", AttributeClientData.get(AttributeTypes.CRIT_DAMAGE), 125);
        derivedY = drawStatRowPercent(graphics, rightX, derivedY, "閃避率", AttributeClientData.get(AttributeTypes.EVASION_RATE), 125);
        derivedY = drawStatRowPercent(graphics, rightX, derivedY, "物理減傷", AttributeClientData.get(AttributeTypes.PHYSICAL_REDUCTION), 125);
        derivedY = drawStatRowPercent(graphics, rightX, derivedY, "魔法減傷", AttributeClientData.get(AttributeTypes.MAGIC_REDUCTION), 125);
        if (true) {
            derivedY = drawStatRowPercent(graphics, rightX, derivedY, "冷卻縮減", AttributeClientData.get(AttributeTypes.COOLDOWN_REDUCTION), 125);
        }
        if (true) {
            drawStatRowPercent(graphics, rightX, derivedY, "荊棘反傷", AttributeClientData.get(AttributeTypes.THORNS), 125);
        }

        graphics.disableScissor();

        int contentHeight = Math.max(y + ROW_HEIGHT, derivedY + ROW_HEIGHT) + attrScrollOffset - (panelY + 22);
        int viewHeight = Math.max(1, contentBottom - contentTop);
        attrMaxScroll = Math.max(0, contentHeight - viewHeight);
        attrScrollOffset = Math.min(attrScrollOffset, attrMaxScroll);
        drawScrollbar(graphics, panelX + panelW - 16, contentTop, viewHeight, attrScrollOffset, attrMaxScroll);

        graphics.drawString(this.font, "可用屬性點: " + AttributeClientData.getAvailablePoints()
                + "   SHIFT: 全部分配   CTRL: 分配 10 點", leftX, panelY + panelH - 20, TEXT_GOLD, false);
    }

    private void renderSkillsPage(GuiGraphics graphics) {
        int panelW = responsivePanelWidth(660);
        int panelH = responsivePanelHeight(340);
        int panelX = panelX(panelW);
        int panelY = panelY();
        int pad = panelPadding(panelW);
        int leftX = panelX + pad;
        int rightX = panelX + panelW / 2 + 12;
        int colW = Math.max(80, panelW / 2 - pad - 22);
        drawPanel(graphics, panelX, panelY, panelW, panelH);

        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.rpg_menu.learned_skills"), leftX, panelY + 16, TEXT_BLUE, false);
        graphics.drawString(this.font, Component.literal("\u4e3b\u52d5\u6280\u80fd\u6b04"), rightX, panelY + 16, TEXT_GOLD, false);

        int contentTop = skillLearnedTop(panelY, colW);
        int contentBottom = panelY + panelH - 28;
        SkillSlotLayout slotLayout = skillSlotLayout(panelY, panelH);
        int y = contentTop + 6 - skillScrollOffset;
        List<Map.Entry<String, Integer>> learned = learnedSkillEntries();
        graphics.enableScissor(panelX + 6, contentTop, panelX + panelW / 2 - 4, contentBottom);
        if (learned.isEmpty()) {
            Component emptyText = SkillClientData.getLearnedSkills().isEmpty()
                    ? Component.translatable("screen.yichederrpg.rpg_menu.no_skills")
                    : Component.translatable("screen.yichederrpg.rpg_menu.empty_skill_filter");
            graphics.drawString(this.font, emptyText, leftX, y, TEXT_MUTED, false);
        }
        for (var entry : learned) {
            Skill def = RPGSystemAPI.getSkillAPI().flatMap(api -> api.getSkill(entry.getKey())).orElse(null);
            if (def == null) {
                continue;
            }
            int effectiveLevel = SkillClassRequirementHelper.effectiveLevel(com.yichede.yichederrpg.progression.LifeProgressionClient.rank(), def, entry.getValue());
            int displayLevel = effectiveLevel > 0 ? effectiveLevel : Math.max(1, Math.min(entry.getValue(), def.getMaxLevel()));
            List<FormattedCharSequence> desc = this.font.split(def.getDescription(displayLevel), colW - 12);
            List<FormattedCharSequence> costInfo = this.font.split(skillCostLine(def, displayLevel), colW - 12);
            List<FormattedCharSequence> availabilityInfo = skillAvailabilityInfo(entry.getKey(), def, entry.getValue(), colW - 12);
            List<String> requirementLines = skillUpgradeRequirementLines(entry.getKey(), def, entry.getValue());
            boolean canUpgrade = canUpgradeSkill(entry.getKey(), def, entry.getValue());
            boolean selected = entry.getKey().equals(selectedSkillId);
            int actionRows = skillActionRows(entry.getKey(), selected, canUpgrade, colW);
            int h = Math.max(34, 26 + desc.size() * 10 + costInfo.size() * 10 + availabilityInfo.size() * 10
                    + requirementLines.size() * 10 + actionRows * SKILL_ACTION_ROW_HEIGHT);
            graphics.fill(leftX - 4, y - 4, leftX + colW, y + h, selected ? 0x5521688A : 0x22000000);
            String typeLabel = skillTypeLabel(def) + " ";
            int typeColor = skillTypeColor(def);
            graphics.drawString(this.font, typeLabel, leftX, y, typeColor, false);
            graphics.drawString(this.font, def.getDisplayName().getString() + "  " + skillLevelLabel(entry.getValue(), effectiveLevel), leftX + this.font.width(typeLabel), y, selected ? TEXT_BLUE : TEXT_DARK, false);
            int lineY = y + 12;
            graphics.drawString(this.font, skillTypeInfoLine(def), leftX + 5, lineY, typeColor, false);
            lineY += 10;
            for (FormattedCharSequence line : desc) {
                graphics.drawString(this.font, line, leftX + 5, lineY, TEXT_MUTED, false);
                lineY += 10;
            }
            for (FormattedCharSequence line : costInfo) {
                graphics.drawString(this.font, line, leftX + 5, lineY, TEXT_BLUE, false);
                lineY += 10;
            }
            int availabilityColor = skillAvailabilityColor(entry.getKey(), def, entry.getValue());
            for (FormattedCharSequence line : availabilityInfo) {
                graphics.drawString(this.font, line, leftX + 5, lineY, availabilityColor, false);
                lineY += 10;
            }
            for (String line : requirementLines) {
                graphics.drawString(this.font, line, leftX + 5, lineY, TEXT_GOLD, false);
                lineY += 10;
            }
            if (canUpgrade) {
                graphics.drawString(this.font, Component.translatable("screen.yichederrpg.rpg_menu.skill_upgrade_ready"), leftX + 5, lineY, TEXT_GREEN, false);
            }
            y += h + 6;
        }
        graphics.disableScissor();

        int learnedContentHeight = y - (contentTop + 6 - skillScrollOffset);
        int learnedViewHeight = Math.max(1, contentBottom - contentTop);
        skillMaxScroll = Math.max(0, learnedContentHeight - learnedViewHeight);
        skillScrollOffset = Math.min(skillScrollOffset, skillMaxScroll);
        drawScrollbar(graphics, panelX + panelW / 2 - 12, contentTop, learnedViewHeight, skillScrollOffset, skillMaxScroll);

        int activeY = slotLayout.activeTop() - activeSkillSlotScrollOffset;
        List<String> activeEquipped = SkillClientData.getEquippedActive();
        graphics.enableScissor(rightX - 4, slotLayout.activeTop(), panelX + panelW - 8, slotLayout.activeBottom());
        for (int i = 0; i < ACTIVE_SKILL_SLOT_COUNT; i++) {
            String sid = i < activeEquipped.size() ? activeEquipped.get(i) : "";
            String name = skillSlotDisplayName(sid);
            graphics.fill(rightX, activeY, rightX + colW, activeY + SKILL_SLOT_HEIGHT, skillSlotFillColor(true));
            graphics.drawString(this.font, "A" + (i + 1) + " [" + activeKeyName(i) + "]: " + name, rightX + 6, activeY + 3, TEXT_DARK, false);
            drawSkillSlotStatus(graphics, sid, rightX + 6, activeY + 14);
            activeY += SKILL_SLOT_ROW_HEIGHT;
        }
        graphics.disableScissor();

        int activeViewHeight = Math.max(1, slotLayout.activeBottom() - slotLayout.activeTop());
        activeSkillSlotMaxScroll = Math.max(0, ACTIVE_SKILL_SLOT_COUNT * SKILL_SLOT_ROW_HEIGHT - activeViewHeight);
        activeSkillSlotScrollOffset = Math.max(0, Math.min(activeSkillSlotScrollOffset, activeSkillSlotMaxScroll));
        drawScrollbar(graphics, panelX + panelW - 16, slotLayout.activeTop(), activeViewHeight, activeSkillSlotScrollOffset, activeSkillSlotMaxScroll);

        graphics.drawString(this.font, Component.literal("\u88ab\u52d5\u6280\u80fd\u6b04"), rightX, slotLayout.passiveTitleY(), TEXT_GOLD, false);

        int passiveY = slotLayout.passiveTop() - passiveSkillSlotScrollOffset;
        List<String> equipped = SkillClientData.getEquippedPassive();
        graphics.enableScissor(rightX - 4, slotLayout.passiveTop(), panelX + panelW - 8, slotLayout.passiveBottom());
        for (int i = 0; i < PASSIVE_SKILL_SLOT_COUNT; i++) {
            String sid = i < equipped.size() ? equipped.get(i) : "";
            String name = skillSlotDisplayName(sid);
            graphics.fill(rightX, passiveY, rightX + colW, passiveY + SKILL_SLOT_HEIGHT, skillSlotFillColor(false));
            graphics.drawString(this.font, "P" + (i + 1) + ": " + name, rightX + 6, passiveY + 3, TEXT_DARK, false);
            drawSkillSlotStatus(graphics, sid, rightX + 6, passiveY + 14);
            passiveY += SKILL_SLOT_ROW_HEIGHT;
        }
        graphics.disableScissor();

        int passiveViewHeight = Math.max(1, slotLayout.passiveBottom() - slotLayout.passiveTop());
        passiveSkillSlotMaxScroll = Math.max(0, PASSIVE_SKILL_SLOT_COUNT * SKILL_SLOT_ROW_HEIGHT - passiveViewHeight);
        passiveSkillSlotScrollOffset = Math.max(0, Math.min(passiveSkillSlotScrollOffset, passiveSkillSlotMaxScroll));
        drawScrollbar(graphics, panelX + panelW - 16, slotLayout.passiveTop(), passiveViewHeight, passiveSkillSlotScrollOffset, passiveSkillSlotMaxScroll);

        graphics.drawString(this.font, selectedSkillId.isEmpty() ? "點選左側技能後，再點右側欄位裝備。" : "已選取技能，點右側欄位可裝備。",
                panelX + 20, panelY + panelH - 18, TEXT_MUTED, false);
        graphics.fill(panelX + 12, panelY + panelH - 23, panelX + panelW - 12, panelY + panelH - 7, PANEL_INNER);
        graphics.drawString(this.font, currentSkillEquipHint(), panelX + 20, panelY + panelH - 18, currentSkillEquipHintColor(), false);
    }

    private List<String> skillUpgradeRequirementLines(String skillId, Skill skill, int level) {
        int maxAllowed = SkillClassRequirementHelper.maxLevelFor(com.yichede.yichederrpg.progression.LifeProgressionClient.rank(), skill);
        if (maxAllowed <= 0) {
            return List.of("目前生命位階\u4e0d\u8db3");
        }
        if (level >= skill.getMaxLevel()) {
            return List.of("\u5df2\u9054\u6700\u9ad8\u7b49\u7d1a");
        }
        if (level >= maxAllowed) {
            return List.of("目前生命位階\u5347\u7d1a\u4e0a\u9650\uff1aLv." + maxAllowed);
        }
        int requiredBooks = SkillUpgradeRules.booksRequired(level);
        int requiredUses = SkillUpgradeRules.usesRequired(skill, level);
        int requiredEssence = SkillEssenceRules.upgradeCost(skill, level);
        int books = SkillClientData.getBooksUsed(skillId);
        int uses = SkillClientData.getUsageCount(skillId);
        List<String> lines = new ArrayList<>();
        lines.add("\u5347\u7d1a\u9700\u6c42\uff1a\u6280\u80fd\u66f8 " + Math.min(books, requiredBooks) + " / " + requiredBooks);
        lines.add("\u89f8\u767c\u6b21\u6578\uff1a" + Math.min(uses, requiredUses) + " / " + requiredUses);
        if (requiredEssence > 0) {
            Player player = this.minecraft == null ? null : this.minecraft.player;
            int essence = SkillEssenceRules.countSkillEssence(player);
            lines.add("\u6280\u80fd\u7cbe\u83ef\uff1a" + Math.min(essence, requiredEssence) + " / " + requiredEssence);
        }
        return lines;
    }

    private String skillSlotName(String skillId) {
        if (skillId == null || skillId.isEmpty()) {
            return "空欄位";
        }
        return RPGSystemAPI.getSkillAPI()
                .flatMap(api -> api.getSkill(skillId))
                .map(s -> s.getDisplayName().getString())
                .orElse(skillId);
    }

    private String skillSlotDisplayName(String skillId) {
        String name = skillSlotName(skillId);
        if (skillId == null || skillId.isBlank()) {
            return name;
        }
        Skill skill = RPGSystemAPI.getSkillAPI()
                .flatMap(api -> api.getSkill(skillId))
                .orElse(null);
        int level = SkillClientData.getLevel(skillId);
        if (skill == null || level <= 0) {
            return name;
        }
        int effectiveLevel = SkillClassRequirementHelper.effectiveLevel(com.yichede.yichederrpg.progression.LifeProgressionClient.rank(), skill, level);
        return name + " " + skillLevelLabel(level, effectiveLevel);
    }

    private void drawSkillSlotStatus(GuiGraphics graphics, String skillId, int x, int y) {
        if (skillId == null || skillId.isBlank()) {
            return;
        }
        Skill skill = RPGSystemAPI.getSkillAPI()
                .flatMap(api -> api.getSkill(skillId))
                .orElse(null);
        SkillAvailabilityHelper.Result result = skillAvailability(skillId, skill,
                SkillClientData.getLevel(skillId), false);
        graphics.drawString(this.font, SkillAvailabilityHelper.shortLabel(result, skill), x, y,
                SkillAvailabilityHelper.color(result), false);
    }

    private Skill selectedSkillDefinition() {
        if (selectedSkillId == null || selectedSkillId.isEmpty()) {
            return null;
        }
        return RPGSystemAPI.getSkillAPI()
                .flatMap(api -> api.getSkill(selectedSkillId))
                .orElse(null);
    }

    private boolean selectedSkillCanEquip(boolean activeSlot) {
        Skill selected = selectedSkillDefinition();
        if (selected == null) {
            return false;
        }
        return activeSlot == (selected.getType() == SkillType.ACTIVE)
                && SkillClassRequirementHelper.canUse(com.yichede.yichederrpg.progression.LifeProgressionClient.rank(), selected);
    }

    private String skillLevelLabel(int level, int effectiveLevel) {
        if (effectiveLevel <= 0) {
            return "Lv." + level + "\uff08\u4e0d\u53ef\u7528\uff09";
        }
        if (effectiveLevel < level) {
            return "Lv." + level + "\uff08\u751f\u6548 Lv." + effectiveLevel + "\uff09";
        }
        return "Lv." + level;
    }

    private int skillSlotFillColor(boolean activeSlot) {
        Skill selected = selectedSkillDefinition();
        if (selected == null) {
            return activeSlot ? 0x26314F70 : 0x26000000;
        }
        return selectedSkillCanEquip(activeSlot) ? 0x443D7A45 : 0x228B2020;
    }

    private String skillTypeLabel(Skill skill) {
        return skill.getType() == SkillType.ACTIVE ? "[\u4e3b\u52d5]" : "[\u88ab\u52d5]";
    }

    private String skillTypeName(Skill skill) {
        return skill.getType() == SkillType.ACTIVE ? "\u4e3b\u52d5\u6280\u80fd" : "\u88ab\u52d5\u6280\u80fd";
    }

    private String skillEquipTargetName(Skill skill) {
        return skill.getType() == SkillType.ACTIVE ? "\u4e3b\u52d5\u6280\u80fd\u6b04" : "\u88ab\u52d5\u6280\u80fd\u6b04";
    }

    private String skillTypeInfoLine(Skill skill) {
        String line = "\u985e\u578b\uff1a" + skillTypeName(skill)
                + " / 學習需求：" + SkillClassRequirementHelper.requirementLabel(skill).getString();
        if (SkillClassRequirementHelper.hasWeaponRequirement(skill)) {
            line += " / 施放武器：" + SkillClassRequirementHelper.weaponRequirementLabel(skill).getString();
        }
        return line;
    }

    private List<FormattedCharSequence> skillAvailabilityInfo(String skillId, Skill skill, int learnedLevel, int maxWidth) {
        SkillAvailabilityHelper.Result result = skillAvailability(skillId, skill, learnedLevel, false);
        if (result.state() == SkillAvailabilityHelper.State.WRONG_WEAPON) {
            return List.of();
        }
        return this.font.split(skillAvailabilityLine(result, skill), maxWidth);
    }

    private Component skillAvailabilityLine(SkillAvailabilityHelper.Result result, Skill skill) {
        return Component.translatable("screen.yichederrpg.rpg_menu.skill_availability",
                SkillAvailabilityHelper.label(result, skill));
    }

    private int skillAvailabilityColor(String skillId, Skill skill, int learnedLevel) {
        return SkillAvailabilityHelper.color(skillAvailability(skillId, skill, learnedLevel, false));
    }

    private SkillAvailabilityHelper.Result skillAvailability(String skillId, Skill skill, int learnedLevel,
                                                            boolean includeCastCondition) {
        Player player = this.minecraft == null ? null : this.minecraft.player;
        long cooldownEndTick = SkillClientData.getCooldowns().getOrDefault(skillId, 0L);
        return SkillAvailabilityHelper.check(ClassProgressText.currentClass(), player, skill, skillId, learnedLevel,
                cooldownEndTick, includeCastCondition);
    }

    private int skillTypeColor(Skill skill) {
        return skill.getType() == SkillType.ACTIVE ? 0xFF9A5A12 : TEXT_GREEN;
    }

    private Component currentSkillEquipHint() {
        if (!skillEquipMessage.getString().isEmpty()) {
            return skillEquipMessage;
        }
        Skill selected = selectedSkillDefinition();
        if (selected == null) {
            return Component.literal("\u9ede\u9078\u5de6\u5074\u6280\u80fd\u5f8c\uff0c\u518d\u9ede\u53f3\u5074\u6b04\u4f4d\u88dd\u5099\uff1b\u9ede\u7a7a\u6b04\u4f4d\u53ef\u5378\u4e0b\u3002");
        }
        if (!SkillClassRequirementHelper.canUse(com.yichede.yichederrpg.progression.LifeProgressionClient.rank(), selected)) {
            return Component.translatable("message.yichederrpg.skill_stage_required",
                    SkillClassRequirementHelper.requirementLabel(selected));
        }
        return Component.literal("\u5df2\u9078\u53d6\uff1a" + selected.getDisplayName().getString() + " / \u53ef\u88dd\u5099\uff1a" + skillEquipTargetName(selected));
    }

    private int currentSkillEquipHintColor() {
        if (!skillEquipMessage.getString().isEmpty()) {
            return skillEquipMessageColor;
        }
        Skill selected = selectedSkillDefinition();
        return selected == null ? TEXT_MUTED : skillTypeColor(selected);
    }

    private void clearSkillEquipMessage() {
        skillEquipMessage = Component.empty();
        skillEquipMessageColor = TEXT_MUTED;
    }

    private String activeKeyName(int slot) {
        return SkillHotbarModeClient.keyLabel(slot);
    }

    private Component skillCostLine(Skill skill, int level) {
        int manaCost = Math.max(0, skill.getManaCost(level));
        int staminaCost = Math.max(0, skill.getStaminaCost(level));
        int cooldownTicks = Math.max(0, skill.getCooldown(level));
        Component cost = "yichederrpg:mana_shield".equals(skill.getStringId())
                ? Component.translatable("screen.yichederrpg.rpg_menu.skill_cost.dynamic_mana_shield")
                : resourceCostLine(skill, manaCost, staminaCost);
        Component cooldown = cooldownTicks <= 0
                ? Component.translatable("screen.yichederrpg.rpg_menu.skill_cost.none")
                : Component.translatable("screen.yichederrpg.rpg_menu.skill_cost.seconds", formatSeconds(cooldownTicks / 20.0));
        return Component.translatable("screen.yichederrpg.rpg_menu.skill_cost_line", cost, cooldown);
    }

    private Component resourceCostLine(Skill skill, int manaCost, int staminaCost) {
        if (manaCost <= 0 && staminaCost <= 0) {
            return Component.translatable("screen.yichederrpg.rpg_menu.skill_cost.none");
        }
        boolean perSecond = skill.getPassiveTriggerType() == Skill.PassiveTriggerType.CONTINUOUS;
        Component mana = manaCost <= 0
                ? null
                : perSecond
                        ? Component.translatable("screen.yichederrpg.rpg_menu.skill_cost.mana_per_second", manaCost)
                        : Component.translatable("screen.yichederrpg.rpg_menu.skill_cost.mana", manaCost);
        Component stamina = staminaCost <= 0
                ? null
                : perSecond
                        ? Component.translatable("screen.yichederrpg.rpg_menu.skill_cost.stamina_per_second", staminaCost)
                        : Component.translatable("screen.yichederrpg.rpg_menu.skill_cost.stamina", staminaCost);
        if (mana != null && stamina != null) {
            return Component.translatable("screen.yichederrpg.rpg_menu.skill_cost.combined", mana, stamina);
        }
        return mana != null ? mana : stamina;
    }

    private String formatSeconds(double seconds) {
        if (Math.abs(seconds - Math.rint(seconds)) < 0.001) {
            return Integer.toString((int) Math.rint(seconds));
        }
        return String.format(java.util.Locale.ROOT, "%.1f", seconds);
    }

    private boolean canUpgradeSkill(String skillId, Skill skill, int level) {
        if (level >= skill.getMaxLevel()) {
            return false;
        }
        int maxAllowed = SkillClassRequirementHelper.maxLevelFor(com.yichede.yichederrpg.progression.LifeProgressionClient.rank(), skill);
        if (maxAllowed <= 0 || level >= maxAllowed) {
            return false;
        }
        return SkillClientData.getBooksUsed(skillId) >= SkillUpgradeRules.booksRequired(level)
                && SkillClientData.getUsageCount(skillId) >= SkillUpgradeRules.usesRequired(skill, level)
                && SkillEssenceRules.hasEssence(this.minecraft == null ? null : this.minecraft.player,
                SkillEssenceRules.upgradeCost(skill, level));
    }

    private void renderQuestsPage(GuiGraphics graphics) {
        int panelW = responsivePanelWidth(620);
        int panelH = responsivePanelHeight(340);
        int panelX = panelX(panelW);
        int panelY = panelY();
        drawPanel(graphics, panelX, panelY, panelW, panelH);

        List<Quest> available = QuestClientData.getAvailableQuests();
        List<Quest> active = QuestClientData.getActiveQuests();
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.rpg_menu.daily_summary"), panelX + 20, panelY + 18, TEXT_BLUE, false);
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.rpg_menu.available_count", available.size()), panelX + 20, panelY + 44, TEXT_DARK, false);
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.rpg_menu.active_count", active.size()), panelX + 20, panelY + 60, TEXT_DARK, false);

        int listTop = panelY + 92;
        int listBottom = panelY + panelH - 12;
        int listHeight = listBottom - listTop;
        int y = listTop - questScrollOffset;

        graphics.enableScissor(panelX + 8, listTop - 2, panelX + panelW - 8, listBottom);
        if (active.isEmpty() && available.isEmpty()) {
            graphics.drawString(this.font, Component.translatable("screen.yichederrpg.rpg_menu.no_quest_data"), panelX + 20, y, TEXT_RED, false);
            graphics.disableScissor();
            questMaxScroll = 0;
            questScrollOffset = 0;
            return;
        }

        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.rpg_menu.active"), panelX + 20, y, TEXT_GOLD, false);
        y += 15;
        for (Quest quest : active) {
            y = drawQuestSummary(graphics, quest, panelX + 28, y, panelW - 60);
        }

        y += 8;
        graphics.drawString(this.font, Component.translatable("screen.yichederrpg.rpg_menu.available"), panelX + 20, y, TEXT_GOLD, false);
        y += 15;
        for (Quest quest : available) {
            y = drawQuestSummary(graphics, quest, panelX + 28, y, panelW - 60);
        }
        graphics.disableScissor();

        int contentHeight = y - (listTop - questScrollOffset);
        questMaxScroll = Math.max(0, contentHeight - listHeight);
        questScrollOffset = Math.min(questScrollOffset, questMaxScroll);
        drawQuestScrollbar(graphics, panelX + panelW - 16, listTop, listHeight);
    }

    private void drawQuestScrollbar(GuiGraphics graphics, int x, int y, int height) {
        if (questMaxScroll <= 0) {
            return;
        }
        graphics.fill(x, y, x + 4, y + height, 0x33000000);
        int thumbHeight = Math.max(18, height * height / (height + questMaxScroll));
        int thumbTravel = Math.max(1, height - thumbHeight);
        int thumbY = y + questScrollOffset * thumbTravel / questMaxScroll;
        graphics.fill(x, thumbY, x + 4, thumbY + thumbHeight, 0xAA5A3B1E);
    }

    private int drawQuestSummary(GuiGraphics graphics, Quest quest, int x, int y, int width) {
        int color = quest.completed() ? TEXT_GREEN : TEXT_DARK;
        graphics.drawString(this.font, quest.displayName().getString(), x, y, color, false);
        graphics.drawString(this.font, progressText(quest), x + width - 90, y, color, false);
        int lineY = y + 11;
        int maxLineY = y + 42;
        for (String summary : questRequirementLines(quest)) {
            for (FormattedCharSequence line : this.font.split(Component.literal(summary), width - 20)) {
                graphics.drawString(this.font, line, x + 10, lineY, TEXT_MUTED, false);
                lineY += 10;
                if (lineY > maxLineY) {
                    break;
                }
            }
            if (lineY > maxLineY) {
                break;
            }
        }
        return Math.max(y + 24, lineY + 2);
    }

    private List<String> questRequirementLines(Quest quest) {
        String typeId = quest.typeId();
        if ("yichederrpg:universal".equals(typeId)) {
            return universalRequirementLines(quest);
        }
        if ("yichederrpg:composite_collect".equals(typeId)) {
            return compositeRequirementLines(quest);
        }
        if ("yichederrpg:collect_item".equals(typeId)) {
            String itemId = quest.params().get("item");
            int held = countItemsInInventory(Minecraft.getInstance().player, itemId);
            return List.of("\u9700\u6c42\uff1a" + itemName(itemId) + "  " + held + " / " + quest.targetAmount());
        }
        if ("yichederrpg:kill_specific_mob".equals(typeId) || "yichederrpg:kill_specific".equals(typeId)) {
            String entityId = quest.params().getOrDefault("entity", quest.params().get("kill_entity"));
            return List.of("\u9700\u6c42\uff1a\u64ca\u6557 " + entityName(entityId) + "  " + quest.currentProgress() + " / " + quest.targetAmount());
        }
        if ("yichederrpg:kill_and_submit".equals(typeId)) {
            String entityId = quest.params().get("kill_entity");
            String itemId = quest.params().get("submit_item");
            int submitAmount = parseInt(quest.params().get("submit_amount"), quest.targetAmount());
            int held = countItemsInInventory(Minecraft.getInstance().player, itemId);
            return List.of(
                    "\u9700\u6c42\uff1a\u64ca\u6557 " + entityName(entityId) + "  " + quest.currentProgress() + " / " + parseInt(quest.params().get("kill_amount"), quest.targetAmount()),
                    "\u63d0\u4ea4\uff1a" + itemName(itemId) + "  " + held + " / " + submitAmount
            );
        }
        if ("yichederrpg:explore".equals(typeId) || "yichederrpg:explore_location".equals(typeId)) {
            return List.of("\u9700\u6c42\uff1a\u524d\u5f80 " + dimensionName(quest.params().get("dimension")) + "  " + progressText(quest));
        }
        if ("yichederrpg:dungeon_complete".equals(typeId)) {
            return List.of("\u9700\u6c42\uff1a\u5b8c\u6210\u6307\u5b9a\u526f\u672c  " + progressText(quest));
        }
        return List.of("\u9700\u6c42\uff1a" + quest.description().getString());
    }

    private List<String> compositeRequirementLines(Quest quest) {
        try {
            int count = parseInt(quest.params().get("item_count"), 0);
            java.util.ArrayList<String> lines = new java.util.ArrayList<>();
            for (int i = 0; i < count; i++) {
                String itemId = quest.params().get("item_" + i);
                int target = parseInt(quest.params().get("amount_" + i), 0);
                int held = countItemsInInventory(Minecraft.getInstance().player, itemId);
                lines.add("\u9700\u6c42\uff1a" + itemName(itemId) + "  " + held + " / " + target);
            }
            return lines.isEmpty() ? List.of("\u9700\u6c42\uff1a" + quest.description().getString()) : lines;
        } catch (Exception ignored) {
            return List.of("\u9700\u6c42\uff1a" + quest.description().getString());
        }
    }

    private List<String> universalRequirementLines(Quest quest) {
        try {
            int count = parseInt(quest.params().get("obj_count"), 0);
            java.util.ArrayList<String> lines = new java.util.ArrayList<>();
            for (int i = 0; i < count; i++) {
                String type = quest.params().get("obj_" + i + "_type");
                String targetId = quest.params().get("obj_" + i + "_target");
                int amount = parseInt(quest.params().get("obj_" + i + "_amount"), 0);
                int progress = parseInt(quest.params().get("obj_" + i + "_progress"), 0);
                if ("kill".equals(type)) {
                    lines.add("\u64ca\u6557\uff1a" + entityName(targetId) + "  " + progress + " / " + amount);
                } else {
                    lines.add("\u8490\u96c6\uff1a" + itemName(targetId) + "  " + countItemsInInventory(Minecraft.getInstance().player, targetId) + " / " + amount);
                }
            }
            return lines.isEmpty() ? List.of("\u9700\u6c42\uff1a" + quest.description().getString()) : lines;
        } catch (Exception ignored) {
            return List.of("\u9700\u6c42\uff1a" + quest.description().getString());
        }
    }

    private String progressText(Quest quest) {
        if (quest.targetAmount() <= 0) {
            return quest.completed() ? "\u5df2\u5b8c\u6210" : "\u9032\u884c\u4e2d";
        }
        return quest.currentProgress() + " / " + quest.targetAmount();
    }

    private int parseInt(String value, int fallback) {
        try {
            return value == null ? fallback : Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private String itemName(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return "\u672a\u77e5\u7269\u54c1";
        }
        Identifier rl = Identifier.parse(itemId);
        Item item = RpgRegistryBridge.itemOrAir(rl);
        if (item == Items.AIR) {
            return itemId;
        }
        return item.getName(item.getDefaultInstance()).getString();
    }

    private String entityName(String entityId) {
        if (entityId == null || entityId.isBlank()) {
            return "\u672a\u77e5\u76ee\u6a19";
        }
        return RpgRegistryBridge.entityType(Identifier.parse(entityId))
                .map(type -> type.getDescription().getString())
                .orElse(entityId);
    }

    private String dimensionName(String dimensionId) {
        if (dimensionId == null || dimensionId.isBlank()) {
            return "\u672a\u77e5\u7dad\u5ea6";
        }
        return switch (dimensionId) {
            case "minecraft:overworld" -> "\u4e3b\u4e16\u754c";
            case "minecraft:the_nether" -> "\u5730\u7344";
            case "minecraft:the_end" -> "\u7d42\u754c";
            case "yichederrpg:rpg_hub" -> "RPG Hub";
            default -> dimensionId;
        };
    }

    private int countItemsInInventory(Player player, String itemId) {
        if (player == null || itemId == null || itemId.isBlank()) {
            return 0;
        }
        Identifier rl = Identifier.parse(itemId);
        Item targetItem = RpgRegistryBridge.itemOrAir(rl);
        if (targetItem == Items.AIR) {
            return 0;
        }

        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(targetItem)) {
                total += player.getInventory().getItem(i).getCount();
            }
        }
        return total;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (currentPage == Page.ATTRIBUTES && attrMaxScroll > 0) {
            attrScrollOffset = Math.max(0, Math.min(attrMaxScroll, attrScrollOffset - (int) Math.round(scrollY * 18.0)));
            rebuildWidgets();
            return true;
        }
        if (currentPage == Page.SKILLS) {
            int panelW = responsivePanelWidth(660);
            int panelH = responsivePanelHeight(340);
            int panelX = panelX(panelW);
            int panelY = panelY();
            int pad = panelPadding(panelW);
            int colW = Math.max(80, panelW / 2 - pad - 22);
            int rightX = panelX + panelW / 2 + 12;
            int learnedTop = skillLearnedTop(panelY, colW);
            int contentBottom = panelY + panelH - 28;
            SkillSlotLayout slotLayout = skillSlotLayout(panelY, panelH);
            int step = (int) Math.round(scrollY * 18.0);
            boolean overRightContent = mouseY >= slotLayout.activeTop() && mouseY <= slotLayout.passiveBottom();
            boolean overLearnedContent = mouseY >= learnedTop && mouseY <= contentBottom;
            boolean overRightSlots = mouseX >= rightX - 4 && mouseX <= panelX + panelW - 8;
            boolean overLearnedSkills = mouseX >= panelX + 6 && mouseX <= panelX + panelW / 2 - 4;
            if (overRightContent && overRightSlots) {
                if (mouseY <= slotLayout.activeBottom() && activeSkillSlotMaxScroll > 0) {
                    activeSkillSlotScrollOffset = Math.max(0, Math.min(activeSkillSlotMaxScroll, activeSkillSlotScrollOffset - step));
                    rebuildWidgets();
                    return true;
                }
                if (mouseY >= slotLayout.passiveTitleY() && passiveSkillSlotMaxScroll > 0) {
                    passiveSkillSlotScrollOffset = Math.max(0, Math.min(passiveSkillSlotMaxScroll, passiveSkillSlotScrollOffset - step));
                    rebuildWidgets();
                    return true;
                }
            }
            if (overLearnedContent && overLearnedSkills && skillMaxScroll > 0) {
                skillScrollOffset = Math.max(0, Math.min(skillMaxScroll, skillScrollOffset - step));
                rebuildWidgets();
                return true;
            }
            if (skillMaxScroll > 0) {
                skillScrollOffset = Math.max(0, Math.min(skillMaxScroll, skillScrollOffset - step));
                rebuildWidgets();
                return true;
            }
        }
        if (currentPage == Page.QUESTS && questMaxScroll > 0) {
            questScrollOffset = Math.max(0, Math.min(questMaxScroll, questScrollOffset - (int) Math.round(scrollY * 18.0)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    protected void renderWidgets(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }

    private void drawPanel(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, PANEL);
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, PANEL_INNER);
        graphics.fill(x + 2, y + 2, x + w - 2, y + 4, 0x80FFFFFF);
        graphics.fill(x + 2, y + h - 4, x + w - 2, y + h - 2, 0x55000000);
        graphics.fill(x, y, x + w, y + 1, PANEL_LINE);
        graphics.fill(x, y + h - 1, x + w, y + h, PANEL_LINE);
        graphics.fill(x, y, x + 1, y + h, PANEL_LINE);
        graphics.fill(x + w - 1, y, x + w, y + h, PANEL_LINE);
    }

    private int drawStatRow(GuiGraphics graphics, int x, int y, String label, double value, int off) {
        graphics.drawString(this.font, label, x, y, TEXT_DARK, false);
        graphics.drawString(this.font, String.format("%.0f", value), x + off, y, TEXT_DARK, false);
        return y + ROW_HEIGHT;
    }

    private int drawStatRowPercent(GuiGraphics graphics, int x, int y, String label, double value, int off) {
        graphics.drawString(this.font, label, x, y, TEXT_DARK, false);
        graphics.drawString(this.font, String.format("%.1f%%", value), x + off, y, TEXT_DARK, false);
        return y + ROW_HEIGHT;
    }

    private enum Page {
        ATTRIBUTES("screen.yichederrpg.rpg_menu.attributes"),
        SKILLS("screen.yichederrpg.rpg_menu.skills"),
        QUESTS("screen.yichederrpg.rpg_menu.quests");

        private final String titleKey;

        Page(String titleKey) {
            this.titleKey = titleKey;
        }
    }

    private enum SkillFilter {
        ALL("screen.yichederrpg.rpg_menu.skill_filter.all"),
        ACTIVE("screen.yichederrpg.rpg_menu.skill_filter.active"),
        PASSIVE("screen.yichederrpg.rpg_menu.skill_filter.passive"),
        EQUIPPABLE("screen.yichederrpg.rpg_menu.skill_filter.equippable"),
        CURRENT_WEAPON("screen.yichederrpg.rpg_menu.skill_filter.current_weapon"),
        UNIVERSAL("screen.yichederrpg.rpg_menu.skill_filter.universal"),
        MELEE("screen.yichederrpg.rpg_menu.skill_filter.melee"),
        DAGGER("screen.yichederrpg.rpg_menu.skill_filter.dagger"),
        RANGED("screen.yichederrpg.rpg_menu.skill_filter.ranged"),
        STAFF("screen.yichederrpg.rpg_menu.skill_filter.staff"),
        FIREARM("screen.yichederrpg.rpg_menu.skill_filter.firearm"),
        UPGRADEABLE("screen.yichederrpg.rpg_menu.skill_filter.upgradeable");

        private final String translationKey;

        SkillFilter(String translationKey) {
            this.translationKey = translationKey;
        }

        private String translationKey() {
            return translationKey;
        }
    }

    private record SkillSlotLayout(int activeTop, int activeBottom, int passiveTitleY, int passiveTop, int passiveBottom) {
    }

    private static class InvisibleButton extends Button {
        InvisibleButton(int x, int y, int width, int height, OnPress onPress) {
            super(x, y, width, height, Component.empty(), onPress, DEFAULT_NARRATION);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
        }
    }
}
