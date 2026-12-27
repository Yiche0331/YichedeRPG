package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

import static com.yichede.yichederrpg.dungeon.DungeonManager.DungeonType;

/** Server-thread snapshots. Only a filesystem path crosses the async boundary; never a level or player. */
final class DungeonCapacity {
    static final String FULL = "message.yichederrpg.dungeon_sites_full";
    static final String LOW = "message.yichederrpg.dungeon_disk_low";
    private static final String UNKNOWN = "message.yichederrpg.dungeon_disk_unknown";
    private static final long MIB = 1024L * 1024;
    private static final EnumMap<DungeonType, Integer> STAGES = new EnumMap<>(DungeonType.class);
    private static CompletableFuture<Long> pending;
    private static long usable = -1;
    private static int checkedAt;
    private static Status state = Status.UNKNOWN;
    enum Status { UNKNOWN, LOW, WARN, OK }
    private DungeonCapacity() {}

    static Status status(long bytes, long warningMiB, long pauseMiB) {
        if (bytes < 0) return Status.UNKNOWN;
        if (bytes == 0 || bytes < pauseMiB * MIB) return Status.LOW;
        if (bytes < warningMiB * MIB) return Status.WARN;
        return Status.OK;
    }
    private static long sample(Path root) {
        try {
            return Files.getFileStore(root).getUsableSpace();
        } catch (IOException | RuntimeException ex) {
            return -1;
        }
    }

    static void start(MinecraftServer server) {
        checkedAt = server.getTickCount();
        accept(sample(server.getWorldPath(LevelResource.ROOT)), true);
        for (var type : DungeonType.values()) {
            ServerLevel level = server.getLevel(type.levelKey);
            if (level != null) observe(type, DungeonManager.capacity(level));
        }
    }

    static void clear() {
        pending = null;
        usable = -1;
        checkedAt = 0;
        state = Status.UNKNOWN;
        STAGES.clear();
    }

    static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        if (pending != null && pending.isDone()) {
            accept(pending.isCompletedExceptionally() ? -1 : pending.resultNow(), false);
            checkedAt = now;
            pending = null;
        }
        if (pending == null && now - checkedAt >= (state == Status.OK ? 1200 : 200)) {
            Path root = server.getWorldPath(LevelResource.ROOT);
            pending = CompletableFuture.supplyAsync(() -> sample(root));
        }
        if (pending != null && now - checkedAt > 1600 && state != Status.UNKNOWN) accept(-1, false);
        if (now % 200 == 0) {
            for (var type : DungeonType.values()) {
                ServerLevel level = server.getLevel(type.levelKey);
                if (level != null) observe(type, DungeonManager.capacity(level));
            }
        }
    }

    private static void accept(long bytes, boolean startup) {
        var previous = state;
        usable = bytes;
        state = status(bytes, DungeonConfig.DISK_WARN_MIB.get(), DungeonConfig.DISK_PAUSE_MIB.get());
        if (startup || previous != state) {
            if (state == Status.OK) YiCheDeRPG.LOGGER.info("[Dungeon] {}", disk());
            else YiCheDeRPG.LOGGER.warn("[Dungeon] {}；使用 /rpg dungeon status 檢查。", disk());
        }
    }

    static void observe(DungeonType type, DungeonTerrainLayout.Capacity cap) {
        int next = cap.stage();
        Integer previous = STAGES.put(type, next);
        if (previous != null && previous == next) return;
        if (next > 0) YiCheDeRPG.LOGGER.warn("[Dungeon] {}；{}", type.id, coordinates(cap));
        else if (previous != null) YiCheDeRPG.LOGGER.info("[Dungeon] {} 場地容量已恢復。", type.id);
    }

    static String refusal() {
        return switch (state) {
            case LOW -> LOW;
            case UNKNOWN -> UNKNOWN;
            case WARN, OK -> null;
        };
    }
    static boolean prefetch() { return state == Status.OK; }
    static String disk() {
        String available = usable < 0 ? "無法讀取" : String.format(Locale.ROOT, "%.2f GiB", usable / (1024.0 * MIB));
        return "存檔磁碟可用 " + available + "｜" + switch (state) {
            case UNKNOWN -> "暫停新入場及預生成，等待重新檢查";
            case LOW -> "空間不足，暫停新入場及預生成";
            case WARN -> "空間偏低，暫停預生成";
            case OK -> "正常";
        };
    }
    static String coordinates(DungeonTerrainLayout.Capacity cap) {
        String action = switch (cap.stage()) {
            case 100 -> "無新格位";
            case 95 -> "請安排維護，已停預生成";
            case 90 -> "已停預生成";
            case 80 -> "容量預警";
            default -> "正常";
        };
        return "本次已分配 " + cap.allocated() + "｜可新建 " + cap.remaining() + " / " + cap.total()
                + "｜已用或跳過 " + cap.percent() + "%｜" + action;
    }
}
