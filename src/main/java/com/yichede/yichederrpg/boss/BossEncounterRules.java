package com.yichede.yichederrpg.boss;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.entity.WorldBossAvatarEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** Encounter data lives on the entity, so unload/reload does not reset participant history. */
@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class BossEncounterRules {
    private static final String PROFILE = "yichederrpg:boss_profile";
    private static final String SOLO_HP = "yichederrpg:boss_solo_health";
    private static final String PARTICIPANTS = "yichederrpg:boss_combatants";
    private static final String COUNT = "yichederrpg:boss_combatant_count";
    private BossEncounterRules() {}
    public static boolean managed(LivingEntity entity) { return entity.getPersistentData().contains(PROFILE); }
    public static int participants(LivingEntity entity) { return Math.max(1, entity.getPersistentData().getIntOr(COUNT, 0)); }
    public static void configure(Mob boss, BossBalance.Profile profile, int level, double healthFactor, double attackFactor) {
        var data = boss.getPersistentData();
        data.putString(PROFILE, profile.name());
        data.putInt("yichederrpg:level", BossBalance.level(level));
        data.putBoolean("yichederrpg:is_boss", true);
        double solo = BossBalance.health(profile, level) * healthFactor;
        data.putDouble(SOLO_HP, solo);
        set(boss, Attributes.MAX_HEALTH, solo * BossBalance.partyMultiplier(profile, participants(boss)));
        set(boss, Attributes.ATTACK_DAMAGE, BossBalance.attack(profile, level) * attackFactor);
        // One transparent RPG defense layer, not native armor plus hidden boss mitigation.
        set(boss, Attributes.ARMOR, 0);
        set(boss, Attributes.ARMOR_TOUGHNESS, 0);
        boss.setHealth(boss.getMaxHealth());
    }
    private static void set(Mob mob, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
        var instance = mob.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (event.getHealthDamage() <= 0) return;
        ServerPlayer attacker = playerOwner(event.getSource().getEntity());
        if (attacker == null) attacker = playerOwner(event.getSource().getDirectEntity());
        if (event.getEntity() instanceof Mob boss && attacker != null) record(boss, attacker);
        if (event.getEntity() instanceof ServerPlayer player && event.getSource().getEntity() instanceof Mob boss)
            record(boss, player);
    }
    public static ServerPlayer playerOwner(net.minecraft.world.entity.Entity entity) {
        for (int depth = 0; entity != null && depth < 4; depth++) {
            if (entity instanceof ServerPlayer player) return player;
            if (entity instanceof net.minecraft.world.entity.OwnableEntity pet) entity = pet.getOwner();
            else if (entity instanceof net.minecraft.world.entity.projectile.Projectile projectile) entity = projectile.getOwner();
            else break;
        }
        return null;
    }
    public static void record(Mob target, ServerPlayer player) {
        if (target.getPersistentData().getBooleanOr("dungeon_scaled", false)) return; // Frozen dungeon roster owns scaling.
        Mob boss = target instanceof WorldBossAvatarEntity avatar ? avatar.encounterOwner() : target;
        if (boss == null || !managed(boss) || !boss.isAlive() || !player.isAlive()
                || player.isCreative() || player.isSpectator() || boss.level() != player.level()
                || boss.distanceToSqr(player) > 128 * 128) return;
        var data = boss.getPersistentData();
        if (!join(data, player.getUUID())) return;
        int count = participants(boss);
        if (boss instanceof WorldBossAvatarEntity avatar) {
            avatar.scaleParticipantsUpTo(count);
        } else {
            double oldMax = boss.getMaxHealth(), health = boss.getHealth();
            var profile = BossBalance.Profile.valueOf(data.getStringOr(PROFILE, "FIVE_DOMAIN"));
            set(boss, Attributes.MAX_HEALTH, data.getDoubleOr(SOLO_HP, oldMax)
                    * BossBalance.partyMultiplier(profile, count));
            boss.setHealth((float) BossBalance.preserveHealthRatio(health, oldMax, boss.getMaxHealth()));
        }
    }
    /** Unique, monotonically growing roster: leaving/rejoining cannot lower or reapply the multiplier. */
    public static boolean join(CompoundTag data, java.util.UUID playerId) {
        CompoundTag combatants = data.getCompoundOrEmpty(PARTICIPANTS);
        String id = playerId.toString();
        int count = data.getIntOr(COUNT, 0);
        if (combatants.contains(id) || count >= 256) return false;
        combatants.putBoolean(id, true);
        data.put(PARTICIPANTS, combatants);
        data.putInt(COUNT, ++count);
        return true;
    }
}
