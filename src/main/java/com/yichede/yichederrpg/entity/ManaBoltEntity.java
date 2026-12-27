package com.yichede.yichederrpg.entity;

import com.yichede.yichederrpg.registry.ModEntities;
import com.yichede.yichederrpg.registry.ModParticles;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
import com.yichede.yichederrpg.skill.SpellDamage;
import com.yichede.yichederrpg.skill.SpellEntityHelper;
import com.yichede.yichederrpg.skill.SpellTargeting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class ManaBoltEntity extends ThrowableItemProjectile {
    private static final int MAX_LIFETIME_TICKS = 60;

    private float damage = 8.0F;
    private int skillLevel = 1;
    private boolean handledEntityHit = false;

    public ManaBoltEntity(EntityType<? extends ManaBoltEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public ManaBoltEntity(Level level, LivingEntity shooter, float damage, int skillLevel) {
        super(ModEntities.MANA_BOLT.get(), shooter, level, new ItemStack(Items.AMETHYST_SHARD));
        this.damage = damage;
        this.skillLevel = skillLevel;
        this.setNoGravity(true);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.AMETHYST_SHARD;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.isRemoved()) {
            return;
        }

        if (this.level().isClientSide()) {
            renderTrail();
            return;
        }

        if (this.tickCount > MAX_LIFETIME_TICKS) {
            this.discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        handledEntityHit = true;
        if (!(this.level() instanceof ServerLevel level) || !(getOwner() instanceof Player caster)) {
            return;
        }

        Entity entity = result.getEntity();
        Vec3 impact = entity.position().add(0.0D, entity.getBbHeight() * 0.55D, 0.0D);
        if (SpellEntityHelper.hurtEndCrystal(level, caster, entity, damage)) {
            renderImpact(level, impact);
            return;
        }
        if (!(entity instanceof LivingEntity target) || !SpellTargeting.isValidTarget(target, caster)) {
            return;
        }

        if (SpellDamage.magic(level, caster, target, damage)) {
            renderImpact(level, impact);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (this.level() instanceof ServerLevel level) {
            if (!handledEntityHit) {
                renderImpact(level, result.getLocation());
            }
            this.discard();
        }
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putFloat("Damage", damage);
        output.putInt("SkillLevel", skillLevel);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        damage = input.getFloatOr("Damage", damage);
        skillLevel = Math.max(1, input.getIntOr("SkillLevel", skillLevel));
    }

    private void renderTrail() {
        Vec3 motion = this.getDeltaMovement();
        this.level().addParticle(ModParticles.RPG_MANA_SPARK.get(), getX(), getY(), getZ(),
                -motion.x * 0.035D + centeredRandom(0.018D),
                -motion.y * 0.035D + centeredRandom(0.018D),
                -motion.z * 0.035D + centeredRandom(0.018D));
        if (this.random.nextInt(2) == 0) {
            this.level().addParticle(ModParticles.RPG_ARCANE_MOTE.get(), getX(), getY(), getZ(),
                    -motion.x * 0.018D + centeredRandom(0.010D),
                    -motion.y * 0.018D + centeredRandom(0.010D),
                    -motion.z * 0.018D + centeredRandom(0.010D));
        }
        if (this.random.nextInt(5) == 0) {
            this.level().addParticle(ModParticles.RPG_RUNE_GLYPH.get(), getX(), getY(), getZ(),
                    centeredRandom(0.012D),
                    centeredRandom(0.012D),
                    centeredRandom(0.012D));
        }
    }

    private void renderImpact(ServerLevel level, Vec3 pos) {
        SkillVisualEffects.play(level, SkillVisualEffects.MANA_BOLT_HIT, pos,
                0.85D, 0.95F + skillLevel * 0.04F, 0);
        level.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.55F, 1.75F);
    }

    private double centeredRandom(double scale) {
        return (random.nextDouble() - 0.5D) * scale;
    }
}
