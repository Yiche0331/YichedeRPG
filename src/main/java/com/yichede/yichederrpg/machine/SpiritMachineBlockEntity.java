package com.yichede.yichederrpg.machine;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;

/** A tiny visual-only state channel; never sends or reloads machine inventories. */
public abstract class SpiritMachineBlockEntity extends BaseContainerBlockEntity implements GeoBlockEntity {
    private final AnimatableInstanceCache animationCache=GeckoLibUtil.createInstanceCache(this);
    private boolean visualWorking;
    private boolean workedThisTick;
    protected SpiritMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state){super(type,pos,state);}
    public abstract String machineModelId();
    protected final void beginVisualTick(){workedThisTick=false;}
    protected final void recordWork(){workedThisTick=true;}
    protected final void finishVisualTick(){
        if(visualWorking!=workedThisTick){
            visualWorking=workedThisTick;
            if(level!=null&&!level.isClientSide())level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);
        }
    }
    public final boolean isVisuallyWorking(){return visualWorking;}
    @Override public final Packet<ClientGamePacketListener> getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
    @Override public final CompoundTag getUpdateTag(HolderGetter.Provider registries){
        CompoundTag tag=new CompoundTag();tag.putBoolean("SpiritWorking",visualWorking);return tag;
    }
    @Override public final void handleUpdateTag(ValueInput input){visualWorking=input.getBooleanOr("SpiritWorking",false);}
    @Override public final void onDataPacket(Connection connection,ValueInput input){handleUpdateTag(input);}
    @Override public final void registerControllers(AnimatableManager.ControllerRegistrar controllers){
        RawAnimation idle=RawAnimation.begin().thenLoop("animation.yichederrpg."+machineModelId()+".idle");
        RawAnimation working=RawAnimation.begin().thenLoop("animation.yichederrpg."+machineModelId()+".working");
        controllers.add(new AnimationController<>("main",4,state->state.setAndContinue(visualWorking?working:idle)));
    }
    @Override public final AnimatableInstanceCache getAnimatableInstanceCache(){return animationCache;}
}
