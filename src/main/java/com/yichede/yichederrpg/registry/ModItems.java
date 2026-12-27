package com.yichede.yichederrpg.registry;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.AccessoryDefinition;
import com.yichede.yichederrpg.alchemy.AlchemyPillType;
import com.yichede.yichederrpg.equipment.EquipmentProgression;
import com.yichede.yichederrpg.equipment.FirstJobArmorSeries;
import com.yichede.yichederrpg.equipment.potential.PotentialCubeType;
import com.yichede.yichederrpg.entity.NestEliteEntity;
import com.yichede.yichederrpg.api.refine.RefineStoneType;
import com.yichede.yichederrpg.item.*;
import com.yichede.yichederrpg.job.PlayerClass;
import com.yichede.yichederrpg.spiritvein.SpiritVeinTier;
import com.yichede.yichederrpg.storage.ChestUpgradeItem;
import com.yichede.yichederrpg.storage.CompressionTemplateItem;
import com.yichede.yichederrpg.storage.StorageChestTier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@SuppressWarnings({"null", "MissingNullability"})
public class ModItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(YiCheDeRPG.MOD_ID);

    public static final DeferredItem<TeleportBookItem> TELEPORT_BOOK = ITEMS.registerItem("teleport_book",
            props -> new TeleportBookItem(props.stacksTo(1)));

    public static final DeferredItem<AdventureHandbookItem> ADVENTURE_HANDBOOK = ITEMS.registerItem("adventure_handbook",
            props -> new AdventureHandbookItem(props.stacksTo(1)));

    public static final DeferredItem<AnimalTransportPassItem> ANIMAL_TRANSPORT_PASS = ITEMS.registerItem("animal_transport_pass",
            props -> new AnimalTransportPassItem(props.stacksTo(64)));

    public static final DeferredItem<AnimalFeedItem> ANIMAL_FEED = ITEMS.registerItem("animal_feed",
            props -> new AnimalFeedItem(props.stacksTo(64)));

    public static final DeferredItem<RefineStoneItem> REFINE_STONE_NORMAL = ITEMS.registerItem("refine_stone_normal",
            props -> new RefineStoneItem(RefineStoneType.NORMAL, props.stacksTo(64)));

    public static final DeferredItem<RefineStoneItem> REFINE_STONE_ADVANCED = ITEMS.registerItem("refine_stone_advanced",
            props -> new RefineStoneItem(RefineStoneType.ADVANCED, props.stacksTo(64)));

    public static final DeferredItem<RefineStoneItem> REFINE_STONE_PREMIUM = ITEMS.registerItem("refine_stone_premium",
            props -> new RefineStoneItem(RefineStoneType.PREMIUM, props.stacksTo(64)));

    public static final DeferredItem<RefineStoneItem> REFINE_STONE_LEGENDARY = ITEMS.registerItem("refine_stone_legendary",
            props -> new RefineStoneItem(RefineStoneType.LEGENDARY, props.stacksTo(64)));

    public static final DeferredItem<BlessingScrollItem> BLESSING_SCROLL = ITEMS.registerItem("blessing_scroll",
            props -> new BlessingScrollItem(props.stacksTo(64)));

    public static final DeferredItem<ProtectionScrollItem> PROTECTION_SCROLL = ITEMS.registerItem("protection_scroll",
            props -> new ProtectionScrollItem(props.stacksTo(64)));

    public static final DeferredItem<RefineTransferScrollItem> REFINE_TRANSFER_SCROLL = ITEMS.registerItem("refine_transfer_scroll",
            props -> new RefineTransferScrollItem(props.stacksTo(64)));

    public static final DeferredItem<SkillBookItem> SKILL_BOOK = ITEMS.registerItem("skill_book",
            props -> new SkillBookItem(props.stacksTo(1)));

    public static final DeferredItem<SkillBookPackItem> RANDOM_SKILL_BOOK = ITEMS.registerItem("random_skill_book",
            props -> new SkillBookPackItem(SkillBookPackType.RANDOM, props.stacksTo(16)));

    public static final DeferredItem<SkillBookPackItem> SP_SKILL_BOOK = ITEMS.registerItem("sp_skill_book",
            props -> new SkillBookPackItem(SkillBookPackType.SP, props.stacksTo(16)));

    public static final DeferredItem<SkillBookPackItem> MP_SKILL_BOOK = ITEMS.registerItem("mp_skill_book",
            props -> new SkillBookPackItem(SkillBookPackType.MP, props.stacksTo(16)));

    public static final DeferredItem<SkillBookPackItem> SELECT_SKILL_BOOK = ITEMS.registerItem("select_skill_book",
            props -> new SkillBookPackItem(SkillBookPackType.SELECT, props.stacksTo(16)));

    public static final DeferredItem<SkillUpgradePotionItem> SKILL_UPGRADE_POTION = ITEMS.registerItem("skill_upgrade_potion",
            props -> new SkillUpgradePotionItem(props.stacksTo(16)));

    public static final DeferredItem<SkillEssenceItem> SKILL_ESSENCE = ITEMS.registerItem("skill_essence",
            props -> new SkillEssenceItem(props.stacksTo(64)));

    public static final DeferredItem<BlankSkillTalismanItem> BLANK_SKILL_TALISMAN_LOW = ITEMS.registerItem("blank_skill_talisman_low",
            props -> new BlankSkillTalismanItem(SkillTalismanTier.LOW, props.stacksTo(16)));

    public static final DeferredItem<BlankSkillTalismanItem> BLANK_SKILL_TALISMAN_MID = ITEMS.registerItem("blank_skill_talisman_mid",
            props -> new BlankSkillTalismanItem(SkillTalismanTier.MID, props.stacksTo(16)));

    public static final DeferredItem<BlankSkillTalismanItem> BLANK_SKILL_TALISMAN_HIGH = ITEMS.registerItem("blank_skill_talisman_high",
            props -> new BlankSkillTalismanItem(SkillTalismanTier.HIGH, props.stacksTo(16)));

    public static final DeferredItem<SkillTalismanItem> SKILL_TALISMAN_LOW = ITEMS.registerItem("skill_talisman_low",
            props -> new SkillTalismanItem(SkillTalismanTier.LOW, props.stacksTo(1)));

    public static final DeferredItem<SkillTalismanItem> SKILL_TALISMAN_MID = ITEMS.registerItem("skill_talisman_mid",
            props -> new SkillTalismanItem(SkillTalismanTier.MID, props.stacksTo(1)));

    public static final DeferredItem<SkillTalismanItem> SKILL_TALISMAN_HIGH = ITEMS.registerItem("skill_talisman_high",
            props -> new SkillTalismanItem(SkillTalismanTier.HIGH, props.stacksTo(1)));

    public static final DeferredItem<SkillPageItem> WARRIOR_SKILL_PAGE = ITEMS.registerItem("warrior_skill_page",
            props -> new SkillPageItem(SkillPageType.WARRIOR, props.stacksTo(64)));

    public static final DeferredItem<SkillPageItem> ASSASSIN_SKILL_PAGE = ITEMS.registerItem("assassin_skill_page",
            props -> new SkillPageItem(SkillPageType.ASSASSIN, props.stacksTo(64)));

    public static final DeferredItem<SkillPageItem> HUNTER_SKILL_PAGE = ITEMS.registerItem("hunter_skill_page",
            props -> new SkillPageItem(SkillPageType.HUNTER, props.stacksTo(64)));

    public static final DeferredItem<SkillPageItem> MAGE_SKILL_PAGE = ITEMS.registerItem("mage_skill_page",
            props -> new SkillPageItem(SkillPageType.MAGE, props.stacksTo(64)));

    public static final DeferredItem<SkillPageItem> COMMON_SKILL_PAGE = ITEMS.registerItem("common_skill_page",
            props -> new SkillPageItem(SkillPageType.COMMON, props.stacksTo(64)));

    public static final DeferredItem<SkillPagePackItem> RANDOM_SKILL_PAGE_PACK = ITEMS.registerItem("random_skill_page_pack",
            props -> new SkillPagePackItem(SkillPagePackType.RANDOM, props.stacksTo(16)));

    public static final DeferredItem<SkillPagePackItem> SP_SKILL_PAGE_PACK = ITEMS.registerItem("sp_skill_page_pack",
            props -> new SkillPagePackItem(SkillPagePackType.SP, props.stacksTo(16)));

    public static final DeferredItem<SkillPagePackItem> MP_SKILL_PAGE_PACK = ITEMS.registerItem("mp_skill_page_pack",
            props -> new SkillPagePackItem(SkillPagePackType.MP, props.stacksTo(16)));

    public static final DeferredItem<SkillPagePackItem> CLASS_SKILL_PAGE_PACK = ITEMS.registerItem("class_skill_page_pack",
            props -> new SkillPagePackItem(SkillPagePackType.CLASS, props.stacksTo(16)));

    public static final DeferredItem<Item> PLAINS_CORE = ITEMS.registerItem("plains_core",
            props -> new Item(props.stacksTo(64).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<Item> SNOW_CORE = ITEMS.registerItem("snow_core",
            props -> new Item(props.stacksTo(64).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<Item> DESERT_CORE = ITEMS.registerItem("desert_core",
            props -> new Item(props.stacksTo(64).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<Item> NETHER_CORE = ITEMS.registerItem("nether_core",
            props -> new Item(props.stacksTo(64).rarity(Rarity.RARE).fireResistant()));

    public static final DeferredItem<Item> END_CORE = ITEMS.registerItem("end_core",
            props -> new Item(props.stacksTo(64).rarity(Rarity.RARE)));

    public static final DeferredItem<ResourcePotionItem> MINOR_HEALTH_POTION = ITEMS.registerItem("minor_health_potion",
            props -> new ResourcePotionItem(ResourcePotionItem.ResourceType.HEALTH, 0.25, 20.0, props.stacksTo(16)));

    public static final DeferredItem<ResourcePotionItem> MINOR_MANA_POTION = ITEMS.registerItem("minor_mana_potion",
            props -> new ResourcePotionItem(ResourcePotionItem.ResourceType.MANA, 0.35, 20.0, props.stacksTo(16)));

    public static final DeferredItem<ResourcePotionItem> MINOR_STAMINA_POTION = ITEMS.registerItem("minor_stamina_potion",
            props -> new ResourcePotionItem(ResourcePotionItem.ResourceType.STAMINA, 0.35, 20.0, props.stacksTo(16)));

    public static final DeferredItem<BlockItem> BLOODBUD_HERB = ITEMS.registerSimpleBlockItem("bloodbud_herb",
            ModBlocks.BLOODBUD_HERB, props -> props.stacksTo(64));

    public static final DeferredItem<BlockItem> MANADEW_FLOWER = ITEMS.registerSimpleBlockItem("manadew_flower",
            ModBlocks.MANADEW_FLOWER, props -> props.stacksTo(64));

    public static final DeferredItem<BlockItem> WINDBREATH_HERB = ITEMS.registerSimpleBlockItem("windbreath_herb",
            ModBlocks.WINDBREATH_HERB, props -> props.stacksTo(64));

    public static final DeferredItem<SpaceStoneItem> SPACE_STONE = ITEMS.registerItem("space_stone",
            props -> new SpaceStoneItem(props.stacksTo(64)));

    public static final DeferredItem<NamedItem> PSYNERGY_TELEPORT_CORE = ITEMS.registerItem("psynergy_teleport_core",
            props -> new NamedItem("\u50b3\u9001\u6838\u5fc3", props.stacksTo(64).rarity(Rarity.RARE)));

    public static final DeferredItem<NamedItem> SPIRIT_TIDE_SHARD = ITEMS.registerItem("spirit_tide_shard",
            props -> new NamedItem("靈潮碎晶", props.stacksTo(64).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<NamedItem> BARRIER_DEW = ITEMS.registerItem("barrier_dew",
            props -> new NamedItem("結界凝露", props.stacksTo(64).rarity(Rarity.RARE)));

    public static final DeferredItem<NamedItem> RIFT_CORE_FRAGMENT = ITEMS.registerItem("rift_core_fragment",
            props -> new NamedItem("破界殘核", props.stacksTo(64).rarity(Rarity.EPIC).fireResistant()));

    public static final DeferredItem<IslandGuardMedalItem> ISLAND_GUARD_MEDAL = ITEMS.registerItem("island_guard_medal",
            props -> new IslandGuardMedalItem(props.stacksTo(64).rarity(Rarity.RARE)));

    public static final DeferredItem<NamedItem> WORLD_BOSS_MARK = ITEMS.registerItem("world_boss_mark",
            props -> new NamedItem("\u754c\u738b\u5370\u8a18", props.stacksTo(64).rarity(Rarity.EPIC).fireResistant()));

    public static final DeferredItem<NamedItem> WORLD_BOSS_WEAPON_BILLET = ITEMS.registerItem("world_boss_weapon_billet",
            props -> new NamedItem("\u754c\u738b\u5175\u80da", props.stacksTo(16).rarity(Rarity.EPIC).fireResistant()));

    public static final DeferredItem<NamedItem> WORLD_BOSS_ARMOR_SOUL = ITEMS.registerItem("world_boss_armor_soul",
            props -> new NamedItem("\u754c\u738b\u8863\u9b42", props.stacksTo(16).rarity(Rarity.EPIC).fireResistant()));

    public static final DeferredItem<HubBarrierUpgradeCoreItem> HUB_BARRIER_UPGRADE_CORE = ITEMS.registerItem("hub_barrier_upgrade_core",
            props -> new HubBarrierUpgradeCoreItem(props.stacksTo(16).rarity(Rarity.EPIC).fireResistant()));

    public static final DeferredItem<HubBarrierRepairCharmItem> HUB_BARRIER_REPAIR_CHARM = ITEMS.registerItem("hub_barrier_repair_charm",
            props -> new HubBarrierRepairCharmItem(props.stacksTo(16).rarity(Rarity.RARE)));

    public static final DeferredItem<NamedBlockItem> PSYNERGY_TURRET = ITEMS.registerItem("psynergy_turret",
            props -> new NamedBlockItem(ModBlocks.PSYNERGY_TURRET.get(), "靈能弩塔", props.stacksTo(64).rarity(Rarity.RARE)));

    public static final DeferredItem<HubBarrierAnchorItem> HUB_BARRIER_ANCHOR = ITEMS.registerItem("hub_barrier_anchor",
            props -> new HubBarrierAnchorItem(ModBlocks.HUB_BARRIER_ANCHOR.get(), "結界錨樁", props.stacksTo(64).rarity(Rarity.RARE)));

    public static final DeferredItem<NamedBlockItem> PSYNERGY_TELEPORT_ARRAY = ITEMS.registerItem("psynergy_teleport_array",
            props -> new NamedBlockItem(ModBlocks.PSYNERGY_TELEPORT_ARRAY.get(), "\u9748\u80fd\u50b3\u9001\u9663", props.stacksTo(16).rarity(Rarity.RARE)));

    public static final DeferredItem<NamedBlockItem> BROKEN_PSYNERGY_TELEPORT_ARRAY = ITEMS.registerItem("broken_psynergy_teleport_array",
            props -> new NamedBlockItem(ModBlocks.BROKEN_PSYNERGY_TELEPORT_ARRAY.get(), "\u7834\u640d\u7684\u9748\u80fd\u50b3\u9001\u9663", props.stacksTo(16).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<HerbStorageItem> SPIRIT_HERB_RING = ITEMS.registerItem("spirit_herb_ring",
            props -> new HerbStorageItem(props.stacksTo(1)));

    public static final DeferredItem<PillFormulaStorageItem> ALCHEMY_STORAGE_RING = ITEMS.registerItem("alchemy_storage_ring",
            props -> new PillFormulaStorageItem(props.stacksTo(1)));

    public static final DeferredItem<SpaceRingItem> SPACE_RING = ITEMS.registerItem("space_ring",
            props -> new SpaceRingItem(props.stacksTo(1)));

    public static final DeferredItem<NamedBlockItem> SPIRITROOT_HERB = ITEMS.registerItem("spiritroot_herb",
            props -> new NamedBlockItem(ModBlocks.SPIRITROOT_HERB.get(), "靈髓根", props.stacksTo(64)));

    public static final DeferredItem<NamedBlockItem> EMBERCAP_FUNGUS = ITEMS.registerItem("embercap_fungus",
            props -> new NamedBlockItem(ModBlocks.EMBERCAP_FUNGUS.get(), "赤焰芝", props.stacksTo(64)));

    public static final DeferredItem<NamedBlockItem> FROSTLOTUS_FLOWER = ITEMS.registerItem("frostlotus_flower",
            props -> new NamedBlockItem(ModBlocks.FROSTLOTUS_FLOWER.get(), "玄霜蓮", props.stacksTo(64)));

    public static final DeferredItem<NamedBlockItem> THUNDERVEIN_HERB = ITEMS.registerItem("thundervein_herb",
            props -> new NamedBlockItem(ModBlocks.THUNDERVEIN_HERB.get(), "雷紋草", props.stacksTo(64)));

    public static final DeferredItem<NamedBlockItem> MOONSHADE_LEAF = ITEMS.registerItem("moonshade_leaf",
            props -> new NamedBlockItem(ModBlocks.MOONSHADE_LEAF.get(), "\u6708\u5f71\u8449", props.stacksTo(64)));

    public static final DeferredItem<NamedBlockItem> SUNFLARE_BLOSSOM = ITEMS.registerItem("sunflare_blossom",
            props -> new NamedBlockItem(ModBlocks.SUNFLARE_BLOSSOM.get(), "\u65e5\u7130\u82b1", props.stacksTo(64)));

    public static final DeferredItem<NamedBlockItem> EARTHMARROW_ROOT = ITEMS.registerItem("earthmarrow_root",
            props -> new NamedBlockItem(ModBlocks.EARTHMARROW_ROOT.get(), "\u5730\u9ad3\u6839", props.stacksTo(64)));

    public static final DeferredItem<NamedBlockItem> JADEHEART_HERB = ITEMS.registerItem("jadeheart_herb",
            props -> new NamedBlockItem(ModBlocks.JADEHEART_HERB.get(), "\u7389\u5fc3\u8349", props.stacksTo(64)));

    public static final DeferredItem<NamedBlockItem> SOULBLOOM_ORCHID = ITEMS.registerItem("soulbloom_orchid",
            props -> new NamedBlockItem(ModBlocks.SOULBLOOM_ORCHID.get(), "\u9b42\u862d", props.stacksTo(64)));

    public static final DeferredItem<BlockItem> HERB_ESSENCE_EXTRACTOR = ITEMS.registerSimpleBlockItem("herb_essence_extractor",
            ModBlocks.HERB_ESSENCE_EXTRACTOR, props -> props.stacksTo(64));

    public static final DeferredItem<BlockItem> SPIRIT_FARMLAND = ITEMS.registerSimpleBlockItem("spirit_farmland",
            ModBlocks.SPIRIT_FARMLAND, props -> props.stacksTo(64));

    public static final DeferredItem<NamedBlockItem> SPIRIT_GATHERING_PLATFORM = ITEMS.registerItem("spirit_gathering_platform",
            props -> new NamedBlockItem(ModBlocks.SPIRIT_GATHERING_PLATFORM.get(), "\u5f15\u9748\u53f0", props.stacksTo(64)));


    public static final DeferredItem<BlockItem> SPIRIT_TALISMAN_ALTAR = ITEMS.registerSimpleBlockItem("spirit_talisman_altar",
            ModBlocks.SPIRIT_TALISMAN_ALTAR, props -> props.stacksTo(64));

    public static final DeferredItem<BlockItem> FIVE_DOMAIN_ALTAR = ITEMS.registerSimpleBlockItem("five_domain_altar",
            ModBlocks.FIVE_DOMAIN_ALTAR, props -> props.stacksTo(64).rarity(Rarity.RARE));

    public static final DeferredItem<BlockItem> SPIRIT_STONE_GRINDING_TABLE = ITEMS.registerSimpleBlockItem("spirit_stone_grinding_table",
            ModBlocks.SPIRIT_STONE_GRINDING_TABLE, props -> props.stacksTo(64));

    public static final DeferredItem<BlockItem> SPIRIT_STONE_ORE = ITEMS.registerSimpleBlockItem("spirit_stone_ore",
            ModBlocks.SPIRIT_STONE_ORE, props -> props.stacksTo(64));

    public static final DeferredItem<BlockItem> DEEPSLATE_SPIRIT_STONE_ORE = ITEMS.registerSimpleBlockItem("deepslate_spirit_stone_ore",
            ModBlocks.DEEPSLATE_SPIRIT_STONE_ORE, props -> props.stacksTo(64));

    public static final DeferredItem<BlockItem> SPIRIT_ORE_WASHER = ITEMS.registerSimpleBlockItem("spirit_ore_washer",
            ModBlocks.SPIRIT_ORE_WASHER, props -> props.stacksTo(64));

    public static final DeferredItem<BlockItem> SPIRIT_STONE_LIQUEFIER = ITEMS.registerSimpleBlockItem("spirit_stone_liquefier",
            ModBlocks.SPIRIT_STONE_LIQUEFIER, props -> props.stacksTo(64));

    public static final DeferredItem<SpiritFluidPipeItem> SPIRIT_FLUID_PIPE = ITEMS.registerItem("spirit_fluid_pipe",
            props -> new SpiritFluidPipeItem(ModBlocks.SPIRIT_FLUID_PIPE.get(), props.stacksTo(64)));

    public static final DeferredItem<SpiritFluidPumpItem> SPIRIT_FLUID_PUMP = ITEMS.registerItem("spirit_fluid_pump",
            props -> new SpiritFluidPumpItem(ModBlocks.SPIRIT_FLUID_PUMP.get(), props.stacksTo(64)));

    public static final DeferredItem<SpiritFluidWrenchItem> SPIRIT_FLUID_WRENCH = ITEMS.registerItem("spirit_fluid_wrench",
            props -> new SpiritFluidWrenchItem(props.stacksTo(1)));

    public static final DeferredItem<BlockItem> SPIRIT_ENERGY_FURNACE = ITEMS.registerSimpleBlockItem("spirit_energy_furnace",
            ModBlocks.SPIRIT_ENERGY_FURNACE, props -> props.stacksTo(64));

    public static final DeferredItem<BlockItem> PSYNERGY_COMPRESSOR = ITEMS.registerSimpleBlockItem("psynergy_compressor",
            ModBlocks.PSYNERGY_COMPRESSOR, props -> props.stacksTo(64));

    public static final DeferredItem<BlockItem> QIANKUN_CHEST_I = ITEMS.registerSimpleBlockItem("qiankun_chest_i",
            ModBlocks.QIANKUN_CHEST_I, props -> props.stacksTo(64));

    public static final DeferredItem<BlockItem> QIANKUN_CHEST_II = ITEMS.registerSimpleBlockItem("qiankun_chest_ii",
            ModBlocks.QIANKUN_CHEST_II, props -> props.stacksTo(64));

    public static final DeferredItem<BlockItem> QIANKUN_CHEST_III = ITEMS.registerSimpleBlockItem("qiankun_chest_iii",
            ModBlocks.QIANKUN_CHEST_III, props -> props.stacksTo(64));

    public static final DeferredItem<BlockItem> XUMI_CHEST_I = ITEMS.registerSimpleBlockItem("xumi_chest_i",
            ModBlocks.XUMI_CHEST_I, props -> props.stacksTo(64));

    public static final DeferredItem<BlockItem> XUMI_CHEST_II = ITEMS.registerSimpleBlockItem("xumi_chest_ii",
            ModBlocks.XUMI_CHEST_II, props -> props.stacksTo(64));

    public static final DeferredItem<BlockItem> XUMI_CHEST_III = ITEMS.registerSimpleBlockItem("xumi_chest_iii",
            ModBlocks.XUMI_CHEST_III, props -> props.stacksTo(64));

    public static final DeferredItem<BlockItem> JIEZI_CHEST = ITEMS.registerSimpleBlockItem("jiezi_chest",
            ModBlocks.JIEZI_CHEST, props -> props.stacksTo(64).rarity(Rarity.RARE));

    public static final DeferredItem<CompressionTemplateItem> QIANKUN_IMPRINT_TEMPLATE = ITEMS.registerItem("qiankun_imprint_template",
            props -> new CompressionTemplateItem(props.durability(5)));

    public static final DeferredItem<CompressionTemplateItem> QIANKUN_SPIRIT_IMPRINT_TEMPLATE = ITEMS.registerItem("qiankun_spirit_imprint_template",
            props -> new CompressionTemplateItem(props.durability(5)));

    public static final DeferredItem<CompressionTemplateItem> QIANKUN_MYSTIC_IMPRINT_TEMPLATE = ITEMS.registerItem("qiankun_mystic_imprint_template",
            props -> new CompressionTemplateItem(props.durability(5).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<CompressionTemplateItem> XUMI_CORE_TEMPLATE = ITEMS.registerItem("xumi_core_template",
            props -> new CompressionTemplateItem(props.durability(5).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<CompressionTemplateItem> XUMI_SPIRIT_CORE_TEMPLATE = ITEMS.registerItem("xumi_spirit_core_template",
            props -> new CompressionTemplateItem(props.durability(5).rarity(Rarity.RARE)));

    public static final DeferredItem<CompressionTemplateItem> XUMI_MYSTIC_CORE_TEMPLATE = ITEMS.registerItem("xumi_mystic_core_template",
            props -> new CompressionTemplateItem(props.durability(5).rarity(Rarity.RARE)));

    public static final DeferredItem<CompressionTemplateItem> JIEZI_TRUE_CORE_TEMPLATE = ITEMS.registerItem("jiezi_true_core_template",
            props -> new CompressionTemplateItem(props.durability(5).rarity(Rarity.EPIC)));

    public static final DeferredItem<CompressionTemplateItem> PSYNERGY_TELEPORT_CORE_TEMPLATE = ITEMS.registerItem("psynergy_teleport_core_template",
            props -> new CompressionTemplateItem(props.durability(5).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<ChestUpgradeItem> QIANKUN_IMPRINT = ITEMS.registerItem("qiankun_imprint",
            props -> new ChestUpgradeItem(StorageChestTier.QIANKUN_I, props.stacksTo(64)));

    public static final DeferredItem<ChestUpgradeItem> QIANKUN_SPIRIT_IMPRINT = ITEMS.registerItem("qiankun_spirit_imprint",
            props -> new ChestUpgradeItem(StorageChestTier.QIANKUN_II, props.stacksTo(64)));

    public static final DeferredItem<ChestUpgradeItem> QIANKUN_MYSTIC_IMPRINT = ITEMS.registerItem("qiankun_mystic_imprint",
            props -> new ChestUpgradeItem(StorageChestTier.QIANKUN_III, props.stacksTo(64).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<ChestUpgradeItem> XUMI_CORE = ITEMS.registerItem("xumi_core",
            props -> new ChestUpgradeItem(StorageChestTier.XUMI_I, props.stacksTo(64).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<ChestUpgradeItem> XUMI_SPIRIT_CORE = ITEMS.registerItem("xumi_spirit_core",
            props -> new ChestUpgradeItem(StorageChestTier.XUMI_II, props.stacksTo(64).rarity(Rarity.RARE)));

    public static final DeferredItem<ChestUpgradeItem> XUMI_MYSTIC_CORE = ITEMS.registerItem("xumi_mystic_core",
            props -> new ChestUpgradeItem(StorageChestTier.XUMI_III, props.stacksTo(64).rarity(Rarity.RARE)));

    public static final DeferredItem<ChestUpgradeItem> JIEZI_TRUE_CORE = ITEMS.registerItem("jiezi_true_core",
            props -> new ChestUpgradeItem(StorageChestTier.JIEZI, props.stacksTo(64).rarity(Rarity.EPIC)));

    public static final DeferredItem<BlockItem> SPIRIT_FORGING_ANVIL = ITEMS.registerSimpleBlockItem("spirit_forging_anvil",
            ModBlocks.SPIRIT_FORGING_ANVIL, props -> props.stacksTo(64));

    public static final DeferredItem<BlockItem> SPIRIT_FARMLAND_INFUSER = ITEMS.registerSimpleBlockItem("spirit_farmland_infuser",
            ModBlocks.SPIRIT_FARMLAND_INFUSER, props -> props.stacksTo(64));

    public static final DeferredItem<BlockItem> SPIRIT_VEIN_STABILIZER = ITEMS.registerSimpleBlockItem("spirit_vein_stabilizer",
            ModBlocks.SPIRIT_VEIN_STABILIZER, props -> props.stacksTo(64));

    public static final DeferredItem<SpiritGuidingArrayItem> SPIRIT_GUIDING_ARRAY = ITEMS.registerItem("spirit_guiding_array",
            props -> new SpiritGuidingArrayItem(ModBlocks.SPIRIT_GUIDING_ARRAY.get(), props.stacksTo(64)));

    public static final DeferredItem<SpiritGuidingRelayItem> SPIRIT_GUIDING_RELAY = ITEMS.registerItem("spirit_guiding_relay",
            props -> new SpiritGuidingRelayItem(ModBlocks.SPIRIT_GUIDING_RELAY.get(), props.stacksTo(64)));

    public static final DeferredItem<SpiritGuidingStakeItem> SPIRIT_GUIDING_STAKE = ITEMS.registerItem("spirit_guiding_stake",
            props -> new SpiritGuidingStakeItem(ModBlocks.SPIRIT_GUIDING_STAKE.get(), props.stacksTo(64)));

    public static final DeferredItem<SpiritVeinCompassItem> SPIRIT_VEIN_COMPASS = ITEMS.registerItem("spirit_vein_compass",
            props -> new SpiritVeinCompassItem(props.stacksTo(1)));

    public static final DeferredItem<SpiritVeinRecordBookItem> SPIRIT_VEIN_RECORD_BOOK = ITEMS.registerItem("spirit_vein_record_book",
            props -> new SpiritVeinRecordBookItem(props.stacksTo(1)));

    public static final DeferredItem<NamedBlockItem> CHAOS_FRUIT_TREE_LOG = ITEMS.registerItem("chaos_fruit_tree_log",
            props -> new NamedBlockItem(ModBlocks.CHAOS_FRUIT_TREE_LOG.get(), "\u6df7\u6c8c\u679c\u6a39\u6728", props.stacksTo(64)));

    public static final DeferredItem<BlockItem> CHAOS_FRUIT_TREE_ROOTS = ITEMS.registerSimpleBlockItem("chaos_fruit_tree_roots",
            ModBlocks.CHAOS_FRUIT_TREE_ROOTS, props -> props.stacksTo(64));

    public static final DeferredItem<BlockItem> CHAOS_FRUIT_TREE_LEAVES = ITEMS.registerSimpleBlockItem("chaos_fruit_tree_leaves",
            ModBlocks.CHAOS_FRUIT_TREE_LEAVES, props -> props.stacksTo(64));

    public static final DeferredItem<NamedBlockItem> CHAOS_FRUIT_TREE_SAPLING = ITEMS.registerItem("chaos_fruit_tree_sapling",
            props -> new NamedBlockItem(ModBlocks.CHAOS_FRUIT_TREE_SAPLING.get(), "\u6df7\u6c8c\u679c\u6a39\u82d7", props.stacksTo(64)));

    public static final DeferredItem<ChaosDaoFruitItem> CHAOS_DAO_FRUIT = ITEMS.registerItem("chaos_dao_fruit",
            props -> new ChaosDaoFruitItem(props.stacksTo(16).fireResistant()));

    public static final DeferredItem<ChaosGourdItem> LOW_CHAOS_GOURD = ITEMS.registerItem("low_chaos_gourd",
            props -> new ChaosGourdItem(ChaosGourdTier.LOW, props.stacksTo(1)));

    public static final DeferredItem<ChaosGourdItem> MID_CHAOS_GOURD = ITEMS.registerItem("mid_chaos_gourd",
            props -> new ChaosGourdItem(ChaosGourdTier.MID, props.stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<ChaosGourdItem> HIGH_CHAOS_GOURD = ITEMS.registerItem("high_chaos_gourd",
            props -> new ChaosGourdItem(ChaosGourdTier.HIGH, props.stacksTo(1).rarity(Rarity.RARE)));

    public static final DeferredItem<ChaosGourdItem> CHAOS_GOURD = ITEMS.registerItem("chaos_gourd",
            props -> new ChaosGourdItem(ChaosGourdTier.CHAOS, props.stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    public static final DeferredItem<BlockItem> ANIMAL_DOCKING_ANCHOR = ITEMS.registerSimpleBlockItem("animal_docking_anchor",
            ModBlocks.ANIMAL_DOCKING_ANCHOR, props -> props.stacksTo(64));

    public static final DeferredItem<NamedBlockItem> ROUGH_ALCHEMY_FURNACE = ITEMS.registerItem("rough_alchemy_furnace",
            props -> new NamedBlockItem(ModBlocks.ROUGH_ALCHEMY_FURNACE.get(), "粗製丹爐", props.stacksTo(64)));

    public static final DeferredItem<NamedBlockItem> BRONZE_ALCHEMY_FURNACE = ITEMS.registerItem("bronze_alchemy_furnace",
            props -> new NamedBlockItem(ModBlocks.BRONZE_ALCHEMY_FURNACE.get(), "青銅丹爐", props.stacksTo(64)));

    public static final DeferredItem<NamedBlockItem> BLACK_IRON_ALCHEMY_FURNACE = ITEMS.registerItem("black_iron_alchemy_furnace",
            props -> new NamedBlockItem(ModBlocks.BLACK_IRON_ALCHEMY_FURNACE.get(), "玄鐵丹爐", props.stacksTo(64)));

    public static final DeferredItem<NamedBlockItem> SPIRIT_ALCHEMY_FURNACE = ITEMS.registerItem("spirit_alchemy_furnace",
            props -> new NamedBlockItem(ModBlocks.SPIRIT_ALCHEMY_FURNACE.get(), "靈紋丹爐", props.stacksTo(64)));

    public static final DeferredItem<NamedBlockItem> HEAVENLY_ALCHEMY_FURNACE = ITEMS.registerItem("heavenly_alchemy_furnace",
            props -> new NamedBlockItem(ModBlocks.HEAVENLY_ALCHEMY_FURNACE.get(), "天品丹爐", props.stacksTo(64)));

    public static final DeferredItem<NamedBlockItem> CHAOS_ALCHEMY_FURNACE = ITEMS.registerItem("chaos_alchemy_furnace",
            props -> new NamedBlockItem(ModBlocks.CHAOS_ALCHEMY_FURNACE.get(), "混沌丹爐", props.stacksTo(1).fireResistant()));

    public static final DeferredItem<AlchemyMaterialItem> FAILED_PILL = ITEMS.registerItem("failed_pill",
            props -> new AlchemyMaterialItem("廢丹", "煉製失敗的丹藥，可進一步化為丹灰。", props.stacksTo(64)));

    public static final DeferredItem<PillAshItem> PILL_ASH = ITEMS.registerItem("pill_ash",
            props -> new PillAshItem(props.stacksTo(64)));

    public static final DeferredItem<AlchemyMaterialItem> HERB_ESSENCE = ITEMS.registerItem("herb_essence",
            props -> new AlchemyMaterialItem("草木精華", "由藥草萃取出的通用煉丹材料。", props.stacksTo(64)));

    public static final DeferredItem<AlchemyMaterialItem> MUTATED_HERB_ESSENCE = ITEMS.registerItem("mutated_herb_essence",
            props -> new AlchemyMaterialItem("變異藥材精粹", "靈田、靈脈或聚靈池附近收成藥草時低機率凝出的變異精粹。可放入煉丹爐輔材槽，提高成丹品質並略微穩定雷劫。", props.stacksTo(64)));

    public static final DeferredItem<AlchemyMaterialItem> WHEAT_SPIRIT_POWDER = ITEMS.registerItem("wheat_spirit_powder",
            props -> new AlchemyMaterialItem("\u9ea5\u9748\u7c89", "\u7531\u5c0f\u9ea5\u8403\u53d6\u7684\u627f\u85e5\u57fa\u5e95\u6750\u6599\u3002", props.stacksTo(64)));

    public static final DeferredItem<AlchemyMaterialItem> POTATO_STARCH_GEL = ITEMS.registerItem("potato_starch_gel",
            props -> new AlchemyMaterialItem("\u85af\u6fb1\u81a0", "\u7531\u99ac\u9234\u85af\u8403\u53d6\u7684\u9ecf\u5408\u57fa\u5e95\u6750\u6599\u3002", props.stacksTo(64)));

    public static final DeferredItem<AlchemyMaterialItem> BRIGHT_EYE_EXTRACT = ITEMS.registerItem("bright_eye_extract",
            props -> new AlchemyMaterialItem("\u660e\u76ee\u8403\u6db2", "\u7531\u7d05\u863f\u8514\u6fc3\u7e2e\u51fa\u7684\u6e05\u660e\u8403\u6db2\uff0c\u5e38\u4f5c\u70ba\u611f\u77e5\u8207\u51dd\u795e\u985e\u4e39\u85e5\u7684\u8f14\u6750\u3002", props.stacksTo(64)));

    public static final DeferredItem<AlchemyMaterialItem> SPIRIT_ESSENCE = ITEMS.registerItem("spirit_essence",
            props -> new AlchemyMaterialItem("靈氣精華", "用於中高階丹藥的純化靈力。", props.stacksTo(64)));

    public static final DeferredItem<AlchemyMaterialItem> FLAME_ESSENCE = ITEMS.registerItem("flame_essence",
            props -> new AlchemyMaterialItem("赤焰精華", "偏向火性的煉丹材料。", props.stacksTo(64)));

    public static final DeferredItem<AlchemyMaterialItem> FROST_ESSENCE = ITEMS.registerItem("frost_essence",
            props -> new AlchemyMaterialItem("玄霜精華", "偏向寒水性的煉丹材料。", props.stacksTo(64)));

    public static final DeferredItem<AlchemyMaterialItem> THUNDER_ESSENCE = ITEMS.registerItem("thunder_essence",
            props -> new AlchemyMaterialItem("雷紋精華", "蘊含雷性的高階煉丹材料。", props.stacksTo(64)));

    public static final DeferredItem<UnstableChaosEssenceItem> UNSTABLE_CHAOS_ESSENCE = ITEMS.registerItem("unstable_chaos_essence",
            props -> new UnstableChaosEssenceItem(props.stacksTo(64).fireResistant().rarity(Rarity.EPIC)));

    public static final DeferredItem<AlchemyMaterialItem> STABILIZING_POWDER = ITEMS.registerItem("stabilizing_powder",
            props -> new AlchemyMaterialItem("凝爐粉", "可選穩定材料，降低煉製波動。", props.stacksTo(64)));

    public static final DeferredItem<AlchemyMaterialItem> PILL_GUARD_JADE = ITEMS.registerItem("pill_guard_jade",
            props -> new AlchemyMaterialItem("護丹玉", "可選護丹材料，用於抵消炸爐或雷劫風險。", props.stacksTo(64)));

    public static final DeferredItem<AlchemyMaterialItem> BROKEN_ALCHEMY_FORMULA = ITEMS.registerItem("broken_alchemy_formula",
            props -> new AlchemyMaterialItem("破損丹方", "耐久耗盡後留下的殘頁，不能修復。", props.stacksTo(64)));

    public static final DeferredItem<AlchemyMaterialItem> ALCHEMY_FORMULA_FRAGMENT = ITEMS.registerItem("alchemy_formula_fragment",
            props -> new AlchemyMaterialItem("丹方殘頁", "由多餘丹方拆解而來，可用於研究中高階丹方。", props.stacksTo(64)));

    public static final DeferredItem<AlchemyMaterialItem> ALCHEMY_FORMULA_CLUE = ITEMS.registerItem("alchemy_formula_clue",
            props -> new AlchemyMaterialItem("丹方線索", "記載殘缺藥性與火候的線索，可拼成丹方殘頁。", props.stacksTo(64)));

    public static final DeferredItem<SpiritStoneItem> LOW_SPIRIT_STONE = ITEMS.registerItem("low_spirit_stone",
            props -> new SpiritStoneItem(SpiritVeinTier.LOW, "\u4e0b\u54c1\u9748\u77f3", 200, 546,
                    SpiritStoneItem.auraCost(SpiritVeinTier.LOW), props.stacksTo(64)));

    public static final DeferredItem<SpiritStoneItem> MID_SPIRIT_STONE = ITEMS.registerItem("mid_spirit_stone",
            props -> new SpiritStoneItem(SpiritVeinTier.MID, "\u4e2d\u54c1\u9748\u77f3", 600, 3_276,
                    SpiritStoneItem.auraCost(SpiritVeinTier.MID), props.stacksTo(64)));

    public static final DeferredItem<SpiritStoneItem> HIGH_SPIRIT_STONE = ITEMS.registerItem("high_spirit_stone",
            props -> new SpiritStoneItem(SpiritVeinTier.HIGH, "\u4e0a\u54c1\u9748\u77f3", 2_100, 16_380,
                    SpiritStoneItem.auraCost(SpiritVeinTier.HIGH), props.stacksTo(64)));

    public static final DeferredItem<SpiritStoneItem> PEAK_SPIRIT_STONE = ITEMS.registerItem("peak_spirit_stone",
            props -> new SpiritStoneItem(SpiritVeinTier.PEAK, "\u6975\u54c1\u9748\u77f3", 6_900, 65_520,
                    SpiritStoneItem.auraCost(SpiritVeinTier.PEAK), props.stacksTo(64)));

    public static final DeferredItem<SpiritStoneItem> HEAVENLY_SPIRIT_STONE = ITEMS.registerItem("heavenly_spirit_stone",
            props -> new SpiritStoneItem(SpiritVeinTier.HEAVENLY, "\u5929\u54c1\u9748\u77f3", 18_000, 196_560,
                    SpiritStoneItem.auraCost(SpiritVeinTier.HEAVENLY), props.stacksTo(64).fireResistant()));

    public static final DeferredItem<Item> SPIRIT_STONE_POWDER = ITEMS.registerSimpleItem("spirit_stone_powder",
            props -> props.stacksTo(64));

    public static final DeferredItem<Item> HIGH_PURITY_SPIRIT_STONE_POWDER = ITEMS.registerSimpleItem("high_purity_spirit_stone_powder",
            props -> props.stacksTo(64));

    public static final DeferredItem<Item> COPPER_PLATE = ITEMS.registerSimpleItem("copper_plate",
            props -> props.stacksTo(64));

    public static final DeferredItem<Item> PSYNERGY_COPPER_PLATE = ITEMS.registerSimpleItem("psynergy_copper_plate",
            props -> props.stacksTo(64));

    public static final DeferredItem<SpiritFluidTankItem> SPIRIT_FLUID_TANK = ITEMS.registerItem("spirit_fluid_tank",
            props -> new SpiritFluidTankItem(props.stacksTo(1)));

    public static final DeferredItem<Item> SULFUR_POWDER = ITEMS.registerSimpleItem("sulfur_powder",
            props -> props.stacksTo(64));

    public static final DeferredItem<Item> CINNABAR_POWDER = ITEMS.registerSimpleItem("cinnabar_powder",
            props -> props.stacksTo(64));

    public static final DeferredItem<Item> INK_BOTTLE = ITEMS.registerSimpleItem("ink_bottle",
            props -> props.stacksTo(64));

    public static final DeferredItem<Item> CINNABAR_INK = ITEMS.registerSimpleItem("cinnabar_ink",
            props -> props.stacksTo(64));

    public static final DeferredItem<StoneDustItem> STONE_DUST = ITEMS.registerItem("stone_dust",
            props -> new StoneDustItem(props.stacksTo(64)));

    public static final DeferredItem<AlchemyPillItem> REJUVENATION_PILL = registerPill(AlchemyPillType.REJUVENATION);
    public static final DeferredItem<AlchemyPillItem> MANA_RETURN_PILL = registerPill(AlchemyPillType.MANA_RETURN);
    public static final DeferredItem<AlchemyPillItem> VIGOR_RETURN_PILL = registerPill(AlchemyPillType.VIGOR_RETURN);
    public static final DeferredItem<AlchemyPillItem> CLEANSING_PILL = registerPill(AlchemyPillType.CLEANSING);
    public static final DeferredItem<AlchemyPillItem> SPIRIT_GATHERING_PILL = registerPill(AlchemyPillType.SPIRIT_GATHERING);
    public static final DeferredItem<AlchemyPillItem> MIND_FOCUS_PILL = registerPill(AlchemyPillType.MIND_FOCUS);
    public static final DeferredItem<AlchemyPillItem> BODY_TEMPERING_PILL = registerPill(AlchemyPillType.BODY_TEMPERING);
    public static final DeferredItem<AlchemyPillItem> GALE_PILL = registerPill(AlchemyPillType.GALE);
    public static final DeferredItem<AlchemyPillItem> FIRE_WARD_PILL = registerPill(AlchemyPillType.FIRE_WARD);
    public static final DeferredItem<AlchemyPillItem> WATER_WARD_PILL = registerPill(AlchemyPillType.WATER_WARD);
    public static final DeferredItem<AlchemyPillItem> BARRIER_BREAKING_PILL = registerPill(AlchemyPillType.BARRIER_BREAKING);
    public static final DeferredItem<AlchemyPillItem> MERIDIAN_GUARD_PILL = registerPill(AlchemyPillType.MERIDIAN_GUARD);
    public static final DeferredItem<AlchemyPillItem> MYSTIC_ORIGIN_PILL = registerPill(AlchemyPillType.MYSTIC_ORIGIN);
    public static final DeferredItem<AlchemyPillItem> NINE_TURN_REVIVAL_PILL = registerPill(AlchemyPillType.NINE_TURN_REVIVAL);

    public static final DeferredItem<AlchemyFormulaItem> REJUVENATION_PILL_FORMULA = registerFormula(AlchemyPillType.REJUVENATION);
    public static final DeferredItem<AlchemyFormulaItem> MANA_RETURN_PILL_FORMULA = registerFormula(AlchemyPillType.MANA_RETURN);
    public static final DeferredItem<AlchemyFormulaItem> VIGOR_RETURN_PILL_FORMULA = registerFormula(AlchemyPillType.VIGOR_RETURN);
    public static final DeferredItem<AlchemyFormulaItem> CLEANSING_PILL_FORMULA = registerFormula(AlchemyPillType.CLEANSING);
    public static final DeferredItem<AlchemyFormulaItem> SPIRIT_GATHERING_PILL_FORMULA = registerFormula(AlchemyPillType.SPIRIT_GATHERING);
    public static final DeferredItem<AlchemyFormulaItem> MIND_FOCUS_PILL_FORMULA = registerFormula(AlchemyPillType.MIND_FOCUS);
    public static final DeferredItem<AlchemyFormulaItem> BODY_TEMPERING_PILL_FORMULA = registerFormula(AlchemyPillType.BODY_TEMPERING);
    public static final DeferredItem<AlchemyFormulaItem> GALE_PILL_FORMULA = registerFormula(AlchemyPillType.GALE);
    public static final DeferredItem<AlchemyFormulaItem> FIRE_WARD_PILL_FORMULA = registerFormula(AlchemyPillType.FIRE_WARD);
    public static final DeferredItem<AlchemyFormulaItem> WATER_WARD_PILL_FORMULA = registerFormula(AlchemyPillType.WATER_WARD);
    public static final DeferredItem<AlchemyFormulaItem> BARRIER_BREAKING_PILL_FORMULA = registerFormula(AlchemyPillType.BARRIER_BREAKING);
    public static final DeferredItem<AlchemyFormulaItem> MERIDIAN_GUARD_PILL_FORMULA = registerFormula(AlchemyPillType.MERIDIAN_GUARD);
    public static final DeferredItem<AlchemyFormulaItem> MYSTIC_ORIGIN_PILL_FORMULA = registerFormula(AlchemyPillType.MYSTIC_ORIGIN);
    public static final DeferredItem<AlchemyFormulaItem> NINE_TURN_REVIVAL_PILL_FORMULA = registerFormula(AlchemyPillType.NINE_TURN_REVIVAL);

    public static final DeferredItem<RepairStoneItem> REPAIR_STONE = ITEMS.registerItem("repair_stone",
            props -> new RepairStoneItem(props.stacksTo(64)));

    public static final DeferredItem<PesticideItem> PESTICIDE = ITEMS.registerItem("pesticide",
            props -> new PesticideItem(props.stacksTo(64)));

    public static final DeferredItem<QuiverItem> QUIVER = ITEMS.registerItem("quiver",
            props -> new QuiverItem(props.stacksTo(1)));

    public static final DeferredItem<MetalArrowItem> COPPER_ARROW = ITEMS.registerItem("copper_arrow",
            props -> new MetalArrowItem(1.0, props.stacksTo(64)));

    public static final DeferredItem<MetalArrowItem> IRON_ARROW = ITEMS.registerItem("iron_arrow",
            props -> new MetalArrowItem(2.0, props.stacksTo(64)));

    public static final DeferredItem<MetalArrowItem> GOLD_ARROW = ITEMS.registerItem("gold_arrow",
            props -> new MetalArrowItem(3.0, props.stacksTo(64)));

    public static final DeferredItem<MetalArrowItem> DIAMOND_ARROW = ITEMS.registerItem("diamond_arrow",
            props -> new MetalArrowItem(4.0, props.stacksTo(64)));

    public static final DeferredItem<MetalArrowItem> NETHERITE_ARROW = ITEMS.registerItem("netherite_arrow",
            props -> new MetalArrowItem(6.0, props.stacksTo(64)));

    public static final DeferredItem<ForgetScrollItem> FORGET_SCROLL = ITEMS.registerItem("forget_scroll",
            props -> new ForgetScrollItem(props.stacksTo(64)));

    public static final DeferredItem<Item> FIRST_JOB_TRAINING_HELMET = ITEMS.registerItem("first_job_training_helmet",
            props -> new Item(props.humanoidArmor(ArmorMaterials.IRON, ArmorType.HELMET).durability(165)));

    public static final DeferredItem<Item> FIRST_JOB_TRAINING_CHESTPLATE = ITEMS.registerItem("first_job_training_chestplate",
            props -> new Item(props.humanoidArmor(ArmorMaterials.IRON, ArmorType.CHESTPLATE).durability(240)));

    public static final DeferredItem<Item> FIRST_JOB_TRAINING_LEGGINGS = ITEMS.registerItem("first_job_training_leggings",
            props -> new Item(props.humanoidArmor(ArmorMaterials.IRON, ArmorType.LEGGINGS).durability(225)));

    public static final DeferredItem<Item> FIRST_JOB_TRAINING_BOOTS = ITEMS.registerItem("first_job_training_boots",
            props -> new Item(props.humanoidArmor(ArmorMaterials.IRON, ArmorType.BOOTS).durability(195)));

    private static final Map<String, DeferredItem<FirstJobArmorItem>> FIRST_JOB_ARMOR_BY_KEY = new LinkedHashMap<>();
    public static final List<DeferredItem<FirstJobArmorItem>> FIRST_JOB_ARMOR_ITEMS = registerFirstJobArmorItems();

    public static final DeferredItem<SkillForgetScrollItem> SKILL_FORGET_SCROLL = ITEMS.registerItem("skill_forget_scroll",
            props -> new SkillForgetScrollItem(props.stacksTo(64)));

    public static final DeferredItem<SkillTreeResetScrollItem> SKILL_TREE_RESET_SCROLL = ITEMS.registerItem("skill_tree_reset_scroll",
            props -> new SkillTreeResetScrollItem(props.stacksTo(64)));

    public static final DeferredItem<EnhancementTicketItem> ENHANCEMENT_TICKET = ITEMS.registerItem("enhancement_ticket",
            props -> new EnhancementTicketItem(props.stacksTo(64)));

    public static final DeferredItem<SupplyTicketItem> SUPPLY_TICKET = ITEMS.registerItem("supply_ticket",
            props -> new SupplyTicketItem(props.stacksTo(64)));

    public static final DeferredItem<LootFilterItem> LOOT_FILTER = ITEMS.registerItem("loot_filter",
            props -> new LootFilterItem(props.stacksTo(1)));

    public static final DeferredItem<MaiLotteryItem> MAI_LOTTERY = ITEMS.registerItem("mai_lottery",
            props -> new MaiLotteryItem(props.stacksTo(64)));

    public static final DeferredItem<ShrinkingCharmItem> SHRINKING_CHARM = ITEMS.registerItem("shrinking_charm",
            props -> new ShrinkingCharmItem(props.stacksTo(64)));

    public static final DeferredItem<BrokenLightCharmItem> BROKEN_LIGHT_CHARM = ITEMS.registerItem("broken_light_charm",
            props -> new BrokenLightCharmItem(props.stacksTo(64)));

    public static final DeferredItem<LightCharmItem> LANTERN_CHARM = ITEMS.registerItem("lantern_charm",
            props -> new LightCharmItem(15, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> SOUL_LANTERN_CHARM = ITEMS.registerItem("soul_lantern_charm",
            props -> new LightCharmItem(11, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> TORCH_CHARM = ITEMS.registerItem("torch_charm",
            props -> new LightCharmItem(15, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> SOUL_TORCH_CHARM = ITEMS.registerItem("soul_torch_charm",
            props -> new LightCharmItem(11, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> REDSTONE_TORCH_CHARM = ITEMS.registerItem("redstone_torch_charm",
            props -> new LightCharmItem(8, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> GLOWSTONE_CHARM = ITEMS.registerItem("glowstone_charm",
            props -> new LightCharmItem(15, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> SEA_LANTERN_CHARM = ITEMS.registerItem("sea_lantern_charm",
            props -> new LightCharmItem(15, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> OCHRE_FROGLIGHT_CHARM = ITEMS.registerItem("ochre_froglight_charm",
            props -> new LightCharmItem(15, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> VERDANT_FROGLIGHT_CHARM = ITEMS.registerItem("verdant_froglight_charm",
            props -> new LightCharmItem(15, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> PEARLESCENT_FROGLIGHT_CHARM = ITEMS.registerItem("pearlescent_froglight_charm",
            props -> new LightCharmItem(15, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> END_ROD_CHARM = ITEMS.registerItem("end_rod_charm",
            props -> new LightCharmItem(15, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> JACK_O_LANTERN_CHARM = ITEMS.registerItem("jack_o_lantern_charm",
            props -> new LightCharmItem(15, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> SHROOMLIGHT_CHARM = ITEMS.registerItem("shroomlight_charm",
            props -> new LightCharmItem(15, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> STABLE_LANTERN_CHARM = ITEMS.registerItem("stable_lantern_charm",
            props -> new LightCharmItem(15, LightCharmItem.LONG_DURATION_SECONDS, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> STABLE_SOUL_LANTERN_CHARM = ITEMS.registerItem("stable_soul_lantern_charm",
            props -> new LightCharmItem(11, LightCharmItem.LONG_DURATION_SECONDS, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> STABLE_TORCH_CHARM = ITEMS.registerItem("stable_torch_charm",
            props -> new LightCharmItem(15, LightCharmItem.LONG_DURATION_SECONDS, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> STABLE_SOUL_TORCH_CHARM = ITEMS.registerItem("stable_soul_torch_charm",
            props -> new LightCharmItem(11, LightCharmItem.LONG_DURATION_SECONDS, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> STABLE_REDSTONE_TORCH_CHARM = ITEMS.registerItem("stable_redstone_torch_charm",
            props -> new LightCharmItem(8, LightCharmItem.LONG_DURATION_SECONDS, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> STABLE_GLOWSTONE_CHARM = ITEMS.registerItem("stable_glowstone_charm",
            props -> new LightCharmItem(15, LightCharmItem.LONG_DURATION_SECONDS, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> STABLE_SEA_LANTERN_CHARM = ITEMS.registerItem("stable_sea_lantern_charm",
            props -> new LightCharmItem(15, LightCharmItem.LONG_DURATION_SECONDS, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> STABLE_OCHRE_FROGLIGHT_CHARM = ITEMS.registerItem("stable_ochre_froglight_charm",
            props -> new LightCharmItem(15, LightCharmItem.LONG_DURATION_SECONDS, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> STABLE_VERDANT_FROGLIGHT_CHARM = ITEMS.registerItem("stable_verdant_froglight_charm",
            props -> new LightCharmItem(15, LightCharmItem.LONG_DURATION_SECONDS, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> STABLE_PEARLESCENT_FROGLIGHT_CHARM = ITEMS.registerItem("stable_pearlescent_froglight_charm",
            props -> new LightCharmItem(15, LightCharmItem.LONG_DURATION_SECONDS, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> STABLE_END_ROD_CHARM = ITEMS.registerItem("stable_end_rod_charm",
            props -> new LightCharmItem(15, LightCharmItem.LONG_DURATION_SECONDS, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> STABLE_JACK_O_LANTERN_CHARM = ITEMS.registerItem("stable_jack_o_lantern_charm",
            props -> new LightCharmItem(15, LightCharmItem.LONG_DURATION_SECONDS, props.stacksTo(1)));

    public static final DeferredItem<LightCharmItem> STABLE_SHROOMLIGHT_CHARM = ITEMS.registerItem("stable_shroomlight_charm",
            props -> new LightCharmItem(15, LightCharmItem.LONG_DURATION_SECONDS, props.stacksTo(1)));

    public static final DeferredItem<RPGAccessoryItem> STAR_GUARD_RING = ITEMS.registerItem("star_guard_ring",
            props -> new RPGAccessoryItem(AccessoryDefinition.STAR_GUARD_RING, props.stacksTo(1).fireResistant()));

    public static final DeferredItem<RPGAccessoryItem> STAR_GUARD_NECKLACE = ITEMS.registerItem("star_guard_necklace",
            props -> new RPGAccessoryItem(AccessoryDefinition.STAR_GUARD_NECKLACE, props.stacksTo(1).fireResistant()));

    public static final DeferredItem<RPGAccessoryItem> FLAME_CONQUEROR_RING = ITEMS.registerItem("flame_conqueror_ring",
            props -> new RPGAccessoryItem(AccessoryDefinition.FLAME_CONQUEROR_RING, props.stacksTo(1).fireResistant()));

    public static final DeferredItem<RPGAccessoryItem> FLAME_CONQUEROR_NECKLACE = ITEMS.registerItem("flame_conqueror_necklace",
            props -> new RPGAccessoryItem(AccessoryDefinition.FLAME_CONQUEROR_NECKLACE, props.stacksTo(1).fireResistant()));

    public static final DeferredItem<RPGAccessoryItem> FROSTMOON_ARCANA_RING = ITEMS.registerItem("frostmoon_arcana_ring",
            props -> new RPGAccessoryItem(AccessoryDefinition.FROSTMOON_ARCANA_RING, props.stacksTo(1).fireResistant()));

    public static final DeferredItem<RPGAccessoryItem> FROSTMOON_ARCANA_NECKLACE = ITEMS.registerItem("frostmoon_arcana_necklace",
            props -> new RPGAccessoryItem(AccessoryDefinition.FROSTMOON_ARCANA_NECKLACE, props.stacksTo(1).fireResistant()));

    public static final DeferredItem<RPGAccessoryItem> WINDPIERCER_RING = ITEMS.registerItem("windpiercer_ring",
            props -> new RPGAccessoryItem(AccessoryDefinition.WINDPIERCER_RING, props.stacksTo(1).fireResistant()));

    public static final DeferredItem<RPGAccessoryItem> WINDPIERCER_NECKLACE = ITEMS.registerItem("windpiercer_necklace",
            props -> new RPGAccessoryItem(AccessoryDefinition.WINDPIERCER_NECKLACE, props.stacksTo(1).fireResistant()));

    public static final DeferredItem<RPGAccessoryItem> ABYSS_SIPHON_RING = ITEMS.registerItem("abyss_siphon_ring",
            props -> new RPGAccessoryItem(AccessoryDefinition.ABYSS_SIPHON_RING, props.stacksTo(1).fireResistant()));

    public static final DeferredItem<RPGAccessoryItem> ABYSS_SIPHON_NECKLACE = ITEMS.registerItem("abyss_siphon_necklace",
            props -> new RPGAccessoryItem(AccessoryDefinition.ABYSS_SIPHON_NECKLACE, props.stacksTo(1).fireResistant()));

    public static final DeferredItem<RPGAccessoryItem> WANDERER_LUCK_RING = ITEMS.registerItem("wanderer_luck_ring",
            props -> new RPGAccessoryItem(AccessoryDefinition.WANDERER_LUCK_RING, props.stacksTo(1).fireResistant()));

    public static final DeferredItem<RPGAccessoryItem> WANDERER_LUCK_NECKLACE = ITEMS.registerItem("wanderer_luck_necklace",
            props -> new RPGAccessoryItem(AccessoryDefinition.WANDERER_LUCK_NECKLACE, props.stacksTo(1).fireResistant()));

    public static final DeferredItem<RPGAccessoryItem> STEELHEART_NECKLACE = ITEMS.registerItem("steelheart_necklace",
            props -> new RPGAccessoryItem(AccessoryDefinition.STEELHEART_NECKLACE, props.stacksTo(1).fireResistant()));

    public static final DeferredItem<RPGAccessoryItem> ARCANE_CIRCUIT_RING = ITEMS.registerItem("arcane_circuit_ring",
            props -> new RPGAccessoryItem(AccessoryDefinition.ARCANE_CIRCUIT_RING, props.stacksTo(1).fireResistant()));

    public static final DeferredItem<RPGAccessoryItem> WARBREAKER_RING = ITEMS.registerItem("warbreaker_ring",
            props -> new RPGAccessoryItem(AccessoryDefinition.WARBREAKER_RING, props.stacksTo(1).fireResistant()));

    public static final DeferredItem<RPGAccessoryItem> TIMESAND_NECKLACE = ITEMS.registerItem("timesand_necklace",
            props -> new RPGAccessoryItem(AccessoryDefinition.TIMESAND_NECKLACE, props.stacksTo(1).fireResistant()));

    public static final DeferredItem<RiftWeaponFragmentItem> RIFT_WEAPON_FRAGMENT = ITEMS.registerItem("rift_weapon_fragment",
            props -> new RiftWeaponFragmentItem(props.stacksTo(64)));

    public static final DeferredItem<RiftAccessoryFragmentItem> RIFT_ACCESSORY_FRAGMENT = ITEMS.registerItem("rift_accessory_fragment",
            props -> new RiftAccessoryFragmentItem(props.stacksTo(64).fireResistant()));

    public static final DeferredItem<RiftAccessoryBoxItem> RIFT_UNIDENTIFIED_ACCESSORY_BOX = ITEMS.registerItem("rift_unidentified_accessory_box",
            props -> new RiftAccessoryBoxItem(RiftAccessoryBoxItem.BoxType.UNIDENTIFIED, props.stacksTo(16).fireResistant()));

    public static final DeferredItem<RiftAccessoryBoxItem> RIFT_RING_ACCESSORY_BOX = ITEMS.registerItem("rift_ring_accessory_box",
            props -> new RiftAccessoryBoxItem(RiftAccessoryBoxItem.BoxType.RING, props.stacksTo(16).fireResistant()));

    public static final DeferredItem<RiftAccessoryBoxItem> RIFT_NECKLACE_ACCESSORY_BOX = ITEMS.registerItem("rift_necklace_accessory_box",
            props -> new RiftAccessoryBoxItem(RiftAccessoryBoxItem.BoxType.NECKLACE, props.stacksTo(16).fireResistant()));

    public static final DeferredItem<UnidentifiedFiveDomainRuneItem> UNIDENTIFIED_FIVE_DOMAIN_RUNE = ITEMS.registerItem("unidentified_five_domain_rune",
            props -> new UnidentifiedFiveDomainRuneItem(props.stacksTo(16).fireResistant().rarity(Rarity.RARE)));

    public static final DeferredItem<SkillRuneItem> SKILL_RUNE = ITEMS.registerItem("skill_rune",
            props -> new SkillRuneItem(props.stacksTo(64).fireResistant().rarity(Rarity.EPIC)));

    public static final DeferredItem<RiftHunterBowBoxItem> RIFT_HUNTER_BOW_BOX = ITEMS.registerItem("rift_hunter_bow_box",
            props -> new RiftHunterBowBoxItem(props.stacksTo(16)));

    public static final DeferredItem<Item> RIFT_JUDICATOR = ITEMS.registerItem("rift_judicator",
            props -> new Item(props.sword(ToolMaterial.NETHERITE, 3.0F, -2.4F).fireResistant()));

    public static final DeferredItem<Item> VOID_FAULT_AXE = ITEMS.registerItem("void_fault_axe",
            props -> new Item(props.fireResistant().axe(ToolMaterial.NETHERITE, 5.0F, -3.0F)));

    public static final DeferredItem<BowItem> STARFALL_HUNTER_BOW = ITEMS.registerItem("starfall_hunter_bow",
            props -> new BowItem(props.durability(768).fireResistant()));

    public static final DeferredItem<CrossbowItem> RIFT_JUDGMENT_CROSSBOW = ITEMS.registerItem("rift_judgment_crossbow",
            props -> new CrossbowItem(props.stacksTo(1).durability(600).fireResistant()
                    .component(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY)));

    public static final DeferredItem<TridentItem> ABYSS_ECHO_TRIDENT = ITEMS.registerItem("abyss_echo_trident",
            props -> new TridentItem(props.durability(512).fireResistant()
                    .attributes(TridentItem.createAttributes())
                    .component(DataComponents.TOOL, TridentItem.createToolProperties())));

    public static final DeferredItem<MaceItem> GATEBREAKER_MACE = ITEMS.registerItem("gatebreaker_mace",
            props -> new MaceItem(props.durability(640).fireResistant()
                    .attributes(MaceItem.createAttributes())
                    .component(DataComponents.TOOL, MaceItem.createToolProperties())));

    public static final DeferredItem<Item> SHADOWSTEP_DAGGER = ITEMS.registerItem("shadowstep_dagger",
            props -> new Item(props.sword(ToolMaterial.NETHERITE, 1.0F, -1.6F).fireResistant()));

    public static final DeferredItem<Item> VENOMFANG_DAGGER = ITEMS.registerItem("venomfang_dagger",
            props -> new Item(props.sword(ToolMaterial.NETHERITE, 1.0F, -1.7F).fireResistant()));

    public static final DeferredItem<Item> BLOODTRACE_DUALBLADE = ITEMS.registerItem("bloodtrace_dualblade",
            props -> new Item(props.sword(ToolMaterial.NETHERITE, 2.0F, -1.8F).fireResistant()));

    public static final DeferredItem<Item> NIGHTCROW_DAGGER = ITEMS.registerItem("nightcrow_dagger",
            props -> new Item(props.sword(ToolMaterial.NETHERITE, 1.0F, -1.55F).fireResistant()));

    public static final DeferredItem<Item> SOULBREAKER_STILETTO = ITEMS.registerItem("soulbreaker_stiletto",
            props -> new Item(props.sword(ToolMaterial.NETHERITE, 2.0F, -1.9F).fireResistant()));

    public static final DeferredItem<Item> PHANTOM_FANG_DAGGER = ITEMS.registerItem("phantom_fang_dagger",
            props -> new Item(props.sword(ToolMaterial.NETHERITE, 2.0F, -1.65F).fireResistant()));

    public static final DeferredItem<Item> APPRENTICE_STAFF = ITEMS.registerItem("apprentice_staff",
            props -> new Item(props.sword(ToolMaterial.NETHERITE, 0.0F, -2.9F).fireResistant()));

    public static final DeferredItem<Item> PYROCORE_STAFF = ITEMS.registerItem("pyrocore_staff",
            props -> new Item(props.sword(ToolMaterial.NETHERITE, 0.0F, -2.9F).fireResistant()));

    public static final DeferredItem<Item> THUNDERCALL_STAFF = ITEMS.registerItem("thundercall_staff",
            props -> new Item(props.sword(ToolMaterial.NETHERITE, 0.0F, -2.85F).fireResistant()));

    public static final DeferredItem<Item> FROSTSTAR_STAFF = ITEMS.registerItem("froststar_staff",
            props -> new Item(props.sword(ToolMaterial.NETHERITE, 0.0F, -2.95F).fireResistant()));

    public static final DeferredItem<Item> TEMPEST_STAFF = ITEMS.registerItem("tempest_staff",
            props -> new Item(props.sword(ToolMaterial.NETHERITE, 0.0F, -2.8F).fireResistant()));

    public static final DeferredItem<Item> ASTRAL_STAFF = ITEMS.registerItem("astral_staff",
            props -> new Item(props.sword(ToolMaterial.NETHERITE, 0.0F, -2.9F).fireResistant()));

    public static final DeferredItem<Item> MYRIAD_TRIBULATION_SWORD = ITEMS.registerItem("myriad_tribulation_sword",
            props -> new Item(props.sword(ToolMaterial.NETHERITE, 4.0F, -2.25F).durability(960).fireResistant()));

    public static final DeferredItem<Item> WORLDBREAKER_AXE = ITEMS.registerItem("worldbreaker_axe",
            props -> new Item(props.durability(1040).fireResistant().axe(ToolMaterial.NETHERITE, 7.0F, -2.85F)));

    public static final DeferredItem<Item> PHANTOM_TWIN_DAGGERS = ITEMS.registerItem("phantom_twin_daggers",
            props -> new Item(props.sword(ToolMaterial.NETHERITE, 2.0F, -1.45F).durability(900).fireResistant()));

    public static final DeferredItem<BowItem> HEAVENSTRING_BOW = ITEMS.registerItem("heavenstring_bow",
            props -> new BowItem(props.durability(960).fireResistant()));

    public static final DeferredItem<Item> MYRIAD_ARCANE_STAFF = ITEMS.registerItem("myriad_arcane_staff",
            props -> new Item(props.sword(ToolMaterial.NETHERITE, 1.0F, -2.65F).durability(920).fireResistant()));

    public static final DeferredItem<Item> MYRIAD_SOVEREIGN_HELMET = ITEMS.registerItem("myriad_sovereign_helmet",
            props -> new Item(props.humanoidArmor(ModArmorMaterials.worldBossMaterial(), ArmorType.HELMET)
                    .durability(880).fireResistant()));

    public static final DeferredItem<Item> MYRIAD_SOVEREIGN_CHESTPLATE = ITEMS.registerItem("myriad_sovereign_chestplate",
            props -> new Item(props.humanoidArmor(ModArmorMaterials.worldBossMaterial(), ArmorType.CHESTPLATE)
                    .durability(1120).fireResistant()));

    public static final DeferredItem<Item> MYRIAD_SOVEREIGN_LEGGINGS = ITEMS.registerItem("myriad_sovereign_leggings",
            props -> new Item(props.humanoidArmor(ModArmorMaterials.worldBossMaterial(), ArmorType.LEGGINGS)
                    .durability(1040).fireResistant()));

    public static final DeferredItem<Item> MYRIAD_SOVEREIGN_BOOTS = ITEMS.registerItem("myriad_sovereign_boots",
            props -> new Item(props.humanoidArmor(ModArmorMaterials.worldBossMaterial(), ArmorType.BOOTS)
                    .durability(800).fireResistant()));

    public static final DeferredItem<RiftHunterBowItem> FROSTMOON_STRING_BOW = ITEMS.registerItem("frostmoon_string_bow",
            props -> new RiftHunterBowItem(com.yichede.yichederrpg.equipment.RiftHunterBowHelper.Variant.FROSTMOON_STRING,
                    props.durability(768).fireResistant()));

    public static final DeferredItem<RiftHunterBowItem> THUNDERFEATHER_BOW = ITEMS.registerItem("thunderfeather_bow",
            props -> new RiftHunterBowItem(com.yichede.yichederrpg.equipment.RiftHunterBowHelper.Variant.THUNDERFEATHER,
                    props.durability(768).fireResistant()));

    public static final DeferredItem<RiftHunterBowItem> BLOODTHORN_NIGHT_BOW = ITEMS.registerItem("bloodthorn_night_bow",
            props -> new RiftHunterBowItem(com.yichede.yichederrpg.equipment.RiftHunterBowHelper.Variant.BLOODTHORN_NIGHT,
                    props.durability(768).fireResistant()));

    public static final DeferredItem<RiftHunterBowItem> VOID_DRAW_BOW = ITEMS.registerItem("void_draw_bow",
            props -> new RiftHunterBowItem(com.yichede.yichederrpg.equipment.RiftHunterBowHelper.Variant.VOID_DRAW,
                    props.durability(768).fireResistant()));

    public static final DeferredItem<RiftHunterBowItem> MIASMA_VINE_BOW = ITEMS.registerItem("miasma_vine_bow",
            props -> new RiftHunterBowItem(com.yichede.yichederrpg.equipment.RiftHunterBowHelper.Variant.MIASMA_VINE,
                    props.durability(768).fireResistant()));

    public static final DeferredItem<RiftHunterBowItem> DAWNSTAR_PIERCER_BOW = ITEMS.registerItem("dawnstar_piercer_bow",
            props -> new RiftHunterBowItem(com.yichede.yichederrpg.equipment.RiftHunterBowHelper.Variant.DAWNSTAR_PIERCER,
                    props.durability(768).fireResistant()));

    public static final DeferredItem<SpawnEggItem> MUMMY_SPAWN_EGG = ITEMS.registerItem("mummy_spawn_egg",
            props -> new SpawnEggItem(props.spawns(ModEntities.MUMMY.get())));

    public static final DeferredItem<SpawnEggItem> MUMMY_CAPTAIN_SPAWN_EGG = ITEMS.registerItem("mummy_captain_spawn_egg",
            props -> new SpawnEggItem(props.spawns(ModEntities.MUMMY_CAPTAIN.get())));

    public static final DeferredItem<SpawnEggItem> ANCIENT_CAVE_LORD_SPAWN_EGG = ITEMS.registerItem("ancient_cave_lord_spawn_egg",
            props -> new SpawnEggItem(props.spawns(ModEntities.ANCIENT_CAVE_LORD.get())));

    public static final DeferredItem<SpawnEggItem> WORLD_BOSS_AVATAR_SPAWN_EGG = ITEMS.registerItem("world_boss_avatar_spawn_egg",
            props -> new SpawnEggItem(props.spawns(ModEntities.WORLD_BOSS_AVATAR.get())));

    public static final DeferredItem<SpawnEggItem> FIVE_DOMAIN_GUARDIAN_SPAWN_EGG = ITEMS.registerItem("five_domain_guardian_spawn_egg",
            props -> new SpawnEggItem(props.spawns(ModEntities.FIVE_DOMAIN_GUARDIAN.get())));

    public static final DeferredItem<SpawnEggItem> FIVE_DOMAIN_PLAINS_GUARDIAN_SPAWN_EGG = registerGuardianSpawnEgg("five_domain_plains_guardian_spawn_egg", 0);
    public static final DeferredItem<SpawnEggItem> FIVE_DOMAIN_FROST_GUARDIAN_SPAWN_EGG = registerGuardianSpawnEgg("five_domain_frost_guardian_spawn_egg", 1);
    public static final DeferredItem<SpawnEggItem> FIVE_DOMAIN_DESERT_GUARDIAN_SPAWN_EGG = registerGuardianSpawnEgg("five_domain_desert_guardian_spawn_egg", 2);
    public static final DeferredItem<SpawnEggItem> FIVE_DOMAIN_NETHER_GUARDIAN_SPAWN_EGG = registerGuardianSpawnEgg("five_domain_nether_guardian_spawn_egg", 3);
    public static final DeferredItem<SpawnEggItem> FIVE_DOMAIN_END_GUARDIAN_SPAWN_EGG = registerGuardianSpawnEgg("five_domain_end_guardian_spawn_egg", 4);

    public static final DeferredItem<SpawnEggItem> HUB_RAID_BOSS_SPAWN_EGG = ITEMS.registerItem("hub_raid_boss_spawn_egg",
            props -> new SpawnEggItem(props.spawns(ModEntities.HUB_RAID_BOSS.get())));

    public static final DeferredItem<SpawnEggItem> NEST_ELITE_BRUTE_SPAWN_EGG =
            registerNestEliteSpawnEgg("nest_elite_brute_spawn_egg", ModEntities.NEST_ELITE_BRUTE);
    public static final DeferredItem<SpawnEggItem> NEST_ELITE_VOID_CASTER_SPAWN_EGG =
            registerNestEliteSpawnEgg("nest_elite_void_caster_spawn_egg", ModEntities.NEST_ELITE_VOID_CASTER);
    public static final DeferredItem<SpawnEggItem> NEST_ELITE_STORM_HUNTER_SPAWN_EGG =
            registerNestEliteSpawnEgg("nest_elite_storm_hunter_spawn_egg", ModEntities.NEST_ELITE_STORM_HUNTER);
    public static final DeferredItem<SpawnEggItem> NEST_ELITE_FROST_GOLEM_SPAWN_EGG =
            registerNestEliteSpawnEgg("nest_elite_frost_golem_spawn_egg", ModEntities.NEST_ELITE_FROST_GOLEM);

    public static final DeferredItem<PotentialCubeItem> POTENTIAL_CUBE_BASIC = ITEMS.registerItem("potential_cube_basic",
            props -> new PotentialCubeItem(PotentialCubeType.BASIC, props.stacksTo(64)));

    public static final DeferredItem<PotentialCubeItem> POTENTIAL_CUBE_ADVANCED = ITEMS.registerItem("potential_cube_advanced",
            props -> new PotentialCubeItem(PotentialCubeType.ADVANCED, props.stacksTo(64)));

    public static final DeferredItem<PotentialCubeItem> POTENTIAL_CUBE_RADIANT = ITEMS.registerItem("potential_cube_radiant",
            props -> new PotentialCubeItem(PotentialCubeType.RADIANT, props.stacksTo(64)));

    private static DeferredItem<AlchemyPillItem> registerPill(AlchemyPillType type) {
        return ITEMS.registerItem(type.id(), props -> new AlchemyPillItem(type, props.stacksTo(16)));
    }

    private static DeferredItem<SpawnEggItem> registerGuardianSpawnEgg(String id, int domain) {
        return ITEMS.registerItem(id, props -> {
            CompoundTag entityData = new CompoundTag();
            entityData.putInt("Domain", domain);
            entityData.putBoolean("DomainLocked", true);
            return new SpawnEggItem(props.spawns(ModEntities.FIVE_DOMAIN_GUARDIAN.get())
                    .component(DataComponents.ENTITY_DATA,
                            TypedEntityData.of(ModEntities.FIVE_DOMAIN_GUARDIAN.get(), entityData)));
        });
    }

    private static DeferredItem<SpawnEggItem> registerNestEliteSpawnEgg(
            String id,
            Supplier<EntityType<NestEliteEntity>> entityType
    ) {
        return ITEMS.registerItem(id, props -> new SpawnEggItem(props.spawns(entityType.get())));
    }

    private static DeferredItem<AlchemyFormulaItem> registerFormula(AlchemyPillType type) {
        return ITEMS.registerItem(type.formulaId(),
                props -> new AlchemyFormulaItem(type, props.stacksTo(1).durability(type.tier().formulaDurability())));
    }

    public static ItemStack createFirstJobArmor(PlayerClass playerClass, int localLevel, ArmorType type) {
        FirstJobArmorSeries series = FirstJobArmorSeries.forClassAndLevel(playerClass, localLevel);
        if (series == null) {
            return ItemStack.EMPTY;
        }
        DeferredItem<FirstJobArmorItem> item = FIRST_JOB_ARMOR_BY_KEY.get(firstJobArmorKey(series, type));
        return item == null ? ItemStack.EMPTY : new ItemStack(item.get());
    }

    public static List<DeferredItem<FirstJobArmorItem>> firstJobArmorItems() {
        return FIRST_JOB_ARMOR_ITEMS;
    }

    private static List<DeferredItem<FirstJobArmorItem>> registerFirstJobArmorItems() {
        List<DeferredItem<FirstJobArmorItem>> items = new ArrayList<>();
        for (FirstJobArmorSeries series : FirstJobArmorSeries.values()) {
            for (ArmorType type : List.of(ArmorType.HELMET, ArmorType.CHESTPLATE,
                    ArmorType.LEGGINGS, ArmorType.BOOTS)) {
                DeferredItem<FirstJobArmorItem> item = ITEMS.registerItem(series.itemId(type),
                        props -> new FirstJobArmorItem(ModArmorMaterials.firstJobMaterial(series), series, type,
                                firstJobArmorDurability(series, type), props));
                FIRST_JOB_ARMOR_BY_KEY.put(firstJobArmorKey(series, type), item);
                items.add(item);
            }
        }
        return List.copyOf(items);
    }

    private static String firstJobArmorKey(FirstJobArmorSeries series, ArmorType type) {
        return series.id() + ":" + FirstJobArmorSeries.typeId(type);
    }

    private static int firstJobArmorDurability(FirstJobArmorSeries series, ArmorType type) {
        int base = switch (type) {
            case HELMET -> 165;
            case CHESTPLATE -> 240;
            case LEGGINGS -> 225;
            case BOOTS -> 195;
            default -> 180;
        };
        int band = Math.max(1, (series.maxLevel() + 19) / 20);
        int jobTierBonus = Math.max(0, series.jobTier() - EquipmentProgression.FIRST_JOB_TIER) * 160;
        return base + (band - 1) * 40 + jobTierBonus;
    }
}
