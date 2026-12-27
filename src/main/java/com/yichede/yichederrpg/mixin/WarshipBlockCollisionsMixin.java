package com.yichede.yichederrpg.mixin;

import com.yichede.yichederrpg.warship.SpiritWarshipEntity;
import com.yichede.yichederrpg.warship.WarshipCollisionCursor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Cursor3D;
import net.minecraft.world.level.BlockCollisions;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.function.BiFunction;

@Mixin(BlockCollisions.class)
public abstract class WarshipBlockCollisionsMixin {
    @Shadow @Final @Mutable private Cursor3D cursor;
    @Inject(method="<init>(Lnet/minecraft/world/level/CollisionGetter;Lnet/minecraft/world/phys/shapes/CollisionContext;Lnet/minecraft/world/phys/AABB;ZLjava/util/function/BiFunction;)V",at=@At("RETURN"))
    private void yichederrpg$skipEmptyShipSections(CollisionGetter world, CollisionContext context, AABB box,
            boolean suffocating, BiFunction<BlockPos.MutableBlockPos,VoxelShape,?> result, CallbackInfo ci) {
        // Custom contexts may give air a collision shape: retain their original iterator.
        if(context.getClass()==EntityCollisionContext.class
                && ((EntityCollisionContext)context).getEntity() instanceof SpiritWarshipEntity)
            cursor=WarshipCollisionCursor.create(world,box);
    }
}
