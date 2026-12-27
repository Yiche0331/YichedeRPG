package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.alchemy.AlchemyFurnaceTier;
import com.yichede.yichederrpg.alchemy.AlchemyPillType;
import com.yichede.yichederrpg.alchemy.AlchemyRecipe;
import com.yichede.yichederrpg.alchemy.AlchemyRecipeRegistry;
import com.yichede.yichederrpg.blockentity.AlchemyFurnaceBlockEntity;
import com.yichede.yichederrpg.item.AlchemyFormulaItem;
import com.yichede.yichederrpg.menu.AlchemyFurnaceMenu;
import com.yichede.yichederrpg.network.packet.InjectAlchemyManaPacket;
import com.yichede.yichederrpg.network.packet.SwitchAlchemyStorageRingPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import com.yichede.yichederrpg.client.gui.RpgContainerScreenBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class AlchemyFurnaceScreen extends RpgContainerScreenBridge<AlchemyFurnaceMenu> {
    private static final Component TITLE = Component.literal("\u7149\u4e39\u7210");
    private static final Component INJECT_MANA = Component.literal("\u6ce8\u5165MP");
    private static final Component FORMULA = Component.literal("\u4e39\u65b9");
    private static final Component INGREDIENTS = Component.literal("\u85e5\u6750");
    private static final Component OPTIONALS = Component.literal("\u8f14\u6750");
    private static final Component ADVANCED = Component.literal("\u9032\u968e");
    private static final Component HERB_RING = Component.literal("\u9748\u8349\u7d0d\u6212");
    private static final Component PILL_RING = Component.literal("\u4e39\u85e5\u7d0d\u6212");
    private static final Component RING_MISSING = Component.literal("\u672a\u651c\u5e36");
    private static final Component PREVIOUS_RING = Component.literal("<");
    private static final Component NEXT_RING = Component.literal(">");
    private static final int BG = 0xFFE1D2AE;
    private static final int PANEL = 0xFFC8B68F;
    private static final int PANEL_DARK = 0xFF8F7A54;
    private static final int BORDER_DARK = 0xFF2B1D0D;
    private static final int BORDER_LIGHT = 0xFFF4E7C7;
    private static final int TEXT_DARK = 0xFF2E2417;
    private static final int TEXT_MUTED = 0xFF675638;
    private static final int TEXT_GOLD = 0xFFA16416;
    private static final int TEXT_GREEN = 0xFF287A36;
    private static final int TEXT_RED = 0xFFB02E25;
    private static final int PROGRESS_BG = 0xFF5C4B32;
    private static final int PROGRESS_FILL = 0xFF33A06F;
    private static final int MP_FILL = 0xFF2C83C6;
    private static final int ADVANCED_PANEL_X = 266;
    private static final int ADVANCED_PANEL_Y = 18;
    private static final int ADVANCED_PANEL_WIDTH = 84;
    private static final int ADVANCED_PANEL_HEIGHT = 118;
    private static final int ADVANCED_LIST_ROWS = 4;

    private Button injectButton;
    private Button herbPrevButton;
    private Button herbNextButton;
    private Button pillPrevButton;
    private Button pillNextButton;
    private int scrollOffset;
    private int ingredientScrollOffset;
    private String ingredientScrollKey = "";

    public AlchemyFurnaceScreen(AlchemyFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, TITLE, 360, 360);
    }

    @Override
    protected void init() {
        super.init();
        updateLayout();
        this.injectButton = Button.builder(INJECT_MANA, button -> injectMana())
                .bounds(this.leftPos + 192, this.topPos + 92, 58, 18)
                .build();
        addRenderableWidget(this.injectButton);
        this.herbPrevButton = Button.builder(PREVIOUS_RING, button -> switchStorageRing(true, -1))
                .bounds(this.leftPos + 126, this.topPos + 229, 14, 14)
                .build();
        this.herbNextButton = Button.builder(NEXT_RING, button -> switchStorageRing(true, 1))
                .bounds(this.leftPos + 144, this.topPos + 229, 14, 14)
                .build();
        this.pillPrevButton = Button.builder(PREVIOUS_RING, button -> switchStorageRing(false, -1))
                .bounds(this.leftPos + 300, this.topPos + 229, 14, 14)
                .build();
        this.pillNextButton = Button.builder(NEXT_RING, button -> switchStorageRing(false, 1))
                .bounds(this.leftPos + 318, this.topPos + 229, 14, 14)
                .build();
        addRenderableWidget(this.herbPrevButton);
        addRenderableWidget(this.herbNextButton);
        addRenderableWidget(this.pillPrevButton);
        addRenderableWidget(this.pillNextButton);
        updateButtonState();
    }

    @Override
    public void containerTick() {
        super.containerTick();
        updateLayout();
        updateButtonState();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        updateLayout();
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

        drawPanel(graphics, x + 10, y + 18, 84, 118);
        drawPanel(graphics, x + 96, y + 18, 58, 118);
        drawPanel(graphics, x + 164, y + 18, 98, 118);
        drawPanel(graphics, x + ADVANCED_PANEL_X, y + ADVANCED_PANEL_Y, ADVANCED_PANEL_WIDTH, ADVANCED_PANEL_HEIGHT);
        drawPanel(graphics, x + 42, y + 137, 176, 90);
        drawPanel(graphics, x + 10, y + 228, 168, 128);
        drawPanel(graphics, x + 184, y + 228, 168, 128);

        for (int i = 0; i < this.menu.slots.size(); i++) {
            Slot slot = this.menu.slots.get(i);
            if (!slot.isActive()) {
                continue;
            }
            if (i < AlchemyFurnaceBlockEntity.SLOT_COUNT) {
                drawSlot(graphics, x + slot.x - 1, y + slot.y - 1);
                if (!this.menu.isAlchemySlotActive(slot.getContainerSlot())) {
                    graphics.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xAA4A4235);
                }
            } else {
                drawSlot(graphics, x + slot.x - 1, y + slot.y - 1);
                if (this.menu.isStorageMenuSlot(i) && this.menu.isStorageMenuSlotLocked(i)) {
                    drawLockedSlot(graphics, x + slot.x, y + slot.y);
                }
            }
        }

        drawProgress(graphics, x + 170, y + 28, 80, 10, progressPercent(), PROGRESS_FILL);
        drawProgress(graphics, x + 170, y + 44, 80, 8, mpBoostPercent(), MP_FILL);
        drawScrollBar(graphics);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        drawCenteredNoShadow(graphics, TITLE, this.imageWidth / 2, 6, TEXT_DARK);
        graphics.drawString(this.font, Component.literal(tierName()), 168, 18, tierColor(), false);
        graphics.drawString(this.font, FORMULA, 16, 18, TEXT_GOLD, false);
        graphics.drawString(this.font, INGREDIENTS, 18, 49, TEXT_GOLD, false);
        graphics.drawString(this.font, OPTIONALS, 104, 49, TEXT_GOLD, false);

        graphics.drawString(this.font, Component.literal("\u9032\u5ea6 " + progressPercent() + "%"), 170, 60, TEXT_DARK, false);
        graphics.drawString(this.font, Component.literal(progressDetailText()), 170, 72, TEXT_MUTED, false);
        graphics.drawString(this.font, Component.literal("MP " + mpBoostPercent() + "% / 60%"), 170, 84, TEXT_MUTED, false);
        graphics.drawString(this.font, Component.literal("\u71c3\u6599 " + fuelPercent() + "%"), 170, 112, TEXT_MUTED, false);
        graphics.drawString(this.font, statusText(), 170, 122, statusColor(), false);
        renderAdvancedInfo(graphics);
        graphics.drawString(this.font, this.playerInventoryTitle, 44, 136, TEXT_DARK, false);
        graphics.drawString(this.font, HERB_RING, 14, 231, TEXT_GOLD, false);
        graphics.drawString(this.font, PILL_RING, 188, 231, TEXT_GOLD, false);
        if (!this.menu.hasHerbStorageRing()) {
            graphics.drawString(this.font, RING_MISSING, 99, 231, TEXT_MUTED, false);
        } else {
            graphics.drawString(this.font, ringPageText(this.menu.herbStorageSelectedIndex(), this.menu.herbStorageCount()),
                    96, 231, TEXT_MUTED, false);
        }
        if (!this.menu.hasPillStorageRing()) {
            graphics.drawString(this.font, RING_MISSING, 273, 231, TEXT_MUTED, false);
        } else {
            graphics.drawString(this.font, ringPageText(this.menu.pillStorageSelectedIndex(), this.menu.pillStorageCount()),
                    270, 231, TEXT_MUTED, false);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (isMouseOverAdvancedPanel(mouseX, mouseY)) {
            int maxIngredientScroll = maxIngredientScroll();
            if (maxIngredientScroll > 0) {
                int direction = scrollY > 0 ? -1 : 1;
                this.ingredientScrollOffset = Math.max(0,
                        Math.min(maxIngredientScroll, this.ingredientScrollOffset + direction));
                return true;
            }
        }

        int maxScroll = maxScroll();
        if (maxScroll <= 0) {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        int direction = scrollY > 0 ? -1 : 1;
        int next = Math.max(0, Math.min(maxScroll, this.scrollOffset + direction * 18));
        if (next != this.scrollOffset) {
            this.scrollOffset = next;
            updateLayout();
            return true;
        }
        return true;
    }

    private void drawPanel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, PANEL);
        graphics.fill(x, y, x + width, y + 1, BORDER_LIGHT);
        graphics.fill(x, y, x + 1, y + height, BORDER_LIGHT);
        graphics.fill(x, y + height - 1, x + width, y + height, PANEL_DARK);
        graphics.fill(x + width - 1, y, x + width, y + height, PANEL_DARK);
    }

    private void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF4D3D28);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFFD9C89E);
        graphics.fill(x + 2, y + 2, x + 16, y + 16, 0xFFB9A77C);
    }

    private void drawLockedSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 16, y + 16, 0xAA3B3326);
        graphics.fill(x + 4, y + 7, x + 12, y + 9, 0xFFD8C58D);
        graphics.fill(x + 7, y + 4, x + 9, y + 12, 0xFFD8C58D);
    }

    private void drawProgress(GuiGraphics graphics, int x, int y, int width, int height, int percent, int color) {
        int fill = Math.max(0, Math.min(width - 2, (width - 2) * percent / 100));
        graphics.fill(x, y, x + width, y + height, BORDER_DARK);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, PROGRESS_BG);
        if (fill > 0) {
            graphics.fill(x + 1, y + 1, x + 1 + fill, y + height - 1, color);
        }
    }

    private void drawScrollBar(GuiGraphics graphics) {
        int maxScroll = maxScroll();
        if (maxScroll <= 0) {
            return;
        }
        int trackX = this.leftPos + this.imageWidth - 7;
        int trackTop = 6;
        int trackHeight = Math.max(24, this.height - 12);
        graphics.fill(trackX, trackTop, trackX + 3, trackTop + trackHeight, 0x662B1D0D);
        int thumbHeight = Math.max(20, trackHeight * this.height / (this.imageHeight + 8));
        int thumbY = trackTop + (trackHeight - thumbHeight) * this.scrollOffset / maxScroll;
        graphics.fill(trackX - 1, thumbY, trackX + 4, thumbY + thumbHeight, 0xCCF4E7C7);
    }

    private void drawCenteredNoShadow(GuiGraphics graphics, Component text, int centerX, int y, int color) {
        graphics.drawString(this.font, text, centerX - this.font.width(text) / 2, y, color, false);
    }

    private void renderAdvancedInfo(GuiGraphics graphics) {
        int x = ADVANCED_PANEL_X + 4;
        int y = 22;
        int width = ADVANCED_PANEL_WIDTH - 8;
        graphics.drawString(this.font, ADVANCED, x, y, TEXT_GOLD, false);
        y += 11;

        Optional<AlchemyPillType> typeOptional = currentFormulaType();
        if (typeOptional.isEmpty()) {
            drawFit(graphics, "\u672a\u653e\u5165\u4e39\u65b9", x, y, width, TEXT_MUTED);
            drawFit(graphics, "\u4e39\u7210 " + furnaceDamageText(), x, y + 12, width, TEXT_MUTED);
            return;
        }

        AlchemyPillType type = typeOptional.get();
        ItemStack formula = this.menu.getAlchemyStack(AlchemyFurnaceBlockEntity.SLOT_FORMULA);
        Optional<AlchemyRecipe> recipeOptional = AlchemyRecipeRegistry.get(type);
        drawFit(graphics, type.displayName(), x, y, width, TEXT_DARK);
        y += 10;
        drawFit(graphics, type.tier().displayName() + " / " + formulaDurabilityText(formula), x, y, width, TEXT_MUTED);
        y += 10;
        drawFit(graphics, "\u4e39\u7210 " + furnaceDamageText(), x, y, width, damageColor());
        y += 10;

        if (recipeOptional.isEmpty()) {
            drawFit(graphics, "\u7121\u53ef\u7528\u914d\u65b9", x, y, width, TEXT_RED);
            return;
        }

        AlchemyRecipe recipe = recipeOptional.get();
        int batchCount = availableBatches(recipe);
        int seconds = Math.max(1, (int) Math.ceil(recipe.baseTicks() / currentTier().speedMultiplier() / 20.0D));
        List<IngredientStatus> ingredientStatuses = ingredientStatuses(recipe);
        List<IngredientStatus> missingIngredients = missingIngredients(ingredientStatuses);
        boolean showingMissing = !missingIngredients.isEmpty();
        drawFit(graphics, "\u53ef\u7149 " + batchCount + " \u6279", x, y, width, batchCount > 0 ? TEXT_GREEN : TEXT_RED);
        y += 10;
        drawFit(graphics, "\u57fa\u790e " + seconds + "s", x, y, width, TEXT_MUTED);
        y += 10;
        if (showingMissing) {
            drawFit(graphics, "\u7f3a\u5c11", x, y, width, TEXT_RED);
            y += 10;
            syncIngredientScroll(type.id() + ":missing", missingIngredients.size());
            drawIngredientRows(graphics, missingIngredients, x, y, width, ADVANCED_LIST_ROWS, TEXT_RED);
            return;
        }
        drawFit(graphics, "\u6750\u6599\u9f4a\u5168", x, y, width, TEXT_GREEN);
        y += 10;
        syncIngredientScroll(type.id() + ":all", ingredientStatuses.size());
        drawIngredientRows(graphics, ingredientStatuses, x, y, width, ADVANCED_LIST_ROWS, TEXT_DARK);
    }

    private void drawIngredientRows(GuiGraphics graphics, List<IngredientStatus> ingredients, int x, int y,
                                    int width, int maxRows, int defaultColor) {
        int start = Math.max(0, Math.min(Math.max(0, ingredients.size() - maxRows), this.ingredientScrollOffset));
        int end = Math.min(ingredients.size(), start + maxRows);
        int textWidth = ingredients.size() > maxRows ? width - 5 : width;
        for (int i = start; i < end; i++) {
            IngredientStatus ingredient = ingredients.get(i);
            String name = new ItemStack(ingredient.item()).getHoverName().getString();
            int color = ingredient.owned() >= ingredient.required() ? defaultColor : TEXT_RED;
            drawFit(graphics, name + " " + ingredient.owned() + "/" + ingredient.required(), x, y, textWidth, color);
            y += 10;
        }
        drawIngredientListScrollBar(graphics, x + width - 3, y - maxRows * 10, maxRows * 10 - 1,
                ingredients.size(), maxRows);
    }

    private void drawIngredientListScrollBar(GuiGraphics graphics, int x, int y, int height, int totalRows, int visibleRows) {
        int maxScroll = Math.max(0, totalRows - visibleRows);
        if (maxScroll <= 0) {
            return;
        }
        graphics.fill(x, y, x + 2, y + height, 0x55302010);
        int thumbHeight = Math.max(8, height * visibleRows / totalRows);
        int thumbY = y + (height - thumbHeight) * this.ingredientScrollOffset / maxScroll;
        graphics.fill(x - 1, thumbY, x + 3, thumbY + thumbHeight, 0xCCF4E7C7);
    }

    private void drawFit(GuiGraphics graphics, String text, int x, int y, int width, int color) {
        graphics.drawString(this.font, this.font.plainSubstrByWidth(text, width), x, y, color, false);
    }

    private Optional<AlchemyPillType> currentFormulaType() {
        ItemStack formula = this.menu.getAlchemyStack(AlchemyFurnaceBlockEntity.SLOT_FORMULA);
        if (formula.getItem() instanceof AlchemyFormulaItem formulaItem) {
            return Optional.of(formulaItem.type());
        }
        return Optional.empty();
    }

    private Map<Item, Integer> countActiveIngredients() {
        Map<Item, Integer> counts = new HashMap<>();
        int end = AlchemyFurnaceBlockEntity.INGREDIENT_START + this.menu.activeIngredientSlots();
        for (int slot = AlchemyFurnaceBlockEntity.INGREDIENT_START; slot < end; slot++) {
            ItemStack stack = this.menu.getAlchemyStack(slot);
            if (!stack.isEmpty()) {
                counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
            }
        }
        return counts;
    }

    private int availableBatches(AlchemyRecipe recipe) {
        Map<Item, Integer> counts = countActiveIngredients();
        int batches = Integer.MAX_VALUE;
        for (AlchemyRecipe.Entry entry : recipe.ingredients()) {
            batches = Math.min(batches, counts.getOrDefault(entry.item(), 0) / entry.count());
        }
        return batches == Integer.MAX_VALUE ? 0 : batches;
    }

    private List<IngredientStatus> ingredientStatuses(AlchemyRecipe recipe) {
        Map<Item, Integer> counts = countActiveIngredients();
        List<IngredientStatus> result = new ArrayList<>();
        for (AlchemyRecipe.Entry entry : recipe.ingredients()) {
            result.add(new IngredientStatus(entry.item(), counts.getOrDefault(entry.item(), 0), entry.count()));
        }
        return result;
    }

    private List<IngredientStatus> missingIngredients(List<IngredientStatus> ingredients) {
        List<IngredientStatus> result = new ArrayList<>();
        for (IngredientStatus ingredient : ingredients) {
            if (ingredient.owned() < ingredient.required()) {
                result.add(ingredient);
            }
        }
        return result;
    }

    private void syncIngredientScroll(String key, int rowCount) {
        if (!this.ingredientScrollKey.equals(key)) {
            this.ingredientScrollKey = key;
            this.ingredientScrollOffset = 0;
        }
        this.ingredientScrollOffset = Math.max(0,
                Math.min(Math.max(0, rowCount - ADVANCED_LIST_ROWS), this.ingredientScrollOffset));
    }

    private int maxIngredientScroll() {
        Optional<AlchemyPillType> typeOptional = currentFormulaType();
        if (typeOptional.isEmpty()) {
            return 0;
        }
        Optional<AlchemyRecipe> recipeOptional = AlchemyRecipeRegistry.get(typeOptional.get());
        if (recipeOptional.isEmpty()) {
            return 0;
        }
        List<IngredientStatus> ingredients = ingredientStatuses(recipeOptional.get());
        List<IngredientStatus> missing = missingIngredients(ingredients);
        List<IngredientStatus> rows = missing.isEmpty() ? ingredients : missing;
        syncIngredientScroll(typeOptional.get().id() + (missing.isEmpty() ? ":all" : ":missing"), rows.size());
        return Math.max(0, rows.size() - ADVANCED_LIST_ROWS);
    }

    private boolean isMouseOverAdvancedPanel(double mouseX, double mouseY) {
        int x = this.leftPos + ADVANCED_PANEL_X;
        int y = this.topPos + ADVANCED_PANEL_Y;
        return mouseX >= x && mouseX < x + ADVANCED_PANEL_WIDTH
                && mouseY >= y && mouseY < y + ADVANCED_PANEL_HEIGHT;
    }

    private record IngredientStatus(Item item, int owned, int required) {
    }

    private String formulaDurabilityText(ItemStack formula) {
        if (formula.isEmpty() || !formula.isDamageableItem()) {
            return "\u7121\u8010\u4e45";
        }
        return (formula.getMaxDamage() - formula.getDamageValue()) + "/" + formula.getMaxDamage();
    }

    private String furnaceDamageText() {
        return switch (Math.max(0, Math.min(3, this.menu.furnaceDamage()))) {
            case 1 -> "\u8f15\u88c2 1/3";
            case 2 -> "\u88c2\u640d 2/3";
            case 3 -> "\u5371\u6025 3/3";
            default -> "\u5b8c\u597d";
        };
    }

    private int damageColor() {
        return switch (Math.max(0, Math.min(3, this.menu.furnaceDamage()))) {
            case 1 -> TEXT_GOLD;
            case 2, 3 -> TEXT_RED;
            default -> TEXT_GREEN;
        };
    }

    private int progressPercent() {
        int total = this.menu.totalTicks();
        if (total <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(100, this.menu.progress() * 100 / total));
    }

    private int mpBoostPercent() {
        int total = this.menu.totalTicks();
        if (total <= 0) {
            return 0;
        }
        int maxBoost = Math.max(1, (int) Math.floor(total * 0.60D));
        return Math.max(0, Math.min(60, this.menu.mpBoostUsed() * 60 / maxBoost));
    }

    private int fuelPercent() {
        int maxFuel = this.menu.maxFuelTicks();
        if (maxFuel <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(100, this.menu.fuelTicks() * 100 / maxFuel));
    }

    private String formatRemainingSeconds() {
        int total = this.menu.totalTicks();
        if (total <= 0) {
            return "0s";
        }
        int ticks = Math.max(0, total - this.menu.progress());
        return (int) Math.ceil(ticks / 20.0D) + "s";
    }

    private String progressDetailText() {
        if (this.menu.status() == AlchemyFurnaceBlockEntity.STATUS_TRIBULATION) {
            return "\u5b8c\u6574\u5ea6 " + Math.max(0, Math.min(100, this.menu.tribulationIntegrity())) + "%";
        }
        return "\u5269\u9918 " + formatRemainingSeconds();
    }

    private Component statusText() {
        return switch (this.menu.status()) {
            case AlchemyFurnaceBlockEntity.STATUS_CRAFTING -> Component.literal("\u7149\u88fd\u4e2d");
            case AlchemyFurnaceBlockEntity.STATUS_NO_FORMULA -> Component.literal("\u9700\u8981\u4e39\u65b9");
            case AlchemyFurnaceBlockEntity.STATUS_UNSUPPORTED -> Component.literal("\u4e39\u7210\u968e\u7d1a\u4e0d\u8db3");
            case AlchemyFurnaceBlockEntity.STATUS_MISSING_MATERIALS -> Component.literal("\u6750\u6599\u4e0d\u8db3");
            case AlchemyFurnaceBlockEntity.STATUS_OUTPUT_FULL -> Component.literal("\u7522\u7269\u683c\u5df2\u6eff");
            case AlchemyFurnaceBlockEntity.STATUS_TRIBULATION -> Component.literal("\u96f7\u52ab\u4e2d");
            case AlchemyFurnaceBlockEntity.STATUS_NO_FUEL -> Component.literal("\u9700\u8981\u9748\u77f3\u71c3\u6599");
            default -> Component.literal("\u5f85\u6a5f");
        };
    }

    private int statusColor() {
        return switch (this.menu.status()) {
            case AlchemyFurnaceBlockEntity.STATUS_CRAFTING -> TEXT_GREEN;
            case AlchemyFurnaceBlockEntity.STATUS_TRIBULATION -> 0xFF2C83C6;
            case AlchemyFurnaceBlockEntity.STATUS_IDLE -> TEXT_MUTED;
            case AlchemyFurnaceBlockEntity.STATUS_NO_FUEL -> TEXT_GOLD;
            default -> TEXT_RED;
        };
    }

    private String tierName() {
        return currentTier().displayName();
    }

    private AlchemyFurnaceTier currentTier() {
        AlchemyFurnaceTier[] values = AlchemyFurnaceTier.values();
        int ordinal = Math.max(0, Math.min(values.length - 1, this.menu.tierOrdinal()));
        return values[ordinal];
    }

    private int tierColor() {
        return switch (currentTier()) {
            case ROUGH -> 0xFF5F5F5F;
            case BRONZE -> 0xFFA76726;
            case BLACK_IRON -> 0xFF333333;
            case SPIRIT -> 0xFF188FA3;
            case HEAVENLY -> 0xFF9B4AC7;
            case CHAOS -> 0xFF6F35D0;
        };
    }

    private void updateButtonState() {
        if (this.injectButton != null) {
            this.injectButton.active = this.menu.isCrafting() && mpBoostPercent() < 60;
            this.injectButton.setX(this.leftPos + 192);
            this.injectButton.setY(this.topPos + 92);
        }
        updateRingButton(this.herbPrevButton, this.leftPos + 126, this.topPos + 229, this.menu.herbStorageCount() > 1);
        updateRingButton(this.herbNextButton, this.leftPos + 144, this.topPos + 229, this.menu.herbStorageCount() > 1);
        updateRingButton(this.pillPrevButton, this.leftPos + 300, this.topPos + 229, this.menu.pillStorageCount() > 1);
        updateRingButton(this.pillNextButton, this.leftPos + 318, this.topPos + 229, this.menu.pillStorageCount() > 1);
    }

    private void updateRingButton(Button button, int x, int y, boolean enabled) {
        if (button == null) {
            return;
        }
        button.setX(x);
        button.setY(y);
        button.active = enabled;
        button.setVisible(enabled);
    }

    private void updateLayout() {
        this.leftPos = (this.width - this.imageWidth) / 2;
        int maxScroll = maxScroll();
        this.scrollOffset = Math.max(0, Math.min(maxScroll, this.scrollOffset));
        if (maxScroll > 0) {
            this.topPos = 4 - this.scrollOffset;
        } else {
            this.topPos = (this.height - this.imageHeight) / 2;
        }
        updateButtonState();
    }

    private int maxScroll() {
        return Math.max(0, this.imageHeight + 8 - this.height);
    }

    private void injectMana() {
        if (Minecraft.getInstance().player == null || Minecraft.getInstance().getConnection() == null) {
            return;
        }
        RpgNetworkBridge.sendToServer(new InjectAlchemyManaPacket());
    }

    private void switchStorageRing(boolean herbRing, int direction) {
        if (Minecraft.getInstance().player == null || Minecraft.getInstance().getConnection() == null) {
            return;
        }
        RpgNetworkBridge.sendToServer(new SwitchAlchemyStorageRingPacket(herbRing, direction));
    }

    private String ringPageText(int selectedIndex, int count) {
        if (count <= 0) {
            return "";
        }
        int current = Math.max(1, Math.min(count, selectedIndex + 1));
        return current + "/" + count;
    }
}
