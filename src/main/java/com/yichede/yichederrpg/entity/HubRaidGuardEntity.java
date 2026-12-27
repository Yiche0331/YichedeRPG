package com.yichede.yichederrpg.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import com.yichede.yichederrpg.hubraid.HubRaidManager;
import com.yichede.yichederrpg.platform.RpgDamageBridge;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class HubRaidGuardEntity extends PathfinderMob implements GeoEntity {
    public static final String GUARD_TAG = "yichederrpg:hub_raid_guard";

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.yichederrpg.hub_raid_guard.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.yichederrpg.hub_raid_guard.walk");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.yichederrpg.hub_raid_guard.attack");
    private static final RawAnimation CAST = RawAnimation.begin().thenPlay("animation.yichederrpg.hub_raid_guard.cast");
    private static final EntityDataAccessor<Integer> ROLE =
            SynchedEntityData.defineId(HubRaidGuardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> GUARD_LEVEL =
            SynchedEntityData.defineId(HubRaidGuardEntity.class, EntityDataSerializers.INT);
    private static final DustParticleOptions MAGE_DUST = new DustParticleOptions(0x87F6FF, 1.25F);
    private static final DustParticleOptions GUNNER_DUST = new DustParticleOptions(0xA4F7FF, 1.15F);
    private static final DustParticleOptions ARCHER_DUST = new DustParticleOptions(0xB6FF8C, 1.1F);
    private static final DustParticleOptions WARRIOR_DUST = new DustParticleOptions(0xFFD073, 1.2F);
    private static final DustParticleOptions ASSASSIN_DUST = new DustParticleOptions(0xC482FF, 1.15F);
    private static final int HOME_RADIUS = 48;
    private static final double RETURN_HOME_DISTANCE_SQR = 52.0D * 52.0D;
    private static final double POST_ARRIVAL_DISTANCE_SQR = 3.5D * 3.5D;
    private static final double RAID_MOB_SEARCH_RADIUS = 52.0D;
    private static final List<GuardSkill> GUARD_SKILLS = List.of(
            skill(null, "courage_slash", 1, GuardSkillStyle.TARGET, GuardSkillStatus.NONE,
                    0.72F, 5.0D, 1.0D, 1, SkillVisualEffects.NOVICE_COURAGE_SLASH,
                    SkillVisualEffects.NOVICE_COURAGE_SLASH, SoundEvents.PLAYER_ATTACK_SWEEP, 1.15F),
            skill(null, "ground_stomp", 1, GuardSkillStyle.SELF_AREA, GuardSkillStatus.SLOW,
                    0.58F, 3.2D, 3.2D, 8, SkillVisualEffects.NOVICE_GROUND_STOMP,
                    0, SoundEvents.STONE.breakSound().orElseThrow().value(), 0.68F),
            skill(null, "stone_throw", 1, GuardSkillStyle.LINE, GuardSkillStatus.NONE,
                    0.68F, 18.0D, 0.55D, 2, SkillVisualEffects.NOVICE_STONE_THROW_TRAIL,
                    SkillVisualEffects.NOVICE_STONE_THROW_HIT, SoundEvents.SNOWBALL_THROW, 0.8F),
            skill(Role.MAGE, "mana_bolt", 50, GuardSkillStyle.LINE, GuardSkillStatus.NONE,
                    0.68F, 18.0D, 0.65D, 3, SkillVisualEffects.MANA_BOLT_TRAIL,
                    SkillVisualEffects.MANA_BOLT_HIT, SoundEvents.AMETHYST_BLOCK_CHIME, 1.45F),
            skill(Role.MAGE, "fireball_spell", 100, GuardSkillStyle.TARGET_AREA, GuardSkillStatus.FIRE,
                    0.78F, 16.0D, 2.8D, 8, SkillVisualEffects.FIREBALL_EXPLODE,
                    SkillVisualEffects.GENERIC_FIRE_HIT, SoundEvents.BLAZE_SHOOT.value(), 0.85F),
            skill(Role.MAGE, "freeze_spell", 100, GuardSkillStyle.TARGET, GuardSkillStatus.FREEZE,
                    0.72F, 15.0D, 1.2D, 1, SkillVisualEffects.FROST_HIT,
                    SkillVisualEffects.FROST_HIT, SoundEvents.GLASS.breakSound().orElseThrow().value(), 1.35F),
            skill(Role.MAGE, "lightning_spell", 100, GuardSkillStyle.LINE, GuardSkillStatus.WEAKNESS,
                    0.86F, 18.0D, 0.72D, 4, SkillVisualEffects.LIGHTNING_STRIKE,
                    SkillVisualEffects.LIGHTNING_ARC, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.55F),
            skill(Role.MAGE, "earth_spike", 100, GuardSkillStyle.TARGET_AREA, GuardSkillStatus.SLOW,
                    0.76F, 14.0D, 2.4D, 7, SkillVisualEffects.EARTH_BURST,
                    SkillVisualEffects.EARTH_BURST, SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 0.8F),
            skill(Role.MAGE, "thunder_strike", 200, GuardSkillStyle.CHAIN, GuardSkillStatus.GLOWING,
                    0.78F, 19.0D, 5.2D, 4, SkillVisualEffects.THUNDER_CHAIN_ARC,
                    SkillVisualEffects.THUNDER_CHAIN_HIT, SoundEvents.TRIDENT_THUNDER.value(), 1.6F),
            skill(Role.MAGE, "tornado_spell", 200, GuardSkillStyle.TARGET_AREA, GuardSkillStatus.PULL,
                    0.52F, 17.0D, 3.8D, 10, SkillVisualEffects.TORNADO_FIELD,
                    SkillVisualEffects.GENERIC_CLOUD_SELF, SoundEvents.BREEZE_WHIRL, 1.05F),
            skill(Role.MAGE, "blizzard_spell", 200, GuardSkillStyle.TARGET_AREA, GuardSkillStatus.FREEZE,
                    0.56F, 17.0D, 4.2D, 12, SkillVisualEffects.BLIZZARD_FIELD,
                    SkillVisualEffects.BLIZZARD_CHILL, SoundEvents.POWDER_SNOW.breakSound().orElseThrow().value(), 0.88F),
            skill(Role.MAGE, "meteor_spell", 300, GuardSkillStyle.TARGET_AREA, GuardSkillStatus.FIRE,
                    1.18F, 20.0D, 4.6D, 14, SkillVisualEffects.METEOR_IMPACT,
                    SkillVisualEffects.METEOR_IMPACT, SoundEvents.GENERIC_EXPLODE.value(), 0.7F),
            skill(Role.MAGE, "arcane_lance", 300, GuardSkillStyle.LINE, GuardSkillStatus.WEAKNESS,
                    1.04F, 24.0D, 0.9D, 8, SkillVisualEffects.ARCANE_LANCE,
                    SkillVisualEffects.MANA_BOLT_HIT, SoundEvents.ENCHANTMENT_TABLE_USE, 1.3F),
            skill(Role.MAGE, "gravity_well", 300, GuardSkillStyle.TARGET_AREA, GuardSkillStatus.PULL,
                    0.72F, 20.0D, 4.8D, 16, SkillVisualEffects.GRAVITY_WELL,
                    SkillVisualEffects.GENERIC_SOUL_HIT, SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.62F),
            skill(Role.MAGE, "mana_barrier", 300, GuardSkillStyle.SUPPORT, GuardSkillStatus.BARRIER,
                    0.0F, 0.0D, 6.0D, 0, SkillVisualEffects.MANA_BARRIER,
                    SkillVisualEffects.GENERIC_GUARD_SELF, SoundEvents.AMETHYST_BLOCK_CHIME, 1.5F),

            skill(Role.GUNNER, "overcharged_shot", 50, GuardSkillStyle.LINE, GuardSkillStatus.GLOWING,
                    0.88F, 21.0D, 0.55D, 3, SkillVisualEffects.OVERCHARGED_SHOT_RELEASE,
                    SkillVisualEffects.SPIRIT_GUNNER_BULLET_HIT, SoundEvents.CROSSBOW_SHOOT, 1.15F),
            skill(Role.GUNNER, "spirit_bullet_sweep", 50, GuardSkillStyle.CONE, GuardSkillStatus.NONE,
                    0.58F, 16.0D, 28.0D, 8, SkillVisualEffects.SPIRIT_GUNNER_MUZZLE_FAN,
                    SkillVisualEffects.SPIRIT_GUNNER_BULLET_HIT, SoundEvents.CROSSBOW_SHOOT, 1.35F),
            skill(Role.GUNNER, "point_blank_blast", 50, GuardSkillStyle.SELF_AREA, GuardSkillStatus.WEAKNESS,
                    0.82F, 0.0D, 3.0D, 8, SkillVisualEffects.SPIRIT_GUNNER_POINT_BLANK_BLAST,
                    SkillVisualEffects.SPIRIT_GUNNER_BULLET_HIT, SoundEvents.GENERIC_EXPLODE.value(), 1.05F),
            skill(Role.GUNNER, "spirit_round", 100, GuardSkillStyle.TARGET, GuardSkillStatus.WEAKNESS,
                    0.92F, 20.0D, 1.0D, 1, SkillVisualEffects.SPIRIT_ROUND_EMPOWER,
                    SkillVisualEffects.SPIRIT_GUNNER_BULLET_HIT, SoundEvents.CROSSBOW_SHOOT, 1.25F),
            skill(Role.GUNNER, "startrail_bullet_rain", 100, GuardSkillStyle.TARGET_AREA, GuardSkillStatus.GLOWING,
                    0.55F, 18.0D, 3.8D, 12, SkillVisualEffects.SPIRIT_GUNNER_STARTRAIL_FIELD,
                    SkillVisualEffects.SPIRIT_GUNNER_FALLING_ROUND, SoundEvents.FIREWORK_ROCKET_BLAST, 1.1F),
            skill(Role.GUNNER, "heartpiercer_snipe", 100, GuardSkillStyle.LINE, GuardSkillStatus.WEAKNESS,
                    1.1F, 26.0D, 0.45D, 5, SkillVisualEffects.SPIRIT_GUNNER_BULLET_TRAIL,
                    SkillVisualEffects.SPIRIT_GUNNER_BULLET_HIT, SoundEvents.CROSSBOW_SHOOT, 0.78F),
            skill(Role.GUNNER, "formation_breaker_grenade", 100, GuardSkillStyle.TARGET_AREA, GuardSkillStatus.WEAKNESS,
                    0.78F, 17.0D, 3.4D, 10, SkillVisualEffects.SPIRIT_GUNNER_GRENADE_BLAST,
                    SkillVisualEffects.SPIRIT_GUNNER_BULLET_HIT, SoundEvents.GENERIC_EXPLODE.value(), 0.9F),
            skill(Role.GUNNER, "echo_ricochet", 200, GuardSkillStyle.CHAIN, GuardSkillStatus.GLOWING,
                    0.76F, 22.0D, 6.2D, 5, SkillVisualEffects.SPIRIT_GUNNER_RICOCHET_TRAIL,
                    SkillVisualEffects.SPIRIT_GUNNER_BULLET_HIT, SoundEvents.CROSSBOW_SHOOT, 1.65F),
            skill(Role.GUNNER, "bullet_storm", 300, GuardSkillStyle.CONE, GuardSkillStatus.WEAKNESS,
                    0.72F, 20.0D, 20.0D, 14, SkillVisualEffects.SPIRIT_GUNNER_MUZZLE_FAN,
                    SkillVisualEffects.SPIRIT_GUNNER_BULLET_HIT, SoundEvents.CROSSBOW_SHOOT, 1.0F),
            skill(Role.GUNNER, "judgment_gun_array", 300, GuardSkillStyle.TARGET_AREA, GuardSkillStatus.GLOWING,
                    0.84F, 20.0D, 5.0D, 16, SkillVisualEffects.SPIRIT_GUNNER_JUDGMENT_ARRAY,
                    SkillVisualEffects.SPIRIT_GUNNER_FALLING_ROUND, SoundEvents.BEACON_POWER_SELECT, 1.22F),

            skill(Role.ARCHER, "arrow_rain", 50, GuardSkillStyle.TARGET_AREA, GuardSkillStatus.NONE,
                    0.58F, 18.0D, 3.8D, 12, SkillVisualEffects.HUNTER_ARROW_RAIN,
                    SkillVisualEffects.GENERIC_CRIT_HIT, SoundEvents.ARROW_SHOOT, 1.05F),
            skill(Role.ARCHER, "piercing_shot", 50, GuardSkillStyle.LINE, GuardSkillStatus.WEAKNESS,
                    0.82F, 21.0D, 0.6D, 5, SkillVisualEffects.HUNTER_CHARGED_SHOT_TRAIL,
                    SkillVisualEffects.HUNTER_CHARGED_SHOT_HIT, SoundEvents.ARROW_SHOOT, 0.95F),
            skill(Role.ARCHER, "charged_shot", 50, GuardSkillStyle.TARGET, GuardSkillStatus.GLOWING,
                    0.96F, 21.0D, 1.0D, 1, SkillVisualEffects.HUNTER_CHARGED_SHOT_TRAIL,
                    SkillVisualEffects.HUNTER_CHARGED_SHOT_HIT, SoundEvents.ARROW_SHOOT, 0.78F),
            skill(Role.ARCHER, "tracking_shot", 50, GuardSkillStyle.TARGET, GuardSkillStatus.GLOWING,
                    0.78F, 22.0D, 1.0D, 1, SkillVisualEffects.TRACKING_SHOT_LOCK,
                    SkillVisualEffects.TRACKING_SHOT_TRAIL, SoundEvents.ARROW_SHOOT, 1.25F),
            skill(Role.ARCHER, "retreat_roll", 50, GuardSkillStyle.REPOSITION, GuardSkillStatus.NONE,
                    0.0F, 0.0D, 4.5D, 0, SkillVisualEffects.HUNTER_RETREAT_ROLL,
                    SkillVisualEffects.GENERIC_CLOUD_SELF, SoundEvents.PLAYER_ATTACK_NODAMAGE, 1.25F),
            skill(Role.ARCHER, "precision_shot", 100, GuardSkillStyle.TARGET, GuardSkillStatus.WEAKNESS,
                    1.05F, 24.0D, 1.0D, 1, SkillVisualEffects.PRECISION_SHOT_TRIGGER,
                    SkillVisualEffects.GENERIC_CRIT_HIT, SoundEvents.ARROW_SHOOT, 1.5F),
            skill(Role.ARCHER, "binding_trap", 100, GuardSkillStyle.TARGET_AREA, GuardSkillStatus.SLOW,
                    0.48F, 18.0D, 3.2D, 10, SkillVisualEffects.HUNTER_BINDING_TRAP,
                    SkillVisualEffects.HUNTER_BINDING_TRAP, SoundEvents.COBWEB.placeSound().orElseThrow().value(), 0.9F),
            skill(Role.ARCHER, "explosive_impact", 200, GuardSkillStyle.TARGET_AREA, GuardSkillStatus.WEAKNESS,
                    0.86F, 19.0D, 3.4D, 12, SkillVisualEffects.EXPLOSIVE_IMPACT,
                    SkillVisualEffects.EXPLOSIVE_IMPACT, SoundEvents.GENERIC_EXPLODE.value(), 0.95F),
            skill(Role.ARCHER, "gale_piercer", 300, GuardSkillStyle.LINE, GuardSkillStatus.PULL,
                    0.96F, 26.0D, 0.9D, 8, SkillVisualEffects.GALE_PIERCER,
                    SkillVisualEffects.GALE_PIERCER_CYCLONE, SoundEvents.ARROW_SHOOT, 1.65F),
            skill(Role.ARCHER, "storm_arrow_volley", 300, GuardSkillStyle.CONE, GuardSkillStatus.SLOW,
                    0.72F, 22.0D, 22.0D, 16, SkillVisualEffects.STORM_ARROW_VOLLEY,
                    SkillVisualEffects.HUNTER_CHARGED_SHOT_HIT, SoundEvents.CROSSBOW_SHOOT, 1.25F),
            skill(Role.ARCHER, "falcon_focus", 300, GuardSkillStyle.TARGET, GuardSkillStatus.GLOWING,
                    1.16F, 25.0D, 1.0D, 1, SkillVisualEffects.FALCON_FOCUS,
                    SkillVisualEffects.GENERIC_ENCHANT_HIT, SoundEvents.PHANTOM_FLAP, 1.65F),

            skill(Role.WARRIOR, "mighty_strike", 50, GuardSkillStyle.TARGET, GuardSkillStatus.WEAKNESS,
                    0.96F, 4.2D, 1.0D, 1, SkillVisualEffects.MIGHTY_STRIKE_IMPACT,
                    SkillVisualEffects.MIGHTY_STRIKE_IMPACT, SoundEvents.PLAYER_ATTACK_STRONG, 0.82F),
            skill(Role.WARRIOR, "jump_slash", 50, GuardSkillStyle.TARGET_AREA, GuardSkillStatus.NONE,
                    0.74F, 5.8D, 2.4D, 6, SkillVisualEffects.JUMP_SLASH_IMPACT,
                    SkillVisualEffects.GENERIC_SWEEP_HIT, SoundEvents.PLAYER_ATTACK_SWEEP, 0.92F),
            skill(Role.WARRIOR, "sunder_slash", 50, GuardSkillStyle.LINE, GuardSkillStatus.WEAKNESS,
                    0.82F, 8.0D, 0.95D, 5, SkillVisualEffects.SUNDER_HIT,
                    SkillVisualEffects.SUNDER_HIT, SoundEvents.PLAYER_ATTACK_SWEEP, 0.82F),
            skill(Role.WARRIOR, "armor_break", 50, GuardSkillStyle.TARGET, GuardSkillStatus.WEAKNESS,
                    0.72F, 4.5D, 1.0D, 1, SkillVisualEffects.ARMOR_BREAK,
                    SkillVisualEffects.ARMOR_BREAK, SoundEvents.ANVIL_LAND, 1.25F),
            skill(Role.WARRIOR, "charge_slash", 100, GuardSkillStyle.LINE, GuardSkillStatus.WEAKNESS,
                    0.88F, 10.0D, 1.2D, 7, SkillVisualEffects.CHARGE_TRAIL,
                    SkillVisualEffects.GENERIC_SWEEP_HIT, SoundEvents.PLAYER_ATTACK_SWEEP, 1.05F),
            skill(Role.WARRIOR, "ground_cleave", 100, GuardSkillStyle.TARGET_AREA, GuardSkillStatus.SLOW,
                    0.82F, 6.0D, 3.0D, 9, SkillVisualEffects.GROUND_CLEAVE_IMPACT,
                    SkillVisualEffects.GROUND_CLEAVE_IMPACT, SoundEvents.DEEPSLATE.breakSound().orElseThrow().value(), 0.78F),
            skill(Role.WARRIOR, "whirlwind_slash", 100, GuardSkillStyle.SELF_AREA, GuardSkillStatus.NONE,
                    0.68F, 0.0D, 3.2D, 10, SkillVisualEffects.WHIRLWIND_SLASH_RING,
                    SkillVisualEffects.GENERIC_SWEEP_HIT, SoundEvents.PLAYER_ATTACK_SWEEP, 1.25F),
            skill(Role.WARRIOR, "battle_cry", 100, GuardSkillStyle.SELF_AREA, GuardSkillStatus.WEAKNESS,
                    0.38F, 0.0D, 4.8D, 12, SkillVisualEffects.BATTLE_CRY,
                    SkillVisualEffects.BATTLE_CRY, SoundEvents.RAVAGER_ROAR, 1.2F),
            skill(Role.WARRIOR, "ironwall_stance", 100, GuardSkillStyle.SUPPORT, GuardSkillStatus.BARRIER,
                    0.0F, 0.0D, 4.2D, 0, SkillVisualEffects.IRONWALL_STANCE_AURA,
                    SkillVisualEffects.GENERIC_GUARD_SELF, SoundEvents.SHIELD_BLOCK.value(), 0.8F),
            skill(Role.WARRIOR, "execute_slash", 100, GuardSkillStyle.TARGET, GuardSkillStatus.WEAKNESS,
                    1.08F, 4.6D, 1.0D, 1, SkillVisualEffects.EXECUTE_SLASH_FINISHER,
                    SkillVisualEffects.EXECUTE_SLASH_FINISHER, SoundEvents.PLAYER_ATTACK_CRIT, 0.9F),
            skill(Role.WARRIOR, "flame_enchant", 200, GuardSkillStyle.SELF_AREA, GuardSkillStatus.FIRE,
                    0.58F, 0.0D, 3.8D, 10, SkillVisualEffects.GENERIC_FIRE_HIT,
                    SkillVisualEffects.GENERIC_FIRE_HIT, SoundEvents.FIRECHARGE_USE, 1.0F),
            skill(Role.WARRIOR, "sword_flight", 200, GuardSkillStyle.LINE, GuardSkillStatus.WEAKNESS,
                    0.92F, 12.0D, 1.1D, 8, SkillVisualEffects.SWORD_FLIGHT_CAST,
                    SkillVisualEffects.GENERIC_SWEEP_HIT, SoundEvents.TRIDENT_THROW.value(), 1.35F),
            skill(Role.WARRIOR, "heaven_splitter", 300, GuardSkillStyle.LINE, GuardSkillStatus.WEAKNESS,
                    1.12F, 16.0D, 1.4D, 10, SkillVisualEffects.HEAVEN_SPLITTER,
                    SkillVisualEffects.GENERIC_SWEEP_HIT, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7F),
            skill(Role.WARRIOR, "guardian_oath", 300, GuardSkillStyle.SUPPORT, GuardSkillStatus.BARRIER,
                    0.0F, 0.0D, 6.0D, 0, SkillVisualEffects.GUARDIAN_OATH,
                    SkillVisualEffects.GENERIC_GUARD_SELF, SoundEvents.SHIELD_BLOCK.value(), 0.85F),
            skill(Role.WARRIOR, "radiant_sword_domain", 300, GuardSkillStyle.SELF_AREA, GuardSkillStatus.GLOWING,
                    0.66F, 0.0D, 4.4D, 14, SkillVisualEffects.RADIANT_SWORD_DOMAIN,
                    SkillVisualEffects.GENERIC_HOLY_HIT, SoundEvents.ENCHANTMENT_TABLE_USE, 0.75F),
            skill(Role.WARRIOR, "titan_breaker", 300, GuardSkillStyle.TARGET_AREA, GuardSkillStatus.SLOW,
                    1.0F, 6.5D, 3.2D, 10, SkillVisualEffects.TITAN_BREAKER,
                    SkillVisualEffects.EARTH_BURST, SoundEvents.ANVIL_LAND, 0.65F),

            skill(Role.ASSASSIN, "poison_touch", 50, GuardSkillStyle.TARGET, GuardSkillStatus.POISON,
                    0.82F, 4.2D, 1.0D, 1, SkillVisualEffects.POISON_TOUCH_VENOM,
                    SkillVisualEffects.POISON_TOUCH_VENOM, SoundEvents.PLAYER_ATTACK_CRIT, 1.25F),
            skill(Role.ASSASSIN, "bleeding_cut", 100, GuardSkillStyle.TARGET, GuardSkillStatus.WEAKNESS,
                    0.92F, 4.8D, 1.0D, 1, SkillVisualEffects.BLEEDING_CUT_WOUND,
                    SkillVisualEffects.BLEEDING_CUT_WOUND, SoundEvents.PLAYER_ATTACK_SWEEP, 1.4F),
            skill(Role.ASSASSIN, "critical_strike", 100, GuardSkillStyle.TARGET, GuardSkillStatus.GLOWING,
                    1.08F, 5.0D, 1.0D, 1, SkillVisualEffects.GENERIC_CRIT_HIT,
                    SkillVisualEffects.GENERIC_CRIT_HIT, SoundEvents.PLAYER_ATTACK_CRIT, 1.2F),
            skill(Role.ASSASSIN, "shadow_step", 100, GuardSkillStyle.DASH, GuardSkillStatus.BLIND,
                    0.96F, 9.0D, 1.0D, 1, SkillVisualEffects.SHADOW_STEP,
                    SkillVisualEffects.SHADOW_STEP, SoundEvents.ENDERMAN_TELEPORT, 1.55F),
            skill(Role.ASSASSIN, "smoke_bomb", 100, GuardSkillStyle.SELF_AREA, GuardSkillStatus.BLIND,
                    0.38F, 0.0D, 4.0D, 10, SkillVisualEffects.SMOKE_BOMB,
                    SkillVisualEffects.GENERIC_SMOKE_HIT, SoundEvents.FIRE_EXTINGUISH, 0.8F),
            skill(Role.ASSASSIN, "sonic_throw", 100, GuardSkillStyle.LINE, GuardSkillStatus.WEAKNESS,
                    0.86F, 12.0D, 0.75D, 5, SkillVisualEffects.SONIC_TRAIL,
                    SkillVisualEffects.SONIC_HIT, SoundEvents.TRIDENT_THROW.value(), 1.65F),
            skill(Role.ASSASSIN, "execution", 200, GuardSkillStyle.TARGET, GuardSkillStatus.WEAKNESS,
                    1.18F, 5.0D, 1.0D, 1, SkillVisualEffects.EXECUTION_MARK,
                    SkillVisualEffects.EXECUTION_MARK, SoundEvents.WITHER_HURT, 1.45F),
            skill(Role.ASSASSIN, "assassins_mark", 200, GuardSkillStyle.TARGET, GuardSkillStatus.GLOWING,
                    0.72F, 10.0D, 1.0D, 1, SkillVisualEffects.ASSASSIN_MARK,
                    SkillVisualEffects.ASSASSIN_MARK, SoundEvents.ENCHANTMENT_TABLE_USE, 1.8F),
            skill(Role.ASSASSIN, "void_chain_slash", 300, GuardSkillStyle.CHAIN, GuardSkillStatus.WEAKNESS,
                    0.82F, 16.0D, 5.0D, 4, SkillVisualEffects.VOID_CHAIN_SLASH,
                    SkillVisualEffects.GENERIC_SOUL_HIT, SoundEvents.ENDERMAN_TELEPORT, 1.55F),
            skill(Role.ASSASSIN, "shadow_lotus", 300, GuardSkillStyle.TARGET_AREA, GuardSkillStatus.BLIND,
                    0.7F, 13.0D, 3.2D, 10, SkillVisualEffects.SHADOW_LOTUS,
                    SkillVisualEffects.GENERIC_SOUL_HIT, SoundEvents.PLAYER_ATTACK_SWEEP, 1.72F),
            skill(Role.ASSASSIN, "nightfall_execution", 300, GuardSkillStyle.TARGET, GuardSkillStatus.WEAKNESS,
                    1.32F, 8.0D, 1.0D, 1, SkillVisualEffects.NIGHTFALL_EXECUTION,
                    SkillVisualEffects.SHADOW_STEP, SoundEvents.WITHER_HURT, 1.35F)
    );

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int abilityCooldown = 40;
    private int homeX;
    private int homeY;
    private int homeZ;

    public HubRaidGuardEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 65.0D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.FOLLOW_RANGE, 64.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.35D)
                .add(Attributes.ARMOR, 8.0D);
    }

    public void configureGuard(Role role, int raidLevel, BlockPos home) {
        Role safeRole = role == null ? Role.WARRIOR : role;
        int safeLevel = Math.max(1, raidLevel);
        entityData.set(ROLE, safeRole.id);
        entityData.set(GUARD_LEVEL, safeLevel);
        setHome(home == null ? blockPosition() : home);
        applyScaledAttributes(safeRole, safeLevel);
        setCustomName(displayName(safeRole, safeLevel));
        setCustomNameVisible(true);
        setPersistenceRequired();
        getPersistentData().putBoolean(GUARD_TAG, true);
        abilityCooldown = 18 + safeRole.id * 9;
    }

    public Role role() {
        return Role.byId(entityData.get(ROLE));
    }

    public int guardLevel() {
        return Math.max(1, entityData.get(GUARD_LEVEL));
    }

    public static boolean isGuard(LivingEntity entity) {
        return entity instanceof HubRaidGuardEntity
                || entity != null && entity.getPersistentData().getBooleanOr(GUARD_TAG, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.05D, true));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.72D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<LivingEntity>(
                this,
                LivingEntity.class,
                4,
                true,
                false,
                (target, level) -> HubRaidManager.isRaidMob(target)
        ));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ROLE, Role.WARRIOR.id);
        builder.define(GUARD_LEVEL, 1);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() || !(level() instanceof ServerLevel serverLevel) || !isAlive()) {
            return;
        }
        getPersistentData().putBoolean(GUARD_TAG, true);
        keepNearHome();
        tickGuardAbility(serverLevel);
        if (tickCount % 24 == 0) {
            renderRoleAura(serverLevel);
        }
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hurt = super.doHurtTarget(level, target);
        if (hurt) {
            triggerAnim("main", "attack");
            if (target instanceof LivingEntity living) {
                Role role = role();
                if (role == Role.WARRIOR) {
                    RpgDamageBridge.addEffect(living, new MobEffectInstance(MobEffects.WEAKNESS, 45, 0), this);
                } else if (role == Role.ASSASSIN) {
                    RpgDamageBridge.addEffect(living, new MobEffectInstance(MobEffects.POISON, 55, 0), this);
                }
            }
        }
        return hurt;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return target != null && HubRaidManager.isRaidMob(target) && super.canAttack(target);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        // Hub raid guards are temporary helpers and should not become an equipment/material farm.
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("GuardRole", role().id);
        output.putInt("GuardLevel", guardLevel());
        output.putInt("AbilityCooldown", abilityCooldown);
        output.putInt("HomeX", homeX);
        output.putInt("HomeY", homeY);
        output.putInt("HomeZ", homeZ);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(ROLE, Role.byId(input.getIntOr("GuardRole", Role.WARRIOR.id)).id);
        entityData.set(GUARD_LEVEL, Math.max(1, input.getIntOr("GuardLevel", 1)));
        abilityCooldown = Math.max(1, input.getIntOr("AbilityCooldown", 40));
        setHome(new BlockPos(
                input.getIntOr("HomeX", getBlockX()),
                input.getIntOr("HomeY", getBlockY()),
                input.getIntOr("HomeZ", getBlockZ())
        ));
        setCustomName(displayName(role(), guardLevel()));
        setCustomNameVisible(true);
        getPersistentData().putBoolean(GUARD_TAG, true);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 5, state -> {
            if (state.isMoving() || isMovingForAnimation()) {
                return state.setAndContinue(WALK);
            }
            return state.setAndContinue(IDLE);
        }).triggerableAnim("attack", ATTACK)
                .triggerableAnim("cast", CAST));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    private boolean isMovingForAnimation() {
        return getDeltaMovement().horizontalDistanceSqr() > 1.0E-5D;
    }

    private void applyScaledAttributes(Role role, int level) {
        double base = Math.max(1, level);
        setAttribute(Attributes.MAX_HEALTH, (64.0D + base * 3.2D) * role.healthMultiplier, true);
        setAttribute(Attributes.ATTACK_DAMAGE, (5.6D + base * 0.18D) * role.damageMultiplier, false);
        setAttribute(Attributes.MOVEMENT_SPEED, 0.255D * role.speedMultiplier, false);
        setAttribute(Attributes.ARMOR, 7.0D + base * 0.045D, false);
        setAttribute(Attributes.KNOCKBACK_RESISTANCE, Math.min(0.75D, 0.28D + base * 0.003D), false);
    }

    private void setAttribute(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                              double value, boolean healToFull) {
        var instance = getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.setBaseValue(Math.max(0.01D, value));
        if (healToFull) {
            setHealth((float) instance.getBaseValue());
        }
    }

    private void setHome(BlockPos pos) {
        BlockPos safePos = pos == null ? blockPosition() : pos.immutable();
        homeX = safePos.getX();
        homeY = safePos.getY();
        homeZ = safePos.getZ();
        setHomeTo(safePos, HOME_RADIUS);
    }

    private void keepNearHome() {
        BlockPos home = new BlockPos(homeX, homeY, homeZ);
        double distanceSqr = distanceToSqr(Vec3.atCenterOf(home));
        if (validTarget(getTarget()) && distanceSqr <= RETURN_HOME_DISTANCE_SQR) {
            return;
        }
        if (distanceSqr <= POST_ARRIVAL_DISTANCE_SQR) {
            return;
        }
        if (distanceSqr > RETURN_HOME_DISTANCE_SQR) {
            setTarget(null);
        }
        if (getNavigation().isDone() || tickCount % 20 == Math.floorMod(getId(), 20)) {
            getNavigation().moveTo(homeX + 0.5D, homeY, homeZ + 0.5D, 1.15D);
        }
    }

    private void tickGuardAbility(ServerLevel level) {
        LivingEntity target = validTarget(getTarget()) ? getTarget() : findNearestRaidMob(level);
        if (target == null) {
            abilityCooldown = Math.max(8, abilityCooldown - 1);
            return;
        }
        setTarget(target);
        Role role = role();
        double distanceSqr = distanceToSqr(target);
        double abilityRange = maximumAbilityRange(role);
        if (role.ranged && distanceSqr <= abilityRange * abilityRange && getSensing().hasLineOfSight(target)) {
            getNavigation().stop();
            getLookControl().setLookAt(target, 30.0F, 30.0F);
        }
        if (--abilityCooldown > 0 || distanceSqr > abilityRange * abilityRange || !getSensing().hasLineOfSight(target)) {
            return;
        }
        useRoleAbility(level, target, role);
        abilityCooldown = role.cooldown + random.nextInt(Math.max(1, role.cooldown / 3));
    }

    private LivingEntity findNearestRaidMob(ServerLevel level) {
        AABB area = getBoundingBox().inflate(RAID_MOB_SEARCH_RADIUS, 12.0D, RAID_MOB_SEARCH_RADIUS);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area, this::validTarget);
        return targets.stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    private boolean validTarget(LivingEntity entity) {
        return entity != null && entity.isAlive() && HubRaidManager.isRaidMob(entity);
    }

    private void useRoleAbility(ServerLevel level, LivingEntity target, Role role) {
        GuardSkill skill = selectGuardSkill(role, target);
        if (skill == null) {
            return;
        }
        getPersistentData().putString("yichederrpg:last_guard_skill", skill.skillId());
        triggerAnim("main", role.ranged || skill.style() == GuardSkillStyle.SUPPORT ? "cast" : "attack");
        swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
        switch (skill.style()) {
            case TARGET -> castTargetSkill(level, target, skill);
            case TARGET_AREA -> castAreaSkill(level, target.position().add(0.0D, target.getBbHeight() * 0.45D, 0.0D), skill);
            case SELF_AREA -> castAreaSkill(level, position().add(0.0D, 0.35D, 0.0D), skill);
            case LINE -> castLineSkill(level, target, skill);
            case CONE -> castConeSkill(level, target, skill);
            case CHAIN -> castChainSkill(level, target, skill);
            case DASH -> castDashSkill(level, target, skill);
            case REPOSITION -> castRepositionSkill(level, target, skill);
            case SUPPORT -> castSupportSkill(level, skill);
        }
    }

    private GuardSkill selectGuardSkill(Role role, LivingEntity target) {
        int level = guardLevel();
        List<GuardSkill> candidates = new ArrayList<>();
        for (GuardSkill skill : GUARD_SKILLS) {
            if (!isSkillUnlocked(skill, role, level)) {
                continue;
            }
            if (target != null && skill.range() > 0.0D && distanceToSqr(target) > skill.range() * skill.range()) {
                continue;
            }
            candidates.add(skill);
        }
        if (candidates.isEmpty()) {
            return null;
        }
        int index = Math.floorMod(getId() * 31 + tickCount / 20 + random.nextInt(candidates.size()), candidates.size());
        return candidates.get(index);
    }

    private double maximumAbilityRange(Role role) {
        int level = guardLevel();
        double range = role.range;
        for (GuardSkill skill : GUARD_SKILLS) {
            if (isSkillUnlocked(skill, role, level)) {
                range = Math.max(range, skill.range());
            }
        }
        return range;
    }

    private static boolean isSkillUnlocked(GuardSkill skill, Role role, int level) {
        if (level < skill.minimumLevel()) {
            return false;
        }
        if (skill.role() == null) {
            return level < 50;
        }
        return skill.role() == role;
    }

    private void castTargetSkill(ServerLevel level, LivingEntity target, GuardSkill skill) {
        Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
        playSkillEffect(level, skill.effectType(), center, Math.max(0.8D, target.getBbWidth()), skill);
        damageTarget(level, target, skill, skill.damageMultiplier());
        applySkillStatus(level, target, skill, center);
        playSkillSound(level, skill);
    }

    private void castAreaSkill(ServerLevel level, Vec3 center, GuardSkill skill) {
        playSkillEffect(level, skill.effectType(), center, Math.max(1.0D, skill.radius()), skill);
        int hit = 0;
        for (LivingEntity mob : sortedTargets(level, center, skill.radius(), 3.0D)) {
            if (hit++ >= skill.maxTargets()) {
                break;
            }
            float falloff = areaFalloff(center, mob, skill.radius());
            damageTarget(level, mob, skill, skill.damageMultiplier() * falloff);
            Vec3 hitCenter = mob.position().add(0.0D, mob.getBbHeight() * 0.5D, 0.0D);
            playSkillEffect(level, skill.hitEffectType(), hitCenter, Math.max(0.65D, mob.getBbWidth()), skill);
            applySkillStatus(level, mob, skill, center);
        }
        playSkillSound(level, skill);
    }

    private void castLineSkill(ServerLevel level, LivingEntity target, GuardSkill skill) {
        Vec3 start = eyePosition();
        Vec3 end = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);
        Vec3 direction = end.subtract(start);
        if (direction.lengthSqr() > 0.01D) {
            direction = direction.normalize();
            end = start.add(direction.scale(Math.max(start.distanceTo(end), skill.range())));
        }
        playSkillLine(level, skill.effectType(), start, end, skill);
        int hit = 0;
        for (LivingEntity mob : lineTargets(level, start, end, skill.radius(), skill.maxTargets())) {
            if (hit++ >= skill.maxTargets()) {
                break;
            }
            damageTarget(level, mob, skill, skill.damageMultiplier());
            Vec3 hitCenter = mob.position().add(0.0D, mob.getBbHeight() * 0.5D, 0.0D);
            playSkillEffect(level, skill.hitEffectType(), hitCenter, Math.max(0.65D, mob.getBbWidth()), skill);
            applySkillStatus(level, mob, skill, hitCenter);
        }
        playSkillSound(level, skill);
    }

    private void castConeSkill(ServerLevel level, LivingEntity target, GuardSkill skill) {
        Vec3 start = eyePosition();
        Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.45D, 0.0D);
        Vec3 direction = center.subtract(start);
        if (direction.lengthSqr() < 0.01D) {
            direction = getLookAngle();
        }
        direction = direction.normalize();
        for (int i = -2; i <= 2; i++) {
            Vec3 ray = rotateYaw(direction, Math.toRadians(i * skill.radius() * 0.22D));
            playSkillLine(level, skill.effectType(), start, start.add(ray.scale(skill.range())), skill);
        }
        int hit = 0;
        for (LivingEntity mob : coneTargets(level, start, direction, skill.range(), skill.radius(), skill.maxTargets())) {
            if (hit++ >= skill.maxTargets()) {
                break;
            }
            damageTarget(level, mob, skill, skill.damageMultiplier());
            Vec3 hitCenter = mob.position().add(0.0D, mob.getBbHeight() * 0.5D, 0.0D);
            playSkillEffect(level, skill.hitEffectType(), hitCenter, Math.max(0.65D, mob.getBbWidth()), skill);
            applySkillStatus(level, mob, skill, hitCenter);
        }
        playSkillSound(level, skill);
    }

    private void castChainSkill(ServerLevel level, LivingEntity firstTarget, GuardSkill skill) {
        LivingEntity current = firstTarget;
        Vec3 previous = eyePosition();
        int hits = 0;
        List<Integer> hitIds = new ArrayList<>();
        while (current != null && hits < skill.maxTargets()) {
            hitIds.add(current.getId());
            Vec3 hitCenter = current.position().add(0.0D, current.getBbHeight() * 0.5D, 0.0D);
            playSkillLine(level, skill.effectType(), previous, hitCenter, skill);
            damageTarget(level, current, skill, skill.damageMultiplier() * (1.0F - hits * 0.08F));
            playSkillEffect(level, skill.hitEffectType(), hitCenter, Math.max(0.65D, current.getBbWidth()), skill);
            applySkillStatus(level, current, skill, hitCenter);
            previous = hitCenter;
            current = nearestUnhit(level, hitCenter, skill.radius(), hitIds);
            hits++;
        }
        playSkillSound(level, skill);
    }

    private void castDashSkill(ServerLevel level, LivingEntity target, GuardSkill skill) {
        Vec3 direction = target.position().subtract(position());
        if (direction.lengthSqr() > 0.01D && distanceToSqr(target) > 3.0D) {
            Vec3 step = direction.normalize().scale(Math.min(4.0D, Math.sqrt(distanceToSqr(target)) - 1.4D));
            teleportTo(getX() + step.x, getY(), getZ() + step.z);
        }
        castTargetSkill(level, target, skill);
    }

    private void castRepositionSkill(ServerLevel level, LivingEntity target, GuardSkill skill) {
        Vec3 away = position().subtract(target.position());
        if (away.lengthSqr() < 0.01D) {
            away = new Vec3(random.nextDouble() - 0.5D, 0.0D, random.nextDouble() - 0.5D);
        }
        Vec3 step = away.normalize().scale(skill.radius());
        teleportTo(getX() + step.x, getY(), getZ() + step.z);
        RpgDamageBridge.addEffect(this, new MobEffectInstance(MobEffects.RESISTANCE, 34, 0, false, true, true), this);
        playSkillEffect(level, skill.effectType(), position().add(0.0D, getBbHeight() * 0.45D, 0.0D), 1.6D, skill);
        playSkillSound(level, skill);
    }

    private void castSupportSkill(ServerLevel level, GuardSkill skill) {
        Vec3 center = position().add(0.0D, getBbHeight() * 0.5D, 0.0D);
        playSkillEffect(level, skill.effectType(), center, skill.radius(), skill);
        for (HubRaidGuardEntity guard : level.getEntitiesOfClass(HubRaidGuardEntity.class,
                new AABB(center, center).inflate(skill.radius(), 3.0D, skill.radius()), guard -> guard.isAlive())) {
            RpgDamageBridge.addEffect(guard, new MobEffectInstance(MobEffects.RESISTANCE, 90, 0, false, true, true), this);
            RpgDamageBridge.addEffect(guard, new MobEffectInstance(MobEffects.ABSORPTION, 90, 0, false, true, true), this);
        }
        playSkillSound(level, skill);
    }

    private List<LivingEntity> sortedTargets(ServerLevel level, Vec3 center, double radius, double verticalRadius) {
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                new AABB(center, center).inflate(radius, verticalRadius, radius), this::validTarget);
        targets.sort(Comparator.comparingDouble(target -> target.distanceToSqr(center)));
        return targets;
    }

    private List<LivingEntity> lineTargets(ServerLevel level, Vec3 start, Vec3 end, double width, int maxTargets) {
        Vec3 direction = end.subtract(start);
        double length = direction.length();
        if (length <= 0.01D) {
            return List.of();
        }
        direction = direction.normalize();
        Vec3 finalDirection = direction;
        AABB area = new AABB(start, end).inflate(width + 0.8D, 1.6D, width + 0.8D);
        List<LivingEntity> targets = new ArrayList<>();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, this::validTarget)) {
            Vec3 targetCenter = target.position().add(0.0D, target.getBbHeight() * 0.45D, 0.0D);
            Vec3 toTarget = targetCenter.subtract(start);
            double forward = toTarget.dot(finalDirection);
            if (forward < 0.0D || forward > length + target.getBbWidth()) {
                continue;
            }
            Vec3 closest = start.add(finalDirection.scale(forward));
            double allowed = width + target.getBbWidth() * 0.5D;
            if (horizontalDistanceSqr(targetCenter, closest) > allowed * allowed) {
                continue;
            }
            targets.add(target);
        }
        targets.sort(Comparator.comparingDouble(target -> target.position().subtract(start).dot(finalDirection)));
        if (targets.size() > maxTargets) {
            return new ArrayList<>(targets.subList(0, maxTargets));
        }
        return targets;
    }

    private List<LivingEntity> coneTargets(ServerLevel level, Vec3 start, Vec3 direction, double length,
                                           double halfAngleDegrees, int maxTargets) {
        AABB area = new AABB(start, start.add(direction.scale(length))).inflate(length * 0.55D, 2.0D, length * 0.55D);
        List<LivingEntity> targets = new ArrayList<>();
        double minCos = Math.cos(Math.toRadians(halfAngleDegrees));
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, this::validTarget)) {
            Vec3 targetCenter = target.position().add(0.0D, target.getBbHeight() * 0.45D, 0.0D);
            Vec3 toTarget = targetCenter.subtract(start);
            double distance = toTarget.length();
            if (distance < 0.15D || distance > length + target.getBbWidth()) {
                continue;
            }
            if (toTarget.normalize().dot(direction) < minCos) {
                continue;
            }
            targets.add(target);
        }
        targets.sort(Comparator.comparingDouble(target -> target.distanceToSqr(this)));
        if (targets.size() > maxTargets) {
            return new ArrayList<>(targets.subList(0, maxTargets));
        }
        return targets;
    }

    private LivingEntity nearestUnhit(ServerLevel level, Vec3 center, double radius, List<Integer> hitIds) {
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity target : sortedTargets(level, center, radius, 3.0D)) {
            if (hitIds.contains(target.getId())) {
                continue;
            }
            double distance = target.distanceToSqr(center);
            if (distance < bestDistance) {
                best = target;
                bestDistance = distance;
            }
        }
        return best;
    }

    private void damageTarget(ServerLevel level, LivingEntity target, GuardSkill skill, float multiplier) {
        DamageSource source = skill.role() == Role.MAGE
                ? RpgDamageBridge.magic(level, this)
                : RpgDamageBridge.mobAttack(this);
        RpgDamageBridge.hurt(target, source, abilityDamage(multiplier));
    }

    private void applySkillStatus(ServerLevel level, LivingEntity target, GuardSkill skill, Vec3 center) {
        switch (skill.status()) {
            case NONE, BARRIER -> {
            }
            case SLOW -> RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS, 60, 0, false, true, true), this);
            case WEAKNESS -> RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.WEAKNESS, 65, 0, false, true, true), this);
            case GLOWING -> RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.GLOWING, 80, 0, false, true, true), this);
            case POISON -> RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.POISON, 75, 0, false, true, true), this);
            case BLIND -> RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.BLINDNESS, 45, 0, false, true, true), this);
            case FIRE -> RpgDamageBridge.ignite(target, 4.0F);
            case FREEZE -> {
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS, 75, 1, false, true, true), this);
                RpgDamageBridge.setFullyFrozen(target);
            }
            case PULL -> {
                Vec3 pull = center.subtract(target.position());
                if (pull.lengthSqr() > 0.01D) {
                    Vec3 normalized = pull.normalize();
                    RpgDamageBridge.push(target, normalized.x * 0.28D, 0.05D, normalized.z * 0.28D);
                }
                RpgDamageBridge.addEffect(target, new MobEffectInstance(MobEffects.SLOWNESS, 45, 0, false, true, true), this);
            }
        }
    }

    private float areaFalloff(Vec3 center, LivingEntity target, double radius) {
        if (radius <= 0.0D) {
            return 1.0F;
        }
        double distance = Math.sqrt(horizontalDistanceSqr(center, target.position()));
        return (float) Math.clamp(1.0D - distance / Math.max(1.0D, radius) * 0.35D, 0.62D, 1.0D);
    }

    private void playSkillEffect(ServerLevel level, int effectType, Vec3 pos, double radius, GuardSkill skill) {
        if (effectType > 0) {
            SkillVisualEffects.play(level, effectType, pos, radius, skill.effectScale(), 0);
        }
    }

    private void playSkillLine(ServerLevel level, int effectType, Vec3 start, Vec3 end, GuardSkill skill) {
        if (effectType > 0) {
            SkillVisualEffects.playLine(level, effectType, start, end, Math.max(0.55D, skill.radius()));
        } else {
            renderLine(level, start, end, roleDust(skill.role()), ParticleTypes.CRIT);
        }
    }

    private void playSkillSound(ServerLevel level, GuardSkill skill) {
        level.playSound(null, blockPosition(), skill.sound(), SoundSource.NEUTRAL, 0.78F, skill.pitch());
    }

    private DustParticleOptions roleDust(Role role) {
        if (role == null) {
            role = role();
        }
        return switch (role) {
            case MAGE -> MAGE_DUST;
            case GUNNER -> GUNNER_DUST;
            case ARCHER -> ARCHER_DUST;
            case WARRIOR -> WARRIOR_DUST;
            case ASSASSIN -> ASSASSIN_DUST;
        };
    }

    private void renderLine(ServerLevel level, Vec3 start, Vec3 end, DustParticleOptions dust, net.minecraft.core.particles.ParticleOptions accent) {
        double distance = start.distanceTo(end);
        int steps = Math.max(4, Mth.ceil(distance * 3.0D));
        for (int i = 0; i <= steps; i++) {
            Vec3 point = start.lerp(end, i / (double) steps);
            level.sendParticles(dust, point.x, point.y, point.z, 1, 0.015D, 0.015D, 0.015D, 0.0D);
            if (i % 3 == 0) {
                level.sendParticles(accent, point.x, point.y, point.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
            }
        }
    }

    private void renderRoleAura(ServerLevel level) {
        Role role = role();
        DustParticleOptions dust = switch (role) {
            case MAGE -> MAGE_DUST;
            case GUNNER -> GUNNER_DUST;
            case ARCHER -> ARCHER_DUST;
            case WARRIOR -> WARRIOR_DUST;
            case ASSASSIN -> ASSASSIN_DUST;
        };
        Vec3 center = position().add(0.0D, getBbHeight() * 0.62D, 0.0D);
        for (int i = 0; i < 6; i++) {
            double angle = (tickCount * 0.12D) + i * Math.PI * 2.0D / 6.0D;
            level.sendParticles(dust,
                    center.x + Math.cos(angle) * 0.48D,
                    center.y + Math.sin(angle * 1.6D) * 0.20D,
                    center.z + Math.sin(angle) * 0.48D,
                    1, 0.01D, 0.01D, 0.01D, 0.0D);
        }
    }

    private Vec3 eyePosition() {
        return position().add(0.0D, getEyeHeight() * 0.92D, 0.0D);
    }

    private float abilityDamage(float multiplier) {
        var attack = getAttribute(Attributes.ATTACK_DAMAGE);
        double base = attack == null ? 6.0D : attack.getValue();
        return Math.max(1.0F, (float) (base * multiplier));
    }

    private static GuardSkill skill(Role role, String skillPath, int minimumLevel, GuardSkillStyle style,
                                    GuardSkillStatus status, float damageMultiplier, double range, double radius,
                                    int maxTargets, int effectType, int hitEffectType, SoundEvent sound, float pitch) {
        return new GuardSkill(role, "yichederrpg:" + skillPath, minimumLevel, style, status, damageMultiplier,
                range, radius, maxTargets, effectType, hitEffectType, 1.0F, sound, pitch);
    }

    private static Vec3 rotateYaw(Vec3 vec, double radians) {
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        return new Vec3(vec.x * cos - vec.z * sin, vec.y, vec.x * sin + vec.z * cos);
    }

    private static double horizontalDistanceSqr(Vec3 a, Vec3 b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return dx * dx + dz * dz;
    }

    private static Component displayName(Role role, int level) {
        return Component.literal("Lv." + Math.max(1, level) + " " + role.displayName)
                .withStyle(role.color);
    }

    private enum GuardSkillStyle {
        TARGET,
        TARGET_AREA,
        SELF_AREA,
        LINE,
        CONE,
        CHAIN,
        DASH,
        REPOSITION,
        SUPPORT
    }

    private enum GuardSkillStatus {
        NONE,
        SLOW,
        WEAKNESS,
        GLOWING,
        POISON,
        BLIND,
        FIRE,
        FREEZE,
        PULL,
        BARRIER
    }

    private record GuardSkill(Role role, String skillId, int minimumLevel, GuardSkillStyle style,
                              GuardSkillStatus status, float damageMultiplier, double range, double radius,
                              int maxTargets, int effectType, int hitEffectType, float effectScale,
                              SoundEvent sound, float pitch) {
    }

    public enum Role {
        MAGE(0, "\u516c\u6703\u6cd5\u5e2b", ChatFormatting.AQUA, true, 18.0D, 82, 0.94D, 1.10D, 0.98D),
        GUNNER(1, "\u516c\u6703\u69cd\u624b", ChatFormatting.BLUE, true, 20.0D, 44, 1.00D, 1.02D, 1.00D),
        ARCHER(2, "\u516c\u6703\u5f13\u624b", ChatFormatting.GREEN, true, 18.0D, 58, 1.00D, 0.98D, 1.04D),
        WARRIOR(3, "\u516c\u6703\u6230\u58eb", ChatFormatting.GOLD, false, 3.8D, 62, 1.16D, 1.06D, 0.96D),
        ASSASSIN(4, "\u516c\u6703\u523a\u5ba2", ChatFormatting.LIGHT_PURPLE, false, 7.0D, 72, 0.92D, 1.12D, 1.18D);

        private final int id;
        private final String displayName;
        private final ChatFormatting color;
        private final boolean ranged;
        private final double range;
        private final int cooldown;
        private final double healthMultiplier;
        private final double damageMultiplier;
        private final double speedMultiplier;

        Role(int id, String displayName, ChatFormatting color, boolean ranged, double range, int cooldown,
             double healthMultiplier, double damageMultiplier, double speedMultiplier) {
            this.id = id;
            this.displayName = displayName;
            this.color = color;
            this.ranged = ranged;
            this.range = range;
            this.cooldown = cooldown;
            this.healthMultiplier = healthMultiplier;
            this.damageMultiplier = damageMultiplier;
            this.speedMultiplier = speedMultiplier;
        }

        public static Role byId(int id) {
            for (Role role : values()) {
                if (role.id == id) {
                    return role;
                }
            }
            return WARRIOR;
        }

        public int id() {
            return id;
        }

        public String displayName() {
            return displayName;
        }
    }
}
