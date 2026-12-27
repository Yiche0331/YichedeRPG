package com.yichede.yichederrpg.accessory;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.item.RPGAccessoryItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.List;
import java.util.Locale;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID)
public final class AccessoryTooltipEventHandler {

    private AccessoryTooltipEventHandler() {
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) {
            return;
        }
        if (stack.getItem() instanceof RPGAccessoryItem) {
            return;
        }

        AccessoryEffectHelper.ParsedBonuses bonuses = AccessoryEffectHelper.analyzeItemStack(stack);
        if (!bonuses.hasAnyBonus()) {
            return;
        }

        List<Component> tooltip = event.getToolTip();
        tooltip.add(Component.translatable("tooltip.yichederrpg.accessory_bonus").withStyle(ChatFormatting.AQUA));
        appendPercent(tooltip, Component.translatable("attribute.yichederrpg.ranged_damage"), bonuses.rangedDamagePercent);
        appendFlat(tooltip, Component.translatable("attribute.yichederrpg.ranged_damage"), bonuses.rangedDamageFlat);
        appendPercent(tooltip, Component.translatable("attribute.yichederrpg.bow_draw_speed"), bonuses.bowDrawSpeedPercent);
        appendPercent(tooltip, Component.translatable("attribute.yichederrpg.melee_damage"), bonuses.meleeDamagePercent);
        appendPercent(tooltip, Component.translatable("attribute.yichederrpg.magic_damage"), bonuses.magicDamagePercent);
        appendPercent(tooltip, Component.translatable("attribute.yichederrpg.crit_rate"), bonuses.critRatePercent);
        appendPercent(tooltip, Component.translatable("attribute.yichederrpg.max_health"), bonuses.maxHealthPercent);
        appendFlat(tooltip, Component.translatable("attribute.yichederrpg.max_health"), bonuses.maxHealthFlat);
    }

    private static void appendPercent(List<Component> tooltip, Component label, double value) {
        if (value == 0.0) {
            return;
        }
        tooltip.add(Component.translatable("tooltip.yichederrpg.accessory_percent", label, formatOneDecimal(value))
                .withStyle(ChatFormatting.GRAY));
    }

    private static void appendFlat(List<Component> tooltip, Component label, double value) {
        if (value == 0.0) {
            return;
        }
        tooltip.add(Component.translatable("tooltip.yichederrpg.accessory_flat", label, formatOneDecimal(value))
                .withStyle(ChatFormatting.GRAY));
    }

    private static String formatOneDecimal(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
