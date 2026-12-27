package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.blockentity.SpiritOreWasherBlockEntity;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.SpiritWorkshopScreen;
import com.yichede.yichederrpg.menu.SpiritOreWasherMenu;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.yichede.yichederrpg.machine.FluidSideMode;
import net.minecraft.core.Direction;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritOreWasherScreen extends SpiritWorkshopScreen<SpiritOreWasherMenu> {
    private static final int BG = 0xFF142B2B;
    private static final int PANEL = 0xFF29433F;
    private static final int DARK = 0xFF0D1D1D;
    private static final int SLOT = 0xFF182C2C;
    private static final int TEXT = 0xFFE4EEE4;
    private Button waterButton;
    private Button yieldButton;
    private Button purityButton;
    private final Button[] sideButtons = new Button[6];
    private final int[] previousSideModes = {-1,-1,-1,-1,-1,-1};

    public SpiritOreWasherScreen(SpiritOreWasherMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 272, 278);
    }

    @Override
    protected void init() {
        super.init();
        java.util.Arrays.fill(previousSideModes, -1);
        waterButton = modeButton(14, 116, 0, "screen.yichederrpg.spirit_ore_washer.water");
        yieldButton = modeButton(97, 116, 1, "screen.yichederrpg.spirit_ore_washer.yield");
        purityButton = modeButton(180, 116, 2, "screen.yichederrpg.spirit_ore_washer.purity");
        for (Direction side : Direction.values()) {
            int id = side.ordinal();
            sideButtons[id] = Button.builder(sideLabel(id), ignored -> sendSide(id))
                    .bounds(leftPos + 14 + id * 41, topPos + 140, 39, 18).build();
            addRenderableWidget(sideButtons[id]);
        }
    }

    private Button modeButton(int x, int y, int mode, String key) {
        Button button = Button.builder(Component.translatable(key), ignored -> sendMode(mode))
                .bounds(leftPos + x, topPos + y, 78, 18).build();
        addRenderableWidget(button);
        return button;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        waterButton.active = menu.mode() != 0;
        yieldButton.active = menu.mode() != 1;
        purityButton.active = menu.mode() != 2;
        for (int side = 0; side < sideButtons.length; side++) com.yichede.yichederrpg.client.gui.FluidSideButtonSupport.update(sideButtons[side], side, menu.sideMode(side), previousSideModes, FluidSideMode.INPUT);
    }

    private void sendMode(int mode) {
        if (minecraft != null && minecraft.gameMode != null)
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, mode);
    }

    private void sendSide(int side) {
        if (minecraft != null && minecraft.gameMode != null)
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, SpiritOreWasherMenu.BUTTON_SIDE_START + side);
    }

    private Component sideLabel(int sideId) { return com.yichede.yichederrpg.client.gui.FluidSideButtonSupport.label(sideId, menu.sideMode(sideId), FluidSideMode.INPUT); }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        drawWorkshopBackdrop(g, x, y);
        drawPanel(g, x + 14, y + 20, 62, 88);
        drawPanel(g, x + 84, y + 20, 106, 88);
        drawPanel(g, x + 198, y + 20, 60, 88);
        for (int r = 0; r < 2; r++) for (int c = 0; c < 2; c++)
            drawSlot(g, x + SpiritOreWasherMenu.INPUT_X + c * 18 - 1, y + SpiritOreWasherMenu.INPUT_Y + r * 18 - 1);
        for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++)
            drawSlot(g, x + SpiritOreWasherMenu.OUTPUT_X + c * 18 - 1, y + SpiritOreWasherMenu.OUTPUT_Y + r * 18 - 1);
        drawSlot(g, x + SpiritOreWasherMenu.WATER_BUCKET_X - 1, y + SpiritOreWasherMenu.FLUID_BUCKET_Y - 1);
        drawSlot(g, x + SpiritOreWasherMenu.EMPTY_BUCKET_X - 1, y + SpiritOreWasherMenu.FLUID_BUCKET_Y - 1);
        drawBar(g, x + 99, y + 78, 76, 7, menu.progressWidth(74), 0xFF55C8C2);
        drawTank(g, x + 94, y + 37, 8, 41, menu.tankHeight(39, false), 0xFF3A94D6);
        drawTank(g, x + 176, y + 37, 8, 41, menu.tankHeight(39, true), 0xFF54D9CF);
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++)
            drawSlot(g, x + SpiritOreWasherMenu.PLAYER_X + c * 18 - 1,
                    y + SpiritOreWasherMenu.PLAYER_Y + r * 18 - 1);
        for (int c = 0; c < 9; c++)
            drawSlot(g, x + SpiritOreWasherMenu.PLAYER_X + c * 18 - 1,
                    y + SpiritOreWasherMenu.PLAYER_Y + 57);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, imageWidth / 2 - font.width(title) / 2, 7, TEXT, false);
        g.drawString(font, Component.translatable("screen.yichederrpg.spirit_ore_washer.input"), 22, 27, TEXT, false);
        g.drawString(font, Component.translatable("screen.yichederrpg.spirit_ore_washer.output"), 204, 27, TEXT, false);
        g.drawString(font, Component.literal(menu.water() + "/" + menu.capacity() + " mB"), 88, 88, 0xFF82C1EE, false);
        g.drawString(font, Component.literal(menu.spirit() + "/" + menu.capacity() + " mB"), 88, 97, 0xFF74DCCC, false);
        g.drawString(font, statusText(), 14, 164, statusColor(), false);
        g.drawString(font, playerInventoryTitle, SpiritOreWasherMenu.PLAYER_X, 179, TEXT, false);
    }

    private Component statusText() {
        String suffix = switch (menu.status()) {
            case SpiritOreWasherBlockEntity.STATUS_WORKING -> "working";
            case SpiritOreWasherBlockEntity.STATUS_NO_ORE -> "no_ore";
            case SpiritOreWasherBlockEntity.STATUS_NO_FLUID -> "no_fluid";
            case SpiritOreWasherBlockEntity.STATUS_OUTPUT_FULL -> "output_full";
            case SpiritOreWasherBlockEntity.STATUS_UNSUPPORTED_MODE -> "unsupported_mode";
            default -> "idle";
        };
        return Component.translatable("screen.yichederrpg.spirit_ore_washer.status." + suffix);
    }

    private int statusColor() { return menu.status() == SpiritOreWasherBlockEntity.STATUS_WORKING ? 0xFF7FE0AF : 0xFFFF9885; }
    @Override protected void renderTooltip(GuiGraphics g, int mx, int my) {
        tankTooltip(g, mx, my, 94, 37, 8, 41, Component.translatable("block.minecraft.water"), menu.water(), menu.capacity());
        tankTooltip(g, mx, my, 176, 37, 8, 41, Component.translatable("screen.yichederrpg.workshop.spirit_liquid"), menu.spirit(), menu.capacity());
    }




}
