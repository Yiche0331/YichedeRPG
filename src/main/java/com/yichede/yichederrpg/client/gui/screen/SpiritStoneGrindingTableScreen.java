package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.blockentity.SpiritStoneGrindingTableBlockEntity;
import com.yichede.yichederrpg.menu.SpiritStoneGrindingTableMenu;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.SpiritWorkshopScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritStoneGrindingTableScreen extends SpiritWorkshopScreen<SpiritStoneGrindingTableMenu> {
    private static final int BG = 0xFF142B2B;
    private static final int TEXT = 0xFFE4EEE4;
    private static final int TEXT_MUTED = 0xFFAAC5B9;
    private static final int TEXT_GREEN = 0xFF7FE0AF;
    private static final int TEXT_RED = 0xFFFF9885;
    private static final int TEXT_GOLD = 0xFFE1C383;
    private static final int PLAYER_INVENTORY_X = 35;
    private static final int PLAYER_INVENTORY_Y = 145;
    private static final int HOTBAR_Y = 203;

    public SpiritStoneGrindingTableScreen(SpiritStoneGrindingTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 232, 226);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        drawWorkshopBackdrop(graphics, x, y);

        drawPanel(graphics, x + 12, y + 18, 78, 90);
        drawPanel(graphics, x + 98, y + 18, 122, 90);
        drawPanel(graphics, x + 12, y + 112, 208, 20);

        drawSlot(graphics, x + 48, y + 42);
        drawSlot(graphics, x + 173, y + 33);
        drawSlot(graphics, x + 155, y + 64);
        drawSlot(graphics, x + 191, y + 64);
        drawSlot(graphics, x + 48, y + 82);

        int barX = x + 105;
        drawBar(graphics, barX, y + 45, 52, 10, menu.progressWidth(50), 0xFF58BFAE);
        drawBar(graphics, barX, y + 73, 42, 8, menu.fuelWidth(40), 0xFFD0A33D);

        drawPlayerInventorySlots(graphics, x + PLAYER_INVENTORY_X - 1, y + PLAYER_INVENTORY_Y - 1);
        drawPlayerInventorySlots(graphics, x + PLAYER_INVENTORY_X - 1, y + HOTBAR_Y - 1, 1);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, TEXT, false);
        drawCentered(graphics, Component.translatable("screen.yichederrpg.spirit_stone_grinding_table.input"), 51, 24, TEXT_GOLD);
        drawCentered(graphics, Component.translatable("screen.yichederrpg.spirit_stone_grinding_table.fuel"), 51, 68, TEXT_GOLD);
        drawCentered(graphics, Component.translatable("screen.yichederrpg.spirit_stone_grinding_table.output"), 176, 24, TEXT_GOLD);
        graphics.drawString(font, Component.translatable("screen.yichederrpg.spirit_stone_grinding_table.status"), 20, 118, TEXT_MUTED, false);
        graphics.drawString(font, statusText(), 54, 118, statusColor(), false);
        graphics.drawString(font, playerInventoryTitle, PLAYER_INVENTORY_X, 136, TEXT, false);
    }

    private Component statusText() {
        return switch (menu.status()) {
            case SpiritStoneGrindingTableBlockEntity.STATUS_GRINDING ->
                    Component.translatable("screen.yichederrpg.spirit_stone_grinding_table.grinding", grindingTargetName());
            case SpiritStoneGrindingTableBlockEntity.STATUS_OUTPUT_FULL ->
                    Component.translatable("screen.yichederrpg.spirit_stone_grinding_table.output_full");
            case SpiritStoneGrindingTableBlockEntity.STATUS_MISSING_STONE ->
                    Component.translatable("screen.yichederrpg.spirit_stone_grinding_table.need_stone");
            case SpiritStoneGrindingTableBlockEntity.STATUS_MISSING_FUEL ->
                    Component.translatable("screen.yichederrpg.spirit_stone_grinding_table.need_fuel");
            default -> Component.translatable("screen.yichederrpg.spirit_stone_grinding_table.idle");
        };
    }

    private Component tierName() {
        return Component.translatable("screen.yichederrpg.spirit_stone_grinding_table.tier." + menu.currentTier().id());
    }

    private Component grindingTargetName() {
        ItemStack input = menu.getSlot(SpiritStoneGrindingTableBlockEntity.SLOT_INPUT).getItem();
        if (input.is(Items.SULFUR) || input.is(Items.SULFUR_SPIKE) || input.is(Items.CINNABAR)) {
            return input.getHoverName();
        }
        return tierName();
    }

    private int statusColor() {
        return switch (menu.status()) {
            case SpiritStoneGrindingTableBlockEntity.STATUS_GRINDING -> TEXT_GREEN;
            case SpiritStoneGrindingTableBlockEntity.STATUS_MISSING_FUEL -> TEXT_GOLD;
            case SpiritStoneGrindingTableBlockEntity.STATUS_MISSING_STONE,
                 SpiritStoneGrindingTableBlockEntity.STATUS_OUTPUT_FULL -> TEXT_RED;
            default -> TEXT;
        };
    }
}
