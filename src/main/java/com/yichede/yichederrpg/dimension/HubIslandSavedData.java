package com.yichede.yichederrpg.dimension;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgSavedDataBridge;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Optional;

public class HubIslandSavedData extends SavedData {

    private static final String DATA_NAME = YiCheDeRPG.MOD_ID + "_hub_island";
    private static final String MIRROR_DATA_NAME = YiCheDeRPG.MOD_ID + "_hub_mirror_island";

    public static final Codec<HubIslandSavedData> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.INT.fieldOf("generatedVersion").orElse(0).forGetter(data -> data.generatedVersion),
                    Codec.INT.fieldOf("generationPhase").orElse(0).forGetter(data -> data.generationPhase),
                    Codec.INT.fieldOf("pyramidY").orElse(64).forGetter(data -> data.pyramidY),
                    Codec.INT.fieldOf("pyramidX").orElse(Integer.MIN_VALUE).forGetter(data -> data.pyramidX),
                    Codec.INT.fieldOf("pyramidZ").orElse(Integer.MIN_VALUE).forGetter(data -> data.pyramidZ),
                    Codec.LONG.fieldOf("pyramidPlacedBlocks").orElse(0L).forGetter(data -> data.pyramidPlacedBlocks),
                    Codec.INT.optionalFieldOf("structureCursor", 0).forGetter(data -> data.structureCursor),
                    Codec.BOOL.optionalFieldOf("cloudCourt").forGetter(data -> data.cloudCourt)
            ).apply(instance, HubIslandSavedData::new)
    );

    public static final SavedDataType<HubIslandSavedData> TYPE =
            RpgSavedDataBridge.type(DATA_NAME, HubIslandSavedData::new, HubIslandSavedData::load, HubIslandSavedData::save);

    public static final SavedDataType<HubIslandSavedData> MIRROR_TYPE =
            RpgSavedDataBridge.type(MIRROR_DATA_NAME, HubIslandSavedData::new, HubIslandSavedData::load, HubIslandSavedData::save);

    private int generatedVersion;
    private int generationPhase;
    private int pyramidY;
    private int pyramidX;
    private int pyramidZ;
    private long pyramidPlacedBlocks;
    private int structureCursor;
    private Optional<Boolean> cloudCourt;

    public HubIslandSavedData() {
        this(0, 0, 64, Integer.MIN_VALUE, Integer.MIN_VALUE, 0L, 0, Optional.empty());
    }

    private HubIslandSavedData(int generatedVersion, int generationPhase, int pyramidY, int pyramidX, int pyramidZ,
                               long pyramidPlacedBlocks, int structureCursor, Optional<Boolean> cloudCourt) {
        this.cloudCourt = cloudCourt;
        this.generatedVersion = generatedVersion;
        this.generationPhase = generationPhase;
        this.pyramidY = pyramidY;
        this.pyramidX = pyramidX;
        this.pyramidZ = pyramidZ;
        this.pyramidPlacedBlocks = pyramidPlacedBlocks;
        this.structureCursor = Math.max(0, structureCursor);
    }

    public static HubIslandSavedData get(MinecraftServer server) {
        return RpgSavedDataBridge.overworld(server, TYPE);
    }

    public static HubIslandSavedData get(ServerLevel level) {
        return RpgSavedDataBridge.overworld(level, ModDimensions.isRPGHubMirror(level) ? MIRROR_TYPE : TYPE);
    }

    public static HubIslandSavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        return CODEC.parse(NbtOps.INSTANCE, tag).result().orElseGet(HubIslandSavedData::new);
    }

    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CODEC.encodeStart(NbtOps.INSTANCE, this)
                .result()
                .filter(CompoundTag.class::isInstance)
                .map(CompoundTag.class::cast)
                .ifPresent(tag::merge);
        return tag;
    }

    public boolean isGeneratedAtLeast(int version) {
        return generatedVersion >= version;
    }

    public boolean hasGeneratedMark() {
        return generatedVersion > 0;
    }

    Optional<Boolean> landscape() {
        return hasGeneratedMark() || isGenerationInProgress() ? cloudCourt.or(() -> Optional.of(false)) : cloudCourt;
    }

    boolean selectLandscape(boolean useLegacy) {
        if (cloudCourt.isEmpty()) {
            cloudCourt = Optional.of(landscape().orElse(!useLegacy));
            setDirty();
        }
        return cloudCourt.orElseThrow();
    }

    public boolean isGenerationInProgress() {
        return generationPhase > 0;
    }

    public int generationPhase() {
        return generationPhase;
    }

    public int structureCursor() {
        return structureCursor;
    }

    public void setStructureCursor(int cursor) {
        if (structureCursor == cursor) return;
        structureCursor = cursor;
        setDirty();
    }

    public int pyramidY() {
        return pyramidY;
    }

    public int pyramidX() {
        return pyramidX;
    }

    public int pyramidZ() {
        return pyramidZ;
    }

    public long pyramidPlacedBlocks() {
        return pyramidPlacedBlocks;
    }

    public boolean hasPyramidCursor() {
        return pyramidX != Integer.MIN_VALUE && pyramidZ != Integer.MIN_VALUE;
    }

    public void startGeneration(int phase, int pyramidStartY) {
        generationPhase = phase;
        structureCursor = 0;
        pyramidY = pyramidStartY;
        pyramidX = Integer.MIN_VALUE;
        pyramidZ = Integer.MIN_VALUE;
        pyramidPlacedBlocks = 0L;
        setDirty();
    }

    public void setGenerationPhase(int phase) {
        generationPhase = phase;
        structureCursor = 0;
        setDirty();
    }

    public void setPyramidProgress(int y, int x, int z, long placedBlocks) {
        pyramidY = y;
        pyramidX = x;
        pyramidZ = z;
        pyramidPlacedBlocks = placedBlocks;
        setDirty();
    }

    public void markGenerated(int version) {
        if (generatedVersion < version) {
            generatedVersion = version;
        }
        generationPhase = 0;
        structureCursor = 0;
        pyramidY = 64;
        pyramidX = Integer.MIN_VALUE;
        pyramidZ = Integer.MIN_VALUE;
        pyramidPlacedBlocks = 0L;
        setDirty();
    }

    public void clearGeneratedMark() {
        generatedVersion = 0;
        generationPhase = 0;
        structureCursor = 0;
        pyramidY = 64;
        pyramidX = Integer.MIN_VALUE;
        pyramidZ = Integer.MIN_VALUE;
        pyramidPlacedBlocks = 0L;
        setDirty();
    }
}
