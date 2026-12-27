package com.yichede.yichederrpg.menu;

import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.function.Supplier;

public record SupplyTicketExchange(
        String id,
        Supplier<? extends Item> item,
        int cost,
        int count,
        int requiredLevel
) {
    public static final List<SupplyTicketExchange> ALL = List.of(
            new SupplyTicketExchange("random_skill_page_pack", ModItems.RANDOM_SKILL_PAGE_PACK, 12, 1, 20),
            new SupplyTicketExchange("skill_upgrade_potion", ModItems.SKILL_UPGRADE_POTION, 15, 1, 50),
            new SupplyTicketExchange("skill_tree_reset_scroll", ModItems.SKILL_TREE_RESET_SCROLL, 40, 1, 30),
            new SupplyTicketExchange("sp_skill_page_pack", ModItems.SP_SKILL_PAGE_PACK, 16, 1, 30),
            new SupplyTicketExchange("mp_skill_page_pack", ModItems.MP_SKILL_PAGE_PACK, 16, 1, 30),
            new SupplyTicketExchange("class_skill_page_pack", ModItems.CLASS_SKILL_PAGE_PACK, 28, 1, 60),
            new SupplyTicketExchange("rejuvenation_pill_formula", ModItems.REJUVENATION_PILL_FORMULA, 4, 1, 0),
            new SupplyTicketExchange("mana_return_pill_formula", ModItems.MANA_RETURN_PILL_FORMULA, 4, 1, 0),
            new SupplyTicketExchange("vigor_return_pill_formula", ModItems.VIGOR_RETURN_PILL_FORMULA, 4, 1, 0),
            new SupplyTicketExchange("cleansing_pill_formula", ModItems.CLEANSING_PILL_FORMULA, 5, 1, 10),
            new SupplyTicketExchange("totem_of_undying", () -> Items.TOTEM_OF_UNDYING, 30, 1, 35),
            new SupplyTicketExchange("bread", () -> Items.BREAD, 1, 16, 0),
            new SupplyTicketExchange("arrow", () -> Items.ARROW, 1, 64, 0),
            new SupplyTicketExchange("spectral_arrow", () -> Items.SPECTRAL_ARROW, 2, 64, 20),
            new SupplyTicketExchange("pesticide", ModItems.PESTICIDE, 5, 4, 20),
            new SupplyTicketExchange("copper_arrow", ModItems.COPPER_ARROW, 2, 64, 0),
            new SupplyTicketExchange("iron_arrow", ModItems.IRON_ARROW, 3, 64, 20),
            new SupplyTicketExchange("gold_arrow", ModItems.GOLD_ARROW, 4, 64, 30),
            new SupplyTicketExchange("diamond_arrow", ModItems.DIAMOND_ARROW, 6, 64, 50),
            new SupplyTicketExchange("netherite_arrow", ModItems.NETHERITE_ARROW, 10, 64, 45),
            new SupplyTicketExchange("refine_transfer_scroll", ModItems.REFINE_TRANSFER_SCROLL, 100, 1, 0)
    );

    public static SupplyTicketExchange byIndex(int index) {
        if (index < 0 || index >= ALL.size()) {
            return null;
        }
        return ALL.get(index);
    }

    public Component displayName() {
        return Component.translatable("exchange.yichederrpg.supply_ticket." + id);
    }

    public ItemStack createReward() {
        return new ItemStack(item.get(), count);
    }
}
