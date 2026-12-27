package com.yichede.yichederrpg.progression;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.event.PlayerLevelCapHandler;
import com.yichede.yichederrpg.job.ClassQuestManager;
import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.network.packet.LifeProgressionPacket;
import com.yichede.yichederrpg.network.packet.SyncSkillsPacket;
import com.yichede.yichederrpg.platform.RpgNetworkBridge;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.registry.ModItems;
import com.yichede.yichederrpg.effect.BreakthroughVisuals;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class LifeProgression {
    public static final int TRIAL_TICKS = 200;
    private static final Map<UUID, Trial> TRIALS = new HashMap<>();
    private static final Map<UUID, LifeProgressionPacket> LAST_SENT = new HashMap<>();
    private LifeProgression() {}
    public static LifeRank rank(Player player) {
        return player.level().isClientSide() ? LifeProgressionClient.rank() : RpgPlayerBridge.lifeGrowth(player).rank();
    }
    public static long reserve(Player player) {
        return player.level().isClientSide() ? LifeProgressionClient.reserve() : RpgPlayerBridge.lifeGrowth(player).reserve();
    }
    public static boolean ready(Player player) {
        return LifeGrowthRules.ready(rank(player), player.experienceLevel, reserve(player));
    }
    /** Compatibility bands for equipment/old optional rewards; never the progression authority. */
    public static PlayerClass equipmentBand(LifeRank rank) {
        return switch (rank) {
            case MORTAL -> PlayerClass.NONE;
            case AWAKENED, TRANSCENDENT -> PlayerClass.APPRENTICE_WARRIOR;
            case ASCENDANT -> PlayerClass.WARRIOR;
            case EXALTED -> PlayerClass.SWORD_GUARD;
            case ASTRAL, ORIGIN -> PlayerClass.SWORD_SAINT;
        };
    }
    public static Item material(LifeRank rank) {
        return switch (rank) {
            case MORTAL, AWAKENED -> ModItems.LOW_SPIRIT_STONE.get();
            case TRANSCENDENT -> ModItems.MID_SPIRIT_STONE.get();
            case ASCENDANT -> ModItems.HIGH_SPIRIT_STONE.get();
            case EXALTED -> ModItems.PEAK_SPIRIT_STONE.get();
            case ASTRAL, ORIGIN -> ModItems.HEAVENLY_SPIRIT_STONE.get();
        };
    }
    public static int materialCount(LifeRank rank) {
        return switch (rank) {
            case MORTAL -> 4;
            case AWAKENED -> 16;
            case TRANSCENDENT, ASCENDANT -> 8;
            case EXALTED -> 4;
            case ASTRAL -> 2;
            case ORIGIN -> 0;
        };
    }
    public static int heldMaterials(Player player, LifeRank rank) {
        int count = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(material(rank))) count += stack.getCount();
        }
        return count;
    }
    private static boolean hasMaterials(Player player, LifeRank rank) {
        return heldMaterials(player, rank) >= materialCount(rank);
    }
    private static void consumeMaterials(ServerPlayer player, LifeRank rank) {
        int left = materialCount(rank);
        for (int i = 0; i < 36 && left > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(material(rank))) {
                int take = Math.min(left, stack.getCount());
                stack.shrink(take); left -= take;
            }
        }
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
    }
    public static void start(ServerPlayer player, int expectedRank) {
        LifeRank rank = rank(player);
        if (!safeToChannel(player)) { message(player, channelRejection(player)); return; }
        if (rank.ordinal() != expectedRank) { message(player, "stale_state"); sync(player, true); return; }
        if (TRIALS.containsKey(player.getUUID())) { message(player, "already_channeling"); sync(player, true); return; }
        if (!ready(player)) { message(player, player.experienceLevel >= LifeRank.MAX_LEVEL ? "max_level" : "not_ready"); return; }
        if (!hasMaterials(player, rank)) { message(player, "need_materials"); return; }
        TRIALS.put(player.getUUID(), new Trial(rank, (ServerLevel) player.level(), player.position(), player.tickCount));
        message(player, "started");
        sync(player, true);
    }
    private static boolean safeToChannel(ServerPlayer player) {
        return channelRejection(player).isEmpty();
    }
    /** Shared client preflight; the server rechecks the actual state when starting and every trial tick. */
    public static String channelRejection(Player player) {
        return channelRejection(player.isAlive(), player.isSpectator(), player.isSleeping(), player.isPassenger(), player.onGround());
    }
    public static String channelRejection(boolean alive, boolean spectator, boolean sleeping, boolean passenger, boolean onGround) {
        if (!alive || spectator) return "unavailable";
        if (sleeping) return "must_awake";
        if (passenger) return "must_dismount";
        if (!onGround) return "must_land";
        return "";
    }
    private static void cancel(ServerPlayer player) {
        if (TRIALS.remove(player.getUUID()) != null) { message(player, "interrupted"); sync(player, true); }
    }
    public static void sync(ServerPlayer player, boolean force) {
        var state = RpgPlayerBridge.lifeGrowth(player);
        Trial trial = TRIALS.get(player.getUUID());
        int remaining = trial == null ? 0 : Math.max(1, TRIAL_TICKS - (player.tickCount - trial.started));
        var packet = new LifeProgressionPacket(state.rank().ordinal(), state.reserve(), remaining);
        if (force || !packet.equals(LAST_SENT.get(player.getUUID()))) {
            RpgNetworkBridge.sendToPlayer(player, packet);
            LAST_SENT.put(player.getUUID(), packet);
        }
    }
    private static void updateEquipmentBand(ServerPlayer player) {
        var data = RpgPlayerBridge.classQuests(player);
        PlayerClass band = equipmentBand(rank(player));
        if (data.getAdvancementStage() != band) {
            data.setAdvancementStage(band);
            ClassQuestManager.syncToClient(player);
        }
    }
    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Trial trial = TRIALS.get(player.getUUID());
        if (trial != null) {
            if (!safeToChannel(player) || player.level() != trial.level || player.position().distanceToSqr(trial.origin) > 0.0625
                    || rank(player) != trial.rank || !ready(player)) {
                cancel(player);
            } else if (player.tickCount - trial.started >= TRIAL_TICKS) {
                TRIALS.remove(player.getUUID());
                if (!hasMaterials(player, trial.rank)) { message(player, "need_materials"); sync(player, true); return; }
                var state = RpgPlayerBridge.lifeGrowth(player);
                // All checks and mutations execute on the server thread, once per trial.
                long carry = state.advance(trial.rank.ordinal(), player.experienceLevel);
                if (carry < 0) return;
                consumeMaterials(player, trial.rank);
                updateEquipmentBand(player);
                player.setExperienceLevels(state.rank().firstLevel());
                player.setExperiencePoints(0);
                if (carry > 0) player.giveExperiencePoints((int) carry);
                PlayerLevelCapHandler.normalizeAttributeBudget(player, false);
                RpgPlayerBridge.attributes(player).markAllDirty();
                SyncSkillsPacket.sync(player);
                com.yichede.yichederrpg.skilltree.SkillTreeManager.sync(player, false);
                BreakthroughVisuals.play(player, state.rank());
                message(player, "success");
                sync(player, true);
            }
        }
        if (player.tickCount % 20 == 0) { updateEquipmentBand(player); sync(player, false); }
    }
    @SubscribeEvent
    public static void damage(LivingDamageEvent.Post event) {
        if (event.getHealthDamage() > 0 && event.getEntity() instanceof ServerPlayer player) cancel(player);
    }
    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (player.experienceLevel < 1) player.setExperienceLevels(1);
            updateEquipmentBand(player); sync(player, true);
        }
    }
    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) { TRIALS.remove(player.getUUID()); updateEquipmentBand(player); sync(player, true); }
    }
    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) { cancel(player); sync(player, true); }
    }
    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        TRIALS.remove(event.getEntity().getUUID()); LAST_SENT.remove(event.getEntity().getUUID());
    }
    private static void message(ServerPlayer player, String suffix) {
        RpgPlayerBridge.sendClientMessage(player, Component.translatable("life_growth.yichederrpg." + suffix), false);
    }
    private record Trial(LifeRank rank, ServerLevel level, Vec3 origin, int started) {}
}
