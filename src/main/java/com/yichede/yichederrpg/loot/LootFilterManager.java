package com.yichede.yichederrpg.loot;

import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.item.AlchemyFormulaItem;
import com.yichede.yichederrpg.item.AlchemyMaterialItem;
import com.yichede.yichederrpg.item.BlankSkillTalismanItem;
import com.yichede.yichederrpg.item.PillAshItem;
import com.yichede.yichederrpg.item.PotentialCubeItem;
import com.yichede.yichederrpg.item.RefineStoneItem;
import com.yichede.yichederrpg.item.RiftAccessoryBoxItem;
import com.yichede.yichederrpg.item.RiftAccessoryFragmentItem;
import com.yichede.yichederrpg.item.RiftHunterBowBoxItem;
import com.yichede.yichederrpg.item.RiftWeaponFragmentItem;
import com.yichede.yichederrpg.item.SkillBookItem;
import com.yichede.yichederrpg.item.SkillBookPackItem;
import com.yichede.yichederrpg.item.SkillEssenceItem;
import com.yichede.yichederrpg.item.SkillForgetScrollItem;
import com.yichede.yichederrpg.item.SkillPageItem;
import com.yichede.yichederrpg.item.SkillPagePackItem;
import com.yichede.yichederrpg.item.SkillTalismanItem;
import com.yichede.yichederrpg.item.SkillUpgradePotionItem;
import com.yichede.yichederrpg.item.SpaceStoneItem;
import com.yichede.yichederrpg.item.SpiritStoneItem;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class LootFilterManager {
    private static final String ENABLED_KEY = "yichederrpg:loot_filter_enabled";
    private static final String MIN_RARITY_KEY = "yichederrpg:loot_filter_min_rarity";
    private static final String KEEP_MATERIALS_KEY = "yichederrpg:loot_filter_keep_materials";
    private static final String KEEP_TICKETS_KEY = "yichederrpg:loot_filter_keep_tickets";
    private static final String KEEP_SKILL_ITEMS_KEY = "yichederrpg:loot_filter_keep_skill_items";
    private static final String KEEP_FORMULAS_KEY = "yichederrpg:loot_filter_keep_formulas";

    private LootFilterManager() {
    }

    public static LootFilterSettings load(Player player) {
        if (player == null) {
            return LootFilterSettings.DEFAULT;
        }
        CompoundTag tag = player.getPersistentData();
        return new LootFilterSettings(
                tag.getBooleanOr(ENABLED_KEY, false),
                tag.contains(MIN_RARITY_KEY)
                        ? LootFilterSettings.clampRarity(tag.getIntOr(MIN_RARITY_KEY, LootFilterSettings.DEFAULT_MIN_RARITY))
                        : LootFilterSettings.DEFAULT_MIN_RARITY,
                getBooleanOrDefault(tag, KEEP_MATERIALS_KEY, true),
                getBooleanOrDefault(tag, KEEP_TICKETS_KEY, true),
                getBooleanOrDefault(tag, KEEP_SKILL_ITEMS_KEY, true),
                getBooleanOrDefault(tag, KEEP_FORMULAS_KEY, true)
        ).normalize();
    }

    public static void save(ServerPlayer player, LootFilterSettings settings) {
        LootFilterSettings normalized = settings.normalize();
        CompoundTag tag = player.getPersistentData();
        tag.putBoolean(ENABLED_KEY, normalized.enabled());
        tag.putInt(MIN_RARITY_KEY, normalized.minRarity());
        tag.putBoolean(KEEP_MATERIALS_KEY, normalized.keepMaterials());
        tag.putBoolean(KEEP_TICKETS_KEY, normalized.keepTickets());
        tag.putBoolean(KEEP_SKILL_ITEMS_KEY, normalized.keepSkillItems());
        tag.putBoolean(KEEP_FORMULAS_KEY, normalized.keepFormulas());
    }

    public static void copy(Player original, Player target) {
        LootFilterSettings settings = load(original);
        CompoundTag tag = target.getPersistentData();
        tag.putBoolean(ENABLED_KEY, settings.enabled());
        tag.putInt(MIN_RARITY_KEY, settings.minRarity());
        tag.putBoolean(KEEP_MATERIALS_KEY, settings.keepMaterials());
        tag.putBoolean(KEEP_TICKETS_KEY, settings.keepTickets());
        tag.putBoolean(KEEP_SKILL_ITEMS_KEY, settings.keepSkillItems());
        tag.putBoolean(KEEP_FORMULAS_KEY, settings.keepFormulas());
    }

    public static boolean shouldKeepForPlayer(ServerPlayer player, ItemStack stack) {
        if (player == null || stack.isEmpty()) {
            return true;
        }
        LootFilterSettings settings = load(player);
        if (!settings.enabled() || !hasFilterItem(player)) {
            return true;
        }

        if (isRpgEquipment(stack)) {
            Rarity rarity = Rarity.fromIndex(RpgItemDataBridge.getOrDefault(stack, ModDataComponents.RARITY, Rarity.COMMON.ordinal()));
            return rarity.ordinal() >= settings.minRarity();
        }
        if (isTicket(stack)) {
            return settings.keepTickets();
        }
        if (isSkillItem(stack)) {
            return settings.keepSkillItems();
        }
        if (isFormula(stack)) {
            return settings.keepFormulas();
        }
        if (isMaterial(stack)) {
            return settings.keepMaterials();
        }
        return true;
    }

    public static boolean hasFilterItem(Player player) {
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (isLootFilter(stack)) {
                return true;
            }
        }
        for (ItemStack stack : java.util.List.of(player.getOffhandItem())) {
            if (isLootFilter(stack)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isLootFilter(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModItems.LOOT_FILTER.get());
    }

    private static boolean isRpgEquipment(ItemStack stack) {
        return RpgItemDataBridge.getOrDefault(stack, ModDataComponents.IS_RPG_EQUIPMENT, false);
    }

    private static boolean isTicket(ItemStack stack) {
        return stack.is(ModItems.ENHANCEMENT_TICKET.get())
                || stack.is(ModItems.SUPPLY_TICKET.get())
                || stack.is(ModItems.MAI_LOTTERY.get())
                || stack.is(ModItems.REFINE_TRANSFER_SCROLL.get());
    }

    private static boolean isSkillItem(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof SkillBookItem
                || item instanceof SkillBookPackItem
                || item instanceof SkillUpgradePotionItem
                || item instanceof SkillEssenceItem
                || item instanceof BlankSkillTalismanItem
                || item instanceof SkillTalismanItem
                || item instanceof SkillPageItem
                || item instanceof SkillPagePackItem
                || item instanceof SkillForgetScrollItem;
    }

    private static boolean isFormula(ItemStack stack) {
        return stack.getItem() instanceof AlchemyFormulaItem;
    }

    private static boolean isMaterial(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof RefineStoneItem
                || item instanceof AlchemyMaterialItem
                || item instanceof PillAshItem
                || item instanceof PotentialCubeItem
                || item instanceof RiftWeaponFragmentItem
                || item instanceof RiftAccessoryFragmentItem
                || item instanceof RiftHunterBowBoxItem
                || item instanceof RiftAccessoryBoxItem
                || item instanceof SpaceStoneItem
                || item instanceof SpiritStoneItem;
    }

    private static boolean getBooleanOrDefault(CompoundTag tag, String key, boolean fallback) {
        return tag.getBooleanOr(key, fallback);
    }
}
