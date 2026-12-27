package com.yichede.yichederrpg.item;

import java.util.List;

import com.yichede.yichederrpg.api.refine.RefineStoneType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;


public class RefineStoneItem extends Item {
    
    private final RefineStoneType type;
    
    public RefineStoneItem(RefineStoneType type, Properties properties) {
        super(properties);
        this.type = type;
    }
    
    public RefineStoneType getType() {
        return type;
    }
    
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltipConsumer, TooltipFlag tooltipFlag) {
        List<Component> tooltip = com.yichede.yichederrpg.util.TooltipListAdapter.wrap(tooltipConsumer);
        tooltip.add(Component.translatable("tooltip.yichederrpg.refine_stone.use").withStyle(style -> style.withColor(0xFFFF00)));
        tooltip.add(Component.translatable("tooltip.yichederrpg.refine_stone.level_range", type.getMinLevel(), type.getMaxLevel())
                .withStyle(style -> style.withColor(0xAAAAAA)));
        tooltip.add(Component.translatable("tooltip.yichederrpg.refine_stone.success_bonus", (int)(type.getSuccessBonus() * 100))
                .withStyle(style -> style.withColor(0x00FF00)));
    }
}
