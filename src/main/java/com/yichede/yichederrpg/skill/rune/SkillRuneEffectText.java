package com.yichede.yichederrpg.skill.rune;

import com.yichede.yichederrpg.api.skill.SkillRuneDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class SkillRuneEffectText {
    private SkillRuneEffectText() {
    }

    public static MutableComponent variantLine(SkillRuneDefinition rune) {
        return Component.literal("型態變化：" + variantDescription(rune));
    }

    public static MutableComponent currentLine(SkillRuneDefinition rune, int level) {
        int clampedLevel = rune.clampLevel(level);
        if (clampedLevel <= 0) {
            return Component.literal("目前效果：未啟用");
        }
        return Component.literal("目前 Lv." + clampedLevel + "：" + variantDescription(rune));
    }

    public static MutableComponent levelLine(SkillRuneDefinition rune) {
        return Component.literal("符文等級：Lv.1 啟用變體；提升後強化此變體的追加段落、範圍或持續效果。");
    }

    public static String compact(SkillRuneDefinition rune, int level) {
        int clampedLevel = rune.clampLevel(level);
        if (clampedLevel <= 0) {
            return "未啟用";
        }
        return "Lv." + clampedLevel + " " + shortText(variantDescription(rune), 34);
    }

    private static String variantDescription(SkillRuneDefinition rune) {
        String text = rune.description().getString();
        if (text == null || text.isBlank()) {
            return "啟用此技能的五域變體分支。";
        }
        return text;
    }

    private static String shortText(String text, int maxChars) {
        if (text.length() <= maxChars) {
            return text;
        }
        return text.substring(0, Math.max(1, maxChars - 3)) + "...";
    }
}
