package com.yichede.yichederrpg.skill.skills;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.skill.PassiveSkill;
import com.yichede.yichederrpg.skill.rune.SkillRuneHooks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class BattleFocusSkill extends PassiveSkill {

    private static final long STACK_INTERVAL_TICKS = 20L * 5L;
    private static final long COMBAT_TIMEOUT_TICKS = 20L * 10L;
    private static final Map<UUID, FocusData> FOCUS = new ConcurrentHashMap<>();

    public BattleFocusSkill() {
        super(
            Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "battle_focus"),
            Component.translatable("skill.yichederrpg.battle_focus"),
            Rarity.RARE,
            10,
            PassiveTriggerType.NONE
        );
    }

    @Override
    public int getStaminaCost(int level) {
        return 6;
    }

    @Override
    public Component getDescription(int level) {
        int maxStacks = getMaxStacks(level);
        return Component.translatable("skill.yichederrpg.battle_focus.desc", 3, maxStacks);
    }

    @Override
    public boolean canCast(Player player, int level) {
        return false;
    }
    
    public static int getMaxStacks(int level) {
        return 5 + level / 2;
    }

    public static int getMaxStacks(Player player, int level) {
        return getMaxStacks(level) + SkillRuneHooks.variantLevel(player, "yichederrpg:battle_focus");
    }
    
    public static double getDamagePerStack() {
        return 0.03; // 3%
    }

    public static void recordCombat(Player player, int level) {
        long now = player.level().getGameTime();
        FocusData data = FOCUS.computeIfAbsent(player.getUUID(), ignored -> new FocusData());
        if (now - data.lastCombatTick > COMBAT_TIMEOUT_TICKS) {
            data.stacks = 0;
            data.lastStackTick = 0;
        }
        data.lastCombatTick = now;
        if (data.lastStackTick == 0 || now - data.lastStackTick >= STACK_INTERVAL_TICKS) {
            data.stacks = Math.min(getMaxStacks(player, level), data.stacks + 1);
            data.lastStackTick = now;
        }
    }

    public static double getDamageMultiplier(Player player, int level) {
        FocusData data = FOCUS.get(player.getUUID());
        if (data == null || player.level().getGameTime() - data.lastCombatTick > COMBAT_TIMEOUT_TICKS) {
            return 1.0;
        }
        int runeLevel = SkillRuneHooks.variantLevel(player, "yichederrpg:battle_focus");
        return 1.0 + data.stacks * (getDamagePerStack() + runeLevel * 0.003D);
    }

    private static final class FocusData {
        int stacks;
        long lastCombatTick;
        long lastStackTick;
    }
}
