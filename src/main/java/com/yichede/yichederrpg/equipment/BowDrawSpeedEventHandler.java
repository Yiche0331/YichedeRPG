package com.yichede.yichederrpg.equipment;

import net.minecraft.world.item.BowItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;

public class BowDrawSpeedEventHandler {

    @SubscribeEvent
    public void onArrowLoose(ArrowLooseEvent event) {
        if (!(event.getBow().getItem() instanceof BowItem)) {
            return;
        }
        event.setCharge(BowDrawSpeedHelper.applyToCharge(event.getEntity(), event.getCharge()));
    }
}
