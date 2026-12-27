package com.yichede.yichederrpg.lifeskill;

import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.dungeon.DungeonMiningLootHandler;
import com.yichede.yichederrpg.network.packet.SyncLifeSkillsPacket;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.List;

public class LifeSkillEventHandler {

    private static final int NATURAL_TREE_CHECK_RADIUS_XZ = 4;
    private static final int NATURAL_TREE_CHECK_DOWN = 2;
    private static final int NATURAL_TREE_CHECK_UP = 14;
    private static final int SUGAR_CANE_MAX_HEIGHT = 3;
    private static final int CACTUS_MAX_HEIGHT = 3;
    private static final int BAMBOO_MAX_HEIGHT = 16;
    private static final int KELP_MAX_HEIGHT = 16;
    private static final String[] EXTERNAL_SUGAR_CANE_KEYWORDS = {
            "sugar_cane", "sugarcane", "cane", "reed"
        };

    public void clearTransientState() {
        // Durable provenance belongs to the level, not this listener instance.
    }

    @SubscribeEvent
    public void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        clearTransientState();
    }

    @SubscribeEvent
    public void onKelpFertilize(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }

        ItemStack used = event.getItemStack();
        if (!used.is(Items.KELP)) {
            return;
        }

        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!tryGrowWithKelp(level, pos, state)) {
            return;
        }

        if (!player.isCreative()) {
            used.shrink(1);
        }
        level.levelEvent(1505, pos, 0);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SyncLifeSkillsPacket.sync(player);
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SyncLifeSkillsPacket.sync(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onBlockDrops(BlockDropsEvent event) {
        if (!HarvestEligibility.canReward(event) || !(event.getBreaker() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = event.getLevel();

        BlockState state = event.getState();
        BlockPos pos = event.getPos();

        if (isLoggingTarget(event.getTool(), state, level, pos)) {
            grantExp(player, LifeSkillType.LOGGING, 4.0);
            tryDropExtraLog(player, level, pos, state);
        }

        if (isMiningTarget(event.getTool(), state)) {
            grantExp(player, LifeSkillType.MINING, getMiningExp(state));
            tryDropExtraMiningLoot(player, level, pos, state, event.getTool());
        }

        if (isFarmingTarget(state)) {
            grantExp(player, LifeSkillType.FARMING, 3.0);
            tryDropExtraFarmingLoot(player, level, pos, state, event.getTool());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onItemFished(ItemFishedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        double exp = 6.0;
        if (!event.getDrops().isEmpty()) {
            ItemStack stack = event.getDrops().getFirst();
            if (stack.is(ItemTags.FISHES)) {
                exp = 8.0;
            }
        }

        grantExp(player, LifeSkillType.FISHING, exp);
        tryDropExtraFishingLoot(player, event);
    }

    private boolean isLoggingTarget(ItemStack tool, BlockState state, ServerLevel level, BlockPos pos) {
        if (!state.is(BlockTags.LOGS)) {
            return false;
        }
        if (!tool.is(ItemTags.AXES)) {
            return false;
        }

        // Comment removed: encoding was corrupted.
        return hasNearbyLeaves(level, pos);
    }

    private boolean tryGrowWithKelp(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.is(Blocks.SUGAR_CANE)) {
            return growVerticalPlant(level, pos, Blocks.SUGAR_CANE.defaultBlockState(), SUGAR_CANE_MAX_HEIGHT);
        }
        if (isExternalSugarCaneLikeBlock(state)) {
            return growVerticalPlant(level, pos, state.getBlock().defaultBlockState(), SUGAR_CANE_MAX_HEIGHT);
        }
        if (state.is(Blocks.CACTUS)) {
            return growVerticalPlant(level, pos, Blocks.CACTUS.defaultBlockState(), CACTUS_MAX_HEIGHT);
        }
        if (state.is(Blocks.BAMBOO)) {
            return growVerticalPlant(level, pos, Blocks.BAMBOO.defaultBlockState(), BAMBOO_MAX_HEIGHT);
        }
        if (state.is(Blocks.KELP_PLANT) || state.is(Blocks.KELP)) {
            return growVerticalPlant(level, pos, Blocks.KELP.defaultBlockState(), KELP_MAX_HEIGHT);
        }

        if (state.getBlock() instanceof BonemealableBlock bonemealable) {
            if (!bonemealable.isValidBonemealTarget(level, pos, state, net.minecraft.world.level.block.BonemealSource.INTERACTION)) {
                return false;
            }
            RandomSource random = level.getRandom();
            if (bonemealable.isBonemealSuccess(level, random, pos, state, net.minecraft.world.level.block.BonemealSource.INTERACTION)) {
                bonemealable.performBonemeal(level, random, pos, state, net.minecraft.world.level.block.BonemealSource.INTERACTION);
                return true;
            }
        }

        return false;
    }

    private boolean isExternalSugarCaneLikeBlock(BlockState state) {
        Identifier id = RpgRegistryBridge.blockId(state.getBlock());
        if (id == null) {
            return false;
        }
        String path = id.getPath().toLowerCase(java.util.Locale.ROOT);
        for (String keyword : EXTERNAL_SUGAR_CANE_KEYWORDS) {
            if (path.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private boolean growVerticalPlant(ServerLevel level, BlockPos clickedPos, BlockState growState, int maxHeight) {
        BlockPos current = clickedPos;
        while (level.getBlockState(current.above()).is(growState.getBlock())) {
            current = current.above();
        }

        BlockPos base = current;
        int height = 1;
        while (level.getBlockState(base.below()).is(growState.getBlock())) {
            base = base.below();
            height++;
            if (height > maxHeight) {
                break;
            }
        }

        if (height >= maxHeight) {
            return false;
        }

        BlockPos target = current.above();
        if (!level.getBlockState(target).isAir()) {
            return false;
        }
        if (!growState.canSurvive(level, target)) {
            return false;
        }

        level.setBlockAndUpdate(target, growState);
        return true;
    }

    private boolean hasNearbyLeaves(ServerLevel level, BlockPos pos) {
        BlockPos min = pos.offset(-NATURAL_TREE_CHECK_RADIUS_XZ, -NATURAL_TREE_CHECK_DOWN, -NATURAL_TREE_CHECK_RADIUS_XZ);
        BlockPos max = pos.offset(NATURAL_TREE_CHECK_RADIUS_XZ, NATURAL_TREE_CHECK_UP, NATURAL_TREE_CHECK_RADIUS_XZ);
        for (BlockPos checkPos : BlockPos.betweenClosed(min, max)) {
            if (level.hasChunkAt(checkPos) && level.getBlockState(checkPos).is(BlockTags.LEAVES)) {
                return true;
            }
        }
        return false;
    }

    private boolean isMiningTarget(ItemStack tool, BlockState state) {
        if (!tool.is(ItemTags.PICKAXES)) {
            return false;
        }

        return isCoalOre(state)
                || state.is(BlockTags.IRON_ORES)
                || state.is(BlockTags.COPPER_ORES)
                || state.is(BlockTags.GOLD_ORES)
                || isRedstoneOre(state)
                || isLapisOre(state)
                || isDiamondOre(state)
                || isEmeraldOre(state)
                || state.is(Blocks.NETHER_GOLD_ORE)
                || state.is(Blocks.ANCIENT_DEBRIS);
    }

    private double getMiningExp(BlockState state) {
        if (isDiamondOre(state) || isEmeraldOre(state) || state.is(Blocks.ANCIENT_DEBRIS)) {
            return 16.0;
        }
        if (state.is(BlockTags.GOLD_ORES) || isRedstoneOre(state) || isLapisOre(state)) {
            return 10.0;
        }
        return 6.0;
    }

    private boolean isCoalOre(BlockState state) {
        return state.is(Blocks.COAL_ORE) || state.is(Blocks.DEEPSLATE_COAL_ORE);
    }

    private boolean isRedstoneOre(BlockState state) {
        return state.is(Blocks.REDSTONE_ORE) || state.is(Blocks.DEEPSLATE_REDSTONE_ORE);
    }

    private boolean isLapisOre(BlockState state) {
        return state.is(Blocks.LAPIS_ORE) || state.is(Blocks.DEEPSLATE_LAPIS_ORE);
    }

    private boolean isDiamondOre(BlockState state) {
        return state.is(Blocks.DIAMOND_ORE) || state.is(Blocks.DEEPSLATE_DIAMOND_ORE);
    }

    private boolean isEmeraldOre(BlockState state) {
        return state.is(Blocks.EMERALD_ORE) || state.is(Blocks.DEEPSLATE_EMERALD_ORE);
    }

    private boolean isFarmingTarget(BlockState state) {
        if (state.getBlock() instanceof CropBlock cropBlock) {
            return cropBlock.isMaxAge(state);
        }
        if (state.getBlock() instanceof NetherWartBlock) {
            return state.getValue(NetherWartBlock.AGE) >= NetherWartBlock.MAX_AGE;
        }
        if (state.getBlock() instanceof SweetBerryBushBlock) {
            return state.getValue(SweetBerryBushBlock.AGE) >= 2;
        }
        if (state.getBlock() instanceof CocoaBlock) {
            return state.getValue(CocoaBlock.AGE) >= CocoaBlock.MAX_AGE;
        }
        return false;
    }

    private void tryDropExtraLog(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState logState) {
        double chance = getLoggingBonusChance(player);
        if (player.getRandom().nextDouble() >= chance) {
            return;
        }

        int extraCount = getLoggingBonusCount(player);

        ItemStack extra = new ItemStack(logState.getBlock().asItem(), extraCount);
        if (extra.isEmpty()) {
            return;
        }

        ItemEntity itemEntity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, extra);
        itemEntity.setDefaultPickUpDelay();
        level.addFreshEntity(itemEntity);

        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.lifeskill_bonus_wood", extraCount).withStyle(ChatFormatting.GOLD), true);
    }

    private void tryDropExtraFishingLoot(ServerPlayer player, ItemFishedEvent event) {
        if (event.getDrops().isEmpty()) {
            return;
        }

        double chance = getFishingBonusChance(player);
        if (player.getRandom().nextDouble() >= chance) {
            return;
        }

        ItemStack source = null;
        for (ItemStack stack : event.getDrops()) {
            if (!stack.isEmpty()) {
                source = stack;
                if (stack.is(ItemTags.FISHES)) {
                    break;
                }
            }
        }
        if (source == null) {
            return;
        }

        int extraCount = Math.min(getFishingBonusCount(player), source.getMaxStackSize());
        ItemStack extra = source.copyWithCount(extraCount);
        ServerLevel level = (ServerLevel) player.level();
        double x = event.getHookEntity() != null ? event.getHookEntity().getX() : player.getX();
        double y = event.getHookEntity() != null ? event.getHookEntity().getY() : player.getY();
        double z = event.getHookEntity() != null ? event.getHookEntity().getZ() : player.getZ();

        ItemEntity itemEntity = new ItemEntity(level, x, y, z, extra);
        itemEntity.setDefaultPickUpDelay();
        level.addFreshEntity(itemEntity);

        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.lifeskill_bonus_fishing", extraCount).withStyle(ChatFormatting.GOLD), true);
    }

    private void tryDropExtraMiningLoot(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state, ItemStack tool) {
        double chance = getMiningBonusChance(player);
        if (player.getRandom().nextDouble() >= chance) {
            return;
        }

        int extraCount = getMiningBonusCount(player);
        List<ItemStack> drops = net.minecraft.world.level.block.Block.getDrops(state, level, pos, null, player, tool);
        ItemStack extra = selectBonusDrop(drops, extraCount);
        if (extra.isEmpty()) {
            return;
        }

        if (!DungeonMiningLootHandler.redirectBonusDrop(level, player, pos, extra)) {
            ItemEntity itemEntity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, extra);
            itemEntity.setDefaultPickUpDelay();
            level.addFreshEntity(itemEntity);
        }

        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.lifeskill_bonus_mining", extraCount).withStyle(ChatFormatting.GOLD), true);
    }

    private void tryDropExtraFarmingLoot(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state, ItemStack tool) {
        double chance = getFarmingBonusChance(player);
        if (player.getRandom().nextDouble() >= chance) {
            return;
        }

        int extraCount = getFarmingBonusCount(player);
        List<ItemStack> drops = net.minecraft.world.level.block.Block.getDrops(state, level, pos, null, player, tool);
        ItemStack extra = selectBonusDrop(drops, extraCount);
        if (extra.isEmpty()) {
            return;
        }

        ItemEntity itemEntity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, extra);
        itemEntity.setDefaultPickUpDelay();
        level.addFreshEntity(itemEntity);

        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.lifeskill_bonus_farming", extraCount).withStyle(ChatFormatting.GOLD), true);
    }

    private ItemStack selectBonusDrop(List<ItemStack> drops, int extraCount) {
        for (ItemStack stack : drops) {
            if (!stack.isEmpty()) {
                return stack.copyWithCount(Math.min(extraCount, stack.getMaxStackSize()));
            }
        }
        return ItemStack.EMPTY;
    }

    private double getLoggingBonusChance(ServerPlayer player) {
        int levelValue = RpgPlayerBridge.lifeSkills(player).getLevel(LifeSkillType.LOGGING);
        return Math.min(RPGConfig.INSTANCE.loggingBonusMaxChance.get(),
                RPGConfig.INSTANCE.loggingBonusBaseChance.get() + levelValue * RPGConfig.INSTANCE.loggingBonusPerLevelChance.get());
    }

    private int getLoggingBonusCount(ServerPlayer player) {
        int levelValue = RpgPlayerBridge.lifeSkills(player).getLevel(LifeSkillType.LOGGING);
        return getBonusCountByLevel(levelValue);
    }

    private double getFishingBonusChance(ServerPlayer player) {
        int levelValue = RpgPlayerBridge.lifeSkills(player).getLevel(LifeSkillType.FISHING);
        return Math.min(RPGConfig.INSTANCE.fishingBonusMaxChance.get(),
                RPGConfig.INSTANCE.fishingBonusBaseChance.get() + levelValue * RPGConfig.INSTANCE.fishingBonusPerLevelChance.get());
    }

    private int getFishingBonusCount(ServerPlayer player) {
        int levelValue = RpgPlayerBridge.lifeSkills(player).getLevel(LifeSkillType.FISHING);
        return getBonusCountByLevel(levelValue);
    }

    private double getMiningBonusChance(ServerPlayer player) {
        int levelValue = RpgPlayerBridge.lifeSkills(player).getLevel(LifeSkillType.MINING);
        return Math.min(RPGConfig.INSTANCE.miningBonusMaxChance.get(),
                RPGConfig.INSTANCE.miningBonusBaseChance.get() + levelValue * RPGConfig.INSTANCE.miningBonusPerLevelChance.get());
    }

    private int getMiningBonusCount(ServerPlayer player) {
        int levelValue = RpgPlayerBridge.lifeSkills(player).getLevel(LifeSkillType.MINING);
        return getBonusCountByLevel(levelValue);
    }

    private double getFarmingBonusChance(ServerPlayer player) {
        int levelValue = RpgPlayerBridge.lifeSkills(player).getLevel(LifeSkillType.FARMING);
        return Math.min(RPGConfig.INSTANCE.farmingBonusMaxChance.get(),
                RPGConfig.INSTANCE.farmingBonusBaseChance.get() + levelValue * RPGConfig.INSTANCE.farmingBonusPerLevelChance.get());
    }

    private int getFarmingBonusCount(ServerPlayer player) {
        int levelValue = RpgPlayerBridge.lifeSkills(player).getLevel(LifeSkillType.FARMING);
        return getBonusCountByLevel(levelValue);
    }

    private int getBonusCountByLevel(int levelValue) {
        int step = Math.max(1, RPGConfig.INSTANCE.lifeSkillBonusCountLevelStep.get());
        int maxBonus = Math.max(0, RPGConfig.INSTANCE.lifeSkillBonusCountMaxBonus.get());
        return 1 + Math.min(maxBonus, levelValue / step);
    }

    private void grantExp(ServerPlayer player, LifeSkillType type, double amount) {
        LifeSkillContainer container = RpgPlayerBridge.lifeSkills(player);
        int before = container.getLevel(type);
        int levelUps = container.addExp(type, amount);
        SyncLifeSkillsPacket.sync(player);

        if (levelUps > 0) {
            int after = container.getLevel(type);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, 
                    Component.translatable("message.yichederrpg.lifeskill_level_up", type.displayName(), before, after),
                    true
            );
        } else if (before < 10) {
            // Comment removed: encoding was corrupted.
            int current = container.getLevel(type);
            double currentExp = container.getExp(type);
            double requiredExp = container.getRequiredExp(type);
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, 
                    Component.translatable("message.yichederrpg.lifeskill_exp_gain", type.displayName(), (int) amount, current, (int) currentExp, (int) requiredExp)
                            .withStyle(ChatFormatting.GRAY),
                    true
            );
        }
    }

}
