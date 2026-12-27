package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.refine.RefineStoneType;
import com.yichede.yichederrpg.equipment.ElytraFusionHelper;
import com.yichede.yichederrpg.equipment.EquipmentProgression;
import com.yichede.yichederrpg.item.HerbStorageItem;
import com.yichede.yichederrpg.item.PillFormulaStorageItem;
import com.yichede.yichederrpg.item.RefineStoneItem;
import com.yichede.yichederrpg.item.SpaceRingItem;
import com.yichede.yichederrpg.menu.RefineMasterMenu;
import com.yichede.yichederrpg.network.packet.StartFusionPacket;
import com.yichede.yichederrpg.network.packet.StartRefinePacket;
import com.yichede.yichederrpg.network.packet.StartRefineTransferPacket;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import com.yichede.yichederrpg.client.gui.RpgContainerScreenBridge;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class RefineMasterScreen extends RpgContainerScreenBridge<RefineMasterMenu> {

    private static final Component TITLE = Component.translatable("screen.yichederrpg.refine.title");
    private static final Component START_LABEL = Component.translatable("screen.yichederrpg.refine.start");
    private static final Component FUSION_START_LABEL = Component.translatable("screen.yichederrpg.fusion.start");
    private static final Component STORAGE_START_LABEL = Component.literal("\u5347\u7d1a");
    private static final Component TRANSFER_START_LABEL = Component.translatable("screen.yichederrpg.refine_transfer.start");
    private static final Component REFINE_TAB_LABEL = Component.translatable("screen.yichederrpg.refine.tab_refine");
    private static final Component TRANSFER_TAB_LABEL = Component.translatable("screen.yichederrpg.refine.tab_transfer");
    private static final Component FUSION_TAB_LABEL = Component.translatable("screen.yichederrpg.refine.tab_fusion");
    private static final Component STORAGE_TAB_LABEL = Component.literal("\u7d0d\u6212");
    private static final Identifier GUI_TEXTURE = Identifier.fromNamespaceAndPath(
            "yichederrpg", "textures/gui/container/refine_master.png");
    private static final Identifier VANILLA_SMITHING = Identifier.withDefaultNamespace(
            "textures/gui/container/smithing.png");
    private static final int TEXT_COLOR = 0xFF404040;
    private static final int SUCCESS_COLOR = 0xFF2F8F2F;
    private static final int FAILED_COLOR = 0xFFC03030;
    private static final int RATE_BOX_BORDER = 0xFF2A2A2A;
    private static final int RATE_BOX_BG = 0xFFE2E2E2;
    private static final int RATE_BOX_HIGHLIGHT = 0xFFFFFFFF;
    private static final int RATE_BOX_SHADOW = 0xFF8A8A8A;
    private static final int ACTION_BUTTON_X = 132;
    private static final int ACTION_BUTTON_Y = 47;
    private static final int ACTION_BUTTON_WIDTH = 36;
    private static final int RATE_BOX_WIDTH = 58;
    private static final int RATE_BOX_HEIGHT = 16;
    private static final int RATE_BOX_X = ACTION_BUTTON_X + ACTION_BUTTON_WIDTH - RATE_BOX_WIDTH;
    private static final int RATE_BOX_Y = ACTION_BUTTON_Y - RATE_BOX_HEIGHT - 3;
    private enum Tab {
        REFINE,
        TRANSFER,
        FUSION,
        STORAGE
    }

    private Button refineButton;
    private Button refineTabButton;
    private Button transferTabButton;
    private Button fusionTabButton;
    private Button storageTabButton;
    private Tab activeTab = Tab.REFINE;

    public RefineMasterScreen(RefineMasterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, TITLE, 176, 166);
    }

    @Override
    protected void init() {
        super.init();
        int tabGap = 2;
        int tabWidth = 40;
        int tabY = Math.max(2, this.topPos - 22);
        int tabX = this.leftPos + (this.imageWidth - tabWidth * 4 - tabGap * 3) / 2;
        this.refineTabButton = Button.builder(REFINE_TAB_LABEL, button -> setTab(Tab.REFINE))
                .bounds(tabX, tabY, tabWidth, 18)
                .build();
        this.transferTabButton = Button.builder(TRANSFER_TAB_LABEL, button -> setTab(Tab.TRANSFER))
                .bounds(tabX + tabWidth + tabGap, tabY, tabWidth, 18)
                .build();
        this.fusionTabButton = Button.builder(FUSION_TAB_LABEL, button -> setTab(Tab.FUSION))
                .bounds(tabX + (tabWidth + tabGap) * 2, tabY, tabWidth, 18)
                .build();
        this.storageTabButton = Button.builder(STORAGE_TAB_LABEL, button -> setTab(Tab.STORAGE))
                .bounds(tabX + (tabWidth + tabGap) * 3, tabY, tabWidth, 18)
                .build();
        this.refineButton = Button.builder(START_LABEL, button -> startRefine())
                .bounds(this.leftPos + ACTION_BUTTON_X, this.topPos + ACTION_BUTTON_Y, ACTION_BUTTON_WIDTH, 18)
                .build();
        addRenderableWidget(this.refineTabButton);
        addRenderableWidget(this.transferTabButton);
        addRenderableWidget(this.fusionTabButton);
        addRenderableWidget(this.storageTabButton);
        addRenderableWidget(this.refineButton);
        updateTabButtons();
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.render(guiGraphics, mouseX, mouseY, partialTicks);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTicks, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        guiGraphics.blit(GUI_TEXTURE, x, y, 0.0F, 0.0F, this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);
        guiGraphics.blit(VANILLA_SMITHING, x + 52, y + 6, 7.0F, 7.0F, 30, 31, 256, 256);
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, 8, 6, TEXT_COLOR, false);
        if (activeTab == Tab.FUSION) {
            renderFusionLabels(guiGraphics);
            return;
        }
        if (activeTab == Tab.TRANSFER) {
            renderTransferLabels(guiGraphics);
            return;
        }
        if (activeTab == Tab.STORAGE) {
            renderStorageLabels(guiGraphics);
            return;
        }

        ItemStack equipment = this.menu.getEquipmentStack();
        renderSuccessRateBadge(guiGraphics, (int) getMenu().getTargetSuccessRate());

        RPGSystemAPI.getRefineAPI().ifPresent(api -> {
            if (!equipment.isEmpty() && api.canRefine(equipment)) {
                int currentLevel = api.getRefineLevel(equipment);
                int targetLevel = currentLevel + 1;
                if (targetLevel <= api.getMaxRefineLevel()) {
                    RefineStoneType required = RefineStoneType.getRequiredType(targetLevel);
                    int count = countRequiredStone(required);
                    Component requiredText = Component.translatable("screen.yichederrpg.refine.required_stone",
                            stoneName(required), count);
                    guiGraphics.drawString(this.font, requiredText, 8, 66, TEXT_COLOR, false);

                    int nextStableLevel = api.getNextStableRefineLevel(currentLevel);
                    Component safeText = nextStableLevel > 0
                            ? Component.translatable("screen.yichederrpg.refine.safe_level", nextStableLevel)
                            : Component.translatable("screen.yichederrpg.refine.highest_safe_level",
                                    api.getHighestStableRefineLevel());
                    guiGraphics.drawString(this.font, safeText, 8, 76, TEXT_COLOR, false);
                    return;
                }

                Component maxLevelText = Component.translatable("screen.yichederrpg.refine.level_max", currentLevel);
                guiGraphics.drawString(this.font, maxLevelText, 8, 76, FAILED_COLOR, false);
                return;
            }

            Component safeText = Component.translatable("screen.yichederrpg.refine.safe_level",
                    api.getNextStableRefineLevel(0));
            guiGraphics.drawString(this.font, safeText, 8, 76, TEXT_COLOR, false);
        });

        if (this.menu.getLastResult() == RefineMasterMenu.RESULT_SUCCESS) {
            Component resultText = Component.translatable("screen.yichederrpg.refine.result_success",
                    this.menu.getLastResultLevel());
            guiGraphics.drawString(this.font, resultText, 104, 20, SUCCESS_COLOR, false);
        } else if (this.menu.getLastResult() == RefineMasterMenu.RESULT_FAILED) {
            Component resultText = Component.translatable("screen.yichederrpg.refine.result_failed");
            guiGraphics.drawString(this.font, resultText, 104, 20, FAILED_COLOR, false);
        }
    }

    private void renderFusionLabels(GuiGraphics guiGraphics) {
        renderSuccessRateBadge(guiGraphics, 80);
        guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.fusion.slot_armor"), 20, 38, TEXT_COLOR, false);
        guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.fusion.slot_elytra"), 57, 38, TEXT_COLOR, false);
        guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.fusion.hint_success"), 8, 66, SUCCESS_COLOR, false);
        guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.fusion.hint_fail_1"), 8, 76, FAILED_COLOR, false);

        if (this.menu.getLastResult() == RefineMasterMenu.RESULT_SUCCESS) {
            guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.fusion.result_success"), 104, 20, SUCCESS_COLOR, false);
        } else if (this.menu.getLastResult() == RefineMasterMenu.RESULT_FAILED) {
            guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.fusion.result_failed"), 104, 20, FAILED_COLOR, false);
        }
    }

    private void renderTransferLabels(GuiGraphics guiGraphics) {
        renderRateBadge(guiGraphics, Component.translatable("screen.yichederrpg.refine_transfer.retain_label"), "60%", 60);
        guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.refine_transfer.slot_source"), 18, 38, TEXT_COLOR, false);
        guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.refine_transfer.slot_target"), 54, 38, TEXT_COLOR, false);
        guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.refine_transfer.slot_scroll"), 82, 38, TEXT_COLOR, false);

        ItemStack source = this.menu.getTransferSourceStack();
        ItemStack target = this.menu.getTransferTargetStack();
        ItemStack scroll = this.menu.getTransferScrollStack();
        RPGSystemAPI.getRefineAPI().ifPresent(api -> {
            if (source.isEmpty()) {
                guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.refine_transfer.need_source"),
                        8, 66, FAILED_COLOR, false);
                return;
            }
            if (!api.canRefine(source)) {
                guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.refine_transfer.invalid_source"),
                        8, 66, FAILED_COLOR, false);
                return;
            }
            if (target.isEmpty()) {
                guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.refine_transfer.need_target"),
                        8, 66, FAILED_COLOR, false);
                return;
            }
            if (!api.canRefine(target)) {
                guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.refine_transfer.invalid_target"),
                        8, 66, FAILED_COLOR, false);
                return;
            }
            if (isClassStarterReward(source) || isClassStarterReward(target)) {
                guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.refine_transfer.class_starter_blocked"),
                        8, 66, FAILED_COLOR, false);
                return;
            }
            if (scroll.isEmpty() || !scroll.is(ModItems.REFINE_TRANSFER_SCROLL.get())) {
                guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.refine_transfer.need_scroll"),
                        8, 66, FAILED_COLOR, false);
                return;
            }

            int sourceLevel = api.getRefineLevel(source);
            int targetLevel = api.getRefineLevel(target);
            int transferredLevel = transferResultLevel(sourceLevel, api.getMaxRefineLevel());
            if (sourceLevel <= 0 || transferredLevel <= 0) {
                guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.refine_transfer.source_too_low"),
                        8, 66, FAILED_COLOR, false);
                return;
            }
            guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.refine_transfer.preview",
                    sourceLevel, transferredLevel), 8, 64, TEXT_COLOR, false);
            int color = targetLevel < transferredLevel ? SUCCESS_COLOR : FAILED_COLOR;
            guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.refine_transfer.target_current",
                    targetLevel), 8, 74, color, false);
        });

        if (this.menu.getLastResult() == RefineMasterMenu.RESULT_SUCCESS) {
            guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.refine_transfer.result_success",
                    this.menu.getLastResultLevel()), 104, 20, SUCCESS_COLOR, false);
        } else if (this.menu.getLastResult() == RefineMasterMenu.RESULT_FAILED) {
            guiGraphics.drawString(this.font, Component.translatable("screen.yichederrpg.refine_transfer.result_failed"),
                    104, 20, FAILED_COLOR, false);
        }
    }

    private void renderStorageLabels(GuiGraphics guiGraphics) {
        renderSuccessRateBadge(guiGraphics, this.menu.getHerbStorageSuccessRate());
        guiGraphics.drawString(this.font, Component.literal("\u653e\u5165\u7d0d\u6212"), 20, 38, TEXT_COLOR, false);

        ItemStack ring = this.menu.getEquipmentStack();
        if (ring.isEmpty()) {
            guiGraphics.drawString(this.font, Component.literal("\u9700\u8981\u653e\u5165\u53ef\u5347\u7d1a\u7684\u6212\u6307\u3002"), 8, 66, FAILED_COLOR, false);
        } else if (!isStorageRing(ring)) {
            guiGraphics.drawString(this.font, Component.literal("\u53ea\u80fd\u5347\u7d1a\u7d0d\u6212\u6216\u7a7a\u9593\u6212\u6307\u3002"), 8, 66, FAILED_COLOR, false);
        } else if (isStorageRingMaxTier(ring)) {
            guiGraphics.drawString(this.font, Component.literal("\u5df2\u9054\u6700\u9ad8\u968e\u3002"), 8, 66, SUCCESS_COLOR, false);
        } else {
            int tier = this.menu.getHerbStorageTier();
            int cost = this.menu.getHerbStorageUpgradeCost();
            int owned = countSpaceStones();
            guiGraphics.drawString(this.font, Component.literal((tier + 1) + "\u968e "
                    + this.menu.getHerbStorageSlotCount() + "\u683c -> " + (tier + 2) + "\u968e "
                    + this.menu.getHerbStorageNextSlotCount() + "\u683c"), 8, 64, TEXT_COLOR, false);
            guiGraphics.drawString(this.font, Component.literal("\u7a7a\u9593\u77f3 " + owned + " / " + cost
                            + "  \u5931\u6557\u7dad\u6301\u539f\u6a23"),
                    8, 74, owned >= cost ? SUCCESS_COLOR : FAILED_COLOR, false);
        }

        if (this.menu.getLastResult() == RefineMasterMenu.RESULT_SUCCESS) {
            guiGraphics.drawString(this.font, Component.literal("\u5347\u7d1a\u6210\u529f"), 104, 20, SUCCESS_COLOR, false);
        } else if (this.menu.getLastResult() == RefineMasterMenu.RESULT_FAILED) {
            guiGraphics.drawString(this.font, Component.literal("\u5347\u7d1a\u5931\u6557"), 104, 20, FAILED_COLOR, false);
        }
    }

    private void renderSuccessRateBadge(GuiGraphics guiGraphics, int successRate) {
        int rate = Math.max(0, Math.min(100, successRate));
        renderRateBadge(guiGraphics, Component.translatable("screen.yichederrpg.refine.success_label"), rate + "%", rate);
    }

    private void renderRateBadge(GuiGraphics guiGraphics, Component label, String value, int fillRate) {
        int rate = Math.max(0, Math.min(100, fillRate));
        int x = RATE_BOX_X;
        int y = RATE_BOX_Y;
        int width = RATE_BOX_WIDTH;
        int height = RATE_BOX_HEIGHT;
        int progressWidth = Math.max(0, (width - 4) * rate / 100);
        int rateColor = getSuccessRateColor(rate);

        guiGraphics.fill(x, y, x + width, y + height, RATE_BOX_BORDER);
        guiGraphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, RATE_BOX_BG);
        guiGraphics.fill(x + 1, y + 1, x + width - 1, y + 2, RATE_BOX_HIGHLIGHT);
        guiGraphics.fill(x + 1, y + height - 2, x + width - 1, y + height - 1, RATE_BOX_SHADOW);
        if (progressWidth > 0) {
            guiGraphics.fill(x + 2, y + height - 4, x + 2 + progressWidth, y + height - 2, rateColor);
        }

        int labelX = x + 4;
        int valueX = x + width - 4 - this.font.width(value);
        int textY = y + 4;
        guiGraphics.drawString(this.font, label, labelX, textY, TEXT_COLOR, false);
        guiGraphics.drawString(this.font, value, valueX, textY, rateColor, false);
    }

    private int getSuccessRateColor(int successRate) {
        if (successRate >= 70) {
            return SUCCESS_COLOR;
        }
        if (successRate >= 35) {
            return 0xFFD17A00;
        }
        return FAILED_COLOR;
    }

    @Override
    public void containerTick() {
        super.containerTick();
        this.refineButton.active = switch (activeTab) {
            case REFINE -> isReadyToRefine();
            case TRANSFER -> isReadyToTransfer();
            case FUSION -> isReadyToFuse();
            case STORAGE -> isReadyToUpgradeStorage();
        };
        this.refineButton.setMessage(switch (activeTab) {
            case REFINE -> START_LABEL;
            case TRANSFER -> TRANSFER_START_LABEL;
            case FUSION -> FUSION_START_LABEL;
            case STORAGE -> STORAGE_START_LABEL;
        });
        updateTabButtons();
    }

    private void setTab(Tab tab) {
        this.activeTab = tab;
        updateTabButtons();
    }

    private void updateTabButtons() {
        if (this.refineTabButton != null) {
            this.refineTabButton.active = activeTab != Tab.REFINE;
        }
        if (this.transferTabButton != null) {
            this.transferTabButton.active = activeTab != Tab.TRANSFER;
        }
        if (this.fusionTabButton != null) {
            this.fusionTabButton.active = activeTab != Tab.FUSION;
        }
        if (this.storageTabButton != null) {
            this.storageTabButton.active = activeTab != Tab.STORAGE;
        }
    }

    private boolean isReadyToRefine() {
        RefineMasterMenu menu = this.menu;
        ItemStack equipment = menu.getEquipmentStack();
        if (equipment.isEmpty()) {
            return false;
        }
        return RPGSystemAPI.getRefineAPI().map(api -> {
            if (!api.canRefine(equipment)) {
                return false;
            }
            int targetLevel = api.getRefineLevel(equipment) + 1;
            if (targetLevel > api.getMaxRefineLevel()) {
                return false;
            }
            RefineStoneType required = RefineStoneType.getRequiredType(targetLevel);
            return countRequiredStone(required) > 0;
        }).orElse(false);
    }

    private boolean isReadyToFuse() {
        ItemStack armor = this.menu.getEquipmentStack();
        ItemStack elytra = this.menu.getFusionElytraStack();
        return ElytraFusionHelper.isFusionTarget(armor)
                && !ElytraFusionHelper.isFused(armor)
                && !elytra.isEmpty()
                && elytra.is(Items.ELYTRA);
    }

    private boolean isReadyToTransfer() {
        ItemStack source = this.menu.getTransferSourceStack();
        ItemStack target = this.menu.getTransferTargetStack();
        ItemStack scroll = this.menu.getTransferScrollStack();
        if (source.isEmpty() || target.isEmpty() || scroll.isEmpty() || !scroll.is(ModItems.REFINE_TRANSFER_SCROLL.get())) {
            return false;
        }
        if (isClassStarterReward(source) || isClassStarterReward(target)) {
            return false;
        }
        return RPGSystemAPI.getRefineAPI().map(api -> {
            if (!api.canRefine(source) || !api.canRefine(target)) {
                return false;
            }
            int sourceLevel = api.getRefineLevel(source);
            int transferredLevel = transferResultLevel(sourceLevel, api.getMaxRefineLevel());
            return sourceLevel > 0 && transferredLevel > 0 && api.getRefineLevel(target) < transferredLevel;
        }).orElse(false);
    }

    private boolean isReadyToUpgradeStorage() {
        if (Minecraft.getInstance().player == null) {
            return false;
        }
        ItemStack ring = this.menu.getEquipmentStack();
        if (!isStorageRing(ring) || isStorageRingMaxTier(ring)) {
            return false;
        }
        return Minecraft.getInstance().player.getAbilities().instabuild
                || countSpaceStones() >= this.menu.getHerbStorageUpgradeCost();
    }

    private boolean isStorageRing(ItemStack ring) {
        return ring.is(ModItems.SPIRIT_HERB_RING.get())
                || ring.is(ModItems.ALCHEMY_STORAGE_RING.get())
                || ring.is(ModItems.SPACE_RING.get());
    }

    private boolean isStorageRingMaxTier(ItemStack ring) {
        if (ring.is(ModItems.ALCHEMY_STORAGE_RING.get())) {
            return PillFormulaStorageItem.getTier(ring) >= PillFormulaStorageItem.MAX_TIER;
        }
        if (ring.is(ModItems.SPACE_RING.get())) {
            return SpaceRingItem.getTier(ring) >= SpaceRingItem.MAX_TIER;
        }
        return ring.is(ModItems.SPIRIT_HERB_RING.get()) && HerbStorageItem.getTier(ring) >= HerbStorageItem.MAX_TIER;
    }

    private int countRequiredStone(RefineStoneType required) {
        if (Minecraft.getInstance().player == null) {
            return 0;
        }
        int count = 0;
        for (ItemStack stack : Minecraft.getInstance().player.getInventory().getNonEquipmentItems()) {
            if (stack.getItem() instanceof RefineStoneItem refineStone && refineStone.getType() == required) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private int countSpaceStones() {
        if (Minecraft.getInstance().player == null) {
            return 0;
        }
        int count = 0;
        Inventory inventory = Minecraft.getInstance().player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(ModItems.SPACE_STONE.get())) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private int transferResultLevel(int sourceLevel, int maxLevel) {
        return Math.max(0, Math.min(maxLevel, (int) Math.floor(sourceLevel * 0.60D)));
    }

    private boolean isClassStarterReward(ItemStack stack) {
        String setId = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.SET_ID, "");
        return EquipmentProgression.isFirstJobStarterSetId(setId);
    }

    private Component stoneName(RefineStoneType type) {
        return switch (type) {
            case NORMAL -> Component.translatable("item.yichederrpg.refine_stone_normal");
            case ADVANCED -> Component.translatable("item.yichederrpg.refine_stone_advanced");
            case PREMIUM -> Component.translatable("item.yichederrpg.refine_stone_premium");
            case LEGENDARY -> Component.translatable("item.yichederrpg.refine_stone_legendary");
        };
    }

    private void startRefine() {
        if (Minecraft.getInstance().player == null || Minecraft.getInstance().getConnection() == null) {
            return;
        }
        if (activeTab == Tab.FUSION) {
            RpgNetworkBridge.sendToServer(new StartFusionPacket());
        } else if (activeTab == Tab.TRANSFER) {
            RpgNetworkBridge.sendToServer(new StartRefineTransferPacket());
        } else {
            RpgNetworkBridge.sendToServer(new StartRefinePacket());
        }
    }
}
