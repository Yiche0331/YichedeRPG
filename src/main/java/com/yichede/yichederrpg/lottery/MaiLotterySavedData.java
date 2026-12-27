package com.yichede.yichederrpg.lottery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgSavedDataBridge;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class MaiLotterySavedData extends SavedData {
    private static final String DATA_NAME = YiCheDeRPG.MOD_ID + "_mai_lottery";
    private static final Codec<UUID> UUID_CODEC = Codec.STRING.xmap(UUID::fromString, UUID::toString);

    public record Entry(String ticketId, UUID playerId, String playerName, int drawId, List<Integer> numbers) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("ticketId").forGetter(Entry::ticketId),
                UUID_CODEC.fieldOf("playerId").forGetter(Entry::playerId),
                Codec.STRING.fieldOf("playerName").forGetter(Entry::playerName),
                Codec.INT.fieldOf("drawId").forGetter(Entry::drawId),
                Codec.INT.listOf().fieldOf("numbers").forGetter(Entry::numbers)
        ).apply(instance, Entry::new));
    }

    public record Result(String ticketId, UUID playerId, String playerName, int drawId, List<Integer> numbers,
                         List<Integer> winningNumbers, int hits, boolean closed) {
        public static final Codec<Result> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("ticketId").forGetter(Result::ticketId),
                UUID_CODEC.fieldOf("playerId").forGetter(Result::playerId),
                Codec.STRING.fieldOf("playerName").forGetter(Result::playerName),
                Codec.INT.fieldOf("drawId").forGetter(Result::drawId),
                Codec.INT.listOf().fieldOf("numbers").forGetter(Result::numbers),
                Codec.INT.listOf().fieldOf("winningNumbers").forGetter(Result::winningNumbers),
                Codec.INT.fieldOf("hits").forGetter(Result::hits),
                Codec.BOOL.fieldOf("closed").orElse(false).forGetter(Result::closed)
        ).apply(instance, Result::new));
    }

    public static final Codec<MaiLotterySavedData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("currentDrawId").orElse(1).forGetter(data -> data.currentDrawId),
            Codec.LONG.fieldOf("nextDrawGameTime").orElse(-1L).forGetter(data -> data.nextDrawGameTime),
            Codec.BOOL.fieldOf("drawing").orElse(false).forGetter(data -> data.drawing),
            Codec.INT.fieldOf("revealIndex").orElse(0).forGetter(data -> data.revealIndex),
            Codec.LONG.fieldOf("nextRevealGameTime").orElse(-1L).forGetter(data -> data.nextRevealGameTime),
            Codec.INT.listOf().fieldOf("drawNumbers").orElse(List.of()).forGetter(data -> data.drawNumbers),
            Codec.INT.listOf().fieldOf("revealedNumbers").orElse(List.of()).forGetter(data -> data.revealedNumbers),
            Entry.CODEC.listOf().fieldOf("entries").orElse(List.of()).forGetter(data -> data.entries),
            Result.CODEC.listOf().fieldOf("results").orElse(List.of()).forGetter(data -> data.results)
    ).apply(instance, MaiLotterySavedData::new));

    public static final SavedDataType<MaiLotterySavedData> TYPE =
            RpgSavedDataBridge.type(DATA_NAME, MaiLotterySavedData::new, MaiLotterySavedData::load, MaiLotterySavedData::save);

    private int currentDrawId = 1;
    private long nextDrawGameTime = -1L;
    private boolean drawing;
    private int revealIndex;
    private long nextRevealGameTime = -1L;
    private final List<Integer> drawNumbers = new ArrayList<>();
    private final List<Integer> revealedNumbers = new ArrayList<>();
    private final List<Entry> entries = new ArrayList<>();
    private final List<Result> results = new ArrayList<>();

    public MaiLotterySavedData() {
    }

    private MaiLotterySavedData(int currentDrawId, long nextDrawGameTime, boolean drawing, int revealIndex,
                                long nextRevealGameTime, List<Integer> drawNumbers,
                                List<Integer> revealedNumbers, List<Entry> entries, List<Result> results) {
        this.currentDrawId = currentDrawId;
        this.nextDrawGameTime = nextDrawGameTime;
        this.drawing = drawing;
        this.revealIndex = revealIndex;
        this.nextRevealGameTime = nextRevealGameTime;
        this.drawNumbers.addAll(drawNumbers);
        this.revealedNumbers.addAll(revealedNumbers);
        this.entries.addAll(entries);
        this.results.addAll(results);
    }

    public static MaiLotterySavedData get(MinecraftServer server) {
        return RpgSavedDataBridge.overworld(server, TYPE);
    }

    public static MaiLotterySavedData load(CompoundTag tag, HolderLookup.Provider provider) {
        return CODEC.parse(provider.createSerializationContext(NbtOps.INSTANCE), tag)
                .result()
                .orElseGet(MaiLotterySavedData::new);
    }

    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        CODEC.encodeStart(provider.createSerializationContext(NbtOps.INSTANCE), this)
                .result()
                .filter(CompoundTag.class::isInstance)
                .map(CompoundTag.class::cast)
                .ifPresent(tag::merge);
        return tag;
    }

    public int currentDrawId() {
        return currentDrawId;
    }

    public long nextDrawGameTime() {
        return nextDrawGameTime;
    }

    public boolean drawing() {
        return drawing;
    }

    public int revealIndex() {
        return revealIndex;
    }

    public long nextRevealGameTime() {
        return nextRevealGameTime;
    }

    public List<Integer> drawNumbers() {
        return drawNumbers;
    }

    public List<Integer> revealedNumbers() {
        return revealedNumbers;
    }

    public List<Entry> entries() {
        return entries;
    }

    public List<Result> results() {
        return results;
    }

    public void ensureScheduled(long now, long intervalTicks) {
        if (nextDrawGameTime <= 0L) {
            nextDrawGameTime = now + intervalTicks;
            setDirty();
        }
    }

    public void addEntry(Entry entry) {
        entries.add(entry);
        setDirty();
    }

    public void addResult(Result result) {
        results.removeIf(existing -> existing.ticketId().equals(result.ticketId()));
        results.add(result);
        setDirty();
    }

    public Optional<Result> resultFor(String ticketId) {
        return results.stream()
                .filter(result -> result.ticketId().equals(ticketId))
                .findFirst();
    }

    public boolean closeResult(String ticketId) {
        for (int i = 0; i < results.size(); i++) {
            Result result = results.get(i);
            if (!result.ticketId().equals(ticketId)) {
                continue;
            }
            if (result.closed()) {
                return false;
            }
            results.set(i, new Result(
                    result.ticketId(),
                    result.playerId(),
                    result.playerName(),
                    result.drawId(),
                    result.numbers(),
                    result.winningNumbers(),
                    result.hits(),
                    true
            ));
            setDirty();
            return true;
        }
        return false;
    }

    public void startDrawing(long firstRevealGameTime, List<Integer> numbers) {
        drawing = true;
        revealIndex = 0;
        nextRevealGameTime = firstRevealGameTime;
        drawNumbers.clear();
        drawNumbers.addAll(numbers);
        revealedNumbers.clear();
        setDirty();
    }

    public int revealNext(long nextTime) {
        int number = drawNumbers.get(revealIndex);
        revealedNumbers.add(number);
        revealIndex++;
        nextRevealGameTime = nextTime;
        setDirty();
        return number;
    }

    public void finishAndScheduleNext(long now, long intervalTicks) {
        drawing = false;
        revealIndex = 0;
        nextRevealGameTime = -1L;
        drawNumbers.clear();
        revealedNumbers.clear();
        entries.clear();
        currentDrawId++;
        nextDrawGameTime = now + intervalTicks;
        setDirty();
    }

    public void skipEmptyDraw(long now, long intervalTicks) {
        currentDrawId++;
        nextDrawGameTime = now + intervalTicks;
        drawing = false;
        revealIndex = 0;
        nextRevealGameTime = -1L;
        drawNumbers.clear();
        revealedNumbers.clear();
        setDirty();
    }
}
