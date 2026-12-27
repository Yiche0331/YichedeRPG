package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.blockentity.SpiritFluidPipeBlockEntity;
import com.yichede.yichederrpg.blockentity.SpiritOreWasherBlockEntity;
import com.yichede.yichederrpg.blockentity.SpiritStoneLiquefierBlockEntity;
import com.yichede.yichederrpg.machine.FluidSideMode;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.ChatFormatting;

import java.util.function.Consumer;

public class SpiritFluidWrenchItem extends Item {
    public SpiritFluidWrenchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockEntity blockEntity = context.getLevel().getBlockEntity(context.getClickedPos());
        Direction side = context.getClickedFace();
        if (!(blockEntity instanceof SpiritFluidPipeBlockEntity)
                && !(blockEntity instanceof SpiritOreWasherBlockEntity)
                && !(blockEntity instanceof SpiritStoneLiquefierBlockEntity)) return InteractionResult.PASS;
        if (context.getLevel().isClientSide()) return InteractionResult.SUCCESS;
        if (context.getPlayer() == null) return InteractionResult.PASS;

        boolean reverse = context.getPlayer().isShiftKeyDown();
        FluidSideMode mode;
        if (blockEntity instanceof SpiritFluidPipeBlockEntity pipe) {
            mode = pipe.cycleSideMode(side, reverse);
        } else if (blockEntity instanceof SpiritOreWasherBlockEntity washer) {
            washer.cycleSideMode(side, reverse);
            mode = washer.sideMode(side);
        } else {
            SpiritStoneLiquefierBlockEntity liquefier = (SpiritStoneLiquefierBlockEntity) blockEntity;
            liquefier.cycleSideMode(side, reverse);
            mode = liquefier.sideMode(side);
        }
        context.getPlayer().sendSystemMessage(Component.translatable(
                "message.yichederrpg.spirit_fluid_wrench.mode",
                Component.translatable("direction.yichederrpg." + side.getName()), mode.displayName()));
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.yichederrpg.spirit_fluid_wrench.usage")
                .withStyle(ChatFormatting.AQUA));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.spirit_fluid_wrench.reverse")
                .withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.spirit_fluid_wrench.direction")
                .withStyle(ChatFormatting.GRAY));
    }
}
