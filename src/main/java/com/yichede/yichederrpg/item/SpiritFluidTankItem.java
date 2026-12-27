package com.yichede.yichederrpg.item;

import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.function.Consumer;

@SuppressWarnings({"null", "MissingNullability"})
public class SpiritFluidTankItem extends Item {
    public static final int CAPACITY = 8_000;

    public SpiritFluidTankItem(Properties properties) {
        super(properties.component(ModDataComponents.SPIRIT_FLUID_CONTENT.get(), SimpleFluidContent.EMPTY));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        ResourceHandler<FluidResource> blockHandler = level.getCapability(
                Capabilities.Fluid.BLOCK, context.getClickedPos(), null);
        if (blockHandler == null) {
            blockHandler = level.getCapability(
                    Capabilities.Fluid.BLOCK, context.getClickedPos(), context.getClickedFace());
        }
        if (blockHandler == null) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (context.getPlayer() == null) return InteractionResult.PASS;

        ItemAccess access = ItemAccess.forPlayerInteraction(context.getPlayer(), context.getHand());
        ResourceHandler<FluidResource> itemHandler = access.getCapability(Capabilities.Fluid.ITEM);
        if (itemHandler == null) return InteractionResult.PASS;

        boolean tankHasFluid = itemHandler.getAmountAsInt(0) > 0;
        ResourceHandler<FluidResource> source = tankHasFluid ? itemHandler : blockHandler;
        ResourceHandler<FluidResource> target = tankHasFluid ? blockHandler : itemHandler;
        int moved;
        try (Transaction transaction = Transaction.openRoot()) {
            moved = ResourceHandlerUtil.move(source, target, resource -> true, CAPACITY, transaction);
            if (moved > 0) transaction.commit();
        }

        if (moved > 0) {
            context.getPlayer().sendSystemMessage(
                    Component.translatable("message.yichederrpg.spirit_fluid_tank.transferred", moved));
        } else {
            context.getPlayer().sendSystemMessage(
                    Component.translatable("message.yichederrpg.spirit_fluid_tank.no_transfer"));
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        SimpleFluidContent content = RpgItemDataBridge.getOrDefault(
                stack, ModDataComponents.SPIRIT_FLUID_CONTENT, SimpleFluidContent.EMPTY);
        Component fluidName = content.isEmpty()
                ? Component.translatable("tooltip.yichederrpg.spirit_fluid_tank.empty")
                : content.getFluid().getDescription();
        tooltip.accept(Component.translatable("tooltip.yichederrpg.spirit_fluid_tank.content",
                fluidName, content.getAmount(), CAPACITY).withStyle(ChatFormatting.AQUA));
        tooltip.accept(Component.translatable("tooltip.yichederrpg.spirit_fluid_tank.usage")
                .withStyle(ChatFormatting.GRAY));
    }
}
