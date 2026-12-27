package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.item.SkillPageExchange;
import com.yichede.yichederrpg.job.ClassQuestManager;
import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.job.client.ClassQuestClientData;
import com.yichede.yichederrpg.network.packet.ExchangeSkillPagePacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.skill.SkillClassRequirementHelper;
import com.yichede.yichederrpg.skill.SkillEssenceRules;
import com.yichede.yichederrpg.skill.SkillProgressionTiers;
import com.yichede.yichederrpg.skill.SkillUpgradeRules;
import com.yichede.yichederrpg.skill.SkillWeaponRequirementHelper;
import com.yichede.yichederrpg.skill.client.SkillClientData;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import com.yichede.yichederrpg.client.gui.RpgScreenBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SkillPageExchangeScreen extends RpgScreenBridge {
    private static final int PANEL = 0xEE1E1811;
    private static final int PANEL_INNER = 0xF0E7D3AE;
    private static final int TEXT_DARK = 0xFF21170D;
    private static final int TEXT_MUTED = 0xFF665544;
    private static final int TEXT_GOLD = 0xFF8A5A10;
    private static final int TEXT_GREEN = 0xFF2F6B2F;
    private static final int TEXT_RED = 0xFF9B2B20;
    private static final int TEXT_LOCKED = 0xFF8A3C34;
    private static final int ROW_HEIGHT = 46;
    private static final int[] SHOP_STAGES = {
            SkillProgressionTiers.STAGE_APPRENTICE,
            SkillProgressionTiers.STAGE_FIRST_ADVANCEMENT,
            SkillProgressionTiers.STAGE_SECOND_ADVANCEMENT,
            SkillProgressionTiers.STAGE_THIRD_ADVANCEMENT
    };

    private final String instructorId;
    private final PlayerClass instructorClass;
    private final PlayerClass playerClass;
    private List<SkillPageExchange.Offer> offers = List.of();
    private final List<RowButton> rowButtons = new ArrayList<>();
    private ShopFilter selectedFilter = ShopFilter.ALL;
    private ShopSort selectedSort = ShopSort.RARITY;
    private int selectedStageTab;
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

    public SkillPageExchangeScreen(String instructorClassId) {
        super(Component.translatable("screen.yichederrpg.skill_page_shop.title"));
        this.instructorId = instructorClassId == null || instructorClassId.isBlank()
                ? ClassQuestManager.SKILL_INSTRUCTOR_NPC_TYPE
                : instructorClassId;
        this.instructorClass = PlayerClass.fromId(this.instructorId).baseClass();
        this.playerClass = PlayerClass.fromId(ClassQuestClientData.getAdvancementStageId());
        this.selectedStageTab = defaultStageFor(this.playerClass);
        refreshOffers();
    }

    @Override
    protected void init() {
        rebuildWidgets();
    }

    @Override
    protected void rebuildWidgets() {
        this.clearWidgets();
        rowButtons.clear();
        refreshOffers();
        computeLayout();
        addStageTabs();
        addFilterButtons();
        rebuildListButtons();
        this.addRenderableWidget(Button.builder(sortButtonLabel(), b -> cycleSort())
                .bounds(panelX + 18, panelY + panelH - 30, 120, 20)
                .build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.yichederrpg.close"), b -> this.onClose())
                .bounds(panelX + panelW / 2 - 45, panelY + panelH - 30, 90, 20)
                .build());
    }

    @Override
    public void tick() {
        super.tick();
        for (RowButton rowButton : rowButtons) {
            rowButton.button().active = canExchange(rowButton.offer());
            if (this.minecraft != null && this.minecraft.level != null && this.minecraft.level.getGameTime() % 10 == 0)
                rowButton.button().setTooltip(net.minecraft.client.gui.components.Tooltip.create(offerDescription(rowButton.offer())));
        }
    }

    private void computeLayout() {
        panelW = Math.max(420, Math.min(620, this.width - 32));
        panelH = Math.max(260, Math.min(430, this.height - 32));
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
        listX = panelX + 18;
        listY = panelY + 104;
        listW = panelW - 36;
        visibleRows = Math.max(3, (panelH - 154) / ROW_HEIGHT);
        maxScroll = Math.max(0, offers.size() - visibleRows);
        scrollOffset = clamp(scrollOffset, 0, maxScroll);
    }

    private void addStageTabs() {
        int gap = 4;
        int tabW = Math.max(66, (panelW - 44 - gap * (SHOP_STAGES.length - 1)) / SHOP_STAGES.length);
        int tabY = panelY + 44;
        int tabX = panelX + 22;
        for (int i = 0; i < SHOP_STAGES.length; i++) {
            int stage = SHOP_STAGES[i];
            Button button = Button.builder(tabLabel(stage), b -> selectStage(stage))
                    .bounds(tabX + i * (tabW + gap), tabY, tabW, 20)
                    .build();
            button.active = selectedStageTab != stage;
            this.addRenderableWidget(button);
        }
    }

    private void addFilterButtons() {
        ShopFilter[] filters = ShopFilter.values();
        int gap = 4;
        int filterW = Math.max(66, (panelW - 44 - gap * (filters.length - 1)) / filters.length);
        int filterY = panelY + 68;
        int filterX = panelX + 22;
        for (int i = 0; i < filters.length; i++) {
            ShopFilter filter = filters[i];
            Button button = Button.builder(filter.label(), b -> selectFilter(filter))
                    .bounds(filterX + i * (filterW + gap), filterY, filterW, 20)
                    .build();
            button.active = selectedFilter != filter;
            this.addRenderableWidget(button);
        }
    }

    private void rebuildListButtons() {
        int end = Math.min(offers.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < end; i++) {
            SkillPageExchange.Offer offer = offers.get(i);
            int y = listY + (i - scrollOffset) * ROW_HEIGHT;
            Button button = Button.builder(Component.translatable("screen.yichederrpg.skill_page_shop.exchange"),
                            b -> exchange(offer))
                    .bounds(listX + listW - 62, y + 13, 54, 18)
                    .build();
            button.active = canExchange(offer);
            button.setTooltip(net.minecraft.client.gui.components.Tooltip.create(
                    offerDescription(offer)));
            rowButtons.add(new RowButton(button, offer));
            this.addRenderableWidget(button);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderTransparentBackground(graphics);
        drawPanel(graphics, panelX, panelY, panelW, panelH);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, panelY + 12, TEXT_DARK);
        graphics.drawCenteredString(this.font,
                Component.translatable("screen.yichederrpg.skill_page_shop.subtitle", instructorDisplayName()),
                this.width / 2, panelY + 27, TEXT_GOLD);
        renderSelectedTabFrame(graphics);
        renderSelectedFilterFrame(graphics);

        if (offers.isEmpty()) {
            graphics.drawCenteredString(this.font,
                    Component.translatable("screen.yichederrpg.skill_page_shop.empty_filter"),
                    this.width / 2, listY + 34, TEXT_MUTED);
        } else {
            renderRows(graphics);
        }

        if (maxScroll > 0) {
            Component page = Component.translatable("screen.yichederrpg.skill_page_shop.page", scrollOffset + 1, maxScroll + 1);
            graphics.drawString(this.font, page, panelX + panelW - 20 - this.font.width(page), panelY + panelH - 44,
                    TEXT_MUTED, false);
        }
        renderWidgets(graphics, mouseX, mouseY, partialTicks);
    }

    private void renderRows(GuiGraphics graphics) {
        int end = Math.min(offers.size(), scrollOffset + visibleRows);
        for (int i = scrollOffset; i < end; i++) {
            SkillPageExchange.Offer offer = offers.get(i);
            int row = i - scrollOffset;
            int y = listY + row * ROW_HEIGHT;
            graphics.fill(listX, y, listX + listW, y + 42, row % 2 == 0 ? 0x33FFFFFF : 0x22000000);
            graphics.renderItem(new ItemStack(offer.pageType().item()), listX + 6, y + 13);
            graphics.enableScissor(listX + 25, y, listX + listW - 240, y + 44);
            graphics.drawString(this.font, skillName(offer.entry().skillId()), listX + 27, y + 3, TEXT_DARK, false);
            SkillStatus status = skillStatus(offer);
            graphics.drawString(this.font, status.label(), listX + 27, y + 14, status.color(), false);
            Component rarityAndStage = Component.translatable("screen.yichederrpg.skill_page_shop.rarity_stage",
                    offer.entry().rarity().getDisplayComponent(),
                    SkillPageExchange.stageLabel(offer));
            graphics.drawString(this.font, rarityAndStage, listX + 27, y + 25,
                    isStageUnlocked(offer) ? rarityColor(offer) : TEXT_LOCKED, false);
            graphics.drawString(this.font,
                    Component.translatable("skill_learning.yichederrpg.casting_weapon", SkillPageExchange.weaponLabel(offer)),
                    listX + 27, y + 35, TEXT_MUTED, false);

            graphics.disableScissor();
            int pagesOwned = countPages(offer);
            int essenceOwned = countEssence();
            int costRight = listX + listW - 70;
            Component pageCost = Component.translatable("screen.yichederrpg.skill_page_shop.owned_pages",
                    new ItemStack(offer.pageType().item()).getHoverName(), pagesOwned, offer.cost().pageCost());
            drawCostLine(graphics, pageCost, costRight, y + 9,
                    pagesOwned >= offer.cost().pageCost() ? TEXT_GREEN : TEXT_RED);
            if (offer.cost().essenceCost() > 0) {
                Component essenceCost = Component.translatable("screen.yichederrpg.skill_page_shop.owned_essence",
                        Component.translatable("item.yichederrpg.skill_essence"), essenceOwned, offer.cost().essenceCost());
                drawCostLine(graphics, essenceCost, costRight, y + 23,
                        essenceOwned >= offer.cost().essenceCost() ? TEXT_GREEN : TEXT_RED);
            }
        }
    }

    private void drawCostLine(GuiGraphics graphics, Component text, int rightX, int y, int color) {
        graphics.enableScissor(rightX - 160, y, rightX, y + this.font.lineHeight + 1);
        graphics.drawString(this.font, text, rightX - this.font.width(text), y, color, false);
        graphics.disableScissor();
    }

    private Component offerDescription(SkillPageExchange.Offer offer) {
        var skill = RPGSystemAPI.getSkillAPI().flatMap(api -> api.getSkill(offer.entry().skillId())).orElse(null);
        return com.yichede.yichederrpg.client.SkillLearningTooltip.description(skill).copy().append("\n")
                .append(Component.translatable("screen.yichederrpg.skill_page_shop.owned_pages",
                        new ItemStack(offer.pageType().item()).getHoverName(), countPages(offer), offer.cost().pageCost()))
                .append("\n").append(Component.translatable("screen.yichederrpg.skill_page_shop.owned_essence",
                        Component.translatable("item.yichederrpg.skill_essence"), countEssence(), offer.cost().essenceCost()));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX >= listX && mouseX <= listX + listW && mouseY >= listY && mouseY <= listY + visibleRows * ROW_HEIGHT) {
            int next = clamp(scrollOffset - (int) Math.signum(scrollY), 0, maxScroll);
            if (next != scrollOffset) {
                scrollOffset = next;
                rebuildWidgets();
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void exchange(SkillPageExchange.Offer offer) {
        RpgNetworkBridge.sendToServer(new ExchangeSkillPagePacket(instructorId, offer.entry().skillId()));
    }

    private boolean canExchange(SkillPageExchange.Offer offer) {
        Player player = Minecraft.getInstance().player;
        return player != null && isStageUnlocked(offer) && SkillPageExchange.hasEnough(player, offer);
    }

    private boolean isStageUnlocked(SkillPageExchange.Offer offer) {
        return SkillPageExchange.canLearn(Minecraft.getInstance().player, offer);
    }

    private int countPages(SkillPageExchange.Offer offer) {
        Player player = Minecraft.getInstance().player;
        return player == null ? 0 : SkillPageExchange.countPages(player, offer.pageType());
    }

    private int countEssence() {
        Player player = Minecraft.getInstance().player;
        return player == null ? 0 : SkillEssenceRules.countSkillEssence(player);
    }

    private Component skillName(String skillId) {
        int colon = skillId.indexOf(':');
        String path = colon >= 0 ? skillId.substring(colon + 1) : skillId;
        return Component.translatable("skill.yichederrpg." + path);
    }

    private String skillNameString(SkillPageExchange.Offer offer) {
        return skillName(offer.entry().skillId()).getString();
    }

    private int rarityColor(SkillPageExchange.Offer offer) {
        return switch (offer.entry().rarity()) {
            case COMMON -> 0xFFFFFFFF;
            case UNCOMMON -> 0xFF55AA55;
            case RARE -> 0xFF5555FF;
            case EPIC -> 0xFFAA33AA;
            case LEGENDARY -> 0xFFFFAA00;
        };
    }

    private void refreshOffers() {
        offers = SkillPageExchange.offersForStage(instructorClass, playerClass, selectedStageTab).stream()
                .filter(this::matchesFilter)
                .sorted(selectedSort.comparator(this))
                .toList();
    }

    private void selectStage(int stage) {
        if (selectedStageTab == stage) {
            return;
        }
        selectedStageTab = stage;
        scrollOffset = 0;
        rebuildWidgets();
    }

    private void selectFilter(ShopFilter filter) {
        if (selectedFilter == filter) {
            return;
        }
        selectedFilter = filter;
        scrollOffset = 0;
        rebuildWidgets();
    }

    private boolean matchesFilter(SkillPageExchange.Offer offer) {
        return switch (selectedFilter) {
            case ALL -> true;
            case CAN_EXCHANGE -> canExchange(offer);
            case LEARNED -> SkillClientData.hasLearned(offer.entry().skillId());
            case CURRENT_WEAPON -> currentWeaponCanUse(offer);
        };
    }

    private boolean currentWeaponCanUse(SkillPageExchange.Offer offer) {
        Player player = Minecraft.getInstance().player;
        Skill skill = RPGSystemAPI.getSkillAPI()
                .flatMap(api -> api.getSkill(offer.entry().skillId()))
                .orElse(null);
        return player != null && skill != null && SkillWeaponRequirementHelper.canUseCurrentWeapon(player, skill);
    }

    private SkillStatus skillStatus(SkillPageExchange.Offer offer) {
        Skill skill = RPGSystemAPI.getSkillAPI()
                .flatMap(api -> api.getSkill(offer.entry().skillId()))
                .orElse(null);
        if (!isStageUnlocked(offer)) {
            return new SkillStatus(Component.translatable("skill_learning.yichederrpg.action_locked"),
                    TEXT_LOCKED);
        }
        int learnedLevel = SkillClientData.getLevel(offer.entry().skillId());
        if (learnedLevel <= 0) {
            return new SkillStatus(Component.translatable("screen.yichederrpg.skill_page_shop.status.new_skill"),
                    TEXT_GREEN);
        }
        int maxAllowed = SkillClassRequirementHelper.maxLevelFor(com.yichede.yichederrpg.progression.LifeProgressionClient.rank(), skill);
        int maxLevel = skill == null ? learnedLevel : Math.min(skill.getMaxLevel(), Math.max(1, maxAllowed));
        if (skill != null && learnedLevel < skill.getMaxLevel() && learnedLevel >= maxLevel) {
            return new SkillStatus(Component.translatable("skill_learning.yichederrpg.rank_cap_short", maxLevel), TEXT_GOLD);
        }
        if (learnedLevel >= maxLevel) {
            return new SkillStatus(Component.translatable("screen.yichederrpg.skill_page_shop.status.maxed", learnedLevel),
                    TEXT_GOLD);
        }
        int requiredBooks = SkillUpgradeRules.booksRequired(learnedLevel);
        int requiredUses = SkillUpgradeRules.usesRequired(skill, learnedLevel);
        int requiredEssence = SkillEssenceRules.upgradeCost(skill, learnedLevel);
        int books = Math.min(SkillClientData.getBooksUsed(offer.entry().skillId()), requiredBooks);
        int uses = Math.min(SkillClientData.getUsageCount(offer.entry().skillId()), requiredUses);
        int essence = Math.min(countEssence(), requiredEssence);
        boolean ready = books >= requiredBooks && uses >= requiredUses && essence >= requiredEssence;
        if (ready) {
            return new SkillStatus(Component.translatable("screen.yichederrpg.skill_page_shop.status.upgrade_ready",
                    learnedLevel, learnedLevel + 1), TEXT_GREEN);
        }
        if (requiredEssence <= 0) {
            return new SkillStatus(Component.translatable("screen.yichederrpg.skill_page_shop.status.upgrade_progress_no_essence",
                    learnedLevel, books, requiredBooks, uses, requiredUses), TEXT_MUTED);
        }
        return new SkillStatus(Component.translatable("screen.yichederrpg.skill_page_shop.status.upgrade_progress",
                learnedLevel, books, requiredBooks, uses, requiredUses, essence, requiredEssence), TEXT_MUTED);
    }

    private void cycleSort() {
        selectedSort = selectedSort.next();
        scrollOffset = 0;
        rebuildWidgets();
    }

    private Component sortButtonLabel() {
        return Component.translatable("screen.yichederrpg.skill_page_shop.sort_button", selectedSort.label());
    }

    private Component instructorDisplayName() {
        if (ClassQuestManager.SKILL_INSTRUCTOR_NPC_TYPE.equals(instructorId)) {
            return Component.translatable("npc.yichederrpg.skill_instructor");
        }
        return instructorClass.displayName();
    }

    private void renderSelectedTabFrame(GuiGraphics graphics) {
        int gap = 4;
        int tabW = Math.max(66, (panelW - 44 - gap * (SHOP_STAGES.length - 1)) / SHOP_STAGES.length);
        int tabY = panelY + 44;
        int tabX = panelX + 22;
        for (int i = 0; i < SHOP_STAGES.length; i++) {
            if (SHOP_STAGES[i] != selectedStageTab) {
                continue;
            }
            int x = tabX + i * (tabW + gap);
            graphics.fill(x - 2, tabY - 2, x + tabW + 2, tabY + 22, 0xFFB37A19);
            graphics.fill(x - 1, tabY - 1, x + tabW + 1, tabY + 21, 0xFFFFE0A3);
            return;
        }
    }

    private void renderSelectedFilterFrame(GuiGraphics graphics) {
        ShopFilter[] filters = ShopFilter.values();
        int gap = 4;
        int filterW = Math.max(66, (panelW - 44 - gap * (filters.length - 1)) / filters.length);
        int filterY = panelY + 68;
        int filterX = panelX + 22;
        for (int i = 0; i < filters.length; i++) {
            if (filters[i] != selectedFilter) {
                continue;
            }
            int x = filterX + i * (filterW + gap);
            graphics.fill(x - 2, filterY - 2, x + filterW + 2, filterY + 22, 0xFF6F8A2A);
            graphics.fill(x - 1, filterY - 1, x + filterW + 1, filterY + 21, 0xFFDCE8A3);
            return;
        }
    }

    private Component tabLabel(int stage) {
        return Component.translatable("skill_learning.yichederrpg.catalog." + stage);
    }

    private static int defaultStageFor(PlayerClass playerClass) {
        var player = Minecraft.getInstance().player;
        return com.yichede.yichederrpg.skill.SkillLearningRules.catalogGroup(player == null ? 1 : player.experienceLevel);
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

    private enum ShopFilter {
        ALL("screen.yichederrpg.skill_page_shop.filter.all"),
        CAN_EXCHANGE("screen.yichederrpg.skill_page_shop.filter.can_exchange"),
        LEARNED("screen.yichederrpg.skill_page_shop.filter.learned"),
        CURRENT_WEAPON("screen.yichederrpg.skill_page_shop.filter.current_weapon");

        private final String translationKey;

        ShopFilter(String translationKey) {
            this.translationKey = translationKey;
        }

        Component label() {
            return Component.translatable(translationKey);
        }
    }

    private enum ShopSort {
        RARITY("screen.yichederrpg.skill_page_shop.sort.rarity"),
        NAME("screen.yichederrpg.skill_page_shop.sort.name"),
        COST("screen.yichederrpg.skill_page_shop.sort.cost");

        private final String translationKey;

        ShopSort(String translationKey) {
            this.translationKey = translationKey;
        }

        Component label() {
            return Component.translatable(translationKey);
        }

        ShopSort next() {
            ShopSort[] values = values();
            return values[(ordinal() + 1) % values.length];
        }

        Comparator<SkillPageExchange.Offer> comparator(SkillPageExchangeScreen screen) {
            return switch (this) {
                case RARITY -> Comparator
                        .comparingInt((SkillPageExchange.Offer offer) -> offer.entry().rarity().ordinal())
                        .thenComparing(screen::skillNameString);
                case NAME -> Comparator.comparing(screen::skillNameString);
                case COST -> Comparator
                        .comparingInt((SkillPageExchange.Offer offer) -> offer.cost().pageCost())
                        .thenComparingInt(offer -> offer.cost().essenceCost())
                        .thenComparing(screen::skillNameString);
            };
        }
    }

    private record RowButton(Button button, SkillPageExchange.Offer offer) {}

    private record SkillStatus(Component label, int color) {}
}
