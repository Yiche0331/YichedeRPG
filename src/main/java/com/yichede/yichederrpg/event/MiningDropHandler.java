package com.yichede.yichederrpg.event;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.lifeskill.HarvestEligibility;
import com.yichede.yichederrpg.dungeon.DungeonMiningLootHandler;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.spiritvein.SpiritVeinTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public class MiningDropHandler {
    private static final double SPACE_STONE_CHANCE = 0.06D;
    private static final double FORTUNE_BONUS_PER_LEVEL = 0.02D;
    private static final String SILK_SPAWNER_MARKER = "YichedeSilkSpawner";

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onOreDrops(BlockDropsEvent event) {
        if (!HarvestEligibility.canReward(event)) {
            return;
        }

        ServerLevel level = event.getLevel();
        Player player = (Player) event.getBreaker();
        if (player == null || player.isCreative() || player.isSpectator()) {
            return;
        }

        BlockState state = event.getState();
        if (!isOre(state) || !event.getTool().isCorrectToolForDrops(state)) {
            return;
        }

        int fortuneLevel = EnchantmentHelper.getItemEnchantmentLevel(
                level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE),
                event.getTool());
        double dropChance = SPACE_STONE_CHANCE + Math.max(0, fortuneLevel) * FORTUNE_BONUS_PER_LEVEL;
        if (level.getRandom().nextDouble() < dropChance) {
            BlockPos pos = event.getPos();
            ItemStack spaceStone = new ItemStack(ModItems.SPACE_STONE.get());
            if (!(player instanceof ServerPlayer serverPlayer)
                    || !DungeonMiningLootHandler.redirectBonusDrop(level, serverPlayer, pos, spaceStone)) {
                Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, spaceStone);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSpiritStoneOreDrops(BlockDropsEvent event) {
        if (!isSpiritStoneOre(event.getState())
                || !(event.getBreaker() instanceof Player player)
                || player.isCreative()
                || player.isSpectator()
                || !event.getTool().isCorrectToolForDrops(event.getState())) {
            return;
        }

        ItemStack drop;
        if (enchantmentLevel(event.getLevel(), event.getTool(), Enchantments.SILK_TOUCH) > 0) {
            drop = new ItemStack(event.getState().getBlock());
        } else {
            double roll = event.getLevel().getRandom().nextDouble();
            SpiritVeinTier tier = roll < 0.01D ? SpiritVeinTier.HEAVENLY
                    : roll < 0.04D ? SpiritVeinTier.PEAK
                    : roll < 0.09D ? SpiritVeinTier.HIGH
                    : roll < 0.39D ? SpiritVeinTier.MID
                    : SpiritVeinTier.LOW;
            drop = new ItemStack(SpiritStoneItem.itemForTier(tier).get());
        }

        event.getDrops().clear();
        BlockPos pos = event.getPos();
        event.getDrops().add(new ItemEntity(event.getLevel(),
                pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, drop));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSpawnerDrops(BlockDropsEvent event) {
        if (!event.getState().is(Blocks.SPAWNER)
                || !(event.getBreaker() instanceof Player player)
                || player.isCreative()
                || player.isSpectator()
                || !(event.getBlockEntity() instanceof SpawnerBlockEntity spawner)
                || !event.getTool().isCorrectToolForDrops(event.getState())
                || enchantmentLevel(event.getLevel(), event.getTool(), Enchantments.SILK_TOUCH) <= 0) {
            return;
        }

        ItemStack drop = new ItemStack(Blocks.SPAWNER);
        drop.set(DataComponents.BLOCK_ENTITY_DATA,
                TypedEntityData.of(BlockEntityTypes.MOB_SPAWNER, spawner.saveCustomOnly(event.getLevel().registryAccess())));
        CustomData.update(DataComponents.CUSTOM_DATA, drop,
                tag -> tag.putBoolean(SILK_SPAWNER_MARKER, true));

        event.getDrops().removeIf(entity -> entity.getItem().is(Items.SPAWNER));
        BlockPos pos = event.getPos();
        event.getDrops().add(new ItemEntity(event.getLevel(),
                pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, drop));
        event.setDroppedExperience(0);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSpawnerPlaced(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)
                || !event.getPlacedBlock().is(Blocks.SPAWNER)
                || !(event.getEntity() instanceof Player player)) {
            return;
        }

        ItemStack placedStack = trustedSpawnerStack(player);
        TypedEntityData<BlockEntityType<?>> data = placedStack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data == null
                || data.type() != BlockEntityTypes.MOB_SPAWNER
                || !(level.getBlockEntity(event.getPos()) instanceof SpawnerBlockEntity spawner)) {
            return;
        }

        if (data.loadInto(spawner, level.registryAccess())) {
            BlockState state = level.getBlockState(event.getPos());
            level.sendBlockUpdated(event.getPos(), state, state, 3);
        }
    }

    private static ItemStack trustedSpawnerStack(Player player) {
        ItemStack mainHand = player.getMainHandItem();
        if (isTrustedSpawner(mainHand)) {
            return mainHand;
        }
        ItemStack offHand = player.getOffhandItem();
        return isTrustedSpawner(offHand) ? offHand : ItemStack.EMPTY;
    }

    private static boolean isTrustedSpawner(ItemStack stack) {
        if (!stack.is(Items.SPAWNER)) {
            return false;
        }
        CustomData marker = stack.get(DataComponents.CUSTOM_DATA);
        return marker != null && marker.copyTag().getBooleanOr(SILK_SPAWNER_MARKER, false);
    }

    private static int enchantmentLevel(ServerLevel level, ItemStack stack,
            net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> enchantment) {
        return EnchantmentHelper.getItemEnchantmentLevel(
                level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment), stack);
    }

    private static boolean isOre(BlockState state) {
        return state.is(BlockTags.COPPER_ORES)
                || state.is(BlockTags.IRON_ORES)
                || state.is(BlockTags.GOLD_ORES)
                || state.is(Blocks.COAL_ORE)
                || state.is(Blocks.DEEPSLATE_COAL_ORE)
                || state.is(Blocks.REDSTONE_ORE)
                || state.is(Blocks.DEEPSLATE_REDSTONE_ORE)
                || state.is(Blocks.LAPIS_ORE)
                || state.is(Blocks.DEEPSLATE_LAPIS_ORE)
                || state.is(Blocks.DIAMOND_ORE)
                || state.is(Blocks.DEEPSLATE_DIAMOND_ORE)
                || state.is(Blocks.EMERALD_ORE)
                || state.is(Blocks.DEEPSLATE_EMERALD_ORE)
                || state.is(Blocks.NETHER_QUARTZ_ORE)
                || state.is(Blocks.NETHER_GOLD_ORE)
                || state.is(Blocks.ANCIENT_DEBRIS);
    }

    private static boolean isSpiritStoneOre(BlockState state) {
        return state.is(ModBlocks.SPIRIT_STONE_ORE.get())
                || state.is(ModBlocks.DEEPSLATE_SPIRIT_STONE_ORE.get());
    }
}
