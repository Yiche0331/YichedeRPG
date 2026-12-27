package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.fivedomain.FiveDomainRuneRewardService;
import com.yichede.yichederrpg.job.PlayerEffectiveLevel;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.util.PlayerRewardDelivery;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings({"null", "MissingNullability"})
public class ChaosDaoFruitItem extends Item {
    public ChaosDaoFruitItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        List<ItemStack> rewards = randomRewards(level.getRandom(), player);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        for (ItemStack reward : rewards) {
            PlayerRewardDelivery.giveOrDrop(player, reward);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.chaos_dao_fruit.opened",
                    reward.getHoverName(), reward.getCount()), false);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.55F, 0.8F);
        return InteractionResult.CONSUME;
    }

    private static List<ItemStack> randomRewards(RandomSource random, Player player) {
        List<ItemStack> rewards = new ArrayList<>(3);
        rewards.add(guaranteedCoreReward(random));
        rewards.add(randomMainReward(random, player));
        if (random.nextInt(100) < 70) {
            rewards.add(randomMineralBonus(random));
        }
        return rewards;
    }

    private static ItemStack guaranteedCoreReward(RandomSource random) {
        int count = random.nextInt(100) < 12 ? 2 : 1;
        return new ItemStack(ModItems.UNSTABLE_CHAOS_ESSENCE.get(), count);
    }

    private static ItemStack randomMainReward(RandomSource random, Player player) {
        int roll = random.nextInt(100_000);
        if (roll < 50) {
            return new ItemStack(ModItems.CHAOS_ALCHEMY_FURNACE.get(), 1);
        }
        if (roll < 150) {
            return new ItemStack(ModItems.NINE_TURN_REVIVAL_PILL_FORMULA.get(), 1);
        }
        if (roll < 350) {
            return new ItemStack(ModItems.CHAOS_GOURD.get(), 1);
        }
        if (roll < 1_000) {
            return new ItemStack(ModItems.SELECT_SKILL_BOOK.get(), 1);
        }
        if (roll < 2_500) {
            return new ItemStack(ModItems.POTENTIAL_CUBE_RADIANT.get(), 1);
        }
        if (roll < 4_500) {
            return new ItemStack(ModItems.RIFT_UNIDENTIFIED_ACCESSORY_BOX.get(), 1);
        }
        if (roll < 8_500) {
            return runeReward(player);
        }
        if (roll < 14_500) {
            return rewardStack(ModItems.POTENTIAL_CUBE_ADVANCED.get(), 1, 2, random);
        }
        if (roll < 22_500) {
            return rewardStack(ModItems.REFINE_STONE_LEGENDARY.get(), 1, 2, random);
        }
        if (roll < 32_500) {
            return rewardStack(ModItems.PROTECTION_SCROLL.get(), 2, 4, random);
        }
        if (roll < 44_500) {
            return rewardStack(ModItems.SKILL_UPGRADE_POTION.get(), 2, 4, random);
        }
        if (roll < 58_500) {
            return rewardStack(ModItems.REFINE_STONE_PREMIUM.get(), 4, 8, random);
        }
        if (roll < 72_500) {
            return rewardStack(ModItems.HEAVENLY_SPIRIT_STONE.get(), 2, 4, random);
        }
        if (roll < 86_500) {
            return rewardStack(ModItems.PEAK_SPIRIT_STONE.get(), 4, 8, random);
        }
        return rewardStack(ModItems.HIGH_PURITY_SPIRIT_STONE_POWDER.get(), 24, 48, random);
    }

    private static ItemStack randomMineralBonus(RandomSource random) {
        int roll = random.nextInt(100_000);
        if (roll < 500) {
            return new ItemStack(Items.NETHERITE_INGOT, 1);
        }
        if (roll < 2_500) {
            return rewardStack(Items.ANCIENT_DEBRIS, 1, 2, random);
        }
        if (roll < 8_500) {
            return rewardStack(Items.NETHERITE_SCRAP, 1, 2, random);
        }
        if (roll < 20_500) {
            return rewardStack(Items.DIAMOND, 6, 14, random);
        }
        if (roll < 32_500) {
            return rewardStack(Items.EMERALD, 10, 24, random);
        }
        if (roll < 47_500) {
            return rewardStack(Items.GOLD_INGOT, 24, 48, random);
        }
        if (roll < 62_500) {
            return rewardStack(Items.IRON_INGOT, 48, 96, random);
        }
        if (roll < 77_500) {
            return rewardStack(Items.REDSTONE, 48, 96, random);
        }
        if (roll < 90_000) {
            return rewardStack(Items.LAPIS_LAZULI, 48, 96, random);
        }
        return rewardStack(Items.COPPER_INGOT, 64, 128, random);
    }

    private static ItemStack runeReward(Player player) {
        int rewardLevel = Math.max(90, PlayerEffectiveLevel.totalGrowthLevel(player) + 15);
        return FiveDomainRuneRewardService.createUnidentifiedRuneStack(rewardLevel);
    }

    private static ItemStack rewardStack(Item item, int minCount, int maxCount, RandomSource random) {
        return new ItemStack(item, randomCount(random, minCount, maxCount));
    }

    private static int randomCount(RandomSource random, int minCount, int maxCount) {
        if (maxCount <= minCount) {
            return minCount;
        }
        return minCount + random.nextInt(maxCount - minCount + 1);
    }
}
