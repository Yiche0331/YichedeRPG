package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.boss.*;
import com.yichede.yichederrpg.dungeon.RiftGuardianCombatRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityTypes;
import java.nio.file.*;
import java.util.*;
import static com.yichede.yichederrpg.warship.MaintenanceRegressionTest.require;

/** Production arithmetic, native NBT roster, source wiring contracts. Not a live combat simulation. */
final class BossBalanceRegressionTest {
    private static String source(String file) throws Exception {
        return Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/" + file + ".java"));
    }
    static void run() throws Exception {
        int before = MaintenanceRegressionTest.checks;
        require(BossBalance.level(Integer.MIN_VALUE) == 1 && BossBalance.level(515) == 500, "boss levels unified");
        for (var profile : BossBalance.Profile.values()) {
            double previousHp = 0, previousAttack = 0;
            for (int level = 1; level <= 500; level++) {
                double hp = BossBalance.health(profile, level), attack = BossBalance.attack(profile, level);
                require(Double.isFinite(hp) && hp > previousHp && attack > previousAttack, "smooth positive boss growth");
                require(BossBalance.reduction(level) >= 20 && BossBalance.reduction(level) < 35, "defense no excessive effective HP");
                double modelTime = hp / (BossBalance.referenceDps(level) * (1 - BossBalance.reduction(level) / 100));
                require(Math.abs(modelTime - profile.targetSeconds) < 1e-8, "fixed reference budget; not measured player DPS");
                require(BossBalance.health(profile, level) == hp, "boss calculation idempotent, no multiplicative reinitialization");
                for (int count : new int[]{1, 2, 4, 8, 16, 256}) {
                    double group = BossBalance.partyMultiplier(profile, count);
                    require(group >= 1 && group <= count, "bounded sublinear group HP");
                    double scaled = BossBalance.preserveHealthRatio(hp * 0.3, hp, hp * group);
                    require(Math.abs(scaled / (hp * group) - 0.3) < 1e-8, "late join preserves phase/remaining fraction");
                }
                previousHp = hp; previousAttack = attack;
            }
            require(BossBalance.health(profile, 515) == BossBalance.health(profile, 500), "no concealed level overflow");
            require(BossBalance.partyMultiplier(profile, Integer.MAX_VALUE) == BossBalance.partyMultiplier(profile, 256), "group safety bound");
        }
        require(BossBalance.preserveHealthRatio(0, 100, 200) == 0, "party scaling never resurrects");
        require(BossBalance.rootHealing(10000, false) == 0 && BossBalance.rootHealing(10000, true) == 100, "one-percent heal requires hit");

        for (var type : List.of(EntityTypes.WARDEN, EntityTypes.WITHER, EntityTypes.ENDERMAN,
                EntityTypes.ZOMBIE, EntityTypes.WITCH, EntityTypes.EVOKER, EntityTypes.SKELETON)) {
            require(RiftGuardianCombatRules.healthFactor(type) >= 0.9 && RiftGuardianCombatRules.healthFactor(type) <= 1.2, "rift archetype HP budget");
            for (int level : new int[]{1, 20, 50, 100, 200, 260, 300, 400, 500, 515}) {
                require(Math.abs(RiftGuardianCombatRules.getTargetHealth(type, level)
                        - BossBalance.health(BossBalance.Profile.RIFT, level) * RiftGuardianCombatRules.healthFactor(type)) < 1e-8, "rift actual health path");
                require(Math.abs(RiftGuardianCombatRules.getPrimaryDamage(type, level)
                        - BossBalance.attack(BossBalance.Profile.RIFT, level) * RiftGuardianCombatRules.attackFactor(type)) < 1e-8, "rift actual attack path");
            }
        }

        CompoundTag roster = new CompoundTag();
        for (int i = 0; i < 256; i++) {
            UUID id = new UUID(0, i);
            require(BossEncounterRules.join(roster, id), "first combat contribution counted");
            require(!BossEncounterRules.join(roster, id), "repeated hit/exit/reentry not double counted");
            roster = roster.copy();
            require(!BossEncounterRules.join(roster, id), "native NBT snapshot preserves participant identity");
            require(roster.getIntOr("yichederrpg:boss_combatant_count", 0) == i + 1, "monotonic participant count");
        }
        require(!BossEncounterRules.join(roster, new UUID(1, 1)), "roster bounded");

        var control = BossBalance.control(0, 0, 0, 100, 200);
        require(control.duration() == 40, "first control max two seconds");
        var overlap = BossBalance.control(control.stacks(), control.resetAt(), control.activeUntil(), 110, 400);
        require(overlap.duration() == 0 && overlap.activeUntil() == 140 && overlap.resetAt() == control.resetAt(), "overlap does not refresh or consume DR");
        control = BossBalance.control(control.stacks(), control.resetAt(), control.activeUntil(), 140, 200);
        require(control.duration() == 20, "second cross-skill control half duration");
        control = BossBalance.control(control.stacks(), control.resetAt(), control.activeUntil(), 160, 200);
        require(control.duration() == 10, "third cross-skill control quarter duration");
        long recovery = control.resetAt();
        for (long tick = 170; tick < recovery; tick++) {
            var denied = BossBalance.control(control.stacks(), control.resetAt(), control.activeUntil(), tick, 400);
            require(denied.duration() == 0 && denied.resetAt() == recovery, "control spam cannot postpone recovery");
        }
        require(BossBalance.control(3, recovery, 170, recovery, 200).duration() == 40, "control resistance resets after ten seconds");
        require(BossBalance.control(0, 0, 0, 1, 0).duration() == 0, "invalid control cannot lock AI");

        String encounter = source("boss/BossEncounterRules");
        require(encounter.contains("event.getHealthDamage() <= 0") && encounter.contains("player.isCreative()")
                && encounter.contains("player.isSpectator()") && encounter.contains("boss.level() != player.level()"), "effective combatants only");
        require(encounter.contains("pet.getOwner()") && encounter.contains("projectile.getOwner()"), "owned projectiles/pets credited");
        String worldManager = source("worldevent/WorldBossEventManager");
        require(!worldManager.contains("Math.max(data.peakParticipants(), players.size())") && worldManager.contains("BossEncounterRules.participants(boss)"), "spectators no longer scale boss");
        String five = source("entity/FiveDomainGuardianEntity");
        require(five.contains("landed |= damage") && five.contains("BossBalance.rootHealing(getMaxHealth(), landed)")
                && five.contains("return player.getHealth() < before"), "dodge and zero-health-damage deny healing");
        require(five.contains("DomainAbility.DESERT_CROSS") && five.contains("RpgDamageBridge.magic(level(), this)"), "five-domain physical/magic split");
        for (String name : List.of("FiveDomainGuardian", "HubRaidBoss", "AncientCaveLord", "WorldBossAvatar")) {
            String code = source("entity/" + name + "Entity");
            require(code.contains("BossEncounterRules.configure(this,") && code.contains("BossBalance.level(level)"), "shared profile and level " + name);
            require(code.contains("BossControlRules.active(this)"), "custom ability AI respects control " + name);
        }
        for (String file : List.of("skill/FrozenMobHandler", "skill/BindingTrapEffectHandler"))
            require(source(file).contains("BossControlRules.apply(target, durationTicks)"), "one boss lock for all hard control");
        String cc = source("boss/BossControlRules");
        require(cc.contains("mob.setNoAi(data.getBooleanOr(PREVIOUS, false))") && cc.contains("EntityTickEvent.Pre"), "AI ownership restored before next entity tick");
        require(cc.contains("MobEffects.SLOWNESS") && cc.contains("MobEffects.LEVITATION") && cc.contains("REPLACING.remove()"), "native soft control shares DR with recursion guard");
        require(source("dungeon/RiftGuardianTelegraphManager").contains("!boss.isAlive() || com.yichede.yichederrpg.boss.BossControlRules.active(boss)"), "controlled rift casts cancelled");
        require(!source("hubraid/HubRaidManager").contains("scaleAttribute(boss, Attributes.MAX_HEALTH, 2.25D"), "no extra legacy raid multiplier");
        require(!source("entity/AncientCaveLordEntity").contains("PARTICIPANT_DAMAGE_BONUS"), "party size does not boost boss damage");
        System.out.println("Boss baseline (fixed reference only, not live measured): level/profile/hp/attack/reduction");
        for (int level : new int[]{20, 100, 260, 500}) for (var profile : BossBalance.Profile.values())
            System.out.printf(Locale.ROOT, "%d/%s/%.1f/%.1f/%.2f%n", level, profile,
                    BossBalance.health(profile, level), BossBalance.attack(profile, level), BossBalance.reduction(level));
        System.out.println("Boss balance regression PASS: " + (MaintenanceRegressionTest.checks - before) + " assertions");
    }
}
