package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.lifeskill.HarvestEligibility;
import com.yichede.yichederrpg.lifeskill.HarvestProvenanceSavedData;
import com.yichede.yichederrpg.teleport.TeleportAccessRules;
import com.yichede.yichederrpg.teleport.TeleportAttempt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Actual production persistence/routing rules; no player, world, or client is launched. */
public final class HarvestTeleportIntegrityRegressionTest {
    private static void check(boolean ok, String label) { MaintenanceRegressionTest.require(ok, label); }
    public static void run() throws Exception {
        teleportCompensation();
        var data = new HarvestProvenanceSavedData();
        for (int n = 0; n < 4096; n++) data.put(new BlockPos(n - 2048, n % 384 - 64, -n), "minecraft:diamond_ore");
        check(data.size() == 4096, "all placed ores tracked without expiring");
        var saved = data.save(new CompoundTag(), null);
        var loaded = HarvestProvenanceSavedData.load(saved, null);
        check(loaded.size() == data.size(), "provenance survives SavedData serialization");
        for (int n = 0; n < 4096; n++) check(loaded.block(new BlockPos(n - 2048, n % 384 - 64, -n)).equals("minecraft:diamond_ore"), "persisted coordinate and block " + n);
        var pos = new BlockPos(99, 76, 101);
        data.put(pos, "minecraft:oak_log"); long old = data.token(pos);
        data.put(pos, "minecraft:oak_log");
        data.removeIfUnchanged(pos, old);
        check(data.block(pos).equals("minecraft:oak_log"), "same-tick new placement survives old break cleanup");
        data.removeIfUnchanged(pos, data.token(pos));
        check(data.token(pos) == 0, "matching break clears record");
        data.put(pos, "minecraft:oak_log");
        check(!data.consumeNatural(pos), "in-place stripped log cannot erase placement provenance");
        check(data.consumeNatural(pos), "later naturally regenerated resource is eligible");
        check(new HarvestProvenanceSavedData().block(new BlockPos(-2048, -64, 0)).isEmpty(), "independent dimension data has no shared coordinates");
        for (Direction direction : Direction.values()) {
            var moved = new HarvestProvenanceSavedData();
            List<BlockPos> sources = new ArrayList<>(); Map<BlockPos, String> snapshot = new LinkedHashMap<>();
            for (int n = 0; n < 12; n++) {
                BlockPos source = BlockPos.ZERO.relative(direction, n); sources.add(source);
                if (n % 3 != 1) { String id = "test:ore_" + n; snapshot.put(source, id); moved.put(source, id); }
            }
            moved.move(sources, snapshot, direction);
            check(moved.block(BlockPos.ZERO).isEmpty(), "piston origin cleared " + direction);
            for (int n = 0; n < 12; n++) check(moved.block(BlockPos.ZERO.relative(direction, n + 1)).equals(n % 3 == 1 ? "" : "test:ore_" + n), "overlapping piston provenance " + direction + n);
            check(moved.size() == snapshot.size(), "piston keeps only placed blocks");
        }
        check(HarvestEligibility.hasHarvestTool(Blocks.WHEAT.defaultBlockState(), ItemStack.EMPTY), "hand farming remains valid");
        check(HarvestEligibility.hasHarvestTool(Blocks.OAK_LOG.defaultBlockState(), ItemStack.EMPTY), "non-tool-required native eligibility");
        check(!HarvestEligibility.hasHarvestTool(Blocks.DIAMOND_ORE.defaultBlockState(), ItemStack.EMPTY), "wrong-tool mining denied");
        BlockPos opened = new BlockPos(100, 64, 200);
        check(TeleportAccessRules.sessionValid(true, opened, opened, 64, 100, 101), "nearby authorized session");
        check(!TeleportAccessRules.sessionValid(false, opened, opened, 0, 100, 101), "dimension spoof denied");
        check(!TeleportAccessRules.sessionValid(true, opened, opened.east(), 0, 100, 101), "source position spoof denied");
        for (double distance : new double[]{-1, 64.01, Double.NaN, Double.POSITIVE_INFINITY})
            check(!TeleportAccessRules.sessionValid(true, opened, opened, distance, 100, 101), "invalid distance denied " + distance);
        check(!TeleportAccessRules.sessionValid(true, opened, opened, 0, 100, 99), "clock rewind denied");
        check(!TeleportAccessRules.sessionValid(true, opened, opened, 0, 100, 101 + TeleportAccessRules.SESSION_TICKS), "expired session denied");
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            var candidates = TeleportAccessRules.landingCandidates(opened, facing);
            check(candidates.size() == 360 && new HashSet<>(candidates).size() == 360, "bounded unique candidates");
            check(candidates.getFirst().equals(opened.relative(facing, 2)), "facing preferred exit");
            for (BlockPos candidate : candidates) {
                int dx = Math.abs(candidate.getX() - opened.getX()), dz = Math.abs(candidate.getZ() - opened.getZ());
                check(dx <= 4 && dz <= 4 && Math.abs(candidate.getY() - opened.getY()) <= 2, "landing search bounded");
                check(dx > 1 || dz > 1, "never land inside invisible array footprint");
            }
        }
        String harvest = Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/lifeskill/HarvestEligibility.java"));
        check(harvest.contains("!event.isCanceled()") && harvest.contains("!player.isCreative()") && harvest.contains("!player.isSpectator()"), "cancelled and creative reward guards");
        String life = Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/lifeskill/LifeSkillEventHandler.java"));
        String mining = Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/event/MiningDropHandler.java"));
        check(life.contains("onBlockDrops(BlockDropsEvent") && mining.contains("onOreDrops(BlockDropsEvent"), "both reward paths use successful native drops");
        check(life.contains("onKelpFertilize") && life.contains("tryGrowWithKelp"), "kelp fertilizer retained");
        String teleport = Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/teleport/PsynergyTeleportManager.java"));
        check(teleport.contains("level.hasChunkAt(pos)") && teleport.contains("TeleportAccessRules.sessionValid"), "session guard does not load arbitrary source chunks");
        check(teleport.indexOf("if (landing == null)") < teleport.indexOf("if (!source.consumeEnergy(cost))"), "reserve after safe landing check");
        check(teleport.contains("!level.noCollision(player, box)") && teleport.contains("isFaceSturdy"), "landing checks collision and floor");
        for (String locale : List.of("zh_tw", "en_us")) {
            var lang = MaintenanceRegressionTest.read("src/main/resources/assets/yichederrpg/lang/" + locale + ".json");
            for (String key : List.of("access_expired", "vehicle_blocked", "no_safe_landing", "failed", "capacity_full", "recovery_incomplete", "refund_failed"))
                check(lang.has("message.yichederrpg.psynergy_teleport." + key), "teleport rejection translated " + key);
        }
    }

    private static void teleportCompensation() {
        var order = new ArrayList<String>();
        var success = TeleportAttempt.execute(() -> { order.add("transfer"); return true; },
                () -> { throw new AssertionError("successful transfer must not roll back"); },
                () -> { throw new AssertionError("successful transfer must keep energy cost"); });
        check(success.success() && !success.refunded() && order.equals(List.of("transfer")), "successful teleport retains normal cost and path");
        for (int transferMode = 0; transferMode < 2; transferMode++) {
            for (int restoreMode = 0; restoreMode < 3; restoreMode++) {
                int move = transferMode, restore = restoreMode;
                int[] balance = {0}, restores = {0}, refunds = {0};
                order.clear();
                var result = TeleportAttempt.execute(() -> {
                    order.add("transfer");
                    if (move == 1) throw new IllegalStateException("native callback threw after move");
                    return false;
                }, () -> {
                    order.add("restore"); restores[0]++;
                    if (restore == 2) throw new IllegalStateException("return trip veto callback threw");
                    return restore == 0;
                }, () -> { order.add("refund"); refunds[0]++; balance[0] += 500; });
                check(!result.success() && result.refunded() && balance[0] == 500 && refunds[0] == 1,
                        "failed/throwing native teleport returns reserved energy exactly once");
                check(restores[0] == 1 && result.recovered() == (restore == 0), "return false/exception is not reported as complete recovery");
                check(result.failures().size() == move + (restore == 2 ? 1 : 0), "all callback exceptions retained for diagnostics");
                check(order.equals(List.of("transfer", "restore", "refund")), "rollback exception never skips refund");
            }
        }
        var failedRefund = TeleportAttempt.execute(() -> false, () -> false,
                () -> { throw new IllegalStateException("refund callback failed"); });
        check(!failedRefund.refunded() && !failedRefund.recovered() && failedRefund.failures().size() == 1,
                "failed compensation cannot claim energy was refunded");
    }
}
