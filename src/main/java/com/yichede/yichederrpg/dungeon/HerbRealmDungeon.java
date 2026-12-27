package com.yichede.yichederrpg.dungeon;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.block.HerbCropBlock;
import com.yichede.yichederrpg.dimension.TeleportManager;
import com.yichede.yichederrpg.network.packet.SyncMonsterDataPacket;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.registry.ModBlocks;
import com.yichede.yichederrpg.registry.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.RandomAccess;

public final class HerbRealmDungeon {
    public static final String TYPE_ID = "herb_realm";
    public static final String GATEKEEPER_TAG = "yichederrpg:herb_realm_gatekeeper";

    private static final String PORTAL_COOLDOWN_TAG = "yichederrpg:herb_realm_portal_cooldown";
    private static final int SPAWN_CENTER_Y = 80;
    private static final int FLOOR_OFFSET_Y = -11;
    private static final int ARENA_Z = 34;
    private static final int GATE_PORTAL_Z = 48;
    private static final int FIELD_PORTAL_Z = 136;
    private static final int FIELD_CENTER_Z = 150;
    private static final int PORTAL_COOLDOWN_TICKS = 40;

    // Outer containment only. The portal, stairs and original physical walls remain authoritative.
    static boolean inEnvelope(double x, double y, double z, boolean open) {
        if (y < SPAWN_CENTER_Y + FLOOR_OFFSET_Y - 2 || y > SPAWN_CENTER_Y + 6) return false;
        x -= .5; z -= .5;
        if (Math.abs(x) <= 5.5 && z >= -5.5 && z <= 5.5) return true;
        if (Math.abs(x) <= 4.5 && z >= 5 && z <= 21) return true;
        if (open && Math.abs(x) <= 18.5 && z >= FIELD_CENTER_Z - 16.5 && z <= FIELD_CENTER_Z + 18.5) return true;
        return HerbRealmArenaLayout.inside((int) Math.round(x), (int) Math.round(z) - ARENA_Z);
    }

    private HerbRealmDungeon() {
    }

    public record Edit(BlockPos pos, BlockState state, int flags) implements DungeonTemplate.Edit {
    }

    public static List<Edit> createPreparationEdits(BlockPos spawnCenter, Random random) {
        return new Preparation(List.of(fixedTerrain(spawnCenter), populateTerrain(spawnCenter, random)));
    }

    // World generation never draws gameplay RNG. Only the plots and active return
    // gate need a live level; keep their ordering identical to the full fallback.
    static List<Edit> fixedTerrain(BlockPos spawnCenter) {
        return new Preparation(List.of(Fixed.ENTRY.at(spawnCenter),
                HerbRealmArenaLayout.createEdits(arenaFloorCenter(spawnCenter)),
                Fixed.ROUTE_AND_FIELD.at(spawnCenter)));
    }

    static List<Edit> populateTerrain(BlockPos spawnCenter, Random random) {
        return new Preparation(List.of(createPlots(fieldFloorCenter(spawnCenter), selectHerbs(random)),
                Fixed.PORTAL.at(spawnCenter)));
    }

    private static final class Fixed {
        static final DungeonTemplate<Edit> ENTRY;
        static final DungeonTemplate<Edit> ROUTE_AND_FIELD;
        static final DungeonTemplate<Edit> PORTAL;

        static {
            List<Edit> edits = new ArrayList<>();
            addEntryPath(edits, BlockPos.ZERO);
            ENTRY = new DungeonTemplate<>(edits, Edit::new);
            edits.clear();
            addSpawnRouteAirWalls(edits, BlockPos.ZERO);
            addFieldBase(edits, fieldFloorCenter(BlockPos.ZERO));
            ROUTE_AND_FIELD = new DungeonTemplate<>(edits, Edit::new);
            PORTAL = new DungeonTemplate<>(createPortalEdits(fieldPortalFloor(BlockPos.ZERO)), Edit::new);
        }
    }

    /** Keep the original overlapping edits in order, without copying the whole arena for every run. */
    private static final class Preparation extends AbstractList<Edit> implements RandomAccess, DungeonTemplate.Parts {
        private final List<List<Edit>> parts;
        private final int size;

        Preparation(List<List<Edit>> parts) {
            this.parts = parts;
            this.size = parts.stream().mapToInt(List::size).sum();
        }

        @Override public List<List<Edit>> parts() { return parts; }
        @Override public int size() { return size; }
        @Override public Edit get(int index) {
            for (List<Edit> part : parts) {
                if (index < part.size()) return part.get(index);
                index -= part.size();
            }
            throw new IndexOutOfBoundsException();
        }
    }

    public static boolean spawnGatekeeper(ServerLevel level, BlockPos spawnCenter, int targetLevel) {
        BlockPos spawnPos = arenaFloorCenter(spawnCenter).above();
        clearGatekeeperSpawnSpace(level, spawnPos);

        Mob boss = EntityTypes.EVOKER.create(level, null, spawnPos, EntitySpawnReason.EVENT, true, false);
        if (boss == null) {
            return false;
        }

        int bossLevel = com.yichede.yichederrpg.boss.BossBalance.level(targetLevel + 5);
        boss.getPersistentData().putBoolean(GATEKEEPER_TAG, true);
        boss.setPersistenceRequired();

        RPGSystemAPI.getMonsterAPI().ifPresent(api -> api.initializeMonster(boss, bossLevel, Rarity.LEGENDARY));
        boss.setCustomName(Component.literal("[Lv." + bossLevel + "] ")
                .append(Component.translatable("entity.yichederrpg.herb_realm_gatekeeper"))
                .withStyle(ChatFormatting.DARK_GREEN));
        boss.setCustomNameVisible(true);

        var healthAttr = boss.getAttribute(Attributes.MAX_HEALTH);
        if (healthAttr != null) {
            double hp = com.yichede.yichederrpg.boss.BossBalance.health(com.yichede.yichederrpg.boss.BossBalance.Profile.CAVE, bossLevel);
            healthAttr.setBaseValue(hp);
            boss.setHealth((float) hp);
        }
        var attackAttr = boss.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attackAttr != null) {
            attackAttr.setBaseValue(com.yichede.yichederrpg.boss.BossBalance.attack(com.yichede.yichederrpg.boss.BossBalance.Profile.CAVE, bossLevel));
        }
        var scaleAttr = boss.getAttribute(Attributes.SCALE);
        if (scaleAttr != null) {
            scaleAttr.setBaseValue(1.28D);
        }
        var knockbackAttr = boss.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (knockbackAttr != null) {
            knockbackAttr.setBaseValue(Math.max(knockbackAttr.getBaseValue(), 0.75D));
        }

        RpgDamageBridge.addEffect(boss, new MobEffectInstance(MobEffects.RESISTANCE, 20 * 8, 1, false, true));
        if (!level.addFreshEntity(boss)) {
            return false;
        }
        syncBossData(level, boss, bossLevel);
        level.playSound(null, spawnPos, SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.HOSTILE, 1.0F, 0.82F);
        level.sendParticles(ModParticles.RPG_SPIRIT_VEIN.get(), spawnPos.getX() + 0.5D, spawnPos.getY() + 1.0D, spawnPos.getZ() + 0.5D,
                70, 1.3D, 0.8D, 1.3D, 0.06D);
        return true;
    }

    public static boolean onGatekeeperDeath(Mob mob, ServerLevel level, DungeonSavedData.InstanceInfo info) {
        if (!TYPE_ID.equals(info.typeId()) || !mob.getPersistentData().getBooleanOr(GATEKEEPER_TAG, false)) {
            return false;
        }

        BlockPos spawnCenter = spawnCenter(info);
        openGatePortal(level, spawnCenter);
        for (ServerPlayer player : level.players()) {
            DungeonSavedData.InstanceInfo playerInfo = DungeonManager.findInstanceAt(level, player.blockPosition()).orElse(null);
            if (playerInfo != null && playerInfo.uuid().equals(info.uuid())) {
                com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.herb_realm_gatekeeper_defeated"), false);
            }
        }
        return true;
    }

    public static void tickPlayer(ServerPlayer player, ServerLevel level, DungeonSavedData.InstanceInfo info) {
        if (!DungeonSessions.member(player, info.uuid()) || DungeonSessions.waiting(player)) return;
        if (!TYPE_ID.equals(info.typeId())) {
            return;
        }

        BlockPos spawnCenter = spawnCenter(info);
        BlockPos gatePortal = gatePortalFloor(spawnCenter);
        BlockPos fieldPortal = fieldPortalFloor(spawnCenter);

        if (player.tickCount % 20 == 0) {
            retargetGatekeeper(level, player, info);
        }
        boolean insideGate = isInsidePortal(player, gatePortal);
        boolean render = player.tickCount % 5 == 0;
        boolean gateOpen = (insideGate || render) && isPortalOpen(level, gatePortal);
        if (render) {
            if (gateOpen) {
                renderPortal(level, gatePortal);
            }
            renderPortal(level, fieldPortal);
        }

        long gameTime = level.getGameTime();
        if (player.getPersistentData().getLongOr(PORTAL_COOLDOWN_TAG, 0L) > gameTime) {
            return;
        }
        if (insideGate && gateOpen) {
            teleportThroughPortal(player, level, fieldPortal, true);
        } else if (isInsidePortal(player, fieldPortal)) {
            teleportThroughPortal(player, level, gatePortal, false);
        }
    }

    public static BlockPos arenaFloorCenter(BlockPos spawnCenter) {
        return spawnCenter.offset(0, FLOOR_OFFSET_Y, ARENA_Z);
    }

    private static BlockPos gatePortalFloor(BlockPos spawnCenter) {
        return spawnCenter.offset(0, FLOOR_OFFSET_Y, GATE_PORTAL_Z);
    }

    private static BlockPos fieldPortalFloor(BlockPos spawnCenter) {
        return spawnCenter.offset(0, FLOOR_OFFSET_Y, FIELD_PORTAL_Z);
    }

    private static BlockPos fieldFloorCenter(BlockPos spawnCenter) {
        return spawnCenter.offset(0, FLOOR_OFFSET_Y, FIELD_CENTER_Z);
    }

    private static BlockPos spawnCenter(DungeonSavedData.InstanceInfo info) {
        return new BlockPos(Mth.floor(info.centerX()), SPAWN_CENTER_Y, Mth.floor(info.centerZ()));
    }

    static void addEntryPath(List<Edit> edits, BlockPos spawnCenter) {
        BlockState floor = Blocks.BEDROCK.defaultBlockState();
        BlockState rail = Blocks.BEDROCK.defaultBlockState();
        int floorY = spawnCenter.getY() + FLOOR_OFFSET_Y;
        int minZ = spawnCenter.getZ() + 16;
        int maxZ = spawnCenter.getZ() + 21;
        for (int z = minZ; z <= maxZ; z++) {
            for (int x = spawnCenter.getX() - 2; x <= spawnCenter.getX() + 2; x++) {
                BlockPos floorPos = new BlockPos(x, floorY, z);
                edits.add(new Edit(floorPos, floor, 2));
                clearColumn(edits, floorPos, 5);
            }
            edits.add(new Edit(new BlockPos(spawnCenter.getX() - 3, floorY + 1, z), rail, 2));
            edits.add(new Edit(new BlockPos(spawnCenter.getX() + 3, floorY + 1, z), rail, 2));
            if ((z - minZ) % 8 == 0) {
                edits.add(new Edit(new BlockPos(spawnCenter.getX() - 2, floorY + 1, z), Blocks.LANTERN.defaultBlockState(), 2));
                edits.add(new Edit(new BlockPos(spawnCenter.getX() + 2, floorY + 1, z), Blocks.LANTERN.defaultBlockState(), 2));
            }
        }
    }

    static void addSpawnRouteAirWalls(List<Edit> edits, BlockPos spawnCenter) {
        BlockState barrier = Blocks.BARRIER.defaultBlockState();
        int platformRadius = 5;
        int stairLength = 10;
        int platformFloorY = spawnCenter.getY() - 1;
        int routeFloorY = spawnCenter.getY() + FLOOR_OFFSET_Y;
        int platformRoofY = platformFloorY + 4;

        for (int dx = -platformRadius; dx <= platformRadius; dx++) {
            for (int dz = -platformRadius; dz <= platformRadius; dz++) {
                boolean edge = Math.abs(dx) == platformRadius || Math.abs(dz) == platformRadius;
                boolean entrance = Math.abs(dx) <= 1 && dz == platformRadius;
                if (edge && !entrance) {
                    for (int y = platformFloorY + 2; y <= platformRoofY + 1; y++) {
                        edits.add(new Edit(spawnCenter.offset(dx, y - spawnCenter.getY(), dz), barrier, 2));
                    }
                }
                if (Math.abs(dx) <= platformRadius - 1 && Math.abs(dz) <= platformRadius - 1) {
                    edits.add(new Edit(new BlockPos(spawnCenter.getX() + dx, platformRoofY, spawnCenter.getZ() + dz), barrier, 2));
                    edits.add(new Edit(new BlockPos(spawnCenter.getX() + dx, platformRoofY + 1, spawnCenter.getZ() + dz), barrier, 2));
                }
            }
        }

        int minZ = spawnCenter.getZ() + platformRadius;
        int maxZ = spawnCenter.getZ() + platformRadius + stairLength + 6;
        for (int z = minZ; z <= maxZ; z++) {
            boolean lowerLanding = z >= spawnCenter.getZ() + platformRadius + stairLength;
            int sideOffset = lowerLanding ? 4 : 3;
            int relativeZ = z - spawnCenter.getZ();
            int floorY;
            if (relativeZ <= platformRadius) {
                floorY = platformFloorY;
            } else if (relativeZ < platformRadius + stairLength + 1) {
                floorY = platformFloorY - (relativeZ - platformRadius - 1);
            } else {
                floorY = routeFloorY;
            }
            int roofY = floorY + 4;
            for (int y = floorY + 2; y <= roofY + 1; y++) {
                edits.add(new Edit(new BlockPos(spawnCenter.getX() - sideOffset, y, z), barrier, 2));
                edits.add(new Edit(new BlockPos(spawnCenter.getX() + sideOffset, y, z), barrier, 2));
            }
            for (int x = spawnCenter.getX() - sideOffset + 1; x <= spawnCenter.getX() + sideOffset - 1; x++) {
                edits.add(new Edit(new BlockPos(x, roofY + 1, z), barrier, 2));
            }
        }
    }

    static void addFieldBase(List<Edit> edits, BlockPos center) {
        BlockState platform = Blocks.BEDROCK.defaultBlockState();
        BlockState path = Blocks.BEDROCK.defaultBlockState();
        BlockState border = Blocks.OAK_FENCE.defaultBlockState();

        int minX = center.getX() - 18;
        int maxX = center.getX() + 18;
        int minZ = center.getZ() - 16;
        int maxZ = center.getZ() + 18;

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                BlockPos pos = new BlockPos(x, center.getY(), z);
                edits.add(new Edit(pos.below(), platform, 2));
                edits.add(new Edit(pos, path, 2));
                clearColumn(edits, pos, 6);
                boolean edge = x == minX || x == maxX || z == minZ || z == maxZ;
                if (edge) {
                    edits.add(new Edit(pos.above(), border, 2));
                }
            }
        }

    }

    static List<Edit> createPlots(BlockPos center, List<BlockState> herbs) {
        List<Edit> edits = new ArrayList<>(810);
        BlockState farmland = ModBlocks.SPIRIT_FARMLAND.get().defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7);
        addHerbPlot(edits, center.offset(-10, 0, 4), 8, 14, herbs.get(0), farmland);
        addHerbPlot(edits, center.offset(0, 0, 4), 8, 14, herbs.get(1), farmland);
        addHerbPlot(edits, center.offset(10, 0, 4), 8, 14, herbs.get(2), farmland);
        return edits;
    }

    private static void addHerbPlot(List<Edit> edits, BlockPos center, int halfWidth, int halfLength, BlockState herb, BlockState farmland) {
        int minX = center.getX() - halfWidth / 2;
        int maxX = center.getX() + halfWidth / 2;
        int minZ = center.getZ() - halfLength / 2;
        int maxZ = center.getZ() + halfLength / 2;
        List<Integer> waterXs = hydrationCenters(minX, maxX);
        List<Integer> waterZs = hydrationCenters(minZ, maxZ);

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                BlockPos ground = new BlockPos(x, center.getY(), z);
                if (waterXs.contains(x) && waterZs.contains(z)) {
                    edits.add(new Edit(ground, Blocks.WATER.defaultBlockState(), 2));
                    edits.add(new Edit(ground.above(), Blocks.AIR.defaultBlockState(), 2));
                } else {
                    edits.add(new Edit(ground, farmland, 2));
                    edits.add(new Edit(ground.above(), herb, 2));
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

    static List<BlockState> selectHerbs(Random random) {
        List<HerbCropBlock> crops = new ArrayList<>(List.of(
                ModBlocks.BLOODBUD_HERB.get(),
                ModBlocks.MANADEW_FLOWER.get(),
                ModBlocks.WINDBREATH_HERB.get(),
                ModBlocks.SPIRITROOT_HERB.get(),
                ModBlocks.EMBERCAP_FUNGUS.get(),
                ModBlocks.FROSTLOTUS_FLOWER.get(),
                ModBlocks.THUNDERVEIN_HERB.get(),
                ModBlocks.MOONSHADE_LEAF.get(),
                ModBlocks.SUNFLARE_BLOSSOM.get(),
                ModBlocks.EARTHMARROW_ROOT.get(),
                ModBlocks.JADEHEART_HERB.get(),
                ModBlocks.SOULBLOOM_ORCHID.get()
        ));
        Collections.shuffle(crops, random);
        return crops.stream().limit(3).map(crop -> crop.getStateForAge(7)).toList();
    }

    private static void addPortalFrame(List<Edit> edits, BlockPos floor, boolean open) {
        BlockState frame = Blocks.CRYING_OBSIDIAN.defaultBlockState();
        BlockState accent = Blocks.AMETHYST_BLOCK.defaultBlockState();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = 1; dy <= 4; dy++) {
                BlockPos pos = floor.offset(dx, dy, 0);
                boolean frameBlock = Math.abs(dx) == 2 || dy == 4;
                if (frameBlock) {
                    edits.add(new Edit(pos, (Math.abs(dx) == 2 && dy % 2 == 0) ? accent : frame, 2));
                } else {
                    edits.add(new Edit(pos, Blocks.AIR.defaultBlockState(), 2));
                }
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            edits.add(new Edit(floor.offset(dx, 0, 0), Blocks.AMETHYST_BLOCK.defaultBlockState(), 2));
            edits.add(new Edit(floor.offset(dx, 1, 0), open ? purpleCarpet().defaultBlockState() : Blocks.AIR.defaultBlockState(), 2));
        }
    }

    private static void openGatePortal(ServerLevel level, BlockPos spawnCenter) {
        BlockPos floor = gatePortalFloor(spawnCenter);
        for (Edit edit : createPortalEdits(floor)) {
            level.setBlock(edit.pos(), edit.state(), edit.flags());
        }
        level.playSound(null, floor, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.9F, 1.1F);
        level.sendParticles(ModParticles.RPG_PORTAL_SHARD.get(), floor.getX() + 0.5D, floor.getY() + 2.0D, floor.getZ() + 0.5D,
                120, 0.8D, 1.2D, 0.12D, 0.08D);
        level.sendParticles(ParticleTypes.GLOW, floor.getX() + 0.5D, floor.getY() + 2.0D, floor.getZ() + 0.5D,
                80, 0.7D, 1.1D, 0.12D, 0.05D);
    }

    static List<Edit> createPortalEdits(BlockPos floor) {
        List<Edit> edits = new ArrayList<>();
        addPortalFrame(edits, floor, true);
        return edits;
    }

    private static boolean isPortalOpen(ServerLevel level, BlockPos floor) {
        // Players harvesting at the other end of the realm must not reload the entrance for particles.
        var chunk = level.getChunkSource().getChunkNow(floor.getX() >> 4, floor.getZ() >> 4);
        return chunk != null && chunk.getBlockState(floor.above()).is(purpleCarpet());
    }

    private static net.minecraft.world.level.block.Block purpleCarpet() {
        return Blocks.CARPET.pick(DyeColor.PURPLE);
    }

    private static boolean isInsidePortal(ServerPlayer player, BlockPos floor) {
        double dx = Math.abs(player.getX() - (floor.getX() + 0.5D));
        double dz = Math.abs(player.getZ() - (floor.getZ() + 0.5D));
        double y = player.getY();
        return dx <= 1.2D && dz <= 0.85D && y >= floor.getY() + 0.5D && y <= floor.getY() + 4.5D;
    }

    private static void teleportThroughPortal(ServerPlayer player, ServerLevel level, BlockPos targetFloor, boolean toField) {
        double x = targetFloor.getX() + 0.5D;
        double y = targetFloor.getY() + 1.1D;
        double z = targetFloor.getZ() + 0.5D + (toField ? 2.4D : -2.4D);
        player.getPersistentData().putLong(PORTAL_COOLDOWN_TAG, level.getGameTime() + PORTAL_COOLDOWN_TICKS);
        TeleportManager.teleportPlayerToDimension(player, level, x, y, z);
        com.yichede.yichederrpg.platform.RpgPlayerBridge.sendClientMessage(player, Component.translatable("message.yichederrpg.herb_realm_portal"), true);
        level.playSound(null, x, y, z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.2F);
        level.sendParticles(ModParticles.RPG_PORTAL_SHARD.get(), x, y + 0.8D, z, 48, 0.55D, 0.8D, 0.55D, 0.07D);
    }

    private static void renderPortal(ServerLevel level, BlockPos floor) {
        double x = floor.getX() + 0.5D;
        double y = floor.getY() + 1.2D;
        double z = floor.getZ() + 0.5D;
        level.sendParticles(ModParticles.RPG_PORTAL_SHARD.get(), x, y + 0.9D, z, 8, 0.46D, 0.78D, 0.08D, 0.035D);
        level.sendParticles(ModParticles.RPG_SPIRIT_VEIN.get(), x, y + 0.45D, z, 5, 0.34D, 0.46D, 0.08D, 0.018D);
        if (level.getGameTime() % 20 == 0) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, x, y + 0.75D, z, 14, 0.38D, 0.62D, 0.08D, 0.05D);
        }
    }

    private static void clearGatekeeperSpawnSpace(ServerLevel level, BlockPos pos) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 0; dy <= 4; dy++) {
                    level.setBlock(pos.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    private static void clearColumn(List<Edit> edits, BlockPos floorPos, int height) {
        for (int dy = 1; dy <= height; dy++) {
            edits.add(new Edit(floorPos.above(dy), Blocks.AIR.defaultBlockState(), 2));
        }
    }

    private static void retargetGatekeeper(ServerLevel level, ServerPlayer player, DungeonSavedData.InstanceInfo info) {
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(96.0D))) {
            if (!mob.isAlive() || !mob.getPersistentData().getBooleanOr(GATEKEEPER_TAG, false)) {
                continue;
            }
            DungeonSavedData.InstanceInfo mobInfo = DungeonManager.findInstanceAt(level, mob.blockPosition()).orElse(null);
            if (mobInfo != null && mobInfo.uuid().equals(info.uuid()) && (mob.getTarget() == null || !mob.getTarget().isAlive())) {
                mob.setTarget(player);
            }
        }
    }

    private static void syncBossData(ServerLevel level, Mob boss, int bossLevel) {
        SyncMonsterDataPacket packet = new SyncMonsterDataPacket(boss.getId(), Rarity.LEGENDARY.ordinal(), bossLevel);
        net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket mcPacket =
                new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(packet);
        level.players().forEach(player -> player.connection.send(mcPacket));
    }
}
