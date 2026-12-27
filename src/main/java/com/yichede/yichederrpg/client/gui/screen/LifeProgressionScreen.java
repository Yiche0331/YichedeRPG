package com.yichede.yichederrpg.client.gui.screen;

import com.yichede.yichederrpg.client.gui.GuiGraphics;
import com.yichede.yichederrpg.client.gui.RpgScreenBridge;
import com.yichede.yichederrpg.network.packet.RequestLifeBreakthroughPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.progression.*;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import com.yichede.yichederrpg.skill.SkillLearningRules;
import java.util.Comparator;
import java.util.Locale;

/** Read-only server snapshot, with one explicit server-authoritative breakthrough action. */
public final class LifeProgressionScreen extends RpgScreenBridge {
    private final Screen parent;
    private Button start;
    private int x, y, w, h, scroll, maxScroll;
    private LifeRank previewRank;
    private java.util.List<java.util.Map.Entry<String, Integer>> nextSkills = java.util.List.of();
    public LifeProgressionScreen(Screen parent) {
        super(Component.translatable("life_growth.yichederrpg.title")); this.parent = parent;
    }
    @Override protected void init() {
        w = Math.min(440, width - 20); h = Math.min(292, height - 32);
        x = (width - w) / 2; y = (height - h) / 2;
        start = addRenderableWidget(Button.builder(Component.translatable("life_growth.yichederrpg.start"), b -> {
            RpgNetworkBridge.sendToServer(new RequestLifeBreakthroughPacket(LifeProgressionClient.rank().ordinal()));
            start.active = false;
        }).bounds(x + 12, y + h - 27, (w - 32) / 2, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> onClose())
                .bounds(x + 20 + (w - 32) / 2, y + h - 27, (w - 32) / 2, 20).build());
        tick();
    }
    @Override public void tick() {
        if (minecraft == null || minecraft.player == null || start == null) return;
        start.active = LifeGrowthRules.ready(LifeProgressionClient.rank(), minecraft.player.experienceLevel,
                LifeProgressionClient.reserve()) && LifeProgressionClient.trialTicks() == 0
                && LifeProgression.channelRejection(minecraft.player).isEmpty()
                && LifeProgression.heldMaterials(minecraft.player, LifeProgressionClient.rank())
                    >= LifeProgression.materialCount(LifeProgressionClient.rank());
    }
    @Override public void onClose() { com.yichede.yichederrpg.client.RpgClientBridge.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        scroll = Math.clamp(scroll - (int) (vertical * 18), 0, maxScroll); return true;
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
        graphics.fill(x, y, x + w, y + h, 0xF014222A);
        graphics.fill(x, y, x + w, y + 1, 0xFF6CD7D3);
        graphics.drawCenteredString(font, title, width / 2, y + 8, 0xFFF2D89F);
        if (minecraft == null || minecraft.player == null) return;
        var rank = LifeProgressionClient.rank();
        if (previewRank != rank) {
            previewRank = rank;
            nextSkills = rank.hasNext() ? SkillLearningRules.levels().entrySet().stream()
                    .filter(entry -> SkillLearningRules.rank(entry.getKey()) == rank.next())
                    .sorted(Comparator.<java.util.Map.Entry<String, Integer>>comparingInt(java.util.Map.Entry::getValue)
                            .thenComparing(java.util.Map.Entry::getKey)).toList() : java.util.List.of();
        }
        int level = minecraft.player.experienceLevel;
        long reserve = LifeProgressionClient.reserve();
        double progress = LifeGrowthRules.rankProgress(rank, level, minecraft.player.experienceProgress, reserve);
        int top = y + 26 - scroll;
        graphics.enableScissor(x + 8, y + 24, x + w - 8, y + h - 34);
        for (var pixel : com.yichede.yichederrpg.effect.BreakthroughVisuals.badge(rank))
            graphics.fill(x + 14 + pixel.x(), top + pixel.y(), x + 15 + pixel.x(), top + pixel.y() + 1, pixel.color());
        int rankTextY = top + 3;
        for (var row : font.split(Component.translatable("life_growth.yichederrpg.level",
                Component.translatable(rank.translationKey()), level), Math.max(1, w - 50))) {
            graphics.drawString(font, row, x + 36, rankTextY, 0xFFFFFFFF, false);
            rankTextY += 12;
        }
        top = Math.max(top + 19, rankTextY + 3);
        top = line(graphics, Component.translatable("life_growth.yichederrpg.rank_progress", String.format(Locale.ROOT, "%.1f", progress * 100)), top, 0xFF90E6DA);
        graphics.fill(x + 14, top, x + w - 14, top + 8, 0xFF081218);
        graphics.fill(x + 15, top + 1, x + 15 + (int) ((w - 30) * progress), top + 7, 0xFF43B8A8);
        top += 16;
        if (level >= LifeRank.MAX_LEVEL) {
            top = line(graphics, Component.translatable("life_growth.yichederrpg.max_level"), top, 0xFFF2D89F);
        } else if (rank.hasNext()) {
            top = line(graphics, Component.translatable("life_growth.yichederrpg.next", Component.translatable(rank.next().translationKey()), rank.next().firstLevel()), top, 0xFFF2D89F);
            top = line(graphics, Component.translatable("life_growth.yichederrpg.material", LifeProgression.materialCount(rank),
                    Component.translatable(LifeProgression.material(rank).getDescriptionId())), top, 0xFFFFFFFF);
            int held = LifeProgression.heldMaterials(minecraft.player, rank);
            int needed = LifeProgression.materialCount(rank);
            top = line(graphics, Component.translatable("life_growth.yichederrpg.material_inventory", held, needed,
                    Math.max(0, needed - held)), top, held >= needed ? 0xFF90E6DA : 0xFFFF9999);
            String rejection = LifeProgression.channelRejection(minecraft.player);
            if (!rejection.isEmpty()) top = line(graphics, Component.translatable("life_growth.yichederrpg." + rejection), top, 0xFFFF9999);
            String status = LifeGrowthRules.ready(rank, level, reserve) ? "ready" : "not_ready";
            top = line(graphics, Component.translatable("life_growth.yichederrpg." + status), top, 0xFF90E6DA);
            if (LifeProgressionClient.trialTicks() > 0) top = line(graphics,
                    Component.translatable("life_growth.yichederrpg.channel", (LifeProgressionClient.trialTicks() + 19) / 20), top, 0xFFF2D89F);
            top = line(graphics, Component.translatable("life_growth.yichederrpg.reserve", reserve, LifeGrowthRules.reserveLimit(rank)), top, 0xFFB6C7CC);
            top = line(graphics, Component.translatable("life_growth.yichederrpg.instructions"), top + 5, 0xFFB6C7CC);
        }
        top = line(graphics, Component.translatable("life_growth.yichederrpg.preview"), top + 8, 0xFFB6C7CC);
        if (rank.hasNext()) {
            top = line(graphics, Component.translatable("life_growth.yichederrpg.next_training_cap", rank.next().ordinal() + 1), top, 0xFFF2D89F);
            top = line(graphics, Component.translatable("life_growth.yichederrpg.unlock_header"), top, 0xFFF2D89F);
            for (var entry : nextSkills) {
                String path = entry.getKey().substring(entry.getKey().indexOf(':') + 1);
                top = line(graphics, Component.translatable("life_growth.yichederrpg.unlock_entry", entry.getValue(),
                        Component.translatable("skill.yichederrpg." + path)), top, 0xFFB6C7CC);
            }
        }
        graphics.disableScissor();
        maxScroll = Math.max(0, top + scroll - (y + h - 34));
        scroll = Math.min(scroll, maxScroll);
        renderWidgets(graphics, mouseX, mouseY, partialTick);
    }
    private int line(GuiGraphics graphics, Component value, int top, int color) {
        for (var row : font.split(value, w - 28)) { graphics.drawString(font, row, x + 14, top, color, false); top += 12; }
        return top + 3;
    }
}
