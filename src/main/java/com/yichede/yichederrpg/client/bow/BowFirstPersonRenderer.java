package com.yichede.yichederrpg.client.bow;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.AccessoryEffectHelper;
import com.yichede.yichederrpg.accessory.EquippedWeaponHelper;
import com.yichede.yichederrpg.attribute.AttributeTypes;
import com.yichede.yichederrpg.attribute.client.AttributeClientData;
import com.yichede.yichederrpg.client.RpgClientBridge;
import com.yichede.yichederrpg.client.VirtualBowChargeClient;
import com.yichede.yichederrpg.equipment.BowDrawSpeedHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;

@EventBusSubscriber(modid=YiCheDeRPG.MOD_ID,value=Dist.CLIENT)
public final class BowFirstPersonRenderer {
    private BowFirstPersonRenderer() { }
    @SubscribeEvent(priority=EventPriority.LOW) public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc=Minecraft.getInstance();
        if(mc.player==null||RpgClientBridge.hideGui())return;
        ItemStack virtual=EquippedWeaponHelper.getEquippedWeapon(mc.player);
        boolean virtualDraw=VirtualBowChargeClient.isCharging()&&BowViewmodel.supports(virtual);
        if(VirtualBowChargeClient.isCharging()&&!virtualDraw)return;
        if(virtualDraw&&event.getHand()!=InteractionHand.MAIN_HAND){event.setCanceled(true);return;}
        ItemStack bow=virtualDraw?virtual:event.getItemStack();
        if(!BowViewmodel.supports(bow))return;
        boolean drawing=virtualDraw||(mc.player.isUsingItem()&&mc.player.getUsedItemHand()==event.getHand()
                &&ItemStack.isSameItemSameComponents(mc.player.getUseItem(),bow));
        float ticks=virtualDraw?VirtualBowChargeClient.getUsedTicks(mc.player):drawing?bow.getUseDuration(mc.player)-mc.player.getUseItemRemainingTicks():0;
        double bonus=BowDrawSpeedHelper.clampTotalPercent(AttributeClientData.get(AttributeTypes.BOW_DRAW_SPEED)+AccessoryEffectHelper.getBowDrawSpeedBonusPercent(mc.player));
        float progress=drawing?BowDrawPose.clamp((ticks+event.getPartialTick())*(float)(1+bonus/100)/(float)BowDrawSpeedHelper.BASE_FULL_DRAW_TICKS):0;
        HumanoidArm arm=event.getHand()==InteractionHand.MAIN_HAND?mc.player.getMainArm():mc.player.getMainArm().getOpposite();
        event.setCanceled(true);
        var poses=event.getPoseStack();poses.pushPose();
        // One stable view-space transform. No vanilla flat-bow yaw, lateral pull, or Z stretching.
        BowDrawPose.applyView(poses,arm==HumanoidArm.RIGHT);
        BowViewmodel.render(mc,bow,poses,event,progress,drawing);
        poses.popPose();
    }
}
