package com.yichede.yichederrpg.monster;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.monster.BossDefinition;
import com.yichede.yichederrpg.api.monster.IMonsterAPI;
import com.yichede.yichederrpg.api.monster.SpecialAbility;
import com.yichede.yichederrpg.equipment.EquipmentProgression;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MonsterAPIImpl implements IMonsterAPI {
    
    public static final String PLAYER_DAMAGE_TAG = "yichederrpg:player_damage";

    private static final String RARITY_TAG = "yichederrpg:rarity";
    private static final String ABILITIES_TAG = "yichederrpg:abilities";
    private static final String IS_BOSS_TAG = "yichederrpg:is_boss";
    private static final String LEVEL_TAG = "yichederrpg:level";
    private static final String RPG_MONSTER_NAME_KEY = "entity.yichederrpg.rpg_monster_name";
    private static final double DEFENSE_BASE = 5.0;
    private static final double DEFENSE_PER_LEVEL = 1.6;
    private static final int MAX_SPAWN_SCALE_BLOCK_BREAKS = 2;
    private static final int SAFE_SPAWN_SEARCH_RADIUS = 4;
    private static final int[] SAFE_SPAWN_Y_OFFSETS = {0, 1, -1, 2, 3, 4, -2};
    private static final int MAX_ABILITY_CACHE_ENTRIES = 4096;
    
    private final Map<String, SpecialAbility> abilities = new ConcurrentHashMap<>();
    private final Map<String, BossDefinition> bosses = new ConcurrentHashMap<>();
    private final Map<String, Integer> worldBossKillCounts = new ConcurrentHashMap<>();
    private final Map<UUID, AbilityCache> entityAbilityCache = new ConcurrentHashMap<>();

    private record AbilityCache(String serialized, List<String> abilities) {
    }
    
    @Override
    public Rarity getRarity(LivingEntity entity) {
        if (entity.getPersistentData().contains(RARITY_TAG)) {
            int index = entity.getPersistentData().getIntOr(RARITY_TAG, Rarity.COMMON.ordinal());
            return Rarity.fromIndex(index);
        }
        return Rarity.COMMON;
    }
    
    @Override
    public void setRarity(LivingEntity entity, Rarity rarity) {
        entity.getPersistentData().putInt(RARITY_TAG, rarity.ordinal());
    }
    
    @Override
    public boolean isRPGMonster(LivingEntity entity) {
        return entity.getPersistentData().contains(RARITY_TAG);
    }
    
    @Override
    public void registerSpecialAbility(SpecialAbility ability) {
        abilities.put(ability.getStringId(), ability);
    }
    
    @Override
    public Optional<SpecialAbility> getSpecialAbility(String abilityId) {
        return Optional.ofNullable(abilities.get(abilityId));
    }
    
    @Override
    public Collection<SpecialAbility> getAllSpecialAbilities() {
        return abilities.values();
    }
    
    @Override
    public void addAbility(LivingEntity entity, String abilityId) {
        List<String> currentAbilities = getAbilities(entity);
        if (!currentAbilities.contains(abilityId)) {
            currentAbilities.add(abilityId);
            String serialized = String.join(",", currentAbilities);
            entity.getPersistentData().putString(ABILITIES_TAG, serialized);
            entityAbilityCache.put(entity.getUUID(), new AbilityCache(serialized, List.copyOf(currentAbilities)));
        }
    }
    
    @Override
    public List<String> getAbilities(LivingEntity entity) {
        String abilitiesStr = entity.getPersistentData().getStringOr(ABILITIES_TAG, "");
        AbilityCache cached = entityAbilityCache.get(entity.getUUID());
        if (cached != null && cached.serialized().equals(abilitiesStr)) {
            return new ArrayList<>(cached.abilities());
        }
        List<String> parsed = abilitiesStr.isEmpty() ? List.of() : Arrays.asList(abilitiesStr.split(","));
        if (entityAbilityCache.size() >= MAX_ABILITY_CACHE_ENTRIES) {
            entityAbilityCache.clear();
        }
        entityAbilityCache.put(entity.getUUID(), new AbilityCache(abilitiesStr, List.copyOf(parsed)));
        return new ArrayList<>(parsed);
    }
    
    @Override
    public boolean hasAbility(LivingEntity entity, String abilityId) {
        return getAbilities(entity).contains(abilityId);
    }
    
    @Override
    public void registerBoss(BossDefinition boss) {
        bosses.put(boss.id().toString(), boss);
    }
    
    @Override
    public Optional<BossDefinition> getBoss(String bossId) {
        return Optional.ofNullable(bosses.get(bossId));
    }
    
    @Override
    public void spawnBoss(String bossId, Level level, BlockPos pos) {
        YiCheDeRPG.LOGGER.info("生成 Boss: {} 在 {}", bossId, pos);
    }
    
    @Override
    public boolean isBoss(LivingEntity entity) {
        return entity.getPersistentData().getBooleanOr(IS_BOSS_TAG, false);
    }
    
    @Override
    public int getWorldBossKillCount(Level level) {
        String key = level.dimension().identifier().toString();
        return worldBossKillCounts.getOrDefault(key, 0);
    }
    
    @Override
    public void incrementWorldBossKillCount(Level level) {
        String key = level.dimension().identifier().toString();
        worldBossKillCounts.merge(key, 1, Integer::sum);
    }
    
    @Override
    public void applyRarityScaling(LivingEntity entity, Rarity rarity) {
        double healthMultiplier = rarity.getMonsterHealthMultiplier();
        var healthAttr = entity.getAttribute(Attributes.MAX_HEALTH);
        if (healthAttr != null) {
            double baseHealth = healthAttr.getBaseValue();
            healthAttr.setBaseValue(baseHealth * healthMultiplier);
            entity.setHealth((float) (baseHealth * healthMultiplier));
        }
        
        double damageMultiplier = rarity.getMonsterDamageMultiplier();
        var damageAttr = entity.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damageAttr != null) {
            damageAttr.setBaseValue(damageAttr.getBaseValue() * damageMultiplier);
        }
        
        applySafeSizeScaling(entity, rarity.getMonsterSizeMultiplier());
        setRarity(entity, rarity);
    }

    public void ensureSafeMonsterScale(Mob mob) {
        if (mob == null || mob.level().isClientSide()) {
            return;
        }
        mob.refreshDimensions();
        resolveUnsafePlacement(mob);
    }

    public boolean ensureSafeSpawnPlacement(Mob mob) {
        if (mob == null || mob.level().isClientSide()) {
            return true;
        }
        mob.refreshDimensions();
        return resolveUnsafePlacement(mob);
    }

    private boolean resolveUnsafePlacement(Mob mob) {
        if (!isScaleColliding(mob)) {
            return true;
        }
        if (tryMoveToNearbySafeSpot(mob)) {
            return true;
        }
        var scaleAttr = mob.getAttribute(Attributes.SCALE);
        if (scaleAttr != null && scaleAttr.getBaseValue() > 1.0D) {
            scaleAttr.setBaseValue(1.0D);
            mob.refreshDimensions();
            if (!isScaleColliding(mob)) {
                return true;
            }
            if (tryMoveToNearbySafeSpot(mob)) {
                return true;
            }
        }
        return !isScaleColliding(mob);
    }

    private void applySafeSizeScaling(LivingEntity entity, float sizeMultiplier) {
        var scaleAttr = entity.getAttribute(Attributes.SCALE);
        if (scaleAttr == null) {
            return;
        }
        scaleAttr.setBaseValue(sizeMultiplier);
        entity.refreshDimensions();
        if (sizeMultiplier > 1.0F && isScaleColliding(entity) && entity instanceof Mob mob && tryMoveToNearbySafeSpot(mob)) {
            return;
        }
        if (sizeMultiplier > 1.0F && isScaleColliding(entity)) {
            breakSpawnHeadroomBlocks(entity);
            entity.refreshDimensions();
        }
        if (sizeMultiplier > 1.0F && isScaleColliding(entity) && entity instanceof Mob mob && tryMoveToNearbySafeSpot(mob)) {
            return;
        }
        if (sizeMultiplier > 1.0F && isScaleColliding(entity)) {
            scaleAttr.setBaseValue(1.0D);
            entity.refreshDimensions();
        }
    }

    private boolean tryMoveToNearbySafeSpot(Mob mob) {
        if (!(mob.level() instanceof ServerLevel level)) {
            return false;
        }

        double originalX = mob.getX();
        double originalY = mob.getY();
        double originalZ = mob.getZ();
        float originalYRot = mob.getYRot();
        float originalXRot = mob.getXRot();
        BlockPos origin = mob.blockPosition();

        for (int radius = 0; radius <= SAFE_SPAWN_SEARCH_RADIUS; radius++) {
            for (int dy : SAFE_SPAWN_Y_OFFSETS) {
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                            continue;
                        }
                        BlockPos candidate = origin.offset(dx, dy, dz);
                        if (!isSpawnSearchPositionUsable(level, candidate)) {
                            continue;
                        }
                        mob.snapTo(candidate.getX() + 0.5D, candidate.getY(), candidate.getZ() + 0.5D, originalYRot, originalXRot);
                        mob.refreshDimensions();
                        if (!isScaleColliding(mob)) {
                            return true;
                        }
                    }
                }
            }
        }

        mob.snapTo(originalX, originalY, originalZ, originalYRot, originalXRot);
        mob.refreshDimensions();
        return false;
    }

    private boolean isSpawnSearchPositionUsable(ServerLevel level, BlockPos pos) {
        return pos.getY() >= level.getMinY()
                && pos.getY() < level.getMaxY()
                && level.getWorldBorder().isWithinBounds(pos)
                && level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }

    private void breakSpawnHeadroomBlocks(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return;
        }

        AABB box = entity.getBoundingBox();
        int minX = (int) Math.floor(box.minX + 1.0E-4D);
        int maxX = (int) Math.floor(box.maxX - 1.0E-4D);
        int minZ = (int) Math.floor(box.minZ + 1.0E-4D);
        int maxZ = (int) Math.floor(box.maxZ - 1.0E-4D);
        int minY = (int) Math.floor(entity.getY() + Math.max(1.0D, entity.getBbHeight() * 0.5D));
        int maxY = (int) Math.floor(box.maxY - 1.0E-4D);

        int broken = 0;
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        for (int y = maxY; y >= minY && broken < MAX_SPAWN_SCALE_BLOCK_BREAKS; y--) {
            for (int x = minX; x <= maxX && broken < MAX_SPAWN_SCALE_BLOCK_BREAKS; x++) {
                for (int z = minZ; z <= maxZ && broken < MAX_SPAWN_SCALE_BLOCK_BREAKS; z++) {
                    mutable.set(x, y, z);
                    BlockPos pos = mutable.immutable();
                    LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
                    if (chunk == null) {
                        continue;
                    }
                    BlockState state = chunk.getBlockState(pos);
                    if (state.isAir() || state.getDestroySpeed(level, pos) < 0.0F) {
                        continue;
                    }
                    if (level.destroyBlock(pos, false, entity)) {
                        broken++;
                    }
                }
            }
        }
    }

    private boolean isScaleColliding(LivingEntity entity) {
        if (entity.level() instanceof ServerLevel serverLevel) {
            return isScaleCollidingLoadedOnly(serverLevel, entity);
        }
        return !entity.level().noCollision(entity, entity.getBoundingBox());
    }

    private boolean isScaleCollidingLoadedOnly(ServerLevel level, LivingEntity entity) {
        AABB box = entity.getBoundingBox();
        if (!areCollisionChunksImmediatelyAvailable(level, box)) {
            return false;
        }

        int minX = (int) Math.floor(box.minX - 1.0E-7D) - 1;
        int maxX = (int) Math.floor(box.maxX + 1.0E-7D) + 1;
        int minY = (int) Math.floor(box.minY - 1.0E-7D) - 1;
        int maxY = (int) Math.floor(box.maxY + 1.0E-7D) + 1;
        int minZ = (int) Math.floor(box.minZ - 1.0E-7D) - 1;
        int maxZ = (int) Math.floor(box.maxZ + 1.0E-7D) + 1;
        VoxelShape entityShape = Shapes.create(box);
        CollisionContext context = CollisionContext.of(entity);
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
                if (chunk == null) {
                    return false;
                }
                for (int y = minY; y <= maxY; y++) {
                    if (y < level.getMinY() || y >= level.getMaxY()) {
                        continue;
                    }
                    mutable.set(x, y, z);
                    BlockState state = chunk.getBlockState(mutable);
                    if (state.isAir()) {
                        continue;
                    }
                    VoxelShape shape = state.getCollisionShape(level, mutable, context);
                    if (!shape.isEmpty() && Shapes.joinIsNotEmpty(shape.move(x, y, z), entityShape, BooleanOp.AND)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean areCollisionChunksImmediatelyAvailable(ServerLevel serverLevel, AABB box) {
        int minChunkX = Math.floorDiv((int) Math.floor(box.minX), 16);
        int maxChunkX = Math.floorDiv((int) Math.floor(box.maxX), 16);
        int minChunkZ = Math.floorDiv((int) Math.floor(box.minZ), 16);
        int maxChunkZ = Math.floorDiv((int) Math.floor(box.maxZ), 16);
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                if (serverLevel.getChunkSource().getChunkNow(chunkX, chunkZ) == null) {
                    return false;
                }
            }
        }
        return true;
    }
    
    @Override
    public double getExperienceMultiplier(LivingEntity entity) {
        return getRarity(entity).getExpMultiplier();
    }

    @Override
    public double getDefenseRating(LivingEntity entity) {
        Rarity rarity = getRarity(entity);
        int level = getMonsterLevel(entity);
        return (DEFENSE_BASE + level * DEFENSE_PER_LEVEL) * rarity.getMonsterDefenseMultiplier();
    }

    @Override
    public int getMonsterLevel(LivingEntity entity) {
        return entity.getPersistentData().getIntOr(LEVEL_TAG, 0);
    }
    
    @Override
    public int calculateLevelByDistance(double x, double z) {
        return com.yichede.yichederrpg.progression.CombatBalance.wildernessLevel(x, z);
    }
    
    @Override
    public void initializeMonster(Mob mob, int level) {
        initializeMonster(mob, level, determineRarity(level));
    }

    @Override
    public void initializeMonster(Mob mob, int level, Rarity forcedRarity) {
        if (mob == null || mob.level().isClientSide()) return;
        level = com.yichede.yichederrpg.progression.CombatBalance.level(level);
        
        mob.getPersistentData().putInt(LEVEL_TAG, level);
        mob.getPersistentData().putDouble(PLAYER_DAMAGE_TAG, 0.0);
        
        // 應用指定稀有度屬性縮放
        applyRarityScaling(mob, forcedRarity);
        
        // 根據等級縮放基礎屬性
        double levelMultiplier = com.yichede.yichederrpg.progression.CombatBalance.monsterHealth(level);
        
        var healthAttr = mob.getAttribute(Attributes.MAX_HEALTH);
        if (healthAttr != null) {
            double currentBase = healthAttr.getBaseValue();
            healthAttr.setBaseValue(currentBase * levelMultiplier);
            mob.setHealth((float) healthAttr.getBaseValue());
        }
        
        var damageAttr = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damageAttr != null) {
            damageAttr.setBaseValue(damageAttr.getBaseValue()
                    * com.yichede.yichederrpg.progression.CombatBalance.monsterDamage(level));
        }
        
        updateMonsterName(mob, level, forcedRarity);
        // Includes spawn eggs: dedicated bosses must not retain the generic rarity budget.
        if (mob instanceof com.yichede.yichederrpg.entity.FiveDomainGuardianEntity guardian) guardian.configureBossStats(level);
        if (mob instanceof com.yichede.yichederrpg.entity.HubRaidBossEntity raidBoss) raidBoss.configureRaidBoss(level);
        if (mob instanceof com.yichede.yichederrpg.entity.AncientCaveLordEntity caveLord) caveLord.configureCaveLord(level, 1);
    }

    public void clearMonsterData(Mob mob) {
        if (mob == null || mob.level().isClientSide()) {
            return;
        }
        boolean hadRpgName = isGeneratedRpgMonsterName(mob);

        mob.getPersistentData().remove(RARITY_TAG);
        mob.getPersistentData().remove(ABILITIES_TAG);
        mob.getPersistentData().remove(IS_BOSS_TAG);
        mob.getPersistentData().remove(LEVEL_TAG);
        mob.getPersistentData().remove(PLAYER_DAMAGE_TAG);
        mob.getPersistentData().remove("yichederrpg:last_player_hit");
        mob.setGlowingTag(false);
        entityAbilityCache.remove(mob.getUUID());

        var scaleAttr = mob.getAttribute(Attributes.SCALE);
        if (scaleAttr != null) {
            scaleAttr.setBaseValue(1.0D);
            mob.refreshDimensions();
        }

        if (hadRpgName) {
            mob.setCustomName(null);
            mob.setCustomNameVisible(false);
        }
    }
    
    private Rarity determineRarity(int level) {
        double roll = Math.random();
        double rarityBonus = Math.min(level / 100.0, 0.5);
        if (roll < 0.0066 + rarityBonus * 0.013) return Rarity.LEGENDARY;
        if (roll < 0.033 + rarityBonus * 0.033) return Rarity.EPIC;
        if (roll < 0.1 + rarityBonus * 0.066) return Rarity.RARE;
        if (roll < 0.23 + rarityBonus * 0.1) return Rarity.UNCOMMON;
        return Rarity.COMMON;
    }
    
    private void updateMonsterName(Mob mob, int level, Rarity rarity) {
        Component name = Component.translatable(RPG_MONSTER_NAME_KEY, EquipmentProgression.formatMonsterLevel(level), mob.getType().getDescription())
                .withStyle(rarity.getColor());
        mob.setCustomName(name);
        mob.setCustomNameVisible(true);
    }

    boolean isGeneratedRpgMonsterName(Mob mob) {
        return mob != null
                && mob.getCustomName() != null
                && mob.getCustomName().getContents() instanceof TranslatableContents contents
                && RPG_MONSTER_NAME_KEY.equals(contents.getKey());
    }

    void showGeneratedMonsterNameplate(Mob mob) {
        if (isGeneratedRpgMonsterName(mob) && !mob.isCustomNameVisible()) {
            mob.setCustomNameVisible(true);
        }
    }
    
    public void onMonsterDeath(Mob mob) {
        YiCheDeRPG.LOGGER.debug("怪物死亡: {}", mob.getType().getDescriptionId());
    }
}
