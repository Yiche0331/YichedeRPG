package com.yichede.yichederrpg.dungeon;

import com.mojang.serialization.Codec;
import com.yichede.yichederrpg.platform.RpgSavedDataBridge;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import java.util.*;

/** Durable session journal; temporary worlds intentionally do not survive server restart. */
public final class DungeonSessionData extends SavedData {
    private static final Codec<Map<String, CompoundTag>> CODEC = Codec.unboundedMap(Codec.STRING, CompoundTag.CODEC);
    public static final SavedDataType<DungeonSessionData> TYPE = RpgSavedDataBridge.type(
            "yichederrpg_dungeon_sessions", DungeonSessionData::new, DungeonSessionData::load, DungeonSessionData::save);
    private final Map<String, CompoundTag> sessions = new LinkedHashMap<>();
    private final Map<UUID, UUID> membership = new HashMap<>();
    private final Map<String, String> names = new HashMap<>();
    public static DungeonSessionData get(ServerLevel level) { return RpgSavedDataBridge.overworld(level, TYPE); }
    public static DungeonSessionData load(CompoundTag tag, HolderLookup.Provider provider) {
        DungeonSessionData data = new DungeonSessionData();
        CODEC.parse(NbtOps.INSTANCE, tag.getCompoundOrEmpty("sessions")).result().ifPresent(data.sessions::putAll);
        Codec.unboundedMap(Codec.STRING, Codec.STRING).parse(NbtOps.INSTANCE, tag.getCompoundOrEmpty("names")).result().ifPresent(data.names::putAll);
        data.sessions.forEach((id, session) -> ids(session, "members").forEach(member -> data.membership.put(member, UUID.fromString(id))));
        return data;
    }
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CODEC.encodeStart(NbtOps.INSTANCE, sessions).result().ifPresent(value -> tag.put("sessions", value));
        Codec.unboundedMap(Codec.STRING, Codec.STRING).encodeStart(NbtOps.INSTANCE, names).result().ifPresent(value -> tag.put("names", value));
        return tag;
    }
    public CompoundTag session(UUID id) { return sessions.get(id.toString()); }
    boolean hasSession(String key) { return sessions.containsKey(key); }
    public static void transition(CompoundTag session, DungeonLifecycle next) {
        DungeonLifecycle old = DungeonLifecycle.valueOf(session.getStringOr("state", "PREPARING"));
        if (!old.mayEnter(next)) throw new IllegalStateException("Dungeon transition " + old + " -> " + next);
        session.putString("state", next.name());
    }
    public Set<UUID> allIds() { return sessions.keySet().stream().map(UUID::fromString).collect(java.util.stream.Collectors.toSet()); }
    public UUID instance(UUID player) { return membership.get(player); }
    public void remember(net.minecraft.server.level.ServerPlayer player) {
        if (!player.getGameProfile().name().equals(names.put(player.getUUID().toString(), player.getGameProfile().name()))) setDirty();
    }
    public String name(UUID player) { return names.getOrDefault(player.toString(), player.toString()); }
    public void create(UUID id, UUID leader, Collection<UUID> members, String type, int level, String difficulty) {
        CompoundTag s = new CompoundTag();
        s.putString("leader", leader.toString()); s.putString("type", type); s.putInt("level", level);
        s.putString("difficulty", difficulty); s.putString("state", "PREPARING");
        s.putLong("created", System.currentTimeMillis());
        s.putInt("size", members.size());
        for (UUID member : members) { add(s, "members", member.toString()); membership.put(member, id); }
        sessions.put(id.toString(), s); setDirty();
    }
    public Set<UUID> members(UUID id) { return ids(session(id), "members"); }
    public void join(UUID id, UUID player) {
        CompoundTag s = session(id); if (s == null) return;
        add(s, "members", player.toString()); add(s, "arrived", player.toString()); membership.put(player, id); setDirty();
        s.putInt("size", members(id).size());
    }
    public void leave(UUID player) { membership.remove(player); }
    public void close(UUID id) {
        for (UUID player : members(id)) membership.remove(player, id);
        sessions.remove(id.toString()); setDirty();
    }
    public DungeonDifficulty difficulty(UUID id) {
        CompoundTag s = session(id); return s == null ? DungeonDifficulty.NORMAL : DungeonDifficulty.fromId(s.getStringOr("difficulty", "normal"));
    }
    public static void add(CompoundTag session, String key, String value) {
        CompoundTag values = session.getCompoundOrEmpty(key); values.putBoolean(value, true); session.put(key, values);
    }
    public static boolean has(CompoundTag session, String key, String value) {
        return session != null && session.getCompoundOrEmpty(key).getBooleanOr(value, false);
    }
    public static Set<UUID> ids(CompoundTag session, String key) {
        if (session == null) return Set.of();
        Set<UUID> result = new LinkedHashSet<>();
        for (String value : session.getCompoundOrEmpty(key).keySet()) {
            try { result.add(UUID.fromString(value)); } catch (IllegalArgumentException ignored) {}
        }
        return result;
    }
}
