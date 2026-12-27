package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.accessory.InventorySpaceRingSlot;
import com.yichede.yichederrpg.menu.LootChestMenu;
import com.yichede.yichederrpg.network.packet.LootChestActionPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import com.yichede.yichederrpg.client.gui.RpgContainerScreenBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class LootChestScreen extends RpgContainerScreenBridge<LootChestMenu> {
    private static final Component CLAIM_ALL = Component.translatable("screen.yichederrpg.loot_chest.claim_all");
    private static final Component PREVIOUS = Component.literal("<");
    private static final Component NEXT = Component.literal(">");
    private static final int BG = 0xFFE2D0A8;
    private static final int SLOT_BG = 0xFFD7C49D;
    private static final int SLOT_DARK = 0xFF4A4030;
    private static final int BORDER_DARK = 0xFF2A1A0C;
    private static final int BORDER_LIGHT = 0xFFF2E6C8;

    private Button previousButton;
    private Button nextButton;
    private Button claimAllButton;

    public LootChestScreen(LootChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 222);
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        int buttonY = this.topPos >= 24 ? this.topPos - 22 : this.topPos + 3;
        this.claimAllButton = Button.builder(CLAIM_ALL, button -> sendAction(LootChestActionPacket.CLAIM_ALL))
                .bounds(this.leftPos + 4, buttonY, 56, 18)
                .build();
        this.previousButton = Button.builder(PREVIOUS, button -> sendAction(LootChestActionPacket.PREVIOUS_PAGE))
                .bounds(this.leftPos + this.imageWidth - 48, buttonY, 20, 18)
                .build();
        this.nextButton = Button.builder(NEXT, button -> sendAction(LootChestActionPacket.NEXT_PAGE))
                .bounds(this.leftPos + this.imageWidth - 24, buttonY, 20, 18)
                .build();
        addRenderableWidget(this.claimAllButton);
        addRenderableWidget(this.previousButton);
        addRenderableWidget(this.nextButton);
    }

    @Override
    public void containerTick() {
        super.containerTick();
        this.previousButton.active = this.menu.getCurrentPage() > 0;
        this.nextButton.active = this.menu.getCurrentPage() + 1 < this.menu.getTotalPages();
        this.claimAllButton.active = this.menu.getTotalPages() > 0;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.render(graphics, mouseX, mouseY, partialTicks);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        Component page = Component.translatable(
                "screen.yichederrpg.loot_chest.page",
                this.menu.getCurrentPage() + 1,
                this.menu.getTotalPages()
        );
        graphics.drawString(this.font, page, this.titleLabelX + 74, this.titleLabelY, 0x404040, false);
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

        for (Slot slot : this.menu.slots) {
            if (slot instanceof InventorySpaceRingSlot) {
                continue;
            }
            drawSlot(graphics, x + slot.x - 1, y + slot.y - 1);
        }
    }

    private void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, SLOT_DARK);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, SLOT_BG);
        graphics.fill(x + 2, y + 2, x + 16, y + 16, 0xFFB8AA8D);
    }

    private void sendAction(int action) {
        if (Minecraft.getInstance().player == null || Minecraft.getInstance().getConnection() == null) {
            return;
        }
        RpgNetworkBridge.sendToServer(new LootChestActionPacket(action));
    }
}
