package com.yichede.yichederrpg.monster;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.dungeon.DungeonManager;
import com.yichede.yichederrpg.dungeon.DungeonSavedData;
import com.yichede.yichederrpg.equipment.EquipmentLevelHelper;
import com.yichede.yichederrpg.network.packet.SyncMonsterDataPacket;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.CrossbowAttackMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.TeamColor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

public class MonsterEventHandler {
    private static final String LAST_PLAYER_HIT_TAG = "yichederrpg:last_player_hit";
    private static final String NATURAL_HOSTILE_SPAWN_TAG = "yichederrpg:natural_hostile_spawn";
    private static final String NPC_TYPE_TAG = "yichederrpg:npc_type";
    private static final String RARITY_TAG = "yichederrpg:rarity";
    private static final String LEVEL_TAG = "yichederrpg:level";
    private static final String RARITY_GLOW_TEAM_PREFIX = "rpg_rarity_";
    private static final long DESPAWN_TICKS = 20L * 60 * 10;
    private static final int MANAGED_NPC_LEVEL = 999;
    private static final int MANAGED_NPC_HEALTH = 9999;

    private final MonsterAPIImpl api;
    private final Set<Mob> rangedGoalApplied = Collections.newSetFromMap(new WeakHashMap<>());

    public MonsterEventHandler(MonsterAPIImpl api) {
        this.api = api;
    }

    @SubscribeEvent
    public void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (shouldBlockRpgHubNaturalMobSpawn(event)
                || shouldBlockSolidNaturalHostileSpawn(event)
                || shouldBlockDeepUndergroundSpawn(event)
                || shouldBlockCrowdedNaturalHostileSpawn(event)
                || shouldBlockDaylightSurfaceHostileSpawn(event)) {
            event.setSpawnCancelled(true);
            return;
        }
        markNaturalHostileSpawn(event);
    }

    @SubscribeEvent
    public void onEntitySpawn(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof Mob mob)) {
            return;
        }
        boolean spawnedFromModEgg = isModSpawnEggEntity(mob);

        // 秘境 BOSS 戰階段禁止生怪
        if (false && mob.level() instanceof ServerLevel sl && ModDimensions.isDungeon(sl)) {
            DungeonSavedData registry = DungeonSavedData.get(sl);
            for (DungeonSavedData.InstanceInfo info : registry.getInstances().values()) {
                if (info.levelKey().equals(sl.dimension().identifier().toString())) {
                    if ("rift".equals(info.typeId()) && info.riftProgress() >= 1.0f) {
                        // 如果 BOSS 尚未被擊殺（還在 BOSS 階段），禁止自然生怪
                        if (!mob.getPersistentData().contains("yichederrpg:rift_guardian")) {
                            event.setCanceled(true);
                            return;
                        }
                    }
                    break;
                }
            }
        }

        if (mob.level() instanceof ServerLevel sl && ModDimensions.isDungeon(sl)) {
            DungeonSavedData.InstanceInfo info = DungeonManager.findInstanceAt(sl, mob.blockPosition()).orElse(null);
            if (info != null
                    && "rift".equals(info.typeId())
                    && info.riftProgress() >= 1.0f
                    && !mob.getPersistentData().contains("yichederrpg:rift_guardian")) {
                event.setCanceled(true);
                return;
            }
        }

        if (isPassiveCreature(mob)) {
            if (isManagedNpc(mob)) {
                enforceManagedNpcMonsterData(mob);
                syncMonsterDataToNearbyPlayers(mob, Rarity.LEGENDARY, MANAGED_NPC_LEVEL);
            } else if (api.isRPGMonster(mob)) {
                api.clearMonsterData(mob);
            }
            preserveSpawnEggEntity(mob, spawnedFromModEgg);
            return;
        }

        if (!event.loadedFromDisk() && shouldCancelFullyBuriedHostileOnJoin(mob)) {
            event.setCanceled(true);
            return;
        }

        ensureRangedWeaponGoal(mob);

        if (mob.isPersistenceRequired() || api.isRPGMonster(mob)) {
            preserveSpawnEggEntity(mob, spawnedFromModEgg);
            return;
        }

        int finalLevel = 1;
        
        // 檢查是否在副本中生成，如果是則使用副本動態等級
        if (mob.level() instanceof ServerLevel sl && ModDimensions.isDungeon(sl)) {
            DungeonSavedData registry = DungeonSavedData.get(sl);
            DungeonSavedData.InstanceInfo info = DungeonManager.findInstanceAt(sl, mob.blockPosition()).orElse(null);
            if (info != null) {
                finalLevel = info.targetLevel();
            }
        } else {
            // 原版邏輯：維度基礎等級 vs 距離縮放
            int baseLevel = getDimensionBaseLevel(mob.level());
            int distance = api.calculateLevelByDistance(mob.getX(), mob.getZ());
            finalLevel = Math.max(baseLevel, distance);
        }

        boolean wasNaturalHostileSpawn = mob.getPersistentData().getBooleanOr(NATURAL_HOSTILE_SPAWN_TAG, false);
        api.initializeMonster(mob, finalLevel);
        if (wasNaturalHostileSpawn && !api.ensureSafeSpawnPlacement(mob)) {
            event.setCanceled(true);
            return;
        }
        mob.getPersistentData().remove(NATURAL_HOSTILE_SPAWN_TAG);
        Rarity rarity = api.getRarity(mob);
        updateRareGlow(mob, rarity);

        mob.getPersistentData().putLong(LAST_PLAYER_HIT_TAG, mob.level().getGameTime());
        equipMonsterWithGear(mob, rarity);
        ensureRangedWeaponGoal(mob);

        if (rarity.ordinal() >= Rarity.RARE.ordinal()) {
            api.addAbility(mob, "auto_assign");
        }

        syncMonsterDataToNearbyPlayers(mob, rarity, finalLevel);
        preserveSpawnEggEntity(mob, spawnedFromModEgg);
    }

    private boolean isModSpawnEggEntity(Mob mob) {
        EntitySpawnReason spawnReason = mob.getSpawnType();
        if (spawnReason != EntitySpawnReason.SPAWN_ITEM_USE
                && spawnReason != EntitySpawnReason.DISPENSER) {
            return false;
        }
        var entityId = RpgRegistryBridge.entityTypeId(mob.getType());
        return entityId != null && YiCheDeRPG.MOD_ID.equals(entityId.getNamespace());
    }

    private void preserveSpawnEggEntity(Mob mob, boolean spawnedFromModEgg) {
        if (spawnedFromModEgg) {
            mob.setPersistenceRequired();
        }
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(event.getTarget() instanceof Mob mob)) {
            return;
        }
        if (isManagedNpc(mob)) {
            enforceManagedNpcMonsterData(mob);
        }
        if (!api.isRPGMonster(mob)) {
            return;
        }
        int level = api.getMonsterLevel(mob);
        Rarity rarity = api.getRarity(mob);
        sendMonsterData(player, mob, rarity, level);
    }

    @SubscribeEvent
    public void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob)) {
            return;
        }
        if (mob.level().isClientSide()) {
            return;
        }
        if (isPassiveCreature(mob)) {
            if (isManagedNpc(mob)) {
                enforceManagedNpcMonsterData(mob);
                if (mob.tickCount % 40 == 0) {
                    syncMonsterDataToNearbyPlayers(mob, Rarity.LEGENDARY, MANAGED_NPC_LEVEL);
                }
            } else if (api.isRPGMonster(mob)) {
                api.clearMonsterData(mob);
            }
            return;
        }

        if (mob.tickCount % 40 == 0) {
            ensureRangedWeaponGoal(mob);
        }

        if (!api.isRPGMonster(mob)) {
            return;
        }
        api.showGeneratedMonsterNameplate(mob);
        if (isExcludedFromDespawn(mob)) {
            return;
        }

        if (mob.tickCount % 40 == 0) {
            api.ensureSafeMonsterScale(mob);
        }

        Rarity rarity = api.getRarity(mob);
        if (mob.tickCount % 20 == 0) {
            updateRareGlow(mob, rarity);
        }
        if (mob.tickCount % 10 == 0 && rarity.ordinal() >= Rarity.UNCOMMON.ordinal()) {
            spawnRarityParticles(mob, rarity);
        }

        if ((mob.tickCount + mob.getId()) % 5 == 0) {
            updateSpecialAbilities(mob);
        }

        if (mob.tickCount % 20 == 0) {
            long lastHit = mob.getPersistentData().getLongOr(LAST_PLAYER_HIT_TAG, 0L);
            if (mob.level().getGameTime() - lastHit > DESPAWN_TICKS) {
                mob.remove(net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            }
        }
    }

    private boolean isExcludedFromDespawn(Mob mob) {
        if (mob.getPersistentData().contains("yichederrpg:rift_guardian")) {
            return true;
        }
        if (mob.isPersistenceRequired()) {
            return true;
        }
        return mob instanceof EnderDragon || mob instanceof WitherBoss;
    }

    private boolean isPassiveCreature(Mob mob) {
        return !MobRpgEligibility.shouldUseRpgTemplate(mob);
    }

    private boolean isManagedNpc(Mob mob) {
        return mob != null && mob.getPersistentData().contains(NPC_TYPE_TAG);
    }

    private void enforceManagedNpcMonsterData(Mob mob) {
        if (mob == null || mob.level().isClientSide()) {
            return;
        }

        mob.getPersistentData().putInt(RARITY_TAG, Rarity.LEGENDARY.ordinal());
        mob.getPersistentData().putInt(LEVEL_TAG, MANAGED_NPC_LEVEL);

        var healthAttr = mob.getAttribute(Attributes.MAX_HEALTH);
        if (healthAttr != null && healthAttr.getBaseValue() < MANAGED_NPC_HEALTH) {
            healthAttr.setBaseValue(MANAGED_NPC_HEALTH);
        }
        if (mob.getHealth() < mob.getMaxHealth()) {
            mob.setHealth(mob.getMaxHealth());
        }
    }

    private boolean shouldBlockDeepUndergroundSpawn(FinalizeSpawnEvent event) {
        if (!RPGConfig.INSTANCE.preventDeepUndergroundNaturalSpawns.get()
                || event.getSpawnType() != EntitySpawnReason.NATURAL
                || !(event.getEntity() instanceof Enemy)
                || !(event.getLevel() instanceof ServerLevel level)
                || !level.dimension().equals(Level.OVERWORLD)
                || ModDimensions.isDungeon(level)) {
            return false;
        }

        Mob mob = event.getEntity();
        if (mob.isPersistenceRequired()
                || mob.getPersistentData().contains("yichederrpg:rift_guardian")
                || mob instanceof EnderDragon
                || mob instanceof WitherBoss) {
            return false;
        }

        BlockPos spawnPos = BlockPos.containing(event.getX(), event.getY(), event.getZ());
        if (spawnPos.getY() > RPGConfig.INSTANCE.deepUndergroundSpawnMaxY.get()
                || level.canSeeSky(spawnPos.above())) {
            return false;
        }

        int horizontalRange = RPGConfig.INSTANCE.deepUndergroundSpawnPlayerHorizontalRange.get();
        int verticalRange = RPGConfig.INSTANCE.deepUndergroundSpawnPlayerVerticalRange.get();
        return countNearbyPlayers(level, spawnPos, horizontalRange, verticalRange) <= 0;
    }

    private boolean shouldBlockSolidNaturalHostileSpawn(FinalizeSpawnEvent event) {
        if (event.getSpawnType() != EntitySpawnReason.NATURAL
                || !(event.getEntity() instanceof Enemy)
                || !(event.getLevel() instanceof ServerLevel level)
                || ModDimensions.isDungeon(level)) {
            return false;
        }

        Mob mob = event.getEntity();
        if (mob.getPersistentData().contains("yichederrpg:rift_guardian")
                || mob instanceof EnderDragon
                || mob instanceof WitherBoss) {
            return false;
        }

        double x = event.getX();
        double y = event.getY();
        double z = event.getZ();
        return isFullySolidSpawnCube(level, mob, x, y, z)
                || !level.noCollision(mob, createSpawnBoundingBox(mob, x, y, z));
    }

    private void markNaturalHostileSpawn(FinalizeSpawnEvent event) {
        if (event.getSpawnType() == EntitySpawnReason.NATURAL
                && event.getEntity() instanceof Enemy
                && !event.getLevel().isClientSide()) {
            event.getEntity().getPersistentData().putBoolean(NATURAL_HOSTILE_SPAWN_TAG, true);
        }
    }

    private boolean shouldCancelFullyBuriedHostileOnJoin(Mob mob) {
        if (!(mob instanceof Enemy)
                || !(mob.level() instanceof ServerLevel level)
                || ModDimensions.isDungeon(level)
                || mob.isPersistenceRequired()
                || mob.getPersistentData().contains("yichederrpg:rift_guardian")
                || mob instanceof EnderDragon
                || mob instanceof WitherBoss) {
            return false;
        }
        if (!isSpawnAreaLoaded(level, mob, mob.getX(), mob.getY(), mob.getZ(), 1.0D)) {
            return false;
        }
        return isFullySolidSpawnCube(level, mob, mob.getX(), mob.getY(), mob.getZ());
    }

    private boolean shouldBlockRpgHubNaturalMobSpawn(FinalizeSpawnEvent event) {
        if (event.getSpawnType() != EntitySpawnReason.NATURAL
                || !(event.getEntity() instanceof Mob)
                || !(event.getLevel() instanceof ServerLevel level)
                || !ModDimensions.isRPGHub(level)) {
            return false;
        }

        Mob mob = event.getEntity();
        return !mob.isPersistenceRequired()
                && !mob.getPersistentData().contains("yichederrpg:rift_guardian")
                && !(mob instanceof EnderDragon)
                && !(mob instanceof WitherBoss);
    }

    private AABB createSpawnBoundingBox(Mob mob, double x, double y, double z) {
        double width = Math.max(0.6D, mob.getBbWidth());
        double height = Math.max(0.9D, mob.getBbHeight());
        double halfWidth = width * 0.5D;
        return new AABB(x - halfWidth, y, z - halfWidth, x + halfWidth, y + height, z + halfWidth);
    }

    private boolean isFullySolidSpawnCube(ServerLevel level, Mob mob, double x, double y, double z) {
        double bodyCenterY = y + Math.max(0.5D, mob.getBbHeight() * 0.5D);
        BlockPos center = BlockPos.containing(x, bodyCenterY, z);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private boolean isSpawnAreaLoaded(ServerLevel level, Mob mob, double x, double y, double z, double inflate) {
        AABB box = createSpawnBoundingBox(mob, x, y, z).inflate(inflate);
        int minChunkX = Math.floorDiv((int) Math.floor(box.minX), 16);
        int maxChunkX = Math.floorDiv((int) Math.floor(box.maxX), 16);
        int minChunkZ = Math.floorDiv((int) Math.floor(box.minZ), 16);
        int maxChunkZ = Math.floorDiv((int) Math.floor(box.maxZ), 16);
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                if (!level.hasChunk(chunkX, chunkZ)) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean shouldBlockCrowdedNaturalHostileSpawn(FinalizeSpawnEvent event) {
        if (!RPGConfig.INSTANCE.limitNaturalHostileSpawnsNearPlayers.get()
                || event.getSpawnType() != EntitySpawnReason.NATURAL
                || !(event.getEntity() instanceof Enemy)
                || !(event.getLevel() instanceof ServerLevel level)
                || ModDimensions.isDungeon(level)) {
            return false;
        }

        Mob mob = event.getEntity();
        if (mob.getPersistentData().contains("yichederrpg:rift_guardian")
                || mob instanceof EnderDragon
                || mob instanceof WitherBoss) {
            return false;
        }

        BlockPos spawnPos = BlockPos.containing(event.getX(), event.getY(), event.getZ());
        int horizontalRange = RPGConfig.INSTANCE.naturalHostileSpawnCapHorizontalRange.get();
        int verticalRange = RPGConfig.INSTANCE.naturalHostileSpawnCapVerticalRange.get();
        int nearbyPlayers = countNearbyPlayers(level, spawnPos, horizontalRange, verticalRange);
        if (nearbyPlayers <= 0) {
            return false;
        }

        int allowedHostiles = nearbyPlayers * RPGConfig.INSTANCE.naturalHostileSpawnCapPerNearbyPlayer.get();
        return countNearbyHostileMobs(level, spawnPos, horizontalRange, verticalRange) >= allowedHostiles;
    }

    private boolean shouldBlockDaylightSurfaceHostileSpawn(FinalizeSpawnEvent event) {
        if (!RPGConfig.INSTANCE.preventDaylightSurfaceHostileSpawns.get()
                || event.getSpawnType() != EntitySpawnReason.NATURAL
                || !(event.getEntity() instanceof Enemy)
                || !(event.getLevel() instanceof ServerLevel level)
                || !level.dimension().equals(Level.OVERWORLD)
                || ModDimensions.isDungeon(level)
                || !level.isBrightOutside()) {
            return false;
        }

        Mob mob = event.getEntity();
        if (mob.isPersistenceRequired()
                || mob.getPersistentData().contains("yichederrpg:rift_guardian")
                || mob instanceof EnderDragon
                || mob instanceof WitherBoss) {
            return false;
        }

        BlockPos spawnPos = BlockPos.containing(event.getX(), event.getY(), event.getZ());
        return level.canSeeSky(spawnPos.above());
    }

    private void updateRareGlow(Mob mob, Rarity rarity) {
        if (rarity.ordinal() < Rarity.RARE.ordinal()) {
            return;
        }
        mob.setGlowingTag(true);
        applyRarityGlowTeam(mob, rarity);
    }

    private void applyRarityGlowTeam(Mob mob, Rarity rarity) {
        if (!(mob.level() instanceof ServerLevel level)) {
            return;
        }
        Scoreboard scoreboard = level.getScoreboard();
        String teamName = RARITY_GLOW_TEAM_PREFIX + rarity.name().toLowerCase();
        PlayerTeam team = scoreboard.getPlayerTeam(teamName);
        if (team == null) {
            team = scoreboard.addPlayerTeam(teamName);
        }
        Optional<TeamColor> color = Optional.ofNullable(TeamColor.byName(rarity.getColor().name().toLowerCase(Locale.ROOT)));
        if (!team.getColor().equals(color)) {
            team.setColor(color);
        }
        if (mob.getTeam() != team) {
            scoreboard.addPlayerToTeam(mob.getScoreboardName(), team);
        }
    }

    private int countNearbyPlayers(ServerLevel level, BlockPos spawnPos, int horizontalRange, int verticalRange) {
        double horizontalRangeSqr = (double) horizontalRange * horizontalRange;
        double spawnX = spawnPos.getX() + 0.5D;
        double spawnZ = spawnPos.getZ() + 0.5D;
        int count = 0;

        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !player.isAlive()) {
                continue;
            }
            double dx = player.getX() - spawnX;
            double dz = player.getZ() - spawnZ;
            if (dx * dx + dz * dz > horizontalRangeSqr) {
                continue;
            }
            if (Math.abs(player.getY() - spawnPos.getY()) <= verticalRange) {
                count++;
            }
        }
        return count;
    }

    private int countNearbyHostileMobs(ServerLevel level, BlockPos spawnPos, int horizontalRange, int verticalRange) {
        double x = spawnPos.getX() + 0.5D;
        double y = spawnPos.getY() + 0.5D;
        double z = spawnPos.getZ() + 0.5D;
        AABB area = new AABB(
                x - horizontalRange, y - verticalRange, z - horizontalRange,
                x + horizontalRange, y + verticalRange, z + horizontalRange
        );
        return level.getEntitiesOfClass(Mob.class, area, mob ->
                mob.isAlive()
                        && !mob.isRemoved()
                        && mob instanceof Enemy
                        && !mob.getPersistentData().contains("yichederrpg:rift_guardian")
                        && !(mob instanceof EnderDragon)
                        && !(mob instanceof WitherBoss)
        ).size();
    }

    private void spawnRarityParticles(Mob mob, Rarity rarity) {
        if (!(mob.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        double x = mob.getX();
        double y = mob.getY() + mob.getBbHeight() / 2;
        double z = mob.getZ();
        switch (rarity) {
            case UNCOMMON -> serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y, z, 2, 0.3, 0.3, 0.3, 0);
            case RARE -> serverLevel.sendParticles(ParticleTypes.ENCHANT, x, y + 0.5, z, 3, 0.3, 0.5, 0.3, 0.1);
            case EPIC -> {
                serverLevel.sendParticles(ParticleTypes.WITCH, x, y, z, 5, 0.4, 0.4, 0.4, 0);
                serverLevel.sendParticles(ParticleTypes.PORTAL, x, y, z, 2, 0.3, 0.3, 0.3, 0.05);
            }
            case LEGENDARY -> {
                serverLevel.sendParticles(ParticleTypes.FLAME, x, y, z, 3, 0.4, 0.4, 0.4, 0.02);
                serverLevel.sendParticles(ParticleTypes.END_ROD, x, y + 1, z, 2, 0.2, 0.5, 0.2, 0.02);
                serverLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, x, y, z, 1, 0.3, 0.3, 0.3, 0.1);
            }
            default -> {}
        }
    }

    private int getDimensionBaseLevel(net.minecraft.world.level.Level level) {
        ResourceKey<net.minecraft.world.level.Level> dimension = level.dimension();
        if (dimension.equals(com.yichede.yichederrpg.dimension.ModDimensions.RPG_HUB_LEVEL)) return 1;
        if (dimension.equals(net.minecraft.world.level.Level.OVERWORLD)) return 1;
        if (dimension.equals(net.minecraft.world.level.Level.NETHER)) return 20;
        if (dimension.equals(net.minecraft.world.level.Level.END)) return 50;
        return 1;
    }

    private void equipMonsterWithGear(Mob mob, Rarity rarity) {
        double probability = switch (rarity) {
            case RARE -> 0.35;
            case EPIC -> 0.65;
            case LEGENDARY -> 0.85;
            default -> 0;
        };
        if (mob.getRandom().nextDouble() >= probability) {
            return;
        }
        RPGSystemAPI.getEquipmentAPI().ifPresent(api -> {
            ItemStack weapon = chooseWeaponForRarity(rarity, mob.getRandom());
            if (weapon.isEmpty()) return;
            int monsterLevel = this.api.getMonsterLevel(mob);
            int perRarity = Math.max(1, RPGConfig.INSTANCE.equipLevelPerRarity.get());
            int equipLevel = EquipmentLevelHelper.clampLevel(Math.max(1, monsterLevel) + perRarity * rarity.ordinal());
            RpgItemDataBridge.set(weapon, ModDataComponents.EQUIPMENT_LEVEL, equipLevel);
            api.setRarity(weapon, rarity);
            api.generateRandomAffixes(weapon, rarity);
            mob.setItemSlot(EquipmentSlot.MAINHAND, weapon);
            mob.setDropChance(EquipmentSlot.MAINHAND, 0.0f);
            ensureRangedWeaponGoal(mob);
        });
    }

    private void ensureRangedWeaponGoal(Mob mob) {
        if (rangedGoalApplied.contains(mob)
                || mob instanceof AbstractSkeleton
                || mob instanceof CrossbowAttackMob
                || !isRangedWeapon(mob.getMainHandItem())) {
            return;
        }

        mob.goalSelector.addGoal(2, new MonsterRangedAttackGoal(mob, 1.0D, 20, 40, 15.0F));
        rangedGoalApplied.add(mob);
    }

    private boolean isRangedWeapon(ItemStack stack) {
        return !stack.isEmpty()
                && (stack.getItem() instanceof BowItem
                        || stack.getItem() instanceof CrossbowItem);
    }

    private void syncMonsterDataToNearbyPlayers(Mob mob, Rarity rarity, int level) {
        if (!(mob.level() instanceof ServerLevel serverLevel)) return;
        double range = 128.0;
        double rangeSqr = range * range;
        for (ServerPlayer player : serverLevel.players()) {
            if (player.distanceToSqr(mob) <= rangeSqr) {
                sendMonsterData(player, mob, rarity, level);
            }
        }
    }

    private void sendMonsterData(ServerPlayer player, Mob mob, Rarity rarity, int level) {
        player.connection.send(new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(
                new SyncMonsterDataPacket(mob.getId(), rarity.ordinal(), level)
        ));
    }

    private ItemStack chooseWeaponForRarity(Rarity rarity, RandomSource random) {
        List<ItemStack> choices = new ArrayList<>();
        choices.add(new ItemStack(Items.IRON_SWORD));
        choices.add(new ItemStack(Items.BOW));
        choices.add(new ItemStack(Items.CROSSBOW));
        if (rarity.ordinal() >= Rarity.EPIC.ordinal()) {
            choices.add(new ItemStack(Items.DIAMOND_SWORD));
            choices.add(new ItemStack(Items.DIAMOND_AXE));
            choices.add(new ItemStack(Items.TRIDENT));
        }
        if (rarity.ordinal() >= Rarity.LEGENDARY.ordinal()) {
            choices.add(new ItemStack(Items.NETHERITE_SWORD));
            choices.add(new ItemStack(Items.NETHERITE_AXE));
        }
        if (choices.isEmpty()) return ItemStack.EMPTY;
        return choices.get(random.nextInt(choices.size())).copy();
    }

    private void updateSpecialAbilities(Mob mob) {
        List<String> abilities = api.getAbilities(mob);
        if (abilities.isEmpty()) return;
        Rarity rarity = api.getRarity(mob);
        if (rarity.ordinal() < Rarity.RARE.ordinal()) return;
        if (abilities.size() == 1 && abilities.get(0).equals("auto_assign")) {
            assignRandomAbilities(mob, rarity);
            return;
        }
        for (String abilityId : abilities) {
            api.getSpecialAbility(abilityId).ifPresent(ability -> {
                String nextTickKey = "ability_next_tick_" + abilityId;
                long now = mob.level().getGameTime();
                long nextTick = mob.getPersistentData().getLongOr(nextTickKey, 0L);
                int interval = Math.max(1, ability.getCooldownTicks());
                if (nextTick <= 0L) {
                    mob.getPersistentData().putLong(nextTickKey, now + interval);
                } else if (now >= nextTick) {
                    ability.tick(mob);
                    mob.getPersistentData().putLong(nextTickKey, now + interval);
                }
            });
        }
    }

    private void assignRandomAbilities(Mob mob, Rarity rarity) {
        List<String> availableAbilities = new ArrayList<>();
        api.getAllSpecialAbilities().forEach(ability -> {
            boolean canAssign = switch (rarity) {
                case RARE -> ability.getStringId().equals("fire_aura") ||
                            ability.getStringId().equals("ice_aura") ||
                            ability.getStringId().equals("regeneration");
                case EPIC -> true;
                case LEGENDARY -> true;
                default -> false;
            };
            if (canAssign) availableAbilities.add(ability.getStringId());
        });
        int numAbilities = Math.min(availableAbilities.size(), rarity == Rarity.LEGENDARY ? 2 : 1);
        List<String> assignedAbilities = new ArrayList<>();
        for (int i = 0; i < numAbilities && !availableAbilities.isEmpty(); i++) {
            int randomIndex = mob.getRandom().nextInt(availableAbilities.size());
            String abilityId = availableAbilities.remove(randomIndex);
            assignedAbilities.add(abilityId);
            api.addAbility(mob, abilityId);
        }
    }
}
