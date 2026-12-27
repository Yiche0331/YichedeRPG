package com.yichede.yichederrpg.lifeskill;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import com.yichede.yichederrpg.platform.RpgBlockTags;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Shared harvest authority for life XP and special ore loot. No reward on a break attempt. */
@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class HarvestEligibility {
    private static final Map<BlockDropsEvent, Boolean> NATURAL = new WeakHashMap<>();
    private static final Map<ServerLevel, List<PendingBreak>> BREAKS = new WeakHashMap<>();
    private static final Map<ServerLevel, Map<BlockPos, PistonMove>> PISTONS = new WeakHashMap<>();
    private record PendingBreak(BlockPos pos, BlockState state, long token) {}
    private record PistonMove(List<BlockPos> sources, Map<BlockPos, String> placed, Direction direction) {}
    private HarvestEligibility() {}

    public static boolean tracked(BlockState state) {
        return state.is(BlockTags.LOGS) || RpgBlockTags.isOre(state)
                || state.is(Blocks.ANCIENT_DEBRIS);
    }
    public static String id(BlockState state) {
        return RpgRegistryBridge.blockId(state.getBlock()).toString();
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void placed(BlockEvent.EntityPlaceEvent event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel level)) return;
        var data = HarvestProvenanceSavedData.get(level);
        if (tracked(event.getPlacedBlock())) data.put(event.getPos(), id(event.getPlacedBlock()));
        else data.remove(event.getPos());
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void observeDrops(BlockDropsEvent event) {
        natural(event);
    }
    private static boolean natural(BlockDropsEvent event) {
        return NATURAL.computeIfAbsent(event, ignored -> {
            var data = HarvestProvenanceSavedData.get(event.getLevel());
            return data.consumeNatural(event.getPos());
        });
    }
    public static boolean canReward(BlockDropsEvent event) {
        return !event.isCanceled() && event.getBreaker() instanceof ServerPlayer player
                && !player.isCreative() && !player.isSpectator()
                && hasHarvestTool(event.getState(), event.getTool()) && natural(event);
    }
    public static boolean hasHarvestTool(BlockState state, net.minecraft.world.item.ItemStack tool) {
        return !state.requiresCorrectToolForDrops() || tool.isCorrectToolForDrops(state);
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void attemptedBreak(BreakBlockEvent event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel level)) return;
        long token = HarvestProvenanceSavedData.get(level).token(event.getPos());
        if (token != 0) BREAKS.computeIfAbsent(level, ignored -> new ArrayList<>())
                .add(new PendingBreak(event.getPos().immutable(), event.getState(), token));
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void beforePiston(PistonEvent.Pre event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel level)) return;
        var resolver = event.getStructureHelper();
        if (resolver == null || !resolver.resolve()) return;
        var data = HarvestProvenanceSavedData.get(level);
        Map<BlockPos, String> moved = new HashMap<>();
        for (BlockPos pos : resolver.getToPush()) {
            String block = data.block(pos);
            if (!block.isEmpty()) moved.put(pos.immutable(), block);
        }
        PISTONS.computeIfAbsent(level, ignored -> new HashMap<>()).put(event.getPos().immutable(),
                new PistonMove(List.copyOf(resolver.getToPush()), moved, resolver.getPushDirection()));
    }
    @SubscribeEvent
    public static void afterPiston(PistonEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Map<BlockPos, PistonMove> pending = PISTONS.get(level);
        PistonMove move = pending == null ? null : pending.remove(event.getPos());
        if (move == null) return;
        var data = HarvestProvenanceSavedData.get(level);
        data.move(move.sources, move.placed, move.direction);
    }
    @SubscribeEvent
    public static void afterTick(ServerTickEvent.Post event) {
        BREAKS.forEach((level, pending) -> {
            var data = HarvestProvenanceSavedData.get(level);
            for (PendingBreak entry : pending) {
                if (level.hasChunkAt(entry.pos) && !level.getBlockState(entry.pos).equals(entry.state))
                    data.removeIfUnchanged(entry.pos, entry.token);
            }
        });
        BREAKS.clear();
        PISTONS.clear();
    }
    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        BREAKS.clear(); PISTONS.clear(); NATURAL.clear();
    }
}
