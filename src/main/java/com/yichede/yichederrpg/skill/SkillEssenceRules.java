package com.yichede.yichederrpg.skill;

import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.skill.LearnedSkill;
import com.yichede.yichederrpg.api.skill.Skill;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class SkillEssenceRules {
    public static final int CLASS_SKILL_BOOK_COST = 24;

    private SkillEssenceRules() {
    }

    public static int forgetRefund(Skill skill, LearnedSkill learned) {
        if (skill == null || learned == null) {
            return 0;
        }
        int base = rarityBase(skill.getRarity());
        int level = Math.max(1, learned.level());
        int extraBooks = Math.max(0, learned.booksUsed() - level);
        return Math.max(1, base * level + extraBooks * Math.max(1, base / 2));
    }

    public static int upgradeCost(Skill skill, int currentLevel) {
        if (skill == null) {
            return 0;
        }
        int level = Math.max(1, currentLevel);
        return switch (skill.getRarity()) {
            case EPIC -> 4 + level * 2;
            case LEGENDARY -> 10 + level * 5;
            default -> 0;
        };
    }

    public static boolean hasUpgradeEssence(Player player, Skill skill, int currentLevel) {
        return hasEssence(player, upgradeCost(skill, currentLevel));
    }

    public static boolean consumeUpgradeEssence(Player player, Skill skill, int currentLevel) {
        return consumeEssence(player, upgradeCost(skill, currentLevel));
    }

    public static boolean hasEssence(Player player, int amount) {
        if (amount <= 0) {
            return true;
        }
        if (player == null) {
            return false;
        }
        if (player.getAbilities().instabuild) {
            return true;
        }
        return countSkillEssence(player) >= amount;
    }

    public static int countSkillEssence(Player player) {
        if (player == null) {
            return 0;
        }
        int total = countIn(player.getInventory().getNonEquipmentItems());
        total += countIn(java.util.List.of(player.getOffhandItem()));
        return total;
    }

    public static boolean consumeEssence(Player player, int amount) {
        if (amount <= 0) {
            return true;
        }
        if (player == null) {
            return false;
        }
        if (player.getAbilities().instabuild) {
            return true;
        }
        if (countSkillEssence(player) < amount) {
            return false;
        }
        int remaining = consumeFrom(player.getInventory().getNonEquipmentItems(), amount);
        remaining = consumeFrom(java.util.List.of(player.getOffhandItem()), remaining);
        player.getInventory().setChanged();
        return remaining <= 0;
    }

    public static void giveEssence(Player player, int amount) {
        if (player == null || amount <= 0) {
            return;
        }
        int remaining = amount;
        while (remaining > 0) {
            int count = Math.min(64, remaining);
            ItemStack reward = new ItemStack(ModItems.SKILL_ESSENCE.get(), count);
            if (!player.getInventory().add(reward)) {
                player.drop(reward, false, net.minecraft.util.Prediction.SERVER_ONLY);
            }
            remaining -= count;
        }
        player.getInventory().setChanged();
    }

    private static int rarityBase(Rarity rarity) {
        return switch (rarity == null ? Rarity.COMMON : rarity) {
            case COMMON -> 2;
            case UNCOMMON -> 3;
            case RARE -> 5;
            case EPIC -> 8;
            case LEGENDARY -> 12;
        };
    }

    private static int countIn(List<ItemStack> stacks) {
        int total = 0;
        for (ItemStack stack : stacks) {
            if (stack.is(ModItems.SKILL_ESSENCE.get())) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static int consumeFrom(List<ItemStack> stacks, int amount) {
        int remaining = amount;
        for (ItemStack stack : stacks) {
            if (remaining <= 0) {
                break;
            }
            if (!stack.is(ModItems.SKILL_ESSENCE.get())) {
                continue;
            }
            int consume = Math.min(remaining, stack.getCount());
            stack.shrink(consume);
            remaining -= consume;
        }
        return remaining;
    }
}
