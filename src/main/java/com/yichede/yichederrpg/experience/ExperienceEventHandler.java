package com.yichede.yichederrpg.experience;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.alchemy.AlchemyEffectManager;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.dungeon.DungeonEventHandler;
import com.yichede.yichederrpg.party.PartyAPI;
import com.yichede.yichederrpg.party.PartyMembership;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.skill.SkillContainer;
import com.yichede.yichederrpg.skill.SkillUsageHelper;
import com.yichede.yichederrpg.skill.skills.ExperienceMasterSkill;
import com.yichede.yichederrpg.monster.MobRpgEligibility;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.monster.MonsterAPIImpl;

import java.util.*;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public class ExperienceEventHandler {

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.NORMAL)
    public static void onMobDamage(LivingDamageEvent.Post event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) {
            return;
        }

        if (isExcludedEntity(entity)) {
            return;
        }

        // Comment removed: encoding was corrupted.
        Player player = resolveSourcePlayer(event.getSource());
        if (player == null) {
            return;
        }

        // Comment removed: encoding was corrupted.
        recordPlayerDamage(entity, player, event.getHealthDamage());
    }

    private static void recordPlayerDamage(LivingEntity entity, Player player, float damage) {
        String damageKey = "yichederrpg:player_dmg_" + player.getUUID();
        CompoundTag data = entity.getPersistentData();
        double current = data.getDoubleOr(damageKey, 0.0D);
        data.putDouble(damageKey, current + damage);
    }

    private static Map<UUID, Double> getPlayerDamageMap(LivingEntity entity) {
        Map<UUID, Double> damageMap = new HashMap<>();
        CompoundTag data = entity.getPersistentData();
        
        // Comment removed: encoding was corrupted.
        for (String key : data.keySet()) {
            if (key.startsWith("yichederrpg:player_dmg_")) {
                try {
                    String uuidStr = key.substring("yichederrpg:player_dmg_".length());
                    UUID uuid = UUID.fromString(uuidStr);
                    double dmg = data.getDoubleOr(key, 0.0D);
                    damageMap.put(uuid, dmg);
                } catch (Exception e) {
                    // Comment removed: encoding was corrupted.
                }
            }
        }
        
        return damageMap;
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.NORMAL)
    public static void onMobDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) {
            return;
        }

        // Comment removed: encoding was corrupted.
        if (isExcludedEntity(entity)) {
            return;
        }

        ServerLevel level = (ServerLevel) entity.level();
        Vec3 deathPos = entity.position();

        // Comment removed: encoding was corrupted.
        // Comment removed: encoding was corrupted.
        if (isNeutralOrPassiveEntity(entity)) {
            Player killer = resolveSourcePlayer(event.getSource());
            if (killer instanceof ServerPlayer sp) {
                int playerLevel = sp.experienceLevel;
                int smallExp = playerLevel <= 10 ? 2 : 0;
                if (smallExp > 0) {
                    distributeExperience(sp, smallExp, sp.experienceLevel, level, deathPos);
                }
            }
            return;
        }

        var monsterAPI = RPGSystemAPI.getMonsterAPI();

        if (monsterAPI.isEmpty()) {
            return;
        }

        MonsterAPIImpl api = (MonsterAPIImpl) monsterAPI.get();
        int mobLevel = resolveMonsterLevel(entity, api);
        int baseExp = calculateBaseExperience(entity, api);
        if (baseExp <= 0) {
            return;
        }

        // Comment removed: encoding was corrupted.
        Map<UUID, Double> playerDamageMap = getPlayerDamageMap(entity);
        
        if (playerDamageMap.isEmpty()) {
            // Comment removed: encoding was corrupted.
            checkDirectKillerAndDistribute(event, level, baseExp, mobLevel, deathPos);
            return;
        }

        // Comment removed: encoding was corrupted.
        distributeExperienceByDamage(playerDamageMap, baseExp, mobLevel, level, deathPos);
    }

    private static void checkDirectKillerAndDistribute(LivingDeathEvent event, ServerLevel level, int baseExp, int mobLevel, Vec3 deathPos) {
        Player killer = resolveSourcePlayer(event.getSource());
        if (killer instanceof ServerPlayer killerPlayer) {
            distributeExperience(killerPlayer, baseExp, mobLevel, level, deathPos);
        }
    }

    @SuppressWarnings("nullness")
    private static void distributeExperienceByDamage(Map<UUID, Double> playerDamageMap, int baseExp, int mobLevel, ServerLevel level, Vec3 deathPos) {
        // Comment removed: encoding was corrupted.
        double totalDamage = 0.0;
        for (double damage : playerDamageMap.values()) {
            totalDamage += damage;
        }
        
        if (totalDamage <= 0) {
            return;
        }

        // Comment removed: encoding was corrupted.
        Map<UUID, List<ServerPlayer>> teamGroups = new HashMap<>();  // partyId -> players
        List<ServerPlayer> soloPlayers = new ArrayList<>();

        for (Map.Entry<UUID, Double> entry : playerDamageMap.entrySet()) {
            Player player = level.getPlayerByUUID(entry.getKey());
            if (!(player instanceof ServerPlayer)) continue;
            
            ServerPlayer serverPlayer = (ServerPlayer) player;
            PartyMembership membership = RpgPlayerBridge.partyMembership(serverPlayer);
            if (membership.hasParty()) {
                UUID partyId = membership.getPartyId();
                teamGroups.computeIfAbsent(partyId, k -> new ArrayList<>()).add(serverPlayer);
            } else {
                soloPlayers.add(serverPlayer);
            }
        }

        // Comment removed: encoding was corrupted.
        // Comment removed: encoding was corrupted.
        Map<UUID, Double> teamTotalDamage = new HashMap<>();
        for (Map.Entry<UUID, List<ServerPlayer>> entry : teamGroups.entrySet()) {
            UUID partyId = entry.getKey();
            double teamDmg = 0.0;
            for (ServerPlayer member : entry.getValue()) {
                teamDmg += playerDamageMap.getOrDefault(member.getUUID(), 0.0);
            }
            teamTotalDamage.put(partyId, teamDmg);
        }

        // Comment removed: encoding was corrupted.
        // Comment removed: encoding was corrupted.
        for (Map.Entry<UUID, List<ServerPlayer>> entry : teamGroups.entrySet()) {
            UUID partyId = entry.getKey();
            List<ServerPlayer> teamMembers = entry.getValue();
            double teamDamage = teamTotalDamage.get(partyId);
            
            // Comment removed: encoding was corrupted.
            int teamExp = (int) (baseExp * (teamDamage / totalDamage));
            
            // Comment removed: encoding was corrupted.
            List<ServerPlayer> membersInRange = getPartyMembersInRange(deathPos, level, partyId);
            
            if (!membersInRange.isEmpty()) {
                // Comment removed: encoding was corrupted.
                int expPerMember = teamExp / membersInRange.size();
                for (ServerPlayer member : membersInRange) {
                    giveExperienceWithMultiplier(member, expPerMember, mobLevel);
                }
            } else {
                // Comment removed: encoding was corrupted.
                ServerPlayer topDamager = null;
                double maxDamage = Double.NEGATIVE_INFINITY;
                for (ServerPlayer member : teamMembers) {
                    double damage = playerDamageMap.getOrDefault(member.getUUID(), 0.0);
                    if (damage > maxDamage) {
                        maxDamage = damage;
                        topDamager = member;
                    }
                }
                if (topDamager != null) {
                    giveExperienceWithMultiplier(topDamager, teamExp, mobLevel);
                }
            }
        }

        // Comment removed: encoding was corrupted.
        for (ServerPlayer soloPlayer : soloPlayers) {
            double playerDamage = playerDamageMap.getOrDefault(soloPlayer.getUUID(), 0.0);
            int playerExp = (int) (baseExp * (playerDamage / totalDamage));
            giveExperienceWithMultiplier(soloPlayer, playerExp, mobLevel);
        }
    }

    private static int calculateBaseExperience(LivingEntity entity, MonsterAPIImpl monsterAPI) {
        int mobLevel = resolveMonsterLevel(entity, monsterAPI);
        Rarity rarity = monsterAPI.isRPGMonster(entity) ? monsterAPI.getRarity(entity) : Rarity.COMMON;
        boolean dungeon = entity.level() instanceof ServerLevel level && ModDimensions.isDungeon(level);

        int baseExp = ExperienceBalance.calculateMonsterBaseExperience(mobLevel, rarity, dungeon);
        if (entity.getPersistentData().getBooleanOr(DungeonEventHandler.RIFT_GUARDIAN_TAG, false)) {
            double guardianMultiplier = Math.max(1.0D, entity.getPersistentData().getDoubleOr(DungeonEventHandler.RIFT_GUARDIAN_EXP_MULTIPLIER_TAG, 1.0D));
            baseExp = com.yichede.yichederrpg.progression.CombatBalance.reward(baseExp * guardianMultiplier);
        }

        baseExp = normalizeSplitMobExperience(entity, baseExp);

        return Math.max(baseExp, 0);
    }

    private static int resolveMonsterLevel(LivingEntity entity, MonsterAPIImpl monsterAPI) {
        int level = monsterAPI.getMonsterLevel(entity);
        if (level <= 0) {
            level = monsterAPI.calculateLevelByDistance(entity.getX(), entity.getZ());
        }
        return Math.max(1, level);
    }

    private static int normalizeSplitMobExperience(LivingEntity entity, int baseExp) {
        if (entity instanceof net.minecraft.world.entity.monster.cubemob.Slime slime) {
            int size = slime.getSize();
            double multiplier;
            if (size <= 1) {
                multiplier = 0.05;
            } else if (size == 2) {
                multiplier = 0.20;
            } else {
                multiplier = 1.0;
            }
            return (int) Math.floor(baseExp * multiplier);
        }
        return baseExp;
    }

    @SuppressWarnings("nullness")
    private static void distributeExperience(ServerPlayer killer, int baseExp, int mobLevel, ServerLevel level, Vec3 deathPos) {
        // Comment removed: encoding was corrupted.
        PartyMembership membership = RpgPlayerBridge.partyMembership(killer);
        
        if (membership.hasParty()) {
            // Comment removed: encoding was corrupted.
            List<ServerPlayer> partyMembers = getPartyMembersInRange(deathPos, level, membership.getPartyId());
            
            if (!partyMembers.isEmpty()) {
                int expPerMember = baseExp / partyMembers.size();
                for (ServerPlayer member : partyMembers) {
                    giveExperienceWithMultiplier(member, expPerMember, mobLevel);
                }
                return;
            }
        }

        // Comment removed: encoding was corrupted.
        giveExperienceWithMultiplier(killer, baseExp, mobLevel);
    }

    @SuppressWarnings("nullness")
    private static List<ServerPlayer> getPartyMembersInRange(Vec3 center, ServerLevel level, UUID partyId) {
        List<ServerPlayer> members = new ArrayList<>();
        int shareRange = PartyAPI.xpShareRange(level.getServer(), partyId);
        AABB range = new AABB(
            center.x - shareRange,
            center.y - shareRange,
            center.z - shareRange,
            center.x + shareRange,
            center.y + shareRange,
            center.z + shareRange
        );

        for (ServerPlayer player : level.players()) {
            net.minecraft.world.phys.Vec3 playerCenter = player.getBoundingBox().getCenter();
            if (range.contains(playerCenter.x, playerCenter.y, playerCenter.z)) {
                PartyMembership playerMembership = RpgPlayerBridge.partyMembership(player);
                if (playerMembership.hasParty() && playerMembership.getPartyId().equals(partyId)) {
                    members.add(player);
                }
            }
        }

        return members;
    }

    private static boolean isExcludedEntity(LivingEntity entity) {
        // Comment removed: encoding was corrupted.
        if (entity instanceof Player || entity instanceof ArmorStand) {
            return true;
        }
        if (entity instanceof net.minecraft.world.entity.npc.villager.AbstractVillager) {
            return true;
        }
        if (entity.getPersistentData().contains("yichederrpg:npc_type")) {
            return true;
        }
        return false;
    }

    private static boolean isNeutralOrPassiveEntity(LivingEntity entity) {
        if (entity instanceof Mob mob && !MobRpgEligibility.isPassiveNonRetaliating(mob)) {
            return false;
        }

        // Keep wandering traders excluded from RPG mob initialization.
        if (entity instanceof net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader) {
            return true;
        }
        // Comment removed: encoding was corrupted.
        if (entity instanceof net.minecraft.world.entity.animal.Animal) {
            return true;
        }
        // Comment removed: encoding was corrupted.
        if (entity instanceof net.minecraft.world.entity.animal.fish.WaterAnimal) {
            return true;
        }
        // Comment removed: encoding was corrupted.
        if (entity instanceof net.minecraft.world.entity.animal.squid.Squid) {
            return true;
        }
        // Comment removed: encoding was corrupted.
        if (entity instanceof net.minecraft.world.entity.AgeableMob && !(entity instanceof net.minecraft.world.entity.monster.Monster)) {
            return true;
        }
        // Comment removed: encoding was corrupted.
        if (entity instanceof net.minecraft.world.entity.ambient.AmbientCreature) {
            return true;
        }
        // Comment removed: encoding was corrupted.
        if (entity instanceof net.minecraft.world.entity.animal.golem.AbstractGolem) {
            return true;
        }
        // Comment removed: encoding was corrupted.
        if (entity instanceof net.minecraft.world.entity.animal.allay.Allay) {
            return true;
        }
        // Comment removed: encoding was corrupted.
        if (entity instanceof net.minecraft.world.entity.NeutralMob) {
            return true;
        }
        return false;
    }

    private static Player resolveSourcePlayer(DamageSource source) {
        Player player = extractPlayer(source.getEntity());
        if (player != null) {
            return player;
        }
        return extractPlayer(source.getDirectEntity());
    }

    private static Player extractPlayer(Entity entity) {
        if (entity instanceof Player player) {
            return player;
        }
        if (entity instanceof OwnableEntity ownable && ownable.getOwner() instanceof Player owner) {
            return owner;
        }
        if (entity instanceof Projectile projectile) {
            return extractPlayer(projectile.getOwner());
        }
        return null;
    }

    @SuppressWarnings("nullness")
    private static void giveExperienceWithMultiplier(ServerPlayer player, int baseExp, int mobLevel) {
        if (baseExp <= 0) {
            return;
        }

        // Comment removed: encoding was corrupted.
        var skillAPI = RPGSystemAPI.getSkillAPI();
        double multiplier = 1.0;
        String expMasterId = YiCheDeRPG.MOD_ID + ":experience_master";
        boolean usedExperienceMaster = false;

        if (skillAPI.isPresent()) {
            SkillContainer skills = RpgPlayerBridge.skills(player);
            
            if (skills.hasLearned(expMasterId) && skills.getEquippedPassiveSkills().contains(expMasterId)) {
                int expMasterLevel = skillAPI.get().getSkillLevel(player, expMasterId);
                if (expMasterLevel > 0) {
                    multiplier = ExperienceMasterSkill.getExperienceMultiplier(player, expMasterLevel);
                    usedExperienceMaster = multiplier > 1.0;
                }
            }
        }

        int decayedExp = applyLevelDecay(player, baseExp, mobLevel);
        if (decayedExp <= 0) {
            return;
        }

        multiplier *= AlchemyEffectManager.experienceMultiplier(player);

        int finalExp = com.yichede.yichederrpg.progression.CombatBalance.reward(decayedExp * multiplier);
        ExperienceBalance.grantExperienceAndGetActual(player, finalExp);
        if (usedExperienceMaster) {
            SkillUsageHelper.recordTrigger(player, expMasterId);
        }
        
        // Comment removed: encoding was corrupted.
        // localized text removed
    }

    private static int applyLevelDecay(ServerPlayer player, int baseExp, int mobLevel) {
        return com.yichede.yichederrpg.progression.CombatBalance.reward(baseExp
                * com.yichede.yichederrpg.progression.CombatBalance.levelRewardMultiplier(player.experienceLevel, mobLevel));
    }
}
