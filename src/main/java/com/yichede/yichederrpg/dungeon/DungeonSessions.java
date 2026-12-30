package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.dimension.TeleportManager;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.*;

/** Server-authoritative lifecycle. World generation and themed encounters remain separate. */
public final class DungeonSessions {
    public static final String INSTANCE_TAG = "yichederrpg:dungeon_session";
    public static final String MAIN_BOSS = "yichederrpg:dungeon_main_boss";
    private DungeonSessions() {}
    public static void evacuate(ServerPlayer player, String type) {
        if ("ancient_cave".equals(type)) TeleportManager.returnDungeonPlayerToLastOverworldPosition(player);
        else TeleportManager.teleportToRPGHub(player);
        if (ModDimensions.isDungeon(player.level())) TeleportManager.returnDungeonPlayerToLastOverworldPosition(player);
    }
    public static UUID owner(Entity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return null;
        if (entity instanceof ServerPlayer player) return DungeonSessionData.get(level).instance(player.getUUID());
        String id = entity.getPersistentData().getStringOr(INSTANCE_TAG, "");
        if (id.isEmpty()) return null;
        try { return UUID.fromString(id); }
        catch (IllegalArgumentException ignored) { return null; }
    }
    public static boolean member(ServerPlayer player, UUID id) {
        return id.equals(owner(player)) && !DungeonSessionData.has(DungeonSessionData.get((ServerLevel) player.level()).session(id), "left", player.getUUID().toString());
    }
    public static void refund(MinecraftServer server, UUID id, UUID player) {
        var data = DungeonSessionData.get(server.overworld()); var s = data.session(id);
        if (!DungeonSessionData.has(s, "paid", player.toString())) return;
        DungeonManager.DungeonType.fromId(s.getStringOr("type", "")).ifPresent(type -> {
            if (type.ticketItem != Items.AIR) DungeonLootSavedData.get(server.overworld()).grantOnce(player,
                    id + "/refund", List.of(new ItemStack(type.ticketItem)));
        });
        DungeonSessionData.add(s, "refunded", player.toString()); data.setDirty();
        if (!DungeonSessionData.has(s, "arrived", player.toString())) {
            DungeonSessionData.add(s, "left", player.toString()); data.leave(player); data.setDirty();
        }
    }
    public static void abort(MinecraftServer server, UUID id, String reason, boolean refundAll) {
        var data = DungeonSessionData.get(server.overworld()); var s = data.session(id);
        if (s == null) return;
        DungeonSessionData.transition(s, DungeonLifecycle.ABORTED); s.putString("reason", reason); data.setDirty();
        for (UUID playerId : data.members(id)) {
            if (refundAll || !DungeonSessionData.has(s, "arrived", playerId.toString())) refund(server, id, playerId);
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player != null && ModDimensions.isDungeon(player.level()) && id.equals(owner(player))) {
                DungeonManager.clearDungeonTimer(player);
                evacuate(player, s.getStringOr("type", ""));
                if ("EXTRACTION_COMPLETE".equals(reason)) {
                    RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dungeon_extracted"), false);
                } else if ("DRAGON_UNAVAILABLE".equals(reason)) {
                    RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.dungeon_dragon_unavailable"), false);
                } else tell(player, "場次結束：" + reason + (refundAll ? "；門票已退至戰利品庫。" : "；已結算獎勵保留。"));
            }
        }
        var info = DungeonSavedData.get(server.overworld()).instance(id);
        if (info != null) {
            ServerLevel level = server.getLevel(DungeonManager.levelKey(info));
            if (level != null) {
                DungeonEventHandler.expireInstance(level, info); // Also retires receipts and closes the session.
                return;
            }
            DungeonSavedData.get(server.overworld()).removeInstance(id);
        }
        DungeonLootSavedData.get(server.overworld()).retireReceipts(id);
        data.close(id);
    }
    public static void recover(MinecraftServer server) {
        var data = DungeonSessionData.get(server.overworld());
        var loot = DungeonLootSavedData.get(server.overworld());
        data.allIds().forEach(loot::observeReceiptScope);
        com.yichede.yichederrpg.worldevent.WorldBossEventSavedData.get(server.overworld()).eventId().ifPresent(loot::observeReceiptScope);
        for (UUID id : data.allIds()) abort(server, id, "SERVER_RESTART", !data.session(id).getStringOr("state", "").equals("EXTRACTING"));
        DungeonSavedData.get(server.overworld()).clearInstances();
        var remaining = new java.util.HashSet<UUID>();
        com.yichede.yichederrpg.worldevent.WorldBossEventSavedData.get(server.overworld()).eventId().ifPresent(remaining::add);
        DungeonLootSavedData.get(server.overworld()).compactRecoveredReceipts(remaining);
    }
    public static int cancel(ServerPlayer player) {
        UUID id = owner(player);
        if (id == null) { DungeonEntryInviteManager.cancel(player.level().getServer(), player); return 1; }
        var data = DungeonSessionData.get((ServerLevel) player.level()); var s = data.session(id);
        if (s == null) return 0;
        String state = s.getStringOr("state", "");
        if (state.equals("PREPARING") || state.equals("READY")) cancelBeforeEntry(player.level().getServer(), id);
        else {
            boolean used = DungeonSessionData.has(s, "arrived", player.getUUID().toString());
            if (!used) refund(player.level().getServer(), id, player.getUUID());
            DungeonSessionData.add(s, "left", player.getUUID().toString()); data.leave(player.getUUID()); data.setDirty();
            evacuate(player, s.getStringOr("type", ""));
            tell(player, used ? "已撤離；本次門票不退還，已結算獎勵保留。" : "已取消未完成的入場，門票退至戰利品庫。");
        }
        return 1;
    }
    public static void disconnected(ServerPlayer player) {
        DungeonEntryInviteManager.cancelForMember(player.level().getServer(), player.getUUID());
        var data = DungeonSessionData.get((ServerLevel) player.level()); UUID id = data.instance(player.getUUID());
        var s = id == null ? null : data.session(id); if (s == null) return;
        String state = s.getStringOr("state", "");
        if ((state.equals("PREPARING") || state.equals("READY")) && s.getIntOr("size", 0) > 1
                && !DungeonManager.DungeonType.ANCIENT_CAVE.id.equals(s.getStringOr("type", ""))) {
            cancelBeforeEntry(player.level().getServer(), id);
            return;
        }
        CompoundTag offline = s.getCompoundOrEmpty("offline");
        offline.putLong(player.getUUID().toString(), System.currentTimeMillis() + DungeonConfig.RECONNECT_SECONDS.get() * 1000L);
        s.put("offline", offline); data.setDirty();
    }
    private static void cancelBeforeEntry(MinecraftServer server, UUID id) {
        var members = DungeonSessionData.get(server.overworld()).members(id);
        abort(server, id, "CANCELED_BEFORE_ENTRY", true);
        for (UUID member : members) {
            ServerPlayer online = server.getPlayerList().getPlayer(member);
            if (online == null) continue;
            RpgPlayerBridge.sendClientMessage(online, Component.empty(), true);
            RpgPlayerBridge.sendClientMessage(online, Component.translatable("message.yichederrpg.dungeon_entry_cancelled"), false);
        }
    }
    public static boolean reconnect(ServerPlayer player) {
        var data = DungeonSessionData.get((ServerLevel) player.level()); UUID id = data.instance(player.getUUID());
        var s = id == null ? null : data.session(id); if (s == null) return false;
        if (s.getCompoundOrEmpty("offline").getLongOr(player.getUUID().toString(), 0L) < System.currentTimeMillis()) return false;
        var info = DungeonSavedData.get((ServerLevel) player.level()).getInstances().get(id);
        if (info == null || DungeonSessionData.has(s, "left", player.getUUID().toString())) return false;
        if (!DungeonSessionData.has(s, "arrived", player.getUUID().toString())) return false;
        checkpoint(player, s); tell(player, "已返回保留場次，戰鬥與時間不重置。"); return true;
    }
    public static void departed(ServerPlayer player) {
        var data = DungeonSessionData.get((ServerLevel) player.level()); UUID id = data.instance(player.getUUID());
        var s = id == null ? null : data.session(id); if (s == null) return;
        if (!Set.of("RUNNING", "BOSS", "EXTRACTING").contains(s.getStringOr("state", ""))
                || DungeonSessionData.has(s, "dead", player.getUUID().toString())) return;
        if (!player.level().dimension().identifier().toString().equals(s.getStringOr("dimension", ""))) {
            DungeonSessionData.add(s, "left", player.getUUID().toString()); data.leave(player.getUUID()); data.setDirty();
        }
    }
    public static void checkpoint(ServerPlayer player, CompoundTag s) {
        ServerLevel level = player.level().getServer().getLevel(com.yichede.yichederrpg.platform.RpgPlatform.levelKeyFromId(s.getStringOr("dimension", "minecraft:overworld")));
        if (level == null) return;
        boolean inBoss = s.contains("boss") || s.getStringOr("state", "").equals("BOSS");
        String prefix = inBoss ? "" : "checkpoint";
        TeleportManager.teleportPlayerToDimension(player, level, s.getIntOr(prefix + "x", s.getIntOr("x", 0)) + .5,
                s.getIntOr(prefix + "y", s.getIntOr("y", 80)) + 1.1, s.getIntOr(prefix + "z", s.getIntOr("z", 0)) + .5);
    }
    public static void died(ServerPlayer player) {
        var data = DungeonSessionData.get((ServerLevel) player.level()); UUID id = data.instance(player.getUUID());
        var s = id == null ? null : data.session(id); if (s == null) return;
        DungeonSessionData.add(s, "dead", player.getUUID().toString()); data.setDirty();
    }
    public static void respawn(ServerPlayer player) {
        var data = DungeonSessionData.get((ServerLevel) player.level()); UUID id = data.instance(player.getUUID());
        var s = id == null ? null : data.session(id); if (s != null) checkpoint(player, s);
    }
    public static boolean waiting(ServerPlayer player) {
        var data = DungeonSessionData.get((ServerLevel) player.level()); UUID id = data.instance(player.getUUID());
        return id != null && DungeonSessionData.has(data.session(id), "dead", player.getUUID().toString());
    }
    public static void objective(ServerLevel level, DungeonSavedData.InstanceInfo info, String objective) {
        var data = DungeonSessionData.get(level); var s = data.session(info.uuid()); if (s == null) return;
        if (DungeonSessionData.has(s, "completed", objective)) return;
        DungeonSessionData.add(s, "completed", objective);
        if (!s.contains("boss")) s.putInt("retries", 0);
        s.putInt("objectives", s.getIntOr("objectives", 0) + 1);
        if (!s.contains("boss") && !s.getStringOr("state", "").equals("BOSS")) s.remove("dead");
        data.setDirty();
        if ("ancient_cave".equals(info.typeId())) complete(level, info);
    }
    static boolean beginExtraction(CompoundTag s, String type, long created, long victory) {
        if (s == null || !Set.of("RUNNING", "BOSS").contains(s.getStringOr("state", ""))) return false;
        DungeonSessionData.transition(s, DungeonLifecycle.EXTRACTING);
        s.remove("dead");
        s.putLong("extractUntil", DungeonRules.extractionDeadline(type, created, victory));
        return true;
    }
    public static boolean complete(ServerLevel level, DungeonSavedData.InstanceInfo info) {
        var data = DungeonSessionData.get(level);
        if (!beginExtraction(data.session(info.uuid()), info.typeId(), info.createdTime(), System.currentTimeMillis())) return false;
        data.setDirty();
        DungeonCompletionReward.grantToInstancePlayers(level, info, "main_complete");
        return true;
    }
    public static String objectiveText(ServerLevel level, UUID id) {
        var data = DungeonSessionData.get(level); var s = data.session(id); if (s == null) return "";
        String state = s.getStringOr("state", "");
        String prefix = "Lv." + s.getIntOr("level", 1) + " " + data.difficulty(id).getDisplayName() + "｜";
        if (state.equals("EXTRACTING")) return prefix + (s.getStringOr("type", "").equals("herb_realm") ? "限時採集" : "已通關") + "／用 /rpg dungeon leave 撤離";
        if (state.equals("BOSS")) return prefix + "擊敗首領；死亡者等待本次戰鬥結束";
        return prefix + switch (s.getStringOr("type", "")) {
            case "rift" -> "清除威脅、處理裂隙事件";
            case "herb_realm" -> "擊敗守護者，解鎖靈藥採集區";
            case "end" -> "摧毀水晶並擊敗終界龍";
            case "end_outer" -> "探索不同區域 " + s.getIntOr("objectives", 0) + "/" + DungeonRules.objectiveCount(data.difficulty(id).ordinal());
            case "ancient_cave" -> "探索洞府、解除封印並擊敗守衛";
            default -> "完成區域事件 " + s.getIntOr("objectives", 0) + "/" + DungeonRules.objectiveCount(data.difficulty(id).ordinal()) + "，解鎖首領";
        };
    }
    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        var data = DungeonSessionData.get(server.overworld()); long now = System.currentTimeMillis();
        for (UUID id : data.allIds()) {
            var s = data.session(id); String state = s.getStringOr("state", "");
            if (state.equals("PREPARING") || state.equals("READY") || state.equals("ENTERING")) continue;
            var info = DungeonSavedData.get(server.overworld()).getInstances().get(id);
            if (info == null) { data.close(id); continue; }
            ServerLevel level = server.getLevel(DungeonManager.levelKey(info));
            if (level == null) { abort(server, id, "WORLD_UNAVAILABLE", true); continue; }
            List<ServerPlayer> present = "end".equals(info.typeId()) ? DragonBattle.participants(level, id)
                    : level.players().stream().filter(p -> member(p, id)).toList();
            if (info.typeId().equals("end")) {
                DragonBattle.update(level, id, present);
                if (data.session(id) == null) continue; // a missing boss can close and refund the session
            }
            if (state.equals("EXTRACTING") && now >= s.getLongOr("extractUntil", now)) { abort(server, id, "EXTRACTION_COMPLETE", false); continue; }
            if (present.isEmpty()) {
                if (data.members(id).stream().allMatch(member -> DungeonSessionData.has(s, "left", member.toString()))) {
                    abort(server, id, "ALL_WITHDRAWN", false); continue;
                }
                long since = s.getLongOr("emptySince", 0L);
                if (since == 0L) { s.putLong("emptySince", now); data.setDirty(); }
                else if (now - since >= DungeonConfig.RECONNECT_SECONDS.get() * 1000L) abort(server, id, "RECONNECT_EXPIRED", false);
                continue;
            }
            if (s.contains("emptySince")) { s.remove("emptySince"); data.setDirty(); }
            for (ServerPlayer player : present) {
                if (waiting(player)) {
                    if (player.isAlive() && player.distanceToSqr(s.getIntOr("x", 0), s.getIntOr("y", 80) + 1, s.getIntOr("z", 0)) > 25) checkpoint(player, s);
                    RpgPlayerBridge.sendClientMessage(player, Component.literal("[副本] 已倒下，等待遭遇結束或全隊失敗。"), true);
                }
            }
            boolean boss = state.equals("BOSS") || s.contains("boss") && !state.equals("EXTRACTING") || info.bossSpawned() && !state.equals("EXTRACTING")
                    || (info.typeId().equals("end") || info.typeId().equals("herb_realm")) && !state.equals("EXTRACTING");
            boolean offlineAlive = data.members(id).stream().anyMatch(member -> !DungeonSessionData.has(s, "dead", member.toString())
                    && s.getCompoundOrEmpty("offline").getLongOr(member.toString(), 0L) >= now
                    && server.getPlayerList().getPlayer(member) == null);
            if (!state.equals("EXTRACTING") && !offlineAlive && present.stream().allMatch(p -> waiting(p) || !p.isAlive())
                    && now >= s.getLongOr("retryAt", 0L)) {
                int retries = s.getIntOr("retries", 0) + 1; s.putInt("retries", retries);
                if (retries > DungeonRules.retries(data.difficulty(id).ordinal())) { abort(server, id, "RETRIES_EXHAUSTED", false); continue; }
                if (info.typeId().equals("end")) {
                    DragonBattle.retry(level, id);
                } else {
                    DungeonEncounterManager.resetActive(level, info);
                    for (Entity entity : level.getAllEntities()) if (entity instanceof Mob mob && id.equals(owner(entity))) {
                        mob.setHealth(mob.getMaxHealth());
                        mob.setTarget(null);
                    }
                }
                s.remove("dead"); s.remove("pulseDue"); s.remove("tailDue"); s.putLong("retryAt", now + 5000); data.setDirty();
                present.stream().filter(ServerPlayer::isAlive).forEach(p -> checkpoint(p, s));
            }
            if (!boss && s.contains("dead")) { s.remove("dead"); data.setDirty(); }
            DungeonEncounterManager.tickInstance(level, info);
            if (state.equals("RUNNING")) {
                if (info.typeId().equals("end_outer")) {
                    for (ServerPlayer p : present) {
                        int dx = (int) (p.getX() - info.centerX()), dz = (int) (p.getZ() - info.centerZ());
                        if (dx * dx + dz * dz > 160 * 160) objective(level, info, "survey:" + Math.floorDiv(dx, 256) + ":" + Math.floorDiv(dz, 256));
                    }
                }
                int needed = DungeonRules.objectiveCount(data.difficulty(id).ordinal());
                if (s.getIntOr("objectives", 0) >= needed) {
                    if (info.typeId().equals("end_outer")) complete(level, info);
                    else if (Set.of("plains", "desert", "ice", "nether").contains(info.typeId())) spawnBoss(level, info, s);
                }
            }
            if (!state.equals("EXTRACTING") && s.contains("boss")) DungeonSessionEvents.bossMechanic(level, info, s, present);
        }
    }
    private static void spawnBoss(ServerLevel level, DungeonSavedData.InstanceInfo info, CompoundTag s) {
        var type = switch (info.typeId()) { case "desert" -> EntityTypes.HUSK; case "ice" -> EntityTypes.STRAY; case "nether" -> EntityTypes.PIGLIN_BRUTE; default -> EntityTypes.VINDICATOR; };
        BlockPos spawn = new BlockPos(s.getIntOr("x", 0), s.getIntOr("y", 80) + 1, s.getIntOr("z", 0));
        Mob mob = type.create(level, null, spawn, EntitySpawnReason.EVENT, true, false);
        if (mob == null) { spawnFailed(level, info, s); return; }
        RPGSystemAPI.getMonsterAPI().ifPresent(api -> api.initializeMonster(mob, info.targetLevel(), Rarity.LEGENDARY));
        mob.getPersistentData().putString(INSTANCE_TAG, info.uuid().toString()); mob.getPersistentData().putBoolean(MAIN_BOSS, true);
        mob.setPersistenceRequired(); mob.setCustomName(Component.literal("[Lv." + info.targetLevel() + "] " + DungeonTailBossMechanics.name(info.typeId()))); mob.setCustomNameVisible(true);
        if (!level.addFreshEntity(mob)) { spawnFailed(level, info, s); return; }
        s.putString("boss", mob.getUUID().toString()); DungeonSessionData.transition(s, DungeonLifecycle.BOSS); DungeonSessionData.get(level).setDirty();
        level.players().stream().filter(p -> member(p, info.uuid())).forEach(p -> tell(p, "區域守衛已現身入口平台（" + spawn.getX() + ", " + spawn.getZ() + "），請返回迎戰。"));
    }
    public static void spawnFailed(ServerLevel level, DungeonSavedData.InstanceInfo info, CompoundTag s) {
        int attempts = s.getIntOr("spawnFailures", 0) + 1; s.putInt("spawnFailures", attempts); DungeonSessionData.get(level).setDirty();
        if (attempts >= 3) abort(level.getServer(), info.uuid(), "BOSS_SPAWN_FAILED", true);
    }
    public static void tell(ServerPlayer player, String message) { RpgPlayerBridge.sendClientMessage(player, Component.literal("[副本] " + message), false); }
}
