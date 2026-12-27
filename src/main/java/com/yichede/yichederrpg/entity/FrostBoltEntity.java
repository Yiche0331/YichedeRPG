package com.yichede.yichederrpg.entity;

import com.yichede.yichederrpg.registry.ModEntities;
import com.yichede.yichederrpg.registry.ModParticles;
import com.yichede.yichederrpg.skill.FrozenMobHandler;
import com.yichede.yichederrpg.skill.SpellControlHelper;
import com.yichede.yichederrpg.skill.SpellDamage;
import com.yichede.yichederrpg.skill.SpellEntityHelper;
import com.yichede.yichederrpg.skill.SpellTargeting;
import com.yichede.yichederrpg.skill.SkillVisualEffects;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class FrostBoltEntity extends ThrowableItemProjectile {

    private float damage = 6.0F;
    private float freezeChance = 0.35F;
    private int freezeDurationTicks = 60;
    private boolean handledEntityHit = false;

    public FrostBoltEntity(EntityType<? extends FrostBoltEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public FrostBoltEntity(Level level, LivingEntity shooter, float damage, float freezeChance, int freezeDurationTicks) {
        super(ModEntities.FROST_BOLT.get(), shooter, level, new ItemStack(Items.SNOWBALL));
        this.damage = damage;
        this.freezeChance = freezeChance;
        this.freezeDurationTicks = freezeDurationTicks;
        this.setNoGravity(true);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.SNOWBALL;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.isRemoved()) {
            return;
        }
        if (this.level().isClientSide()) {
            Vec3 motion = this.getDeltaMovement();
            this.level().addParticle(ModParticles.RPG_SNOW_WISP.get(), getX(), getY(), getZ(),
                    -motion.x * 0.035D + centeredRandom(0.012D),
                    -motion.y * 0.035D + centeredRandom(0.012D),
                    -motion.z * 0.035D + centeredRandom(0.012D));
            if (this.random.nextInt(3) == 0) {
                this.level().addParticle(ModParticles.RPG_ICE_SHARD.get(), getX(), getY(), getZ(),
                        centeredRandom(0.018D),
                        centeredRandom(0.018D),
                        centeredRandom(0.018D));
            }
            return;
        }
        if (this.level() instanceof ServerLevel level) {
            if (this.isInWater()) {
                dissolveInWater(level);
                this.discard();
                return;
            }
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
        if (SpellEntityHelper.hurtEndCrystal(level, caster, entity, damage)) {
            renderChillHit(level, entity.position().add(0.0D, entity.getBbHeight() * 0.5D, 0.0D));
            return;
        }

        if (!(entity instanceof LivingEntity target) || !SpellTargeting.isValidTarget(target, caster)) {
            return;
        }

        SpellDamage.magic(level, caster, target, Math.max(1.0F, damage));
        if (SpellControlHelper.isControlImmune(target)) {
            FrozenMobHandler.renderControlImmuneIce(level, target);
        } else if (this.random.nextFloat() <= freezeChance) {
            FrozenMobHandler.applyFreeze(target, freezeDurationTicks);
        } else {
            renderChillHit(level, target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D));
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (this.level() instanceof ServerLevel level) {
            if (!handledEntityHit) {
                renderChillHit(level, result.getLocation());
            }
            this.discard();
        }
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putFloat("Damage", damage);
        output.putFloat("FreezeChance", freezeChance);
        output.putInt("FreezeDuration", freezeDurationTicks);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        damage = input.getFloatOr("Damage", damage);
        freezeChance = input.getFloatOr("FreezeChance", freezeChance);
        freezeDurationTicks = input.getIntOr("FreezeDuration", freezeDurationTicks);
    }

    private void dissolveInWater(ServerLevel level) {
        SkillVisualEffects.play(level, SkillVisualEffects.FROST_FIZZLE, position(), 1.0D);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS.breakSound().orElseThrow().value(), SoundSource.PLAYERS, 0.35F, 1.75F);
    }

    private static void renderChillHit(ServerLevel level, Vec3 pos) {
        SkillVisualEffects.play(level, SkillVisualEffects.FROST_HIT, pos, 1.0D);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.75F, 0.65F);
    }

    private double centeredRandom(double scale) {
        return (random.nextDouble() - 0.5D) * scale;
    }
}
