package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;

public record EnhancementTicketExchange(
        String id,
        Supplier<? extends Item> item,
        int cost,
        int count,
        int requiredLevel
) {
    public static final List<EnhancementTicketExchange> ALL = List.of(
            new EnhancementTicketExchange("refine_normal", ModItems.REFINE_STONE_NORMAL, 1, 9, 0),
            new EnhancementTicketExchange("refine_advanced", ModItems.REFINE_STONE_ADVANCED, 1, 3, 0),
            new EnhancementTicketExchange("refine_premium", ModItems.REFINE_STONE_PREMIUM, 1, 1, 0),
            new EnhancementTicketExchange("refine_legendary", ModItems.REFINE_STONE_LEGENDARY, 3, 1, 60),
            new EnhancementTicketExchange("repair_stone", ModItems.REPAIR_STONE, 1, 6, 0),
            new EnhancementTicketExchange("potential_basic", ModItems.POTENTIAL_CUBE_BASIC, 3, 1, 0),
            new EnhancementTicketExchange("potential_advanced", ModItems.POTENTIAL_CUBE_ADVANCED, 8, 1, 40),
            new EnhancementTicketExchange("potential_radiant", ModItems.POTENTIAL_CUBE_RADIANT, 15, 1, 70),
            new EnhancementTicketExchange("protection_scroll", ModItems.PROTECTION_SCROLL, 10, 1, 50),
            new EnhancementTicketExchange("blessing_scroll", ModItems.BLESSING_SCROLL, 12, 1, 50)
    );

    public static EnhancementTicketExchange byIndex(int index) {
        if (index < 0 || index >= ALL.size()) {
            return null;
        }
        return ALL.get(index);
    }

    public Component displayName() {
        return Component.translatable("exchange.yichederrpg.enhancement_ticket." + id);
    }

    public ItemStack createReward() {
        return new ItemStack(item.get(), count);
    }
}
