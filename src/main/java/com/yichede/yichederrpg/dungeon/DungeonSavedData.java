package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yichede.yichederrpg.platform.RpgSavedDataBridge;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DungeonSavedData extends SavedData {
    private static final String DATA_NAME = YiCheDeRPG.MOD_ID + "_instance_registry";
    
    public record InstanceInfo(
            UUID uuid, 
            String typeId, 
            String levelKey, 
            long createdTime, 
            double centerX, 
            double centerZ, 
            int targetLevel,
            float riftProgress,
            boolean bossSpawned,
            boolean animalTransportUsed
    ) {
        
        public static final Codec<InstanceInfo> SIMPLE_CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        Codec.STRING.fieldOf("uuid").forGetter(i -> i.uuid.toString()),
                        Codec.STRING.fieldOf("typeId").forGetter(i -> i.typeId),
                        Codec.STRING.fieldOf("levelKey").forGetter(i -> i.levelKey),
                        Codec.LONG.fieldOf("createdTime").forGetter(i -> i.createdTime),
                        Codec.DOUBLE.fieldOf("centerX").forGetter(i -> i.centerX),
                        Codec.DOUBLE.fieldOf("centerZ").forGetter(i -> i.centerZ),
                        Codec.INT.fieldOf("targetLevel").orElse(1).forGetter(i -> i.targetLevel),
                        Codec.FLOAT.fieldOf("riftProgress").orElse(0.0f).forGetter(i -> i.riftProgress),
                        Codec.BOOL.fieldOf("bossSpawned").orElse(false).forGetter(i -> i.bossSpawned),
                        Codec.BOOL.fieldOf("animalTransportUsed").orElse(false).forGetter(i -> i.animalTransportUsed)
                ).apply(instance, (uuidStr, type, key, time, x, z, lvl, prog, boss, animalTransportUsed) ->
                    new InstanceInfo(UUID.fromString(uuidStr), type, key, time, x, z, lvl, prog, boss, animalTransportUsed))
        );
    }

    public static final Codec<DungeonSavedData> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    InstanceInfo.SIMPLE_CODEC.listOf().fieldOf("instances").forGetter(data -> data.instances.values().stream().toList())
            ).apply(instance, instances -> {
                DungeonSavedData data = new DungeonSavedData();
                instances.forEach(i -> data.instances.put(i.uuid, i));
                data.reindex();
                return data;
            })
    );

    public static final SavedDataType<DungeonSavedData> TYPE =
            RpgSavedDataBridge.type(DATA_NAME, DungeonSavedData::new, DungeonSavedData::load, DungeonSavedData::save);

    private final Map<UUID, InstanceInfo> instances = new HashMap<>();
    private final Map<String, Map<Long, java.util.Set<UUID>>> spatial = new HashMap<>();
    private static long cell(int x, int z) { return ((long) x << 32) ^ (z & 0xffffffffL); }
    private void reindex() {
        spatial.clear();
        for (InstanceInfo info : instances.values()) spatial.computeIfAbsent(info.levelKey, ignored -> new HashMap<>())
                .computeIfAbsent(cell((int) Math.floor(info.centerX / 2048), (int) Math.floor(info.centerZ / 2048)), ignored -> new java.util.HashSet<>()).add(info.uuid);
    }
    public java.util.List<InstanceInfo> nearby(String dimension, int x, int z) {
        var cells = spatial.get(dimension); if (cells == null) return java.util.List.of();
        java.util.List<InstanceInfo> result = new java.util.ArrayList<>();
        int cx = Math.floorDiv(x, 2048), cz = Math.floorDiv(z, 2048);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
            for (UUID id : cells.getOrDefault(cell(cx + dx, cz + dz), java.util.Set.of())) {
                InstanceInfo info = instances.get(id); if (info != null) result.add(info);
            }
        return result;
    }

    public DungeonSavedData() {}

    public static DungeonSavedData get(ServerLevel level) {
        return RpgSavedDataBridge.overworld(level, TYPE);
    }

    public static DungeonSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        return CODEC.parse(NbtOps.INSTANCE, tag).result().orElseGet(DungeonSavedData::new);
    }

    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CODEC.encodeStart(NbtOps.INSTANCE, this)
                .result()
                .filter(CompoundTag.class::isInstance)
                .map(CompoundTag.class::cast)
                .ifPresent(tag::merge);
        return tag;
    }

    public void addInstance(InstanceInfo info) {
        instances.put(info.uuid, info);
        reindex();
        setDirty();
    }

    public void removeInstance(UUID uuid) {
        instances.remove(uuid);
        reindex();
        DungeonCompletionReward.clearInstance(uuid);
        setDirty();
    }

    public void clearInstances() {
        if (!instances.isEmpty()) {
            instances.clear();
            spatial.clear();
            DungeonCompletionReward.clearAll();
            setDirty();
        }
    }

    InstanceInfo instance(UUID id) { return id == null ? null : instances.get(id); }

    public Map<UUID, InstanceInfo> getInstances() {
        return java.util.Collections.unmodifiableMap(instances);
    }
    
    public void updateProgress(UUID uuid, float progress, boolean bossSpawned) {
        InstanceInfo old = instances.get(uuid);
        if (old != null) {
            instances.put(uuid, new InstanceInfo(old.uuid, old.typeId, old.levelKey, old.createdTime, old.centerX, old.centerZ, old.targetLevel, progress, bossSpawned, old.animalTransportUsed));
            setDirty();
        }
    }

    public void markAnimalTransportUsed(UUID uuid) {
        InstanceInfo old = instances.get(uuid);
        if (old != null && !old.animalTransportUsed) {
            instances.put(uuid, new InstanceInfo(old.uuid, old.typeId, old.levelKey, old.createdTime, old.centerX, old.centerZ, old.targetLevel, old.riftProgress, old.bossSpawned, true));
            setDirty();
        }
    }
}
