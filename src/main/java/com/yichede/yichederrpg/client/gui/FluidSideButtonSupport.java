package com.yichede.yichederrpg.client.gui;

import com.yichede.yichederrpg.machine.FluidSideMode;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

public final class FluidSideButtonSupport {
    private FluidSideButtonSupport(){}
    public static Component label(int id,int modeId,FluidSideMode fallback){
        var side=Direction.from3DDataValue(id);var mode=FluidSideMode.byId(modeId,fallback);
        return Component.translatable("direction.yichederrpg.short."+side.getName()).append(":")
                .append(Component.translatable("fluid_side_mode.yichederrpg.short."+mode.name().toLowerCase(java.util.Locale.ROOT)));
    }
    public static void update(Button button,int id,int modeId,int[] previous,FluidSideMode fallback){
        if(previous[id]==modeId)return;
        previous[id]=modeId;Component label=label(id,modeId,fallback);button.setMessage(label);
        String axis=switch(Direction.from3DDataValue(id)){case DOWN->"-Y";case UP->"+Y";case NORTH->"-Z";case SOUTH->"+Z";case WEST->"-X";case EAST->"+X";};
        button.setTooltip(Tooltip.create(Component.translatable("screen.yichederrpg.workshop.world_side",label,axis)));
    }
}
