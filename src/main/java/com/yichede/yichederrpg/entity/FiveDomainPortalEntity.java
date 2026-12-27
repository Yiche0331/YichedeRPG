package com.yichede.yichederrpg.entity;

import com.yichede.yichederrpg.dimension.ModDimensions;
import com.yichede.yichederrpg.fivedomain.FiveDomainBossManager;
import com.yichede.yichederrpg.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

public class FiveDomainPortalEntity extends Entity implements GeoEntity {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.yichederrpg.five_domain_portal.idle");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private BlockPos ritualCenter = BlockPos.ZERO;
    private String instanceId = "";

    public FiveDomainPortalEntity(EntityType<? extends FiveDomainPortalEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    public FiveDomainPortalEntity(Level level, Vec3 position, BlockPos ritualCenter) {
        this(ModEntities.FIVE_DOMAIN_PORTAL.get(), level);
        setPos(position.x, position.y, position.z);
        setRitualCenter(ritualCenter);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        if (level().isClientSide()) {
            if (tickCount % 2 == 0) {
                level().addParticle(ParticleTypes.REVERSE_PORTAL,
                        getX() + (random.nextDouble() - 0.5D) * 1.4D,
                        getY() + 0.4D + random.nextDouble() * 2.1D,
                        getZ() + (random.nextDouble() - 0.5D) * 1.4D,
                        0.0D, 0.02D, 0.0D);
            }
            return;
        }
        if (tickCount % 20 == 0 && level() instanceof ServerLevel serverLevel) {
            boolean valid = serverLevel.dimension().equals(ModDimensions.NEST_SPACE_LEVEL)
                    ? hasInstanceId() && FiveDomainBossManager.hasCompletedInstance(instanceId)
                    : hasInstanceId()
                            ? FiveDomainBossManager.hasActiveInstance(instanceId)
                            || FiveDomainBossManager.isRitualComplete(serverLevel, ritualCenter)
                            : FiveDomainBossManager.isRitualComplete(serverLevel, ritualCenter);
            if (!valid) {
                discard();
            }
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
            if (level().dimension().equals(ModDimensions.NEST_SPACE_LEVEL)) {
                FiveDomainBossManager.returnToEntrance(serverPlayer);
            } else {
                FiveDomainBossManager.enterFromPortal(serverPlayer, this);
            }
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160.0D * 160.0D;
    }

    public BlockPos getRitualCenter() {
        return ritualCenter;
    }

    public void setRitualCenter(BlockPos ritualCenter) {
        this.ritualCenter = ritualCenter == null ? BlockPos.ZERO : ritualCenter.immutable();
    }

    public boolean hasRitualCenter(BlockPos center) {
        return ritualCenter.equals(center);
    }

    public String getInstanceId() {
        return instanceId;
    }

    public void setInstanceId(String instanceId) {
        this.instanceId = instanceId == null ? "" : instanceId;
    }

    public boolean hasInstanceId() {
        return !instanceId.isBlank();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putLong("RitualCenter", ritualCenter.asLong());
        output.putString("InstanceId", instanceId);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        setRitualCenter(BlockPos.of(input.getLongOr("RitualCenter", BlockPos.ZERO.asLong())));
        setInstanceId(input.getStringOr("InstanceId", ""));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", 0, state -> state.setAndContinue(IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
