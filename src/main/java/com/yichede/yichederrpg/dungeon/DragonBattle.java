package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.boss.BossBalance;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.registry.ModTerrainTickets;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Server-thread only. A fight lasts exactly one session, not one dimension or chunk load. */
public final class DragonBattle {
    // The canonical session tag is already present on every dragon, including after chunk reload.
    // One index, no per-tick UUID decoding and no retained world/entity references.
    private static final Map<String, DragonBattle> ACTIVE = new HashMap<>();
    private final UUID id, bossId;
    private final String sessionTag;
    private final Set<UUID> crystals = new HashSet<>();
    private final ServerBossEvent bar;
    private final BlockPos center;
    private final DragonArena.Shape shape;
    final DragonNavigation navigation;
    private boolean running, victory, finished, resetOnLoad;
    private ChunkPos escort;
    private int lastFlightRenewal;
    private ChunkPos lastPos;
    private int missing;

    DragonBattle(UUID id, UUID bossId, DragonArena arena) {
        this.id = id;
        this.sessionTag = id.toString();
        this.bossId = bossId;
        this.center = new BlockPos(arena.x(), 0, arena.z());
        this.shape = arena.shape();
        this.navigation = new DragonNavigation(arena);
        this.lastPos = new ChunkPos(center.getX() >> 4, center.getZ() >> 4);
        this.bar = new ServerBossEvent(id, Component.translatable("entity.minecraft.ender_dragon"),
                BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
        label();
    }

    private void label() {
        bar.setName(Component.translatable("entity.minecraft.ender_dragon").append("  ｜  ")
                .append(Component.translatable("entity.minecraft.end_crystal")).append(" × " + crystals.size()));
    }
    boolean defeated() { return victory; }
    int liveCrystals() { return crystals.size(); }
    UUID barId() { return bar.getId(); }
    boolean ownsBoss(UUID session, UUID boss) { return id.equals(session) && bossId.equals(boss); }
    boolean registerCrystal(UUID crystal) { return !victory && crystals.add(crystal); }
    boolean breakCrystal(UUID crystal) {
        if (victory || !crystals.remove(crystal)) return false;
        label();
        return true;
    }
    boolean finish(UUID session, UUID boss) {
        if (victory || !ownsBoss(session, boss)) return false;
        victory = true;
        bar.removeAllPlayers();
        return true;
    }
    static boolean nest(ServerLevel level) { return level.dimension().equals(ModDimensions.DUNGEON_END_LEVEL); }

    /** No actor is created for a prepared slot. All accessed chunks have passed the preparation window. */
    static boolean start(ServerLevel level, UUID id, DragonArena arena, int targetLevel) {
        if (!nest(level) || level.getDragonFight() != null || ACTIVE.containsKey(id.toString())) return false;
        var info = DungeonSavedData.get(level).instance(id);
        var journal = DungeonSessionData.get(level);
        var session = journal.session(id);
        if (info == null || session == null || !"end".equals(info.typeId())
                || info.centerX() != arena.x() || info.centerZ() != arena.z()) return false;
        EnderDragon dragon = EntityTypes.ENDER_DRAGON.create(level, EntitySpawnReason.EVENT);
        if (dragon == null) return false;
        var fight = new DragonBattle(id, dragon.getUUID(), arena);
        ACTIVE.put(fight.sessionTag, fight);
        boolean accepted = false;
        try {
            for (var p : arena.spires()) {
                var pos = p.crystal();
                if (!level.getBlockState(pos.below()).is(Blocks.BEDROCK)) return false;
                EndCrystal crystal = EntityTypes.END_CRYSTAL.create(level, EntitySpawnReason.EVENT);
                if (crystal == null) return false;
                crystal.setPermanentlyInvulnerable(false);
                crystal.snapTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, level.getRandom().nextFloat() * 360, 0);
                fight.tag(crystal);
                if (!fight.registerCrystal(crystal.getUUID())) return false;
                if (!level.addFreshEntity(crystal)) return false;
                level.setBlock(pos, FireBlock.getState(level, pos), 2);
            }
            fight.label();
            dragon.snapTo(arena.x() + .5, 128, arena.z() + .5, level.getRandom().nextFloat() * 360, 0);
            fight.tag(dragon);
            dragon.setPersistenceRequired();
            session.putString("boss", dragon.getUUID().toString());
            journal.setDirty();
            RPGSystemAPI.getMonsterAPI().ifPresent(api ->
                    api.initializeMonster(dragon, BossBalance.level(targetLevel + 10), Rarity.LEGENDARY));
            if (!level.addFreshEntity(dragon)) return false;
            accepted = true;
            YiCheDeRPG.LOGGER.info("[Dungeon] Dragon nest {} at {}, {} ({})", id, arena.x(), arena.z(), arena.shape());
            return true;
        } finally {
            if (!accepted) close(level, id);
        }
    }

    private void tag(Entity entity) {
        entity.getPersistentData().putString(DungeonSessions.INSTANCE_TAG, sessionTag);
    }
    private static DragonBattle tagged(Entity entity) {
        return ACTIVE.get(entity.getPersistentData().getStringOr(DungeonSessions.INSTANCE_TAG, ""));
    }
    static boolean admit(ServerLevel level, Entity entity) {
        if (!nest(level) || !(entity instanceof EnderDragon || entity instanceof EndCrystal)) return true;
        DragonBattle fight = tagged(entity);
        if (fight == null) return false; // orphan, player-placed crystal or unrelated summon
        if (entity instanceof EndCrystal) return fight.crystals.contains(entity.getUUID());
        if (!fight.bossId.equals(entity.getUUID())) return false;
        EnderDragon dragon = (EnderDragon)entity;
        dragon.setFightOrigin(fight.center);
        // Vanilla checks head / neck collisions before placing them on the first AI tick.
        for (var part : dragon.getSubEntities()) part.snapTo(dragon.getX(), dragon.getY(), dragon.getZ(), 0, 0);
        new DragonFlight(fight, dragon).install();
        if (fight.resetOnLoad) fight.reset(dragon);
        return true;
    }

    private EnderDragon boss(ServerLevel level) {
        return level.getEntity(bossId) instanceof EnderDragon d && !d.isRemoved()
                && sessionTag.equals(d.getPersistentData().getStringOr(DungeonSessions.INSTANCE_TAG, "")) ? d : null;
    }
    static EnderDragon boss(ServerLevel level, UUID id) {
        var fight = ACTIVE.get(id.toString());
        return fight == null ? null : fight.boss(level);
    }
    private static DragonBattle lookup(EnderDragon dragon) {
        var fight = tagged(dragon);
        return fight != null && fight.bossId.equals(dragon.getUUID()) ? fight : null;
    }

    // stopTracking can run inside setPos, before the next AI tick and before the entity is saved.
    // Capture the destination, not the previous escort. Do not load chunks from a tracking callback.
    static void untracked(EnderDragon dragon) {
        var reason = dragon.getRemovalReason();
        if (reason != null && reason != Entity.RemovalReason.UNLOADED_TO_CHUNK) return;
        var fight = lookup(dragon);
        if (fight != null && !fight.finished && fight.navigation.recoverable(dragon.position()))
            fight.lastPos = dragon.chunkPosition();
    }

    boolean target(ServerPlayer p) {
        return running && !victory && p.level() instanceof ServerLevel level && nest(level)
                && !p.isRemoved() && p.isAlive() && !p.isSpectator() && !p.isCreative()
                && navigation.inside(p.position()) && bar.getPlayers().contains(p)
                && DungeonSessions.member(p, id) && !DungeonSessions.waiting(p);
    }
    ServerPlayer nearest(ServerLevel level, Vec3 from, int radius, int yRange) {
        ServerPlayer best = null;
        double min = radius * radius;
        for (ServerPlayer p : bar.getPlayers()) {
            double d = p.distanceToSqr(from);
            if (d <= min && Math.abs(p.getY() - from.y) <= yRange && p.level() == level && target(p)) {
                min = d; best = p;
            }
        }
        return best;
    }

    static List<ServerPlayer> participants(ServerLevel level, UUID id) {
        var data = DungeonSessionData.get(level);
        var session = data.session(id);
        var players = level.getServer().getPlayerList();
        var present = new ArrayList<ServerPlayer>();
        for (UUID member : DungeonSessionData.ids(session, "arrived")) {
            if (!id.equals(data.instance(member)) || DungeonSessionData.has(session, "left", member.toString())
                    || DungeonSessionData.has(session, "refunded", member.toString())) continue;
            var player = players.getPlayer(member);
            if (player != null && player.level() == level && !player.isRemoved()) present.add(player);
        }
        return present;
    }

    static void update(ServerLevel level, UUID id, List<ServerPlayer> present) {
        var fight = ACTIVE.get(id.toString());
        if (fight == null) return;
        fight.running = !present.isEmpty();
        for (ServerPlayer p : List.copyOf(fight.bar.getPlayers()))
            if (fight.victory || !present.contains(p)) fight.bar.removePlayer(p);
        if (present.isEmpty()) {
            fight.release(level);
            return;
        }
        var boss = fight.boss(level);
        if (boss == null) {
            // Resume the last flight chunk, not a fresh dragon. A temporarily unloaded boss is not a kill.
            if (fight.victory && fight.finished) return;
            if (++fight.missing > 60) {
                if (!fight.victory) DungeonSessions.abort(level.getServer(), id, "DRAGON_UNAVAILABLE", true);
                else {
                    fight.finished = true;
                    fight.release(level);
                }
                return;
            }
            fight.renew(level, fight.lastPos);
            return;
        }
        fight.missing = 0;
        fight.renew(level, boss.chunkPosition());
        if (!fight.victory) {
            for (ServerPlayer player : present) fight.bar.addPlayer(player);
            fight.bar.setProgress(Math.clamp(boss.getHealth() / Math.max(1, boss.getMaxHealth()), 0f, 1f));
        }
    }

    static void retry(ServerLevel level, UUID id) {
        var fight = ACTIVE.get(id.toString());
        if (fight == null || fight.victory) return;
        EnderDragon boss = fight.boss(level);
        if (boss == null) fight.resetOnLoad = true;
        else fight.reset(boss);
    }

    private void reset(EnderDragon dragon) {
        resetOnLoad = false;
        dragon.setHealth(dragon.getMaxHealth());
        dragon.setTarget(null);
        dragon.nearestCrystal = null;
        dragon.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);
        dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        bar.setProgress(1);
    }

    // A small sliding simulation window. FULL radius 3 gives entity ticking through radius 1.
    // Time-limited tickets survive short pauses but are neither forced nor persisted.
    private void renew(ServerLevel level, ChunkPos where) {
        lastPos = where;
        int now = level.getServer().getTickCount();
        if (where.equals(escort) && now - lastFlightRenewal < 20) return;
        var source = level.getChunkSource();
        var ticket = ModTerrainTickets.DRAGON_FLIGHT.get();
        source.addTicketWithRadius(ticket, where, ModTerrainTickets.FLIGHT_RADIUS);
        if (escort != null && !escort.equals(where)) source.removeTicketWithRadius(ticket, escort, ModTerrainTickets.FLIGHT_RADIUS);
        escort = where;
        lastFlightRenewal = now;
    }

    private void release(ServerLevel level) {
        if (escort == null) return;
        level.getChunkSource().removeTicketWithRadius(ModTerrainTickets.DRAGON_FLIGHT.get(), escort, ModTerrainTickets.FLIGHT_RADIUS);
        escort = null;
    }

    public static boolean pause(EnderDragon dragon) {
        if (dragon.level().isClientSide()) {
            // Vanilla does not sync fightOrigin. Derive it from the immutable grid, before landing particles.
            if (dragon.level().dimension().equals(ModDimensions.DUNGEON_END_LEVEL)) {
                BlockPos pos = dragon.blockPosition();
                int x = DungeonBounds.nearest(pos.getX(), DungeonTerrainLayout.CENTER_SPACING);
                int z = DungeonBounds.nearest(pos.getZ(), DungeonTerrainLayout.CENTER_SPACING);
                if (dragon.getFightOrigin().getX() != x || dragon.getFightOrigin().getZ() != z)
                    dragon.setFightOrigin(new BlockPos(x, 0, z));
            }
            return false;
        }
        if (!(dragon.level() instanceof ServerLevel level) || !nest(level)) return false;
        DragonBattle battle = lookup(dragon);
        if (battle == null || !battle.running) return true;
        if (!battle.victory && dragon.getPhaseManager().getCurrentPhase().getPhase() != EnderDragonPhase.DYING) {
            if (!battle.navigation.inside(dragon.position()))
                dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
            var velocity = dragon.getDeltaMovement();
            var adjusted = battle.navigation.brake(dragon.position(), velocity);
            if (adjusted != velocity) dragon.setDeltaMovement(adjusted);
        }
        battle.renew(level, dragon.chunkPosition());
        if (dragon.tickCount % 10 == 0 && !battle.victory)
            battle.bar.setProgress(Math.clamp(dragon.getHealth() / Math.max(1, dragon.getMaxHealth()), 0f, 1f));
        return false;
    }

    public static boolean handleCrystals(EnderDragon dragon) {
        if (!(dragon.level() instanceof ServerLevel level) || !nest(level)) return false;
        var fight = lookup(dragon);
        if (fight == null || !fight.running || fight.victory || fight.crystals.isEmpty()) {
            dragon.nearestCrystal = null;
            return true;
        }
        var current = dragon.nearestCrystal;
        if (current != null && (current.isRemoved() || !fight.crystals.contains(current.getUUID())))
            dragon.nearestCrystal = null;
        if (dragon.tickCount % 10 != 0) return true;
        EndCrystal nearest = null;
        double best = Double.POSITIVE_INFINITY;
        var box = dragon.getBoundingBox().inflate(32);
        for (UUID crystal : fight.crystals) {
            if (level.getEntity(crystal) instanceof EndCrystal c && !c.isRemoved() && box.intersects(c.getBoundingBox())) {
                double distance = dragon.distanceToSqr(c);
                if (distance < best) { nearest = c; best = distance; }
            }
        }
        dragon.nearestCrystal = nearest;
        if (nearest != null && dragon.getHealth() < dragon.getMaxHealth())
            dragon.setHealth(Math.min(dragon.getHealth() + 1, dragon.getMaxHealth()));
        return true;
    }

    public static boolean rejectHit(EndCrystal crystal, ServerLevel level, DamageSource source) {
        if (!nest(level)) return false;
        var fight = tagged(crystal);
        if (fight == null || !fight.running || fight.victory || !fight.crystals.contains(crystal.getUUID())) return true;
        Entity attacker = source.getEntity();
        if (attacker instanceof ServerPlayer p)
            return p.level() != level || !fight.bar.getPlayers().contains(p)
                    || !DungeonSessions.member(p, fight.id) || DungeonSessions.waiting(p);
        return attacker != null && !fight.id.equals(DungeonSessions.owner(attacker));
    }

    public static void destroyed(EndCrystal crystal, ServerLevel level, DamageSource source) {
        if (!nest(level)) return;
        var battle = tagged(crystal);
        if (battle == null || !battle.breakCrystal(crystal.getUUID())) return;
        var dragon = battle.boss(level);
        if (dragon != null && !battle.victory && battle.running)
            dragon.onCrystalDestroyed(level, crystal, crystal.blockPosition(), source);
    }

    static void defeated(ServerLevel level, EnderDragon dragon) {
        var battle = lookup(dragon);
        if (battle == null || battle.victory || !nest(level)) return;
        var info = DungeonSavedData.get(level).instance(battle.id);
        if (info == null || !level.dimension().equals(DungeonManager.levelKey(info)) || !"end".equals(info.typeId())
                || !DungeonSessions.complete(level, info) || !battle.finish(info.uuid(), dragon.getUUID())) return;
        DungeonCompletionReward.grantToInstancePlayers(level, info, "end_dragon");
        int minutes = DungeonRules.extractionSeconds(info.typeId()) / 60;
        for (ServerPlayer player : participants(level, battle.id)) {
            com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player,
                    Component.translatable("message.yichederrpg.dungeon_dragon_defeated_closing", minutes), false);
            DungeonManager.syncDungeonTimer(player, info);
        }
    }

    public static void deathEvent(EnderDragon dragon, ServerLevel level, int type, BlockPos pos, int data) {
        if (!nest(level)) { level.globalLevelEvent(type, pos, data); return; }
        var battle = lookup(dragon);
        if (battle == null) return;
        var packet = new ClientboundLevelEventPacket(type, pos, data, true);
        for (var p : participants(level, battle.id)) p.connection.send(packet);
    }

    public static void animationEnded(EnderDragon dragon) {
        if (!(dragon.level() instanceof ServerLevel level) || !nest(level) || !dragon.isRemoved()) return;
        var fight = lookup(dragon);
        if (fight != null) {
            fight.finished = true;
            fight.release(level);
        }
    }

    /** Read-only: entity lookup never requests a chunk or renews a simulation ticket. */
    static void describe(ServerLevel level, int page, List<String> lines) {
        var fights = ACTIVE.values().stream().sorted(Comparator.comparing(f -> f.id)).toList();
        if (fights.isEmpty()) {
            lines.add("目前沒有龍巢戰鬥。預備場地不會提前生成龍。");
            return;
        }
        int pages = Math.ceilDiv(fights.size(), 4);
        int current = Math.clamp(page, 1, pages);
        lines.add("龍巢戰鬥 " + current + "/" + pages
                + (current < pages ? "｜下一頁：/rpg dungeon status end " + (current + 1) : ""));
        int first = (current - 1) * 4;
        for (var f : fights.subList(first, Math.min(first + 4, fights.size()))) {
            var boss = f.boss(level);
            String state = f.victory ? "撤離中" : !f.running ? "待入場／暫停" : boss == null ? "等候龍載入"
                    : "戰鬥中 HP " + Math.round(boss.getHealth()) + "/" + Math.round(boss.getMaxHealth());
            lines.add(f.summary(state));
        }
    }

    String summary(String state) {
        String terrain = switch (shape) {
            case CROWN -> "冠環";
            case CRESCENT -> "弦月";
            case TERRACES -> "階地";
            case STAR -> "星芒";
            case RIFT -> "裂谷";
        };
        return "#" + Long.toUnsignedString(id.getLeastSignificantBits()) + " " + terrain + " X " + center.getX() + " Z " + center.getZ()
                + "｜" + state + "｜水晶 " + liveCrystals() + "/10";
    }

    static void close(ServerLevel level, UUID id) {
        var fight = ACTIVE.remove(id.toString());
        if (fight == null) return;
        fight.running = false;
        fight.bar.removeAllPlayers();
        fight.release(level);
        if (fight.boss(level) instanceof EnderDragon dragon) dragon.discard();
        for (UUID uuid : fight.crystals)
            if (level.getEntity(uuid) instanceof EndCrystal c && id.equals(DungeonSessions.owner(c))) c.discard();
        fight.crystals.clear();
    }
    static void clear() {
        for (var fight : ACTIVE.values()) fight.bar.removeAllPlayers();
        ACTIVE.clear();
    }
}
