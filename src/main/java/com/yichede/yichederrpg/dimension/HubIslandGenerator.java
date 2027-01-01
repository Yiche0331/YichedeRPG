package com.yichede.yichederrpg.dimension;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.block.DormantChaosFruitTreeCoreBlock;
import com.yichede.yichederrpg.blockentity.DormantChaosFruitTreeCoreBlockEntity;
import com.yichede.yichederrpg.hubraid.HubRaidManager;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.spiritpool.SpiritPoolVisuals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.Util;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.Container;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;

import java.util.concurrent.CompletableFuture;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class HubIslandGenerator {

    public static final int CENTER_X = 0;
    public static final int TOP_Y = 64;
    private static final int BOTTOM_Y = HubChunkGenerator.BOTTOM_Y;
    public static final int CENTER_Z = 0;
    public static final int WORLD_BOSS_ARENA_RADIUS = 32;
    public static final String CLASS_INSTRUCTOR_TAG = "yichederrpg:class_instructor";
    public static final int TRAINING_ARENA_CENTER_X = CENTER_X;
    public static final int TRAINING_ARENA_CENTER_Z = CENTER_Z - 63;
    public static final int TRAINING_ARENA_BASE_Y = TOP_Y + 15;
    public static final int TRAINING_ARENA_RADIUS = 12;

    private static final int OLD_TRAINING_ARENA_CENTER_X = CENTER_X + 96;
    private static final int OLD_TRAINING_ARENA_CENTER_Z = CENTER_Z - 96;
    private static final int OLD_TRAINING_ARENA_BASE_Y = TOP_Y + 8;

    private static final int GUILD_HALL_VERSION = 34;
    private static final int GENERATION_PHASE_PYRAMID = 1;
    private static final int GENERATION_PHASE_CENTER = 2;
    private static final int GENERATION_PHASE_HALL = 3;
    private static final int GENERATION_PHASE_SERVICE_NPCS = 4;
    private static final int GENERATION_PHASE_LOOT_AND_TRASH = 5;
    private static final int GENERATION_PHASE_TRAINING_ARENA = 6;
    private static final int GENERATION_PHASE_HERB_GARDEN = 7;
    private static final int GENERATION_PHASE_SPIRIT_POOL = 8;
    private static final int GENERATION_PHASE_DORMANT_TREE = 9;
    private static final int GENERATION_PHASE_ANIMAL_DOCK = 10;
    private static final int GENERATION_PHASE_FINAL_AUDIT = 11;
    private static final long GENERATION_TICK_BUDGET_NANOS = 2_000_000L;
    private static final int GENERATION_TIME_CHECK_INTERVAL = 64;
    private static final long PYRAMID_TOTAL_BLOCKS = estimatePyramidBlockCount();
    private static final int DORMANT_CHAOS_TREE_OFFSET_X = 33;
    private static final int DORMANT_CHAOS_TREE_OFFSET_Y = 1;
    private static final int DORMANT_CHAOS_TREE_OFFSET_Z = -18;
    private static final int PREVIOUS_DORMANT_CHAOS_TREE_OFFSET_X = 18;
    private static final int PREVIOUS_DORMANT_CHAOS_TREE_OFFSET_Y = 1;
    private static final int PREVIOUS_DORMANT_CHAOS_TREE_OFFSET_Z = -18;
    private static final List<BlockPos> DEFAULT_BARRIER_ANCHOR_POSITIONS = List.of(
            BlockPos.containing(-6.7D, 65.0D, -25.3D),
            BlockPos.containing(-6.7D, 65.0D, -37.7D),
            BlockPos.containing(7.7D, 65.0D, -25.3D),
            BlockPos.containing(7.7D, 65.0D, -37.7D)
    );
    private static final List<BlockPos> DEFAULT_PSYNERGY_TURRET_POSITIONS = List.of(
            BlockPos.containing(-10.5D, 65.0D, -18.5D),
            BlockPos.containing(-10.5D, 65.0D, -40.5D),
            BlockPos.containing(11.5D, 65.0D, -40.5D),
            BlockPos.containing(11.5D, 65.0D, -18.5D)
    );
    private static final Identifier HALL_SNAPSHOT = Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, "hub/hall_snapshot.json");
    private static final Random RANDOM = new Random();
    public static final int CLASS_INSTRUCTOR_SPAWN_Y = TOP_Y + 16;
    private static HubGenerationJob activeGenerationJob;
    private static final java.util.Set<ServerLevel> ROOTS_CHECKED =
            java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

    public static BlockPos getWorldBossArenaCenter() {
        return new BlockPos(CENTER_X, TOP_Y + 1, CENTER_Z + 55);
    }

    public static BlockPos getLootBarrelPos() {
        return new BlockPos(CENTER_X - 2, TOP_Y + 11, CENTER_Z - 34);
    }

    public static BlockPos getLootSignPos() {
        return new BlockPos(CENTER_X - 2, TOP_Y + 11, CENTER_Z - 33);
    }

    public static BlockPos getRaidMirrorPortalCenterPos() {
        return new BlockPos(CENTER_X, TOP_Y + 3, CENTER_Z - 62);
    }

    public static BlockPos getRaidMirrorPortalExitPos() {
        return new BlockPos(CENTER_X, TOP_Y + 1, CENTER_Z - 59);
    }

    public static BlockPos getTrashCanPos() {
        return new BlockPos(CENTER_X - 3, TOP_Y + 11, CENTER_Z - 34);
    }

    public static BlockPos getTrashCanSignPos() {
        return new BlockPos(CENTER_X - 3, TOP_Y + 11, CENTER_Z - 33);
    }

    public static AABB getServiceNpcArea() {
        return new AABB(CENTER_X - 32, TOP_Y - 2, CENTER_Z - 56, CENTER_X + 32, TOP_Y + 30, CENTER_Z - 8);
    }

    public static AABB getClassInstructorMigrationArea() {
        return new AABB(CENTER_X - 48, TOP_Y + 8, CENTER_Z - 48, CENTER_X + 48, TOP_Y + 26, CENTER_Z - 16);
    }

    public static int classInstructorSpawnX(String type) {
        return switch (type) {
            case "skill_instructor" -> CENTER_X;
            default -> CENTER_X;
        };
    }

    public static int classInstructorSpawnZ(String type) {
        return switch (type) {
            case "skill_instructor" -> CENTER_Z - 27;
            default -> CENTER_Z - 27;
        };
    }

    public static int resolveServiceNpcSpawnY(ServerLevel level, int x, int y, int z) {
        BlockPos base = new BlockPos(x, y, z);
        if (canStandAt(level, base)) {
            return y;
        }
        for (int dy = 1; dy <= 8; dy++) {
            BlockPos candidate = base.below(dy);
            if (canStandAt(level, candidate)) {
                return candidate.getY();
            }
        }
        for (int dy = 1; dy <= 4; dy++) {
            BlockPos candidate = base.above(dy);
            if (canStandAt(level, candidate)) {
                return candidate.getY();
            }
        }
        return y;
    }

    private static boolean canStandAt(ServerLevel level, BlockPos pos) {
        return !level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty()
                && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
    }

    public static BlockPos getSpiritPoolCorePos() {
        return new BlockPos(CENTER_X, TOP_Y, CENTER_Z - 48);
    }

    public static BlockPos getDormantChaosFruitTreeCorePos() {
        return getSpiritPoolCorePos().offset(
                DORMANT_CHAOS_TREE_OFFSET_X,
                DORMANT_CHAOS_TREE_OFFSET_Y,
                DORMANT_CHAOS_TREE_OFFSET_Z);
    }

    private static BlockPos getPreviousDormantChaosFruitTreeCorePos() {
        return getSpiritPoolCorePos().offset(
                PREVIOUS_DORMANT_CHAOS_TREE_OFFSET_X,
                PREVIOUS_DORMANT_CHAOS_TREE_OFFSET_Y,
                PREVIOUS_DORMANT_CHAOS_TREE_OFFSET_Z);
    }

    /** One short asynchronous request per distinct service chunk, only for setup or an explicit refresh. */
    public static void loadServiceNpcArea(ServerLevel level) {
        NPCRespawnHandler.requestServiceChunks(level);
    }

    public static boolean isIslandReady(ServerLevel level) {
        var saved = HubIslandSavedData.get(level);
        return !saved.isGenerationInProgress() && saved.isGeneratedAtLeast(GUILD_HALL_VERSION);
    }

    public static void onServerAboutToStart() {
        resetGenerationState();
    }

    static void onServerStopped() {
        resetGenerationState();
    }

    private static void resetGenerationState() {
        activeGenerationJob = null;
        ROOTS_CHECKED.clear();
    }

    public static void tickPreload(MinecraftServer server) {
        if (activeGenerationJob != null) {
            activeGenerationJob.tick();
            return;
        }

        tickPreloadLevel(server.getLevel(ModDimensions.RPG_HUB_LEVEL));
        if (activeGenerationJob != null) {
            return;
        }
        tickPreloadLevel(server.getLevel(ModDimensions.RPG_HUB_MIRROR_LEVEL));
    }

    private static void tickPreloadLevel(ServerLevel hubLevel) {
        if (hubLevel == null) {
            return;
        }

        HubIslandSavedData savedData = HubIslandSavedData.get(hubLevel);
        if (!savedData.isGenerationInProgress() && savedData.isGeneratedAtLeast(GUILD_HALL_VERSION)) {
            if (!hubLevel.players().isEmpty() && !ROOTS_CHECKED.contains(hubLevel)) {
                BlockPos tree = getDormantChaosFruitTreeCorePos();
                if (hubLevel.hasChunksAt(tree.offset(-10, 0, -12), tree.offset(10, 0, 7))) {
                    if (HubChunkGenerator.cloudCourt(hubLevel)) ChaosGrove.upgrade(hubLevel, tree);
                    else refreshExistingDormantChaosTreeRoots(hubLevel);
                    ROOTS_CHECKED.add(hubLevel);
                }
            }
            return;
        }

        if (savedData.isGenerationInProgress()) {
            activeGenerationJob = new HubGenerationJob(hubLevel, savedData);
            YiCheDeRPG.LOGGER.info("[RPG Hub] Resuming incremental hub island generation for {} at phase {}",
                    hubLevel.dimension().identifier(), savedData.generationPhase());
            activeGenerationJob.tick();
            return;
        }

        BlockPos center = new BlockPos(CENTER_X, TOP_Y, CENTER_Z);
        if (!savedData.hasGeneratedMark() && (hasTerrainGenerator(hubLevel) || !hasHubIslandFootprint(hubLevel, center))) {
            startInitialGeneration(hubLevel, savedData);
            activeGenerationJob.tick();
            return;
        }

        refreshExistingHubIfNeeded(hubLevel, savedData);
    }

    public static boolean refreshHubServiceNPCs(MinecraftServer server) {
        ServerLevel hubLevel = server.getLevel(ModDimensions.RPG_HUB_LEVEL);
        if (hubLevel == null) {
            return false;
        }

        if (!ensureIslandExists(hubLevel)) {
            return false;
        }
        refreshServiceNPCs(hubLevel);
        return true;
    }

    public static boolean refreshHubHerbGarden(MinecraftServer server) {
        ServerLevel hubLevel = server.getLevel(ModDimensions.RPG_HUB_LEVEL);
        if (hubLevel == null) {
            return false;
        }

        if (!ensureIslandExists(hubLevel)) {
            return false;
        }
        HubBuildPlan plan = new HubBuildPlan();
        buildHerbGarden(plan, HubChunkGenerator.cloudCourt(hubLevel));
        plan.applyAll(hubLevel);
        return true;
    }

    public static boolean ensureIslandExists(ServerLevel level) {
        BlockPos center = new BlockPos(CENTER_X, TOP_Y, CENTER_Z);
        HubIslandSavedData savedData = HubIslandSavedData.get(level);

        if (savedData.isGenerationInProgress()) {
            if (activeGenerationJob == null) {
                activeGenerationJob = new HubGenerationJob(level, savedData);
            }
            return false;
        }
        if (savedData.isGeneratedAtLeast(GUILD_HALL_VERSION)) return true;

        if (activeGenerationJob != null && !activeGenerationJob.matches(level)) return false;
        if (savedData.hasGeneratedMark() || (!hasTerrainGenerator(level) && hasHubIslandFootprint(level, center))) {
            refreshExistingHubIfNeeded(level, savedData);
            return true;
        }

        startInitialGeneration(level, savedData);
        return false;
    }

    public static int generationProgressPercent(MinecraftServer server) {
        ServerLevel hubLevel = server.getLevel(ModDimensions.RPG_HUB_LEVEL);
        if (hubLevel == null) {
            return 0;
        }
        return generationProgressPercent(hubLevel);
    }

    public static int generationProgressPercent(ServerLevel level) {
        HubIslandSavedData savedData = HubIslandSavedData.get(level);
        if (savedData.isGeneratedAtLeast(GUILD_HALL_VERSION)) {
            return 100;
        }
        return generationProgressPercent(savedData);
    }

    private static int generationProgressPercent(HubIslandSavedData savedData) {
        if (!savedData.isGenerationInProgress()) {
            return 0;
        }
        if (savedData.generationPhase() == GENERATION_PHASE_PYRAMID) {
            long pyramidProgress = PYRAMID_TOTAL_BLOCKS <= 0L
                    ? 0L
                    : Math.min(90L, savedData.pyramidPlacedBlocks() * 90L / PYRAMID_TOTAL_BLOCKS);
            return (int) pyramidProgress;
        }
        int postPyramidPhase = Math.max(0, savedData.generationPhase() - GENERATION_PHASE_CENTER);
        return savedData.pyramidPlacedBlocks() == 0
                ? Math.min(99, 5 + postPyramidPhase * 10) : Math.min(99, 90 + postPyramidPhase);
    }

    private static boolean hasTerrainGenerator(ServerLevel level) {
        return level.getChunkSource().getGenerator() instanceof HubChunkGenerator;
    }

    private static int initialPhase(ServerLevel level) {
        return hasTerrainGenerator(level) ? GENERATION_PHASE_CENTER : GENERATION_PHASE_PYRAMID;
    }

    private static void startInitialGeneration(ServerLevel level, HubIslandSavedData savedData) {
        if (!savedData.isGenerationInProgress()) {
            savedData.startGeneration(initialPhase(level), TOP_Y);
            YiCheDeRPG.LOGGER.info("[RPG Hub] Starting incremental hub island generation");
        }
        activeGenerationJob = new HubGenerationJob(level, savedData);
    }

    private static void refreshExistingHubIfNeeded(ServerLevel level, HubIslandSavedData savedData) {
        refreshExistingDormantChaosTreeRoots(level);
        if (!savedData.isGeneratedAtLeast(GUILD_HALL_VERSION)) {
            YiCheDeRPG.LOGGER.info("[RPG Hub] Updating hub services to version {}", GUILD_HALL_VERSION);
            boolean mirror = ModDimensions.isRPGHubMirror(level);
            if (mirror) {
                repairLegacyRaidMirrorPortalOverlap(level);
                HubBuildPlan plan = new HubBuildPlan();
                buildRaidMirrorPortal(plan);
                clearOldClassTrainingArena(level);
                buildClassTrainingArena(plan);
                plan.applyAll(level);
                buildDormantChaosFruitTreeCore(level);
                HubAnimalDockingManager.buildDefaultDock(level);
            }
            refreshServiceNPCs(level);
            placeLootBarrel(level);
            placeTrashCan(level);
            placeDefaultDefenseFacilities(level);
            savedData.markGenerated(GUILD_HALL_VERSION);
        }
    }

    private static long estimatePyramidBlockCount() {
        long count = 0L;
        for (int y = TOP_Y; y >= BOTTOM_Y; y--) {
            int radius = pyramidRadius(y);
            int radiusSq = radius * radius;
            for (int x = -radius; x <= radius; x++) {
                int maxZ = (int) Math.floor(Math.sqrt(radiusSq - x * x));
                count += maxZ * 2L + 1L;
            }
        }
        return count;
    }

    private static int pyramidRadius(int y) {
        return HubChunkGenerator.radius(y);
    }

    private static boolean hasHubIslandFootprint(ServerLevel level, BlockPos center) {
        if (!level.getBlockState(center).isAir()) {
            return true;
        }
        return countNonAirFootprint(level, center, 12, 2, 4) >= 8
                || countNonAirFootprint(level, new BlockPos(CENTER_X, TOP_Y, CENTER_Z - 30), 12, 4, 4) >= 8
                || countNonAirFootprint(level, new BlockPos(CENTER_X + 58, TOP_Y, CENTER_Z - 24), 12, 2, 4) >= 8;
    }

    private static int countNonAirFootprint(ServerLevel level, BlockPos center, int radius, int yRange, int step) {
        int count = 0;
        for (int dx = -radius; dx <= radius; dx += step) {
            for (int dz = -radius; dz <= radius; dz += step) {
                for (int dy = -yRange; dy <= yRange; dy++) {
                    if (!level.getBlockState(center.offset(dx, dy, dz)).isAir()) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private static BlockState stainedGlass(DyeColor color) {
        return Blocks.STAINED_GLASS.pick(color).defaultBlockState();
    }

    private static BlockState carpet(DyeColor color) {
        return Blocks.CARPET.pick(color).defaultBlockState();
    }

    private static void generateCenterStructure(HubBuildPlan level) {
        int platformRadius = 12;
        for (int x = -platformRadius; x <= platformRadius; x++) {
            for (int z = -platformRadius; z <= platformRadius; z++) {
                if (x * x + z * z <= platformRadius * platformRadius) {
                    level.setBlock(new BlockPos(CENTER_X + x, TOP_Y, CENTER_Z + z), Blocks.STONE_BRICKS.defaultBlockState(), 3);
                }
            }
        }
        level.setBlock(new BlockPos(CENTER_X, TOP_Y, CENTER_Z), Blocks.LODESTONE.defaultBlockState(), 3);
    }

    private static CompletableFuture<HubBuildPlan> prepareHall(ServerLevel level) {
        if (HubChunkGenerator.cloudCourt(level)) {
            boolean mirror = ModDimensions.isRPGHubMirror(level);
            return CompletableFuture.supplyAsync(() -> {
                var plan = new HubBuildPlan();
                new HubPalace(plan, mirror).hall();
                buildRaidMirrorPortal(plan);
                return plan;
            }, Util.backgroundExecutor().forName("hubHall"));
        }
        var resource = level.getServer().getResourceManager().getResource(HALL_SNAPSHOT);
        return CompletableFuture.supplyAsync(() -> {
            HubBuildPlan plan = new HubBuildPlan();
            try (var reader = resource.orElseThrow().openAsReader()) {
                generateCapturedHall(plan, JsonParser.parseReader(reader).getAsJsonObject());
            } catch (Exception ex) {
                YiCheDeRPG.LOGGER.warn("[RPG Hub] Cannot read {}, using fallback hall", HALL_SNAPSHOT, ex);
                plan = new HubBuildPlan();
                generateWitchHutHall(plan);
            }
            buildRaidMirrorPortal(plan);
            return plan;
        }, Util.backgroundExecutor().forName("hubHall"));
    }

    private static void generateCapturedHall(HubBuildPlan plan, JsonObject root) {
        int[] origin = readIntArray(root.getAsJsonArray("origin"), 3);
        int[] size = readIntArray(root.getAsJsonArray("size"), 3);
        record PaletteKey(String id, JsonObject properties) {}
        Map<PaletteKey, BlockState> palette = new HashMap<>();
        // This recipe only runs during initial construction. The template covers its entire
        // ground plane; above that the untouched foundation is air. Never clear a whole volume.
        for (JsonElement element : root.getAsJsonArray("blocks")) {
            JsonObject entry = element.getAsJsonObject();
            int[] p = readIntArray(entry.getAsJsonArray("pos"), 3);
            for (int i = 0; i < 3; i++) {
                if (p[i] < 0 || p[i] >= size[i]) throw new IllegalArgumentException("Invalid hall position");
            }
            BlockPos pos = new BlockPos(origin[0] + p[0], origin[1] + p[1], origin[2] + p[2]);
            if (Math.abs((long) pos.getX()) > 150 || Math.abs((long) pos.getZ()) > 150) {
                throw new IllegalArgumentException("Hall outside hub");
            }
            PaletteKey key = new PaletteKey(entry.get("name").getAsString(), entry.getAsJsonObject("properties"));
            BlockState state = palette.computeIfAbsent(key, k -> {
                BlockState base = RpgRegistryBridge.blockOrAir(Identifier.parse(k.id())).defaultBlockState();
                return k.properties() == null ? base : applyProperties(base, k.properties());
            });
            plan.setBlock(pos, state, 3);
        }
    }

    private static int[] readIntArray(JsonArray array, int expectedSize) {
        int[] values = new int[expectedSize];
        for (int i = 0; i < expectedSize; i++) {
            values[i] = array.get(i).getAsInt();
        }
        return values;
    }

    private static BlockState applyProperties(BlockState state, JsonObject properties) {
        for (Map.Entry<String, JsonElement> entry : properties.entrySet()) {
            Property<?> property = state.getBlock().getStateDefinition().getProperty(entry.getKey());
            if (property != null) {
                state = setProperty(state, property, entry.getValue().getAsString());
            }
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState setProperty(BlockState state, Property<T> property, String value) {
        return property.getValue(value)
                .map(v -> state.setValue(property, v))
                .orElse(state);
    }

    private static void generateWitchHutHall(HubBuildPlan level) {
        int startX = CENTER_X - 9;
        int endX = CENTER_X + 9;
        int startZ = CENTER_Z - 39;
        int endZ = CENTER_Z - 21;
        int[] floors = {TOP_Y + 1, TOP_Y + 6, TOP_Y + 11, TOP_Y + 16};

        for (int x = CENTER_X - 24; x <= CENTER_X + 24; x++) {
            for (int z = CENTER_Z - 51; z <= CENTER_Z - 7; z++) {
                level.setBlock(new BlockPos(x, TOP_Y, z), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
                for (int y = TOP_Y + 1; y <= TOP_Y + 32; y++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }

        for (int x = startX - 2; x <= endX + 2; x++) {
            for (int z = startZ - 2; z <= endZ + 2; z++) {
                level.setBlock(new BlockPos(x, TOP_Y - 1, z), Blocks.COBBLESTONE.defaultBlockState(), 3);
                level.setBlock(new BlockPos(x, TOP_Y, z), Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 3);
            }
        }

        for (int x : new int[] {startX, endX}) {
            for (int z : new int[] {startZ, endZ}) {
                for (int y = TOP_Y - 5; y <= TOP_Y; y++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.DARK_OAK_LOG.defaultBlockState(), 3);
                }
            }
        }

        for (int i = 0; i < floors.length; i++) {
            buildWitchHutFloor(level, floors[i], startX, endX, startZ, endZ, i);
        }

        buildThreeWideStairs(level, startX, endZ);

        buildDarkOakRoof(level, TOP_Y + 21, startX, endX, startZ, endZ);
        buildFrontWalkway(level, endZ);
        decorateHut(level);
    }

    private static void buildWitchHutFloor(HubBuildPlan level, int y, int startX, int endX, int startZ, int endZ, int floorIndex) {
        for (int x = startX; x <= endX; x++) {
            for (int z = startZ; z <= endZ; z++) {
                boolean edge = x == startX || x == endX || z == startZ || z == endZ;
                boolean doorway = floorIndex == 0 && z == endZ && x >= CENTER_X - 2 && x <= CENTER_X + 2;

                level.setBlock(new BlockPos(x, y - 1, z), Blocks.SPRUCE_PLANKS.defaultBlockState(), 3);
                for (int h = 0; h <= 3; h++) {
                    BlockPos pos = new BlockPos(x, y + h, z);
                    if (!edge || doorway) {
                        if (h > 0 || !edge) {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                        }
                    } else if (isHutCorner(x, z, startX, endX, startZ, endZ)) {
                        level.setBlock(pos, Blocks.DARK_OAK_LOG.defaultBlockState(), 3);
                    } else if (h == 2 && isHutWindow(x, z, startX, endX, startZ, endZ)) {
                        level.setBlock(pos, Blocks.GLASS_PANE.defaultBlockState(), 3);
                    } else {
                        level.setBlock(pos, Blocks.SPRUCE_PLANKS.defaultBlockState(), 3);
                    }
                }
            }
        }

        for (int x = startX - 1; x <= endX + 1; x++) {
            for (int z = startZ - 1; z <= endZ + 1; z++) {
                boolean edge = x == startX - 1 || x == endX + 1 || z == startZ - 1 || z == endZ + 1;
                if (edge) {
                    level.setBlock(new BlockPos(x, y + 4, z), Blocks.DARK_OAK_SLAB.defaultBlockState(), 3);
                }
            }
        }

        level.setBlock(new BlockPos(CENTER_X, y + 3, CENTER_Z - 30), Blocks.IRON_CHAIN.defaultBlockState(), 3);
        level.setBlock(new BlockPos(CENTER_X, y + 2, CENTER_Z - 30), Blocks.LANTERN.defaultBlockState(), 3);
    }

    private static boolean isHutCorner(int x, int z, int startX, int endX, int startZ, int endZ) {
        return (x == startX || x == endX) && (z == startZ || z == endZ);
    }

    private static boolean isHutWindow(int x, int z, int startX, int endX, int startZ, int endZ) {
        boolean side = (x == startX || x == endX) && Math.floorMod(z - startZ, 6) == 3;
        boolean frontBack = (z == startZ || z == endZ) && Math.floorMod(x - startX, 6) == 3;
        return side || frontBack;
    }

    private static void buildDarkOakRoof(HubBuildPlan level, int baseY, int startX, int endX, int startZ, int endZ) {
        for (int layer = 0; layer <= 5; layer++) {
            int y = baseY + layer;
            int minX = startX - 3 + layer;
            int maxX = endX + 3 - layer;
            int minZ = startZ - 3 + layer;
            int maxZ = endZ + 3 - layer;
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    boolean edge = x == minX || x == maxX || z == minZ || z == maxZ;
                    if (edge || layer == 5) {
                        level.setBlock(new BlockPos(x, y, z), Blocks.DARK_OAK_PLANKS.defaultBlockState(), 3);
                    }
                }
            }
        }
    }

    private static void buildThreeWideStairs(HubBuildPlan level, int startX, int endZ) {
        buildSideStair(level, CENTER_X - 8);
        buildSideStair(level, CENTER_X + 6);
    }

    private static void buildSideStair(HubBuildPlan level, int stairStartX) {
        int stairStartZ = CENTER_Z - 22;
        for (int flight = 0; flight < 3; flight++) {
            int baseY = TOP_Y + 1 + flight * 5;
            int baseZ = stairStartZ - flight * 5;
            for (int step = 0; step < 5; step++) {
                int y = baseY + step;
                int z = baseZ - step;
                for (int dx = 0; dx < 3; dx++) {
                    BlockPos stairPos = new BlockPos(stairStartX + dx, y, z);
                    level.setBlock(stairPos, Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH), 3);
                    level.setBlock(stairPos.above(), Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(stairPos.above(2), Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(new BlockPos(stairStartX + dx, y - 1, z), Blocks.SPRUCE_PLANKS.defaultBlockState(), 3);
                }
            }
        }

        int[] passThroughFloors = {TOP_Y + 5, TOP_Y + 10, TOP_Y + 15};
        for (int floorY : passThroughFloors) {
            for (int x = stairStartX - 1; x <= stairStartX + 3; x++) {
                for (int z = CENTER_Z - 38; z <= CENTER_Z - 21; z++) {
                    level.setBlock(new BlockPos(x, floorY, z), Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(new BlockPos(x, floorY + 1, z), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    private static void buildFrontWalkway(HubBuildPlan level, int endZ) {
        for (int x = CENTER_X - 3; x <= CENTER_X + 3; x++) {
            for (int z = endZ + 1; z <= endZ + 6; z++) {
                level.setBlock(new BlockPos(x, TOP_Y, z), Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 3);
            }
        }
        for (int x = CENTER_X - 4; x <= CENTER_X + 4; x++) {
            level.setBlock(new BlockPos(x, TOP_Y, endZ + 7), Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH), 3);
        }
    }

    private static void decorateHut(HubBuildPlan level) {
        level.setBlock(new BlockPos(CENTER_X - 3, TOP_Y + 1, CENTER_Z - 31), Blocks.CRAFTING_TABLE.defaultBlockState(), 3);
        level.setBlock(new BlockPos(CENTER_X + 3, TOP_Y + 6, CENTER_Z - 31), Blocks.SMITHING_TABLE.defaultBlockState(), 3);
        level.setBlock(new BlockPos(CENTER_X + 4, TOP_Y + 6, CENTER_Z - 31), Blocks.ANVIL.defaultBlockState(), 3);
        level.setBlock(new BlockPos(CENTER_X - 3, TOP_Y + 11, CENTER_Z - 31), Blocks.AIR.defaultBlockState(), 3);
        level.setBlock(new BlockPos(CENTER_X + 3, TOP_Y + 16, CENTER_Z - 31), Blocks.AIR.defaultBlockState(), 3);
        level.setBlock(new BlockPos(CENTER_X + 4, TOP_Y + 16, CENTER_Z - 31), Blocks.AIR.defaultBlockState(), 3);
    }

    private static void buildRaidMirrorPortal(HubBuildPlan level) {
        BlockPos center = getRaidMirrorPortalCenterPos();
        int z = center.getZ();

        for (int x = center.getX() - 4; x <= center.getX() + 4; x++) {
            for (int pathZ = z - 3; pathZ <= z + 4; pathZ++) {
                level.setBlock(new BlockPos(x, TOP_Y, pathZ), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 3);
                for (int y = TOP_Y + 1; y <= TOP_Y + 7; y++) {
                    level.setBlock(new BlockPos(x, y, pathZ), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }

        for (int x = center.getX() - 2; x <= center.getX() + 2; x++) {
            for (int y = center.getY() - 2; y <= center.getY() + 3; y++) {
                boolean frame = x == center.getX() - 2 || x == center.getX() + 2
                        || y == center.getY() - 2 || y == center.getY() + 3;
                BlockPos pos = new BlockPos(x, y, z);
                if (frame) {
                    boolean corner = (x == center.getX() - 2 || x == center.getX() + 2)
                            && (y == center.getY() - 2 || y == center.getY() + 3);
                    level.setBlock(pos, corner ? Blocks.AMETHYST_BLOCK.defaultBlockState()
                            : Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 3);
                } else {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }

        for (int x = center.getX() - 2; x <= center.getX() + 2; x++) {
            for (int pathZ = z + 5; pathZ <= CENTER_Z - 54; pathZ++) {
                level.setBlock(new BlockPos(x, TOP_Y, pathZ), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 3);
                for (int y = TOP_Y + 1; y <= TOP_Y + 5; y++) {
                    level.setBlock(new BlockPos(x, y, pathZ), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }

        for (int x = center.getX() - 3; x <= center.getX() + 3; x++) {
            level.setBlock(new BlockPos(x, TOP_Y, z), Blocks.REINFORCED_DEEPSLATE.defaultBlockState(), 3);
        }
        level.setBlock(new BlockPos(center.getX() - 3, TOP_Y + 1, z), Blocks.SEA_LANTERN.defaultBlockState(), 3);
        level.setBlock(new BlockPos(center.getX() + 3, TOP_Y + 1, z), Blocks.SEA_LANTERN.defaultBlockState(), 3);
    }

    private static void repairLegacyRaidMirrorPortalOverlap(ServerLevel level) {
        buildSpiritPool(level);
        clearLegacySideRaidMirrorPortal(level);

        int legacyZ = CENTER_Z - 43;
        for (int x = CENTER_X - 4; x <= CENTER_X + 4; x++) {
            for (int y = TOP_Y + 1; y <= TOP_Y + 8; y++) {
                level.setBlock(new BlockPos(x, y, legacyZ), Blocks.AIR.defaultBlockState(), 3);
            }
        }

        for (int x = CENTER_X - 4; x <= CENTER_X + 4; x++) {
            BlockState floor = Math.abs(x - CENTER_X) <= 2
                    ? Blocks.STONE_BRICKS.defaultBlockState()
                    : Blocks.GRASS_BLOCK.defaultBlockState();
            level.setBlock(new BlockPos(x, TOP_Y, CENTER_Z - 40), floor, 3);
            for (int y = TOP_Y + 1; y <= TOP_Y + 6; y++) {
                level.setBlock(new BlockPos(x, y, CENTER_Z - 40), Blocks.AIR.defaultBlockState(), 3);
            }
        }

        repairQuestHallBackWall(level);
    }

    private static void clearLegacySideRaidMirrorPortal(ServerLevel level) {
        int legacyX = CENTER_X - 16;
        int legacyZ = CENTER_Z - 43;
        for (int x = legacyX - 4; x <= legacyX + 4; x++) {
            for (int z = legacyZ - 3; z <= legacyZ + 4; z++) {
                level.setBlock(new BlockPos(x, TOP_Y, z), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
                for (int y = TOP_Y + 1; y <= TOP_Y + 8; y++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    private static void repairQuestHallBackWall(ServerLevel level) {
        int wallZ = CENTER_Z - 39;
        for (int x = CENTER_X - 4; x <= CENTER_X + 4; x++) {
            level.setBlock(new BlockPos(x, TOP_Y, wallZ), Blocks.SPRUCE_PLANKS.defaultBlockState(), 3);
            for (int y = TOP_Y + 1; y <= TOP_Y + 6; y++) {
                BlockState state = y == TOP_Y + 3 && x == CENTER_X
                        ? Blocks.GLASS_PANE.defaultBlockState()
                        : Blocks.SPRUCE_PLANKS.defaultBlockState();
                level.setBlock(new BlockPos(x, y, wallZ), state, 3);
            }
        }
    }

    static void setSignText(ServerLevel level, BlockPos pos, String text) {
        setSignLines(level, pos, List.of(text));
    }

    static void setSignLines(ServerLevel level, BlockPos pos, List<String> lines) {
        if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            boolean directions = lines.size() > 1;
            var text = SignText.EMPTY.asMutable().setColor(directions ? DyeColor.YELLOW : DyeColor.BLACK);
            int start = (4 - lines.size()) / 2;
            for (int i = 0; i < lines.size(); i++) text.setLine(start + i, Component.translatable(lines.get(i)));
            SignText signText = text.setTextGlowing(true).asImmutable();
            sign.setText(signText, SignTextSlot.FRONT);
            if (directions) sign.setText(signText, SignTextSlot.BACK);
            level.sendBlockUpdated(pos, level.getBlockState(pos), level.getBlockState(pos), 3);
        }
    }

    private static void placeLootBarrel(ServerLevel level) {
        BlockPos barrelPos = getLootBarrelPos();
        BlockPos signPos = getLootSignPos();
        placeSystemBlockIfOpen(level, barrelPos, Blocks.DYED_SHULKER_BOX.pick(DyeColor.BROWN).defaultBlockState());
        if (placeSystemBlockIfOpen(level, signPos,
                Blocks.JUNGLE_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.SOUTH))) {
            setSignText(level, signPos, "sign.yichederrpg.loot_chest");
        }
    }

    private static void placeTrashCan(ServerLevel level) {
        BlockPos trashPos = getTrashCanPos();
        BlockPos signPos = getTrashCanSignPos();
        placeSystemBlockIfOpen(level, trashPos, Blocks.CAULDRON.defaultBlockState());
        if (placeSystemBlockIfOpen(level, signPos,
                Blocks.JUNGLE_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.SOUTH))) {
            setSignText(level, signPos, "sign.yichederrpg.trash_can");
        }
    }

    private static boolean placeSystemBlockIfOpen(ServerLevel level, BlockPos pos, BlockState state) {
        BlockState current = level.getBlockState(pos);
        if (current.is(state.getBlock())) {
            return false;
        }
        if (!current.isAir() && !current.canBeReplaced()) {
            YiCheDeRPG.LOGGER.info("[RPG Hub] Kept player block at {}; skipped automatic placement of {}",
                    pos, state.getBlock());
            return false;
        }
        return level.setBlock(pos, state, 3);
    }

    private static void placeDefaultDefenseFacilities(ServerLevel level) {
        if (!ModDimensions.isRPGHub(level)) {
            return;
        }

        int placed = 0;
        placed += placeDefaultDefenseBlocks(level, DEFAULT_BARRIER_ANCHOR_POSITIONS,
                ModBlocks.HUB_BARRIER_ANCHOR.get().defaultBlockState(), "barrier anchor");
        placed += placeDefaultDefenseBlocks(level, DEFAULT_PSYNERGY_TURRET_POSITIONS,
                ModBlocks.PSYNERGY_TURRET.get().defaultBlockState(), "psynergy turret");
        if (placed > 0) {
            YiCheDeRPG.LOGGER.info("[RPG Hub] Added {} default defense facilities", placed);
        }
    }

    private static int placeDefaultDefenseBlocks(ServerLevel level, List<BlockPos> positions,
                                                  BlockState defenseState, String facilityName) {
        int placed = 0;
        for (BlockPos pos : positions) {
            BlockState current = level.getBlockState(pos);
            if (current.is(defenseState.getBlock())) {
                HubRaidManager.onDefenseBlockChanged(level, pos, current);
                continue;
            }

            BlockPos support = pos.below();
            boolean replaceable = current.isAir() || current.canBeReplaced();
            boolean supported = level.getBlockState(support).isFaceSturdy(level, support, Direction.UP);
            if (!replaceable || !supported) {
                YiCheDeRPG.LOGGER.warn("[RPG Hub] Skipped default {} at {} because the position is occupied or unsupported",
                        facilityName, pos);
                continue;
            }

            if (level.setBlock(pos, defenseState, 3)) {
                HubRaidManager.onDefenseBlockChanged(level, pos, defenseState);
                placed++;
            }
        }
        return placed;
    }

    private static void buildHerbGarden(HubBuildPlan level, boolean cloudCourt) {
        int minX = CENTER_X + 44;
        int maxX = CENTER_X + 73;
        int minZ = CENTER_Z - 37;
        int maxZ = CENTER_Z - 10;
        int y = TOP_Y;

        for (int x = CENTER_X + 24; x < minX; x++) {
            for (int z = CENTER_Z - 25; z <= CENTER_Z - 23; z++) {
                level.setBlock(new BlockPos(x, y, z), Blocks.STONE_BRICKS.defaultBlockState(), 3);
                clearGardenColumn(level, x, z, y);
            }
        }

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                boolean border = x == minX || x == maxX || z == minZ || z == maxZ;
                boolean centerPath = x >= CENTER_X + 54 && x <= CENTER_X + 63 && z >= CENTER_Z - 26 && z <= CENTER_Z - 22;
                if (cloudCourt) centerPath = z >= -26 && z <= -23 || x == 53 || x == 54 || x == 63 || x == 64;
                var paving = cloudCourt ? border ? Blocks.TUFF_BRICKS : Blocks.SPRUCE_PLANKS : Blocks.STONE_BRICKS;
                level.setBlock(new BlockPos(x, y, z), (border || centerPath ? paving : Blocks.GRASS_BLOCK).defaultBlockState(), 3);
                clearGardenColumn(level, x, z, y);
                if (border) {
                    level.setBlock(new BlockPos(x, y + 1, z), Blocks.OAK_FENCE.defaultBlockState(), 3);
                }
            }
        }

        for (int z = CENTER_Z - 25; z <= CENTER_Z - 23; z++) {
            level.setBlock(new BlockPos(minX, y + 1, z), Blocks.AIR.defaultBlockState(), 3);
        }

        herbRow(level, cloudCourt, 46, 52, ModBlocks.BLOODBUD_HERB.get().getStateForAge(7));
        herbRow(level, cloudCourt, 55, 62, ModBlocks.MANADEW_FLOWER.get().getStateForAge(7));
        herbRow(level, cloudCourt, 65, 71, ModBlocks.WINDBREATH_HERB.get().getStateForAge(7));

        for (BlockPos post : new BlockPos[] {
                new BlockPos(minX, y + 1, minZ),
                new BlockPos(minX, y + 1, maxZ),
                new BlockPos(maxX, y + 1, minZ),
                new BlockPos(maxX, y + 1, maxZ)
        }) {
            level.setBlock(post, Blocks.DARK_OAK_FENCE.defaultBlockState(), 3);
            level.setBlock(post.above(), Blocks.DARK_OAK_FENCE.defaultBlockState(), 3);
            level.setBlock(post.above(2), Blocks.LANTERN.defaultBlockState(), 3);
        }

        BlockPos signSupport = new BlockPos(minX - 1, y + 1, CENTER_Z - 21);
        level.setBlock(signSupport, Blocks.DARK_OAK_LOG.defaultBlockState(), 3);
        BlockPos signPos = signSupport.east();
        level.setBlock(signPos, Blocks.JUNGLE_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.EAST), 3);
        level.sign(signPos, "sign.yichederrpg.herb_garden");
    }

    private static void buildSpiritPool(ServerLevel level) {
        HubBuildPlan plan = new HubBuildPlan();
        planSpiritPool(plan);
        plan.applyAll(level);
        finishSpiritPool(level);
    }

    private static void planSpiritPool(HubBuildPlan level) {
        BlockPos core = getSpiritPoolCorePos();
        int y = core.getY();

        for (int x = core.getX() - 7; x <= core.getX() + 7; x++) {
            for (int z = core.getZ() - 7; z <= core.getZ() + 7; z++) {
                boolean platform = Math.abs(x - core.getX()) <= 5 && Math.abs(z - core.getZ()) <= 5;
                if (platform) {
                    level.setBlock(new BlockPos(x, y - 1, z), Blocks.DEEPSLATE_TILES.defaultBlockState(), 3);
                    level.setBlock(new BlockPos(x, y, z), Blocks.STONE_BRICKS.defaultBlockState(), 3);
                }
                for (int clearY = y + 1; clearY <= y + 5; clearY++) {
                    level.setBlock(new BlockPos(x, clearY, z), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }

        for (int x = core.getX() - 2; x <= core.getX() + 2; x++) {
            for (int z = core.getZ() + 5; z <= CENTER_Z - 40; z++) {
                level.setBlock(new BlockPos(x, y, z), Blocks.STONE_BRICKS.defaultBlockState(), 3);
                for (int clearY = y + 1; clearY <= y + 4; clearY++) {
                    level.setBlock(new BlockPos(x, clearY, z), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }

        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                BlockPos floor = core.offset(dx, 0, dz);
                if (dx == 0 && dz == 0) {
                    level.setBlock(floor, ModBlocks.SPIRIT_POOL_CORE.get().defaultBlockState(), 3);
                } else {
                    level.setBlock(floor, ModBlocks.SPIRIT_POOL_FRAME.get().defaultBlockState(), 3);
                }

                BlockPos upper = floor.above();
                boolean border = Math.abs(dx) == 4 || Math.abs(dz) == 4;
                level.setBlock(upper, border
                        ? ModBlocks.SPIRIT_POOL_FRAME.get().defaultBlockState()
                        : Blocks.AIR.defaultBlockState(), 3);
            }
        }

        for (BlockPos post : new BlockPos[]{
                core.offset(-5, 1, -5),
                core.offset(-5, 1, 5),
                core.offset(5, 1, -5),
                core.offset(5, 1, 5)
        }) {
            level.setBlock(post, Blocks.SEA_LANTERN.defaultBlockState(), 3);
        }

        BlockPos signSupport = core.offset(6, 1, 0);
        level.setBlock(signSupport, Blocks.DARK_OAK_LOG.defaultBlockState(), 3);
        BlockPos signPos = signSupport.west();
        level.setBlock(signPos, Blocks.JUNGLE_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.WEST), 3);
        level.sign(signPos, "sign.yichederrpg.spirit_pool");
    }

    private static void finishSpiritPool(ServerLevel level) {
        BlockPos oldUnsealCore = getSpiritPoolCorePos().above(4);
        if (level.getBlockState(oldUnsealCore).is(ModBlocks.HUB_RAID_CORE.get())) {
            level.setBlock(oldUnsealCore, Blocks.AIR.defaultBlockState(), 3);
        }
        BlockPos unsealCore = getSpiritPoolCorePos().above(3);
        if (level.getBlockState(unsealCore).isAir() || level.getBlockState(unsealCore).is(ModBlocks.HUB_RAID_CORE.get())) {
            level.setBlock(unsealCore, ModBlocks.HUB_RAID_CORE.get().defaultBlockState(), 3);
        }
        SpiritPoolVisuals.update(level);
    }

    private static void buildDormantChaosFruitTreeCore(ServerLevel level) {
        BlockPos core = getDormantChaosFruitTreeCorePos();
        DormantChaosTreeMigration migration = migratePreviousDormantChaosFruitTreeCore(level, core);
        if (level.getBlockState(core).is(ModBlocks.DORMANT_CHAOS_FRUIT_TREE_CORE.get())) {
            ensureDormantChaosTreeBlockEntity(level, core);
            refreshDormantChaosTreeRoots(level, core);
            return;
        }
        if (!canPlaceDormantChaosFruitTreeCore(level, core)) {
            YiCheDeRPG.LOGGER.info("[RPG Hub] Skipped dormant chaos fruit tree core placement at {} because the target is occupied", core);
            return;
        }

        if (HubChunkGenerator.cloudCourt(level)) {
            placeTreeCore(level, core, migration);
            return;
        }
        int groundY = core.getY() - 1;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                int distance = Math.abs(dx) + Math.abs(dz);
                boolean platform = Math.max(Math.abs(dx), Math.abs(dz)) <= 2 || distance <= 5;
                if (!platform) {
                    continue;
                }

                BlockPos ground = new BlockPos(core.getX() + dx, groundY, core.getZ() + dz);
                BlockState groundState = distance >= 5
                        ? Blocks.DEEPSLATE_TILES.defaultBlockState()
                        : Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
                setDormantChaosTreeBlock(level, ground, groundState);

                for (int clearY = core.getY(); clearY <= core.getY() + 4; clearY++) {
                    BlockPos clear = new BlockPos(core.getX() + dx, clearY, core.getZ() + dz);
                    if (!clear.equals(core)) {
                        setDormantChaosTreeBlock(level, clear, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }

        BlockState root = ModBlocks.CHAOS_FRUIT_TREE_ROOTS.get().defaultBlockState();
        for (int distance = 1; distance <= 4; distance++) {
            int spread = Math.max(0, 3 - distance);
            for (int side = -spread; side <= spread; side++) {
                setDormantChaosTreeBlock(level, core.offset(distance, 0, side), root);
                setDormantChaosTreeBlock(level, core.offset(-distance, 0, side), root);
                setDormantChaosTreeBlock(level, core.offset(side, 0, distance), root);
                setDormantChaosTreeBlock(level, core.offset(side, 0, -distance), root);
            }
        }

        placeTreeCore(level, core, migration);

        BlockPos signSupport = core.offset(0, 0, 5);
        if (setDormantChaosTreeBlock(level, signSupport, Blocks.DARK_OAK_LOG.defaultBlockState())) {
            BlockPos signPos = signSupport.north();
            if (setDormantChaosTreeBlock(level, signPos,
                    Blocks.JUNGLE_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.NORTH))) {
                setSignText(level, signPos, "sign.yichederrpg.dormant_chaos_tree");
            }
        }
    }

    private static void placeTreeCore(ServerLevel level, BlockPos core, DormantChaosTreeMigration migration) {
        setDormantChaosTreeBlock(level, core, migration != null
                ? migration.state()
                : ModBlocks.DORMANT_CHAOS_FRUIT_TREE_CORE.get().defaultBlockState());
        if (migration != null) restoreDormantChaosTreeData(level, core, migration);
    }

    private static void refreshExistingDormantChaosTreeRoots(ServerLevel level) {
        BlockPos core = getDormantChaosFruitTreeCorePos();
        if (level.getBlockState(core).is(ModBlocks.DORMANT_CHAOS_FRUIT_TREE_CORE.get())) {
            refreshDormantChaosTreeRoots(level, core);
        }
    }

    private static void refreshDormantChaosTreeRoots(ServerLevel level, BlockPos core) {
        BlockState root = ModBlocks.CHAOS_FRUIT_TREE_ROOTS.get().defaultBlockState();
        for (int distance = 1; distance <= 4; distance++) {
            int spread = Math.max(0, 3 - distance);
            for (int side = -spread; side <= spread; side++) {
                replaceLegacyChaosTreeRoot(level, core.offset(distance, 0, side), root);
                replaceLegacyChaosTreeRoot(level, core.offset(-distance, 0, side), root);
                replaceLegacyChaosTreeRoot(level, core.offset(side, 0, distance), root);
                replaceLegacyChaosTreeRoot(level, core.offset(side, 0, -distance), root);
            }
        }
    }

    private static void replaceLegacyChaosTreeRoot(ServerLevel level, BlockPos pos, BlockState root) {
        if (level.getBlockEntity(pos) instanceof Container) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.MANGROVE_ROOTS) || state.is(Blocks.MUDDY_MANGROVE_ROOTS)) {
            level.setBlock(pos, root, 3);
        }
    }

    private static DormantChaosTreeMigration migratePreviousDormantChaosFruitTreeCore(ServerLevel level, BlockPos newCore) {
        BlockPos previousCore = getPreviousDormantChaosFruitTreeCorePos();
        if (previousCore.equals(newCore)
                || level.getBlockState(newCore).is(ModBlocks.DORMANT_CHAOS_FRUIT_TREE_CORE.get())) {
            return null;
        }

        BlockState previousState = level.getBlockState(previousCore);
        if (!previousState.is(ModBlocks.DORMANT_CHAOS_FRUIT_TREE_CORE.get())) {
            return null;
        }
        if (previousState.getValue(DormantChaosFruitTreeCoreBlock.GROWN)) {
            YiCheDeRPG.LOGGER.info("[RPG Hub] Existing chaos fruit tree at {} has already grown; skipped automatic relocation", previousCore);
            return null;
        }
        if (!canPlaceDormantChaosFruitTreeCore(level, newCore)) {
            YiCheDeRPG.LOGGER.info("[RPG Hub] Skipped dormant chaos fruit tree relocation to {} because the target is occupied", newCore);
            return null;
        }

        CompoundTag data = null;
        if (level.getBlockEntity(previousCore) instanceof DormantChaosFruitTreeCoreBlockEntity oldCore) {
            data = oldCore.saveWithoutMetadata(level.registryAccess());
        }
        level.removeBlockEntity(previousCore);
        clearDormantDecorationBlock(level, previousCore);
        clearPreviousDormantChaosTreeDecorations(level, previousCore);
        YiCheDeRPG.LOGGER.info("[RPG Hub] Relocated dormant chaos fruit tree core from {} to {}", previousCore, newCore);
        return new DormantChaosTreeMigration(previousState, data);
    }

    private static void restoreDormantChaosTreeData(ServerLevel level, BlockPos core, DormantChaosTreeMigration migration) {
        if (migration.data() == null) {
            return;
        }
        if (level.getBlockEntity(core) instanceof DormantChaosFruitTreeCoreBlockEntity newCore) {
            try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(newCore.problemPath(), YiCheDeRPG.LOGGER)) {
                newCore.loadWithComponents(TagValueInput.create(reporter, level.registryAccess(), migration.data()));
            }
            newCore.setChanged();
        }
    }

    private static void clearPreviousDormantChaosTreeDecorations(ServerLevel level, BlockPos previousCore) {
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 5; dz++) {
                for (int dy = 0; dy <= 4; dy++) {
                    BlockPos pos = previousCore.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(pos);
                    if (state.is(Blocks.MANGROVE_ROOTS)
                            || state.is(ModBlocks.CHAOS_FRUIT_TREE_ROOTS.get())
                            || state.is(Blocks.JUNGLE_WALL_SIGN)
                            || state.is(ModBlocks.DORMANT_CHAOS_FRUIT_TREE_CORE.get())) {
                        clearDormantDecorationBlock(level, pos);
                    }
                }
            }
        }
        BlockPos oldSignSupport = previousCore.offset(0, 0, 5);
        if (level.getBlockState(oldSignSupport).is(Blocks.DARK_OAK_LOG)) {
            clearDormantDecorationBlock(level, oldSignSupport);
        }
    }

    private static void clearDormantDecorationBlock(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof Container) {
            return;
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
    }

    private static boolean canPlaceDormantChaosFruitTreeCore(ServerLevel level, BlockPos core) {
        if (level.getBlockEntity(core) instanceof Container) {
            return false;
        }
        BlockState state = level.getBlockState(core);
        return state.isAir() || state.canBeReplaced() || isNaturalHubBlock(state);
    }

    private static void ensureDormantChaosTreeBlockEntity(ServerLevel level, BlockPos core) {
        if (level.getBlockEntity(core) instanceof DormantChaosFruitTreeCoreBlockEntity) {
            return;
        }
        BlockState state = level.getBlockState(core);
        BlockState restored = state.getValue(DormantChaosFruitTreeCoreBlock.AWAKENED)
                ? state.setValue(DormantChaosFruitTreeCoreBlock.VITAL, true)
                : state;
        level.removeBlockEntity(core);
        level.setBlock(core, Blocks.AIR.defaultBlockState(), 3);
        level.setBlock(core, restored, 3);
    }

    private static boolean setDormantChaosTreeBlock(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockEntity(pos) instanceof Container) {
            return false;
        }
        BlockState current = level.getBlockState(pos);
        if (!current.isAir()
                && !current.canBeReplaced()
                && !isNaturalHubBlock(current)
                && !current.is(ModBlocks.DORMANT_CHAOS_FRUIT_TREE_CORE.get())) {
            return false;
        }
        level.setBlock(pos, state, 3);
        return true;
    }

    private static boolean isNaturalHubBlock(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK)
                || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.ROOTED_DIRT)
                || state.is(Blocks.STONE)
                || state.is(Blocks.STONE_BRICKS)
                || state.is(Blocks.MOSSY_STONE_BRICKS)
                || state.is(Blocks.CRACKED_STONE_BRICKS)
                || state.is(Blocks.DEEPSLATE_TILES)
                || state.is(Blocks.MOSS_BLOCK)
                || state.is(Blocks.MANGROVE_ROOTS)
                || state.is(ModBlocks.CHAOS_FRUIT_TREE_ROOTS.get());
    }

    private record DormantChaosTreeMigration(BlockState state, CompoundTag data) {
    }

    private static void clearGardenColumn(HubBuildPlan level, int x, int z, int groundY) {
        for (int y = groundY + 1; y <= groundY + 5; y++) {
            level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
        }
    }

    private static void herbRow(HubBuildPlan plan, boolean cloudCourt, int left, int right, BlockState crop) {
        if (cloudCourt) {
            // A cross aisle, still 19 rows and three irrigation cells for each species.
            plantHerbPlot(plan, left, right, -35, -27, crop);
            plantHerbPlot(plan, left, right, -22, -13, crop);
        } else {
            plantHerbPlot(plan, left, right, -34, -16, crop);
        }
    }

    private static void plantHerbPlot(HubBuildPlan level, int minX, int maxX, int minZ, int maxZ, BlockState herbState) {
        List<Integer> waterXs = hydrationCenters(minX, maxX);
        List<Integer> waterZs = hydrationCenters(minZ, maxZ);
        BlockState farmland = ModBlocks.SPIRIT_FARMLAND.get().defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7);

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                BlockPos ground = new BlockPos(x, TOP_Y, z);
                if (waterXs.contains(x) && waterZs.contains(z)) {
                    level.setBlock(ground, Blocks.WATER.defaultBlockState(), 3);
                    level.setBlock(ground.above(), Blocks.AIR.defaultBlockState(), 3);
                } else {
                    level.setBlock(ground, farmland, 3);
                    level.setBlock(ground.above(), herbState, 3);
                }
            }
        }
    }

    private static List<Integer> hydrationCenters(int min, int max) {
        int length = max - min + 1;
        int centerCount = Math.max(1, (length + 8) / 9);
        List<Integer> centers = new ArrayList<>(centerCount);
        if (centerCount == 1) {
            centers.add((min + max) / 2);
            return centers;
        }

        double step = (double) (length - 9) / (centerCount - 1);
        for (int i = 0; i < centerCount; i++) {
            int center = min + 4 + (int) Math.round(step * i);
            centers.add(Math.max(min, Math.min(max, center)));
        }
        return centers;
    }

    private static void buildClassTrainingArena(HubBuildPlan level) {
        int radius = TRAINING_ARENA_RADIUS;
        int centerX = TRAINING_ARENA_CENTER_X;
        int centerZ = TRAINING_ARENA_CENTER_Z;
        int baseY = TRAINING_ARENA_BASE_Y;
        int minX = centerX - radius - 1;
        int maxX = centerX + radius + 1;
        int minZ = centerZ - radius - 1;
        int maxZ = centerZ + radius + 1;
        int roofY = baseY + 8;

        for (int x = minX; x <= maxX; x++) {
            for (int y = baseY; y <= roofY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    boolean border = x == minX || x == maxX || z == minZ || z == maxZ;
                    boolean corner = (x == minX || x == maxX) && (z == minZ || z == maxZ);

                    if (y == baseY) {
                        boolean marker = (Math.abs(x - centerX) <= 1 && Math.abs(z - centerZ) <= 1)
                                || Math.floorMod(x - centerX, 6) == 0
                                || Math.floorMod(z - centerZ, 6) == 0;
                        level.setBlock(pos, marker ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 3);
                    } else if (y == roofY) {
                        boolean light = Math.abs(x - centerX) <= 1 || Math.abs(z - centerZ) <= 1;
                        level.setBlock(pos, light ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.DEEPSLATE_TILES.defaultBlockState(), 3);
                    } else if (border) {
                        BlockState state;
                        if (corner) {
                            state = Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState();
                        } else if (y == baseY + 1 || y == roofY - 1) {
                            state = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
                        } else {
                            state = stainedGlass(DyeColor.LIGHT_BLUE);
                        }
                        level.setBlock(pos, state, 3);
                    } else {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
        }

        level.setBlock(new BlockPos(centerX, baseY + 1, centerZ + radius), Blocks.IRON_BARS.defaultBlockState(), 3);
        level.setBlock(new BlockPos(centerX, baseY + 2, centerZ + radius), Blocks.IRON_BARS.defaultBlockState(), 3);
        level.setBlock(new BlockPos(centerX, baseY + 1, centerZ - radius), Blocks.IRON_BARS.defaultBlockState(), 3);
        level.setBlock(new BlockPos(centerX, baseY + 2, centerZ - radius), Blocks.IRON_BARS.defaultBlockState(), 3);
        buildTrainingArenaAccess(level, minZ, maxZ, baseY);
    }

    private static void clearOldClassTrainingArena(ServerLevel level) {
        int radius = TRAINING_ARENA_RADIUS + 1;
        for (int x = OLD_TRAINING_ARENA_CENTER_X - radius; x <= OLD_TRAINING_ARENA_CENTER_X + radius; x++) {
            for (int y = OLD_TRAINING_ARENA_BASE_Y; y <= OLD_TRAINING_ARENA_BASE_Y + 8; y++) {
                for (int z = OLD_TRAINING_ARENA_CENTER_Z - radius; z <= OLD_TRAINING_ARENA_CENTER_Z + radius; z++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    private static void buildTrainingArenaAccess(HubBuildPlan level, int arenaMinZ, int arenaMaxZ, int baseY) {
        int hallBackWallZ = CENTER_Z - 39;
        int bridgeStartZ = hallBackWallZ - 1;
        int bridgeEndZ = arenaMaxZ;

        for (int z = bridgeStartZ; z >= bridgeEndZ; z--) {
            for (int x = CENTER_X - 2; x <= CENTER_X + 2; x++) {
                level.setBlock(new BlockPos(x, baseY, z), Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 3);
                for (int y = baseY + 1; y <= baseY + 4; y++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                }
            }

            level.setBlock(new BlockPos(CENTER_X - 3, baseY + 1, z), Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState(), 3);
            level.setBlock(new BlockPos(CENTER_X + 3, baseY + 1, z), Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState(), 3);
            if (Math.floorMod(z - bridgeEndZ, 5) == 0) {
                level.setBlock(new BlockPos(CENTER_X - 3, baseY + 2, z), Blocks.LANTERN.defaultBlockState(), 3);
                level.setBlock(new BlockPos(CENTER_X + 3, baseY + 2, z), Blocks.LANTERN.defaultBlockState(), 3);
            }
        }

        for (int z = hallBackWallZ; z >= bridgeStartZ; z--) {
            for (int x = CENTER_X - 2; x <= CENTER_X + 2; x++) {
                for (int y = baseY + 1; y <= baseY + 4; y++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }

        for (int x = CENTER_X - 2; x <= CENTER_X + 2; x++) {
            for (int y = baseY + 1; y <= baseY + 4; y++) {
                level.setBlock(new BlockPos(x, y, arenaMaxZ), Blocks.AIR.defaultBlockState(), 3);
            }
        }
        level.setBlock(new BlockPos(CENTER_X - 1, baseY + 1, arenaMaxZ), Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.SOUTH), 3);
        level.setBlock(new BlockPos(CENTER_X, baseY + 1, arenaMaxZ), Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.SOUTH), 3);
        level.setBlock(new BlockPos(CENTER_X + 1, baseY + 1, arenaMaxZ), Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.SOUTH), 3);

        for (int x = CENTER_X - 3; x <= CENTER_X + 3; x++) {
            level.setBlock(new BlockPos(x, baseY + 5, arenaMaxZ), Blocks.DEEPSLATE_BRICKS.defaultBlockState(), 3);
        }
        for (int z = arenaMinZ; z <= arenaMaxZ; z += 6) {
            level.setBlock(new BlockPos(CENTER_X - TRAINING_ARENA_RADIUS, baseY + 1, z), carpet(DyeColor.RED), 3);
            level.setBlock(new BlockPos(CENTER_X + TRAINING_ARENA_RADIUS, baseY + 1, z), carpet(DyeColor.BLUE), 3);
        }
    }

    public static void refreshServiceNPCs(ServerLevel level) {
        NPCRespawnHandler.auditServiceNPCsNow(level);
    }

    public static boolean isClassInstructor(ArmorStand stand) {
        return stand.getPersistentData().getBooleanOr(CLASS_INSTRUCTOR_TAG, false);
    }

    public static boolean isLegacyClassInstructorVillager(Villager villager) {
        // A player may give an ordinary villager the name of an old instructor.
        return isLegacyClassInstructorType(villager.getPersistentData().getStringOr("yichederrpg:npc_type", ""));
    }

    private static boolean isLegacyClassInstructorType(String npcType) {
        return switch (npcType) {
            case "warrior_instructor", "assassin_instructor", "hunter_instructor",
                    "spirit_gunner_instructor", "mage_instructor" -> true;
            default -> false;
        };
    }

    private static final class HubGenerationJob {
        private final ServerLevel level;
        private final HubIslandSavedData savedData;
        private final boolean cloudCourt;
        private int phase;
        private CompletableFuture<HubBuildPlan> hall;
        private HubBuildPlan plan;
        private HubBuildPlan.Window window;
        private int pyramidY;
        private int pyramidX;
        private int pyramidZ;
        private long pyramidPlacedBlocks;
        private long lastLogTick;

        private HubGenerationJob(ServerLevel level, HubIslandSavedData savedData) {
            this.level = level;
            this.savedData = savedData;
            this.cloudCourt = HubChunkGenerator.cloudCourt(level);
            this.phase = savedData.generationPhase();
            if (phase >= GENERATION_PHASE_CENTER && phase <= GENERATION_PHASE_HALL) hall = prepareHall(level);
            this.pyramidY = savedData.pyramidY();
            this.pyramidPlacedBlocks = savedData.pyramidPlacedBlocks();
            if (savedData.hasPyramidCursor()) {
                this.pyramidX = savedData.pyramidX();
                this.pyramidZ = savedData.pyramidZ();
            } else {
                resetPyramidCursorForLayer();
            }
        }

        private boolean matches(ServerLevel candidate) {
            return level == candidate;
        }

        private void tick() {
            if (savedData.isGeneratedAtLeast(GUILD_HALL_VERSION)) {
                activeGenerationJob = null;
                return;
            }
            if (phase <= 0) {
                phase = initialPhase(level);
                savedData.startGeneration(phase, TOP_Y);
                pyramidY = TOP_Y;
                pyramidPlacedBlocks = 0L;
                resetPyramidCursorForLayer();
            }

            if (phase == GENERATION_PHASE_PYRAMID) {
                tickPyramid(System.nanoTime() + GENERATION_TICK_BUDGET_NANOS);
            } else {
                runStructurePhase();
            }
            logProgress();
        }

        private void tickPyramid(long deadlineNanos) {
            int checkedBlocks = 0;
            while (pyramidY >= BOTTOM_Y) {
                int radius = pyramidRadius(pyramidY);
                int radiusSq = radius * radius;
                int innerRadiusSq = (radius - 1) * (radius - 1);
                while (pyramidX <= radius) {
                    while (pyramidZ <= radius) {
                        int x = pyramidX;
                        int z = pyramidZ++;
                        int distSq = x * x + z * z;
                        if (distSq > radiusSq) {
                            continue;
                        }

                        placePyramidBlock(x, pyramidY, z, innerRadiusSq, distSq);
                        pyramidPlacedBlocks++;
                        checkedBlocks++;
                        if (checkedBlocks >= GENERATION_TIME_CHECK_INTERVAL) {
                            checkedBlocks = 0;
                            if (System.nanoTime() >= deadlineNanos) {
                                savedData.setPyramidProgress(pyramidY, pyramidX, pyramidZ, pyramidPlacedBlocks);
                                return;
                            }
                        }
                    }
                    pyramidX++;
                    pyramidZ = -radius;
                }

                pyramidY--;
                if (pyramidY >= BOTTOM_Y) {
                    resetPyramidCursorForLayer();
                }
                savedData.setPyramidProgress(pyramidY, pyramidX, pyramidZ, pyramidPlacedBlocks);
                if (System.nanoTime() >= deadlineNanos) {
                    return;
                }
            }

            advancePhase(GENERATION_PHASE_CENTER);
        }

        private void resetPyramidCursorForLayer() {
            int radius = pyramidRadius(pyramidY);
            pyramidX = -radius;
            pyramidZ = -radius;
        }

        private void placePyramidBlock(int x, int y, int z, int innerRadiusSq, int distSq) {
            BlockPos pos = new BlockPos(CENTER_X + x, y, CENTER_Z + z);
            level.setBlock(pos, HubChunkGenerator.material(RANDOM, y, distSq > innerRadiusSq), 3);
        }

        private void runStructurePhase() {
            long deadline = System.nanoTime() + GENERATION_TICK_BUDGET_NANOS;
            if (phase == GENERATION_PHASE_SERVICE_NPCS) {
                // Preserve old saves' phase numbers. NPC creation is scheduled after construction.
                advancePhase(GENERATION_PHASE_LOOT_AND_TRASH);
                return;
            }
            if (window == null) {
                switch (phase) {
                    case GENERATION_PHASE_LOOT_AND_TRASH -> window = new HubBuildPlan.Window(-3, -34, -2, -33);
                    case GENERATION_PHASE_DORMANT_TREE -> {
                        // The old core at x=18 is checked by the relocation guard in the same phase.
                        window = new HubBuildPlan.Window(13, -78, 43, -59);
                        if (cloudCourt) plan = ChaosGrove.plan(ModDimensions.isRPGHubMirror(level),
                                getDormantChaosFruitTreeCorePos());
                    }
                    case GENERATION_PHASE_FINAL_AUDIT -> window = new HubBuildPlan.Window(-11, -41, 11, -19);
                    default -> {
                        if (phase == GENERATION_PHASE_HALL) {
                            if (!hall.isDone()) return;
                            plan = hall.resultNow();
                            hall = null;
                        } else {
                            plan = new HubBuildPlan();
                            HubPalace palace = cloudCourt ? new HubPalace(plan, ModDimensions.isRPGHubMirror(level)) : null;
                            switch (phase) {
                                case GENERATION_PHASE_CENTER -> {
                                    if (palace != null) palace.compass();
                                    else generateCenterStructure(plan);
                                }
                                case GENERATION_PHASE_TRAINING_ARENA -> {
                                    if (palace != null) palace.training();
                                    else buildClassTrainingArena(plan);
                                }
                                case GENERATION_PHASE_HERB_GARDEN -> buildHerbGarden(plan, cloudCourt);
                                case GENERATION_PHASE_SPIRIT_POOL -> {
                                    planSpiritPool(plan);
                                    if (palace != null) palace.pool();
                                }
                                case GENERATION_PHASE_ANIMAL_DOCK -> HubAnimalDockingManager.planDefaultDock(plan);
                                default -> {
                                    advancePhase(initialPhase(level));
                                    return;
                                }
                            }
                        }
                        window = plan.window();
                    }
                }
            }
            if (!window.ready(level)) return;
            if (phase == GENERATION_PHASE_CENTER && savedData.structureCursor() == 0
                    && hasTerrainGenerator(level) && level.getBlockState(new BlockPos(CENTER_X, TOP_Y, CENTER_Z)).is(Blocks.LODESTONE)) {
                // A missing progress record must not cause a second installation over an old hub.
                YiCheDeRPG.LOGGER.warn("[RPG Hub] Existing lodestone without a generation record; preserving island");
                finish();
                return;
            }
            if (plan != null && !plan.applyBatch(level, savedData, deadline)) return;
            switch (phase) {
                case GENERATION_PHASE_LOOT_AND_TRASH -> {
                    placeLootBarrel(level);
                    placeTrashCan(level);
                }
                case GENERATION_PHASE_SPIRIT_POOL -> finishSpiritPool(level);
                case GENERATION_PHASE_DORMANT_TREE -> {
                    buildDormantChaosFruitTreeCore(level);
                    ROOTS_CHECKED.add(level);
                }
                case GENERATION_PHASE_ANIMAL_DOCK -> HubAnimalDockingManager.registerDefaultDock(level);
                case GENERATION_PHASE_FINAL_AUDIT -> {
                    placeDefaultDefenseFacilities(level);
                    finish();
                    return;
                }
            }
            advancePhase(phase + 1);
        }

        private void advancePhase(int nextPhase) {
            phase = nextPhase;
            plan = null;
            window = null;
            if (phase == GENERATION_PHASE_CENTER && hall == null) hall = prepareHall(level);
            savedData.setGenerationPhase(nextPhase);
            YiCheDeRPG.LOGGER.info("[RPG Hub] Incremental generation advanced to phase {} ({}%)",
                    nextPhase, generationProgressPercent(savedData));
        }

        private void finish() {
            savedData.markGenerated(GUILD_HALL_VERSION);
            refreshServiceNPCs(level);
            activeGenerationJob = null;
            YiCheDeRPG.LOGGER.info("[RPG Hub] Incremental hub island generation complete");
        }

        private void logProgress() {
            long tick = level.getServer().getTickCount();
            if (tick - lastLogTick < 100L) {
                return;
            }
            lastLogTick = tick;
            YiCheDeRPG.LOGGER.info("[RPG Hub] Incremental generation progress: {}%",
                    generationProgressPercent(savedData));
        }
    }
}
