package com.yichede.yichederrpg.client.gui;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.attribute.client.AttributeClientData;
import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.job.client.ClassProgressText;
import com.yichede.yichederrpg.resource.ResourceClientData;
import com.yichede.yichederrpg.party.client.PartyClientData;
import net.minecraft.client.DeltaTracker;
import java.util.List;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

@SuppressWarnings("null")
public class RPGHudOverlay {
    
    public static final Identifier HUD_LAYER = Identifier.fromNamespaceAndPath(
            YiCheDeRPG.MOD_ID, "rpg_hud");
    
    private static final int BAR_WIDTH = 81;
    private static final int BAR_HEIGHT = 9;
    private static final int EXP_WIDTH = 182; // 與原版一致
    private static final int EXP_HEIGHT = 6;
    private static final int PARTY_ENTRY_WIDTH = 136;
    private static final int PARTY_ENTRY_HEIGHT = 30;

    public static void render(GuiGraphicsExtractor graphics) {
        render(new GuiGraphics(graphics), graphics.deltaTracker());
    }
    
    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        
        if (player == null || com.yichede.yichederrpg.client.RpgClientBridge.hideGui()) {
            return;
        }
        
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        
        // 獲取資源數據
        var resourceAPI = RPGSystemAPI.getResourceAPI();
        if (resourceAPI.isEmpty()) {
            return;
        }
        
        var api = resourceAPI.get();
        
        // === 左側：HP 和 MP（在經驗條上方，原版愛心位置）===
        // 經驗條 Y 位置約為 screenHeight - 29
        // 原版愛心/飽食度 Y 位置約為 screenHeight - 39
        int centerX = screenWidth / 2;
        
        // HP 條 - 提高位置，避免與自訂經驗條重疊
        int hpBarX = centerX - 91;
        int hpBarY = screenHeight - 52; // 往上移 13px，讓出經驗條空間
        double currentHealth = api.getCurrentHealth(player);
        double maxHealth = api.getMaxHealth(player);
        renderResourceBar(graphics, hpBarX, hpBarY, currentHealth, maxHealth, 0xFFCC0000, 0xFF660000, "HP");
        
        // MP 條 - 在 HP 上方留出更大間距
        int mpBarY = hpBarY - BAR_HEIGHT - 3;
        double currentMana = ResourceClientData.getCurrentMana();
        double maxMana = ResourceClientData.getMaxMana();
        if (maxMana <= 0) {
            currentMana = api.getCurrentMana(player);
            maxMana = api.getMaxMana(player);
        }
        renderResourceBar(graphics, hpBarX, mpBarY, currentMana, maxMana, 0xFF0066CC, 0xFF003366, "MP");
        
        // === 右側：SP 和 飽食度數值（在原版飽食度位置）===
        int rightBarX = centerX + 10;
        
        // SP 條 - 與 HP 同高
        int spBarY = screenHeight - 52;
        double currentStamina = ResourceClientData.getCurrentStamina();
        double maxStamina = ResourceClientData.getMaxStamina();
        if (maxStamina <= 0) {
            currentStamina = api.getCurrentStamina(player);
            maxStamina = api.getMaxStamina(player);
        }
        renderResourceBar(graphics, rightBarX, spBarY, currentStamina, maxStamina, 0xFFCCAA00, 0xFF665500, "SP");
        
        // 飽食度數值 - 在 SP 上方，稍微拉開距離
        int hungerY = spBarY - BAR_HEIGHT - 3;
        int foodLevel = player.getFoodData().getFoodLevel();
        float saturation = player.getFoodData().getSaturationLevel();
        renderFoodBar(graphics, rightBarX, hungerY, foodLevel, saturation);
        
        // === 氧氣條（熱鍵欄左側，僅在缺氧/水中顯示）===
        renderOxygenBar(graphics, centerX, screenHeight, player);
        
        // === 技能欄（緊貼快捷欄右側）===
        renderSkillBar(graphics, screenWidth, screenHeight, centerX);

        // === 自訂經驗條（覆蓋原版位置） ===
        renderExpBar(graphics, screenWidth, screenHeight, centerX, player);

        // === 隊伍 HUD ===
        renderPartyHud(graphics, screenWidth, screenHeight);
    }
    
    private static void renderPartyHud(GuiGraphics graphics, int screenWidth, int screenHeight) {
        if (!RPGConfig.INSTANCE.partyHudEnabled.get()) return;
        if (!PartyClientData.isInParty()) return;

        List<PartyClientData.MemberInfo> members = PartyClientData.getMembers();
        if (members.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        int totalHeight = 12 + members.size() * PARTY_ENTRY_HEIGHT;
        int x = clamp(RPGConfig.INSTANCE.partyHudX.get(), 4, Math.max(4, screenWidth - PARTY_ENTRY_WIDTH - 4));
        // 增加每個成員的垂直間距，以容納更多資訊
        int entryHeight = PARTY_ENTRY_HEIGHT; 
        int y = clamp(RPGConfig.INSTANCE.partyHudY.get(), 4, Math.max(4, screenHeight - totalHeight - 4));

        graphics.drawString(mc.font, "[隊伍]", x, y, 0xFFFFAA00, true);
        y += 12;

        for (PartyClientData.MemberInfo member : members) {
            // 繪製名稱
            String name = member.name() != null ? member.name() : "Unknown";
            String levelText = "Lv." + member.level();
            int nameMaxWidth = PARTY_ENTRY_WIDTH - mc.font.width(levelText) - 18;
            graphics.drawString(mc.font, trimToWidth(mc, name, nameMaxWidth), x + 6, y, 0xFFFFFFFF, true);
            
            // 繪製等級 (在名稱右側)
            graphics.drawString(mc.font, levelText, x + PARTY_ENTRY_WIDTH - mc.font.width(levelText) - 4, y, 0xFFFFFF55, true);
            
            // 繪製血條 (在名稱下方)
            int barWidth = 60;
            int barHeight = 4;
            int barY = y + 10;
            
            // 背景
            graphics.fill(x + 6, barY, x + 6 + barWidth, barY + barHeight, 0xCC000000);
            
            // 血量
            if (member.maxHp() > 0) {
                float hpPercent = Math.min(1.0f, Math.max(0.0f, member.hp() / member.maxHp()));
                int filledWidth = (int) (barWidth * hpPercent);
                graphics.fill(x + 6, barY, x + 6 + filledWidth, barY + barHeight, 0xFFCC0000);
            }

            // 繪製維度和座標 (在血條下方)
            // 簡化維度顯示 (例如 "minecraft:overworld" -> "Overworld")
            String dimName = formatDimension(member.dimension());
            String locationText = String.format("%s [%d, %d, %d]", dimName, member.x(), member.y(), member.z());
            
        // 使用較小字體或縮放時，保持顏色較暗避免干擾 HUD。
            graphics.drawString(mc.font, trimToWidth(mc, locationText, PARTY_ENTRY_WIDTH - 8), x + 6, barY + barHeight + 2, 0xFFAAAAAA, true);

            y += entryHeight;
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(value, max));
    }

    private static String trimToWidth(Minecraft mc, String text, int maxWidth) {
        if (mc.font.width(text) <= maxWidth) return text;
        String ellipsis = "...";
        int ellipsisWidth = mc.font.width(ellipsis);
        StringBuilder builder = new StringBuilder(text);
        while (builder.length() > 0 && mc.font.width(builder.toString()) + ellipsisWidth > maxWidth) {
            builder.deleteCharAt(builder.length() - 1);
        }
        return builder + ellipsis;
    }

    private static String formatDimension(String dimensionId) {
        if (dimensionId == null) return "?";
        if (dimensionId.contains(":")) {
            String[] parts = dimensionId.split(":");
            String name = parts[parts.length - 1];
            // 首字母大寫
            if (!name.isEmpty()) {
                return Character.toUpperCase(name.charAt(0)) + name.substring(1).replace("_", " ");
            }
        }
        return dimensionId;
    }

    private static void renderResourceBar(GuiGraphics graphics, int x, int y, 
                                    double current, double max, int fillColor, int bgColor, String label) {
        // 背景
        graphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, 0xCC000000);
        
        // 填充（溢出時進行封頂）
        if (max > 0) {
            double ratio = Math.max(0.0, Math.min(current / max, 1.0));
            int fillWidth = (int) (ratio * (BAR_WIDTH - 2));
            graphics.fill(x + 1, y + 1, x + 1 + fillWidth, y + BAR_HEIGHT - 1, fillColor);
        }
        
        // 邊框
        drawOutline(graphics, x, y, BAR_WIDTH, BAR_HEIGHT, 0xFF333333);
        
        // 數值文字（在條內居中）
        String text = String.format("%s: %.0f/%.0f", label, current, max);
        int textWidth = Minecraft.getInstance().font.width(text);
        graphics.drawString(Minecraft.getInstance().font, text, 
                x + (BAR_WIDTH - textWidth) / 2, y + 1, 0xFFFFFFFF, true);
    }
    
    private static void renderFoodBar(GuiGraphics graphics, int x, int y, int foodLevel, float saturation) {
        // 背景
        graphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, 0xCC000000);
        
        // 填充（飽食度 0-20）
        double ratio = Math.max(0.0, Math.min(foodLevel / 20.0, 1.0));
        int fillWidth = (int) (ratio * (BAR_WIDTH - 2));
        graphics.fill(x + 1, y + 1, x + 1 + fillWidth, y + BAR_HEIGHT - 1, 0xFF996633);
        
        // 邊框
        drawOutline(graphics, x, y, BAR_WIDTH, BAR_HEIGHT, 0xFF333333);
        
        // 數值文字
        String text = String.format("Food: %d/20", foodLevel);
        int textWidth = Minecraft.getInstance().font.width(text);
        graphics.drawString(Minecraft.getInstance().font, text, 
                x + (BAR_WIDTH - textWidth) / 2, y + 1, 0xFFFFFFFF, true);
    }
    
    private static void drawOutline(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y, x + 1, y + height, color);
        graphics.fill(x + width - 1, y, x + width, y + height, color);
    }
    
    private static void renderSkillBar(GuiGraphics graphics, int screenWidth, int screenHeight, int centerX) {
        if (!Boolean.getBoolean("yichederrpg.showPassiveSkillHud")) {
            return;
        }
        var skillAPI = RPGSystemAPI.getSkillAPI();
        if (skillAPI.isEmpty()) {
            return;
        }
        
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;
        
        int slotSize = 18;
        int spacing = 2;
        
        // 僅顯示被動技能欄：放在快捷欄右側
        int passiveSlots = 6;
        
        // 快捷欄右緣：centerX + 91
        int margin = 8;
        int passiveStartX = centerX + 91 + margin;
        int passiveStartY = screenHeight - slotSize - 6;
        
        // 標籤
        graphics.drawString(mc.font, "§b裝備中被動", passiveStartX, passiveStartY - 9, 0xFFFFFF, true);
        
        var equippedPassive = skillAPI.get().getEquippedPassiveSkills(player);
        
        // 被動技能欄
        String[] passiveKeys = {"P1", "P2", "P3", "P4", "P5", "P6"};
        for (int i = 0; i < passiveSlots; i++) {
            int x = passiveStartX + i * (slotSize + spacing);
            renderSkillSlot(graphics, x, passiveStartY, slotSize, 
                    i < equippedPassive.size() ? equippedPassive.get(i) : "", 
                    passiveKeys[i], 0xFF444466);
        }
    }
    
    private static void renderOxygenBar(GuiGraphics graphics, int centerX, int screenHeight, Player player) {
        int air = player.getAirSupply();
        int vanillaMaxAir = player.getMaxAirSupply();
        int maxAir = getExtendedMaxAir(player);
        boolean show = player.isUnderWater() || air < vanillaMaxAir;
        if (!show) return;
        
        int barWidth = BAR_WIDTH;
        int barHeight = BAR_HEIGHT;
        int x = centerX - 91 - barWidth - 8; // 快捷欄左側再往左
        int y = screenHeight - 24;          // 靠近快捷欄高度
        
        graphics.fill(x, y, x + barWidth, y + barHeight, 0xCC001122);
        double ratio = Math.max(0.0, Math.min(air / (double) maxAir, 1.0));
        int fillWidth = (int) (ratio * (barWidth - 2));
        graphics.fill(x + 1, y + 1, x + 1 + fillWidth, y + barHeight - 1, 0xFF00A0FF);
        drawOutline(graphics, x, y, barWidth, barHeight, 0xFF333333);
        
        String text = String.format("%.1fs", Math.max(0.0, air / 20.0));
        int textWidth = Minecraft.getInstance().font.width(text);
        graphics.drawString(Minecraft.getInstance().font, text,
                x + (barWidth - textWidth) / 2, y + 1, 0xFFFFFFFF, true);
    }

    private static int getExtendedMaxAir(Player player) {
        double vitality = AttributeClientData.get(AttributeTypes.VITALITY);
        int bonusSteps = Math.max(0, (int) Math.floor(vitality) / 5);
        return player.getMaxAirSupply() + bonusSteps * 10;
    }
    
    private static void renderSkillSlot(GuiGraphics graphics, int x, int y, int size, 
                                        String skillId, String keyHint, int bgColor) {
        Minecraft mc = Minecraft.getInstance();
        
        // 技能槽背景
        graphics.fill(x, y, x + size, y + size, bgColor);
        drawOutline(graphics, x, y, size, size, 0xFFFFFFFF);
        
        // 技能圖標或編號
        if (!skillId.isEmpty()) {
            // 顯示技能首字母
            var skillAPI = RPGSystemAPI.getSkillAPI();
            String display = skillAPI.flatMap(api -> api.getSkill(skillId))
                    .map(s -> s.getDisplayName().getString().substring(0, 1))
                    .orElse("?");
            graphics.drawCenteredString(mc.font, display, x + size / 2, y + 5, 0xFFFFFFFF);
        } else {
            graphics.drawCenteredString(mc.font, "-", x + size / 2, y + 5, 0xFF666666);
        }
        
        // 快捷鍵提示
        graphics.drawCenteredString(mc.font, keyHint, x + size / 2, y + size + 1, 0xFF888888);
    }

    private static void renderExpBar(GuiGraphics graphics, int screenWidth, int screenHeight, int centerX, Player player) {
        // 與快捷欄留出垂直間距（約 3px）
        int y = screenHeight - 31;
        int x = centerX - EXP_WIDTH / 2;
        graphics.fill(x, y, x + EXP_WIDTH, y + EXP_HEIGHT, 0xCC000000);
        int needed = player.getXpNeededForNextLevel();
        int curr = (int) Math.floor(player.experienceProgress * needed);
        var lifeRank = com.yichede.yichederrpg.progression.LifeProgressionClient.rank();
        if (lifeRank.hasNext() && player.experienceLevel == lifeRank.lastLevel()) {
            curr = (int) Math.min(needed, com.yichede.yichederrpg.progression.LifeProgressionClient.reserve());
        }
        boolean maxed = player.experienceLevel >= com.yichede.yichederrpg.progression.LifeRank.MAX_LEVEL;
        int fill = maxed ? EXP_WIDTH - 2 : Math.clamp((int) ((double) curr / Math.max(1, needed) * (EXP_WIDTH - 2)), 0, EXP_WIDTH - 2);
        graphics.fill(x + 1, y + 1, x + 1 + fill, y + EXP_HEIGHT - 1, 0xFF66CC66);
        drawOutline(graphics, x, y, EXP_WIDTH, EXP_HEIGHT, 0xFF333333);
        String text = String.format("%s  EXP %d/%d", ClassProgressText.levelDisplay(player.experienceLevel).getString(), curr, Math.max(1, needed));
        if (maxed) text = ClassProgressText.levelDisplay(player.experienceLevel).getString() + " · "
                + net.minecraft.network.chat.Component.translatable("life_growth.yichederrpg.max_level").getString();
        else if (lifeRank.hasNext() && player.experienceLevel == lifeRank.lastLevel() && curr >= needed)
            text = ClassProgressText.levelDisplay(player.experienceLevel).getString() + " · "
                    + net.minecraft.network.chat.Component.translatable("life_growth.yichederrpg.ready").getString();
        int tw = Minecraft.getInstance().font.width(text);
        graphics.drawString(Minecraft.getInstance().font, text, centerX - tw / 2, y - 9, 0xFFFFFFFF, false);
    }
}
