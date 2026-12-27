package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.client.gui.RpgScreenBridge;
import com.yichede.yichederrpg.client.handbook.AdventureHandbookEntry;
import com.yichede.yichederrpg.client.handbook.AdventureHandbookIndex;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class AdventureHandbookScreen extends RpgScreenBridge {
    private static final int PANEL = 0xF01C1813;
    private static final int PANEL_INNER = 0xF0E8D4AD;
    private static final int TEXT_DARK = 0xFF21170D;
    private static final int TEXT_MUTED = 0xFF5B4B39;
    private static final int TEXT_GOLD = 0xFF8A5A10;
    private static final int TEXT_BLUE = 0xFF2F5C78;
    private static final int TEXT_GREEN = 0xFF2F6B2F;
    private static final int ROW_H = 30;
    private static final int CATEGORY_ROW_H = 16;
    private static final int CATEGORY_MAX_ROWS = 8;
    private static final String CATEGORY_ALL = "";

    private final List<AdventureHandbookEntry> entries = new ArrayList<>();
    private final List<AdventureHandbookEntry> filteredEntries = new ArrayList<>();
    private final List<String> categories = new ArrayList<>();

    private EditBox searchBox;
    private Button categoryButton;
    private int selectedCategory;
    private int selectedIndex;
    private int listScroll;
    private int detailScroll;
    private boolean categoryMenuOpen;
    private int categoryMenuScroll;
    private int maxListScroll;
    private int maxDetailScroll;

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
    private int categoryButtonX;
    private int categoryButtonY;
    private int categoryButtonW;
    private int categoryButtonH;

    public AdventureHandbookScreen() {
        super(Component.translatable("screen.yichederrpg.adventure_handbook.title"));
    }

    @Override
    protected void init() {
        loadEntries();
        rebuildWidgets();
    }

    @Override
    protected void rebuildWidgets() {
        this.clearWidgets();
        computeLayout();

        searchBox = new EditBox(this.font, panelX + 18, panelY + 34, panelW - 36, 20,
                Component.translatable("screen.yichederrpg.adventure_handbook.search"));
        searchBox.setMaxLength(48);
        searchBox.setHint(Component.translatable("screen.yichederrpg.adventure_handbook.search"));
        searchBox.setResponder(query -> refreshFilter());
        this.addRenderableWidget(searchBox);

        categoryButtonX = panelX + 18;
        categoryButtonY = panelY + 58;
        categoryButtonW = Math.min(150, panelW / 2 - 22);
        categoryButtonH = 18;
        categoryButton = Button.builder(categoryMessage(), button -> toggleCategoryMenu())
                .bounds(categoryButtonX, categoryButtonY, categoryButtonW, categoryButtonH)
                .build();
        this.addRenderableWidget(categoryButton);

        this.addRenderableWidget(Button.builder(Component.translatable("screen.yichederrpg.adventure_handbook.reload"),
                        button -> reloadEntries())
                .bounds(panelX + panelW - 134, panelY + 58, 62, 18)
                .build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.yichederrpg.close"), button -> onClose())
                .bounds(panelX + panelW - 66, panelY + 58, 48, 18)
                .build());

        refreshFilter();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderTransparentBackground(graphics);
        drawPanel(graphics, panelX, panelY, panelW, panelH);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, panelY + 13, TEXT_DARK);
        drawList(graphics, mouseX, mouseY);
        drawDetail(graphics);
        drawFooter(graphics);
        renderWidgets(graphics, mouseX, mouseY, partialTicks);
        drawCategoryMenu(graphics, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!event.isLeftMouse()) return super.mouseClicked(event, doubleClick);
        double mouseX = event.x();
        double mouseY = event.y();
        if (categoryMenuOpen) {
            if (isInside(mouseX, mouseY, categoryButtonX, categoryButtonY, categoryButtonW, categoryButtonH)) {
                return super.mouseClicked(event, doubleClick);
            }
            if (handleCategoryMenuClick(mouseX, mouseY)) {
                return true;
            }
            closeCategoryMenu();
            return true;
        }
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        if (isInside(mouseX, mouseY, listX, listY, listW, listH)) {
            int row = ((int) mouseY - listY) / ROW_H;
            int index = listScroll + row;
            if (index >= 0 && index < filteredEntries.size()) {
                selectedIndex = index;
                detailScroll = 0;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (categoryMenuOpen && isInsideCategoryMenu(mouseX, mouseY)) {
            categoryMenuScroll = clamp(categoryMenuScroll - (int) Math.signum(scrollY), 0, maxCategoryMenuScroll());
            return true;
        }
        if (isInside(mouseX, mouseY, listX, listY, listW, listH)) {
            listScroll = clamp(listScroll - (int) Math.signum(scrollY), 0, maxListScroll);
            return true;
        }
        if (isInside(mouseX, mouseY, detailX, detailY, detailW, detailH)) {
            detailScroll = clamp(detailScroll - (int) Math.signum(scrollY) * 14, 0, maxDetailScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape()) {
            if (categoryMenuOpen) {
                closeCategoryMenu();
                return true;
            }
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    private void loadEntries() {
        entries.clear();
        entries.addAll(AdventureHandbookIndex.entries());
        categories.clear();
        categories.add(CATEGORY_ALL);
        for (AdventureHandbookEntry entry : entries) {
            if (!categories.contains(entry.category())) {
                categories.add(entry.category());
            }
        }
        selectedCategory = clamp(selectedCategory, 0, Math.max(0, categories.size() - 1));
        categoryMenuScroll = clamp(categoryMenuScroll, 0, maxCategoryMenuScroll());
    }

    private void reloadEntries() {
        AdventureHandbookIndex.reload();
        loadEntries();
        closeCategoryMenu();
        selectedIndex = 0;
        listScroll = 0;
        detailScroll = 0;
        refreshFilter();
    }

    private void refreshFilter() {
        filteredEntries.clear();
        String query = searchBox == null ? "" : searchBox.getValue().trim();
        String category = currentCategory();
        for (AdventureHandbookEntry entry : entries) {
            if (!category.isEmpty() && !entry.category().equals(category)) {
                continue;
            }
            if (entry.matches(query)) {
                filteredEntries.add(entry);
            }
        }
        maxListScroll = Math.max(0, filteredEntries.size() - Math.max(1, listH / ROW_H));
        selectedIndex = clamp(selectedIndex, 0, Math.max(0, filteredEntries.size() - 1));
        listScroll = clamp(listScroll, 0, maxListScroll);
        categoryMenuScroll = clamp(categoryMenuScroll, 0, maxCategoryMenuScroll());
        detailScroll = 0;
        if (categoryButton != null) {
            categoryButton.setMessage(categoryMessage());
        }
    }

    private void toggleCategoryMenu() {
        categoryMenuOpen = !categoryMenuOpen;
        if (categoryMenuOpen) {
            keepSelectedCategoryVisible();
        }
        if (categoryButton != null) {
            categoryButton.setMessage(categoryMessage());
        }
    }

    private void closeCategoryMenu() {
        categoryMenuOpen = false;
        if (categoryButton != null) {
            categoryButton.setMessage(categoryMessage());
        }
    }

    private void selectCategory(int index) {
        selectedCategory = clamp(index, 0, Math.max(0, categories.size() - 1));
        closeCategoryMenu();
        selectedIndex = 0;
        listScroll = 0;
        detailScroll = 0;
        refreshFilter();
    }

    private String currentCategory() {
        if (categories.isEmpty()) {
            return CATEGORY_ALL;
        }
        return categories.get(clamp(selectedCategory, 0, categories.size() - 1));
    }

    private Component categoryMessage() {
        String category = categoryLabel(currentCategory()) + (categoryMenuOpen ? " ^" : " v");
        return Component.translatable("screen.yichederrpg.adventure_handbook.category", category);
    }

    private String categoryLabel(String category) {
        return category.isEmpty()
                ? Component.translatable("screen.yichederrpg.adventure_handbook.category_all").getString()
                : category;
    }

    private void computeLayout() {
        panelW = Math.max(300, Math.min(720, this.width - 24));
        panelH = Math.max(238, Math.min(420, this.height - 24));
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;
        listX = panelX + 18;
        listY = panelY + 84;
        listW = Math.max(142, Math.min(220, panelW / 3));
        listH = panelH - 112;
        detailX = listX + listW + 12;
        detailY = listY;
        detailW = panelX + panelW - 18 - detailX;
        detailH = listH;
    }

    private void drawList(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.fill(listX, listY, listX + listW, listY + listH, 0x22000000);
        int rows = Math.max(1, listH / ROW_H);
        int end = Math.min(filteredEntries.size(), listScroll + rows);
        for (int i = listScroll; i < end; i++) {
            AdventureHandbookEntry entry = filteredEntries.get(i);
            int row = i - listScroll;
            int y = listY + row * ROW_H;
            boolean selected = i == selectedIndex;
            boolean hovered = isInside(mouseX, mouseY, listX, y, listW, ROW_H);
            int fill = selected ? 0x884F6F32 : hovered ? 0x44FFFFFF : (row % 2 == 0 ? 0x22FFFFFF : 0x16000000);
            graphics.fill(listX, y, listX + listW, y + ROW_H - 2, fill);
            renderIcon(graphics, entry.icon(), listX + 5, y + 7, 16);
            graphics.drawString(this.font, fitText(entry.title(), listW - 30), listX + 26, y + 5,
                    selected ? 0xFFFFFFFF : TEXT_DARK, false);
            graphics.drawString(this.font, fitText(entry.category(), listW - 30), listX + 26, y + 17,
                    selected ? 0xFFE8D4AD : TEXT_GOLD, false);
        }
        if (filteredEntries.isEmpty()) {
            graphics.drawString(this.font,
                    Component.translatable("screen.yichederrpg.adventure_handbook.no_result"),
                    listX + 8, listY + 10, TEXT_MUTED, false);
        }
    }

    private void drawCategoryMenu(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!categoryMenuOpen || categories.isEmpty()) {
            return;
        }
        int x = categoryMenuX();
        int y = categoryMenuY();
        int w = categoryMenuW();
        int visibleRows = visibleCategoryRows();
        int h = categoryMenuH();
        categoryMenuScroll = clamp(categoryMenuScroll, 0, maxCategoryMenuScroll());
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF3A2B18);
        graphics.fill(x, y, x + w, y + h, 0xF4E8D4AD);
        for (int row = 0; row < visibleRows; row++) {
            int index = categoryMenuScroll + row;
            if (index >= categories.size()) {
                break;
            }
            int rowY = y + 1 + row * CATEGORY_ROW_H;
            boolean selected = index == selectedCategory;
            boolean hovered = isInside(mouseX, mouseY, x + 1, rowY, w - 2, CATEGORY_ROW_H);
            int fill = selected ? 0xAA4F6F32 : hovered ? 0x55FFFFFF : (row % 2 == 0 ? 0x22FFFFFF : 0x16000000);
            graphics.fill(x + 1, rowY, x + w - 1, rowY + CATEGORY_ROW_H, fill);
            graphics.drawString(this.font, fitText(categoryLabel(categories.get(index)), w - 12),
                    x + 6, rowY + 4, selected ? 0xFFFFFFFF : TEXT_DARK, false);
        }
        if (maxCategoryMenuScroll() > 0) {
            int trackX = x + w - 4;
            int trackY = y + 2;
            int trackH = h - 4;
            int thumbH = Math.max(8, trackH * visibleRows / categories.size());
            int thumbY = trackY + (trackH - thumbH) * categoryMenuScroll / maxCategoryMenuScroll();
            graphics.fill(trackX, trackY, trackX + 2, trackY + trackH, 0x33000000);
            graphics.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, 0xAA5B4B39);
        }
    }

    private void drawDetail(GuiGraphics graphics) {
        graphics.fill(detailX, detailY, detailX + detailW, detailY + detailH, 0x22000000);
        AdventureHandbookEntry entry = selectedEntry();
        if (entry == null) {
            return;
        }
        int y = detailY + 8 - detailScroll;
        int contentStart = y;
        int bottom = detailY + detailH - 8;
        graphics.enableScissor(detailX, detailY, detailX + detailW, detailY + detailH);
        renderIcon(graphics, entry.icon(), detailX + 8, y, 24);
        drawVisibleString(graphics, fitText(entry.title(), detailW - 106), detailX + 36, y + 2, TEXT_DARK, bottom);
        String category = fitText(entry.category(), 78);
        drawVisibleString(graphics, category, detailX + detailW - 8 - this.font.width(category), y + 2, TEXT_GOLD, bottom);
        y += 30;
        y = drawWrapped(graphics, entry.summary(), detailX + 8, y, detailW - 16, TEXT_MUTED, bottom);
        y += 8;
        y = drawSection(graphics, Component.translatable("screen.yichederrpg.adventure_handbook.how_to_get"),
                entry.howToGet(), y, bottom);
        if (!entry.details().isEmpty()) {
            y += 8;
            drawVisibleString(graphics, Component.translatable("screen.yichederrpg.adventure_handbook.details").getString(),
                    detailX + 8, y, TEXT_BLUE, bottom);
            y += 12;
            for (String detail : entry.details()) {
                y = drawWrapped(graphics, "- " + detail, detailX + 8, y, detailW - 16, TEXT_DARK, bottom);
                y += 2;
            }
        }
        graphics.disableScissor();
        maxDetailScroll = Math.max(0, y - contentStart - detailH + 16);
        detailScroll = clamp(detailScroll, 0, maxDetailScroll);
    }

    private int drawSection(GuiGraphics graphics, Component title, String body, int y, int bottom) {
        drawVisibleString(graphics, title.getString(), detailX + 8, y, TEXT_BLUE, bottom);
        y += 12;
        return drawWrapped(graphics, body, detailX + 8, y, detailW - 16, TEXT_DARK, bottom);
    }

    private int drawWrapped(GuiGraphics graphics, String text, int x, int y, int width, int color, int bottom) {
        for (FormattedCharSequence line : this.font.split(Component.literal(text), width)) {
            if (y >= detailY - 10 && y <= bottom) {
                graphics.drawString(this.font, line, x, y, color, false);
            }
            y += 10;
        }
        return y;
    }

    private void drawVisibleString(GuiGraphics graphics, String text, int x, int y, int color, int bottom) {
        if (y >= detailY - 10 && y <= bottom) {
            graphics.drawString(this.font, text, x, y, color, false);
        }
    }

    private void drawFooter(GuiGraphics graphics) {
        Component count = Component.translatable("screen.yichederrpg.adventure_handbook.count",
                filteredEntries.size(), entries.size());
        graphics.drawString(this.font, count, panelX + 18, panelY + panelH - 22, TEXT_MUTED, false);
        if (maxListScroll > 0) {
            Component page = Component.translatable("screen.yichederrpg.adventure_handbook.page",
                    listScroll + 1, maxListScroll + 1);
            graphics.drawString(this.font, page, panelX + panelW - 18 - this.font.width(page),
                    panelY + panelH - 22, TEXT_MUTED, false);
        }
        if (maxDetailScroll > 0) {
            Component hint = Component.translatable("screen.yichederrpg.adventure_handbook.detail_scroll");
            int hintX = detailX;
            int countRight = panelX + 18 + this.font.width(count);
            if (hintX > countRight + 8 && hintX + this.font.width(hint) < panelX + panelW - 18) {
                graphics.drawString(this.font, hint, hintX, panelY + panelH - 22, TEXT_GREEN, false);
            }
        }
    }

    private AdventureHandbookEntry selectedEntry() {
        if (filteredEntries.isEmpty()) {
            return null;
        }
        selectedIndex = clamp(selectedIndex, 0, filteredEntries.size() - 1);
        return filteredEntries.get(selectedIndex);
    }

    private void renderIcon(GuiGraphics graphics, ItemStack icon, int x, int y, int size) {
        if (icon.isEmpty()) {
            graphics.fill(x, y, x + size, y + size, 0x33000000);
            return;
        }
        graphics.renderItem(icon, x, y);
    }

    private String fitText(String text, int width) {
        if (this.font.width(text) <= width) {
            return text;
        }
        String ellipsis = "...";
        int available = Math.max(0, width - this.font.width(ellipsis));
        return this.font.plainSubstrByWidth(text, available) + ellipsis;
    }

    private boolean handleCategoryMenuClick(double mouseX, double mouseY) {
        if (!isInsideCategoryMenu(mouseX, mouseY)) {
            return false;
        }
        int row = ((int) mouseY - categoryMenuY() - 1) / CATEGORY_ROW_H;
        if (row >= 0 && row < visibleCategoryRows()) {
            int index = categoryMenuScroll + row;
            if (index >= 0 && index < categories.size()) {
                selectCategory(index);
            }
        }
        return true;
    }

    private boolean isInsideCategoryMenu(double mouseX, double mouseY) {
        return isInside(mouseX, mouseY, categoryMenuX(), categoryMenuY(), categoryMenuW(), categoryMenuH());
    }

    private void keepSelectedCategoryVisible() {
        int visibleRows = visibleCategoryRows();
        if (selectedCategory < categoryMenuScroll) {
            categoryMenuScroll = selectedCategory;
        } else if (selectedCategory >= categoryMenuScroll + visibleRows) {
            categoryMenuScroll = selectedCategory - visibleRows + 1;
        }
        categoryMenuScroll = clamp(categoryMenuScroll, 0, maxCategoryMenuScroll());
    }

    private int categoryMenuX() {
        return categoryButtonX;
    }

    private int categoryMenuY() {
        return categoryButtonY + categoryButtonH + 2;
    }

    private int categoryMenuW() {
        return Math.max(categoryButtonW, 136);
    }

    private int categoryMenuH() {
        return visibleCategoryRows() * CATEGORY_ROW_H + 2;
    }

    private int visibleCategoryRows() {
        return Math.min(CATEGORY_MAX_ROWS, Math.max(1, categories.size()));
    }

    private int maxCategoryMenuScroll() {
        return Math.max(0, categories.size() - visibleCategoryRows());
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

    private static boolean isInside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
