package com.yichede.yichederrpg.client;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.AccessoryScreen;
import com.yichede.yichederrpg.client.gui.RPGHudOverlay;
import com.yichede.yichederrpg.client.gui.QuestHudOverlay;
import com.yichede.yichederrpg.client.gui.SkillHotbarOverlay;
import com.yichede.yichederrpg.client.gui.VirtualBowChargeOverlay;
import com.yichede.yichederrpg.firearm.client.FirearmHudOverlay;
import com.yichede.yichederrpg.firearm.registry.FirearmEntities;
import com.yichede.yichederrpg.client.gui.screen.DismantleMasterScreen;
import com.yichede.yichederrpg.client.gui.screen.DormantChaosFruitTreeCoreScreen;
import com.yichede.yichederrpg.client.gui.screen.EnhancementTicketScreen;
import com.yichede.yichederrpg.client.gui.screen.AlchemyFurnaceScreen;
import com.yichede.yichederrpg.client.gui.screen.AwakenedChaosFruitTreeCoreScreen;
import com.yichede.yichederrpg.client.gui.screen.ChaosGourdScreen;
import com.yichede.yichederrpg.client.gui.screen.GrownChaosFruitTreeCoreScreen;
import com.yichede.yichederrpg.client.gui.screen.HerbEssenceExtractorScreen;
import com.yichede.yichederrpg.client.gui.screen.HerbStorageScreen;
import com.yichede.yichederrpg.client.gui.screen.LootChestScreen;
import com.yichede.yichederrpg.client.gui.screen.MaiLotteryScreen;
import com.yichede.yichederrpg.client.gui.MobTargetOverlay;
import com.yichede.yichederrpg.client.gui.screen.PotentialCubeScreen;
import com.yichede.yichederrpg.client.gui.screen.CondensedChestScreen;
import com.yichede.yichederrpg.client.gui.screen.QuiverScreen;
import com.yichede.yichederrpg.client.gui.screen.RefineMasterScreen;
import com.yichede.yichederrpg.client.gui.screen.PsynergyCompressorScreen;
import com.yichede.yichederrpg.client.gui.screen.PsynergyTurretScreen;
import com.yichede.yichederrpg.client.gui.screen.SpiritEnergyFurnaceScreen;
import com.yichede.yichederrpg.client.gui.screen.SpiritPoolScreen;
import com.yichede.yichederrpg.client.gui.screen.SpiritFarmlandInfuserScreen;
import com.yichede.yichederrpg.client.gui.screen.SpiritForgingAnvilScreen;
import com.yichede.yichederrpg.client.gui.screen.SpiritGatheringPlatformScreen;
import com.yichede.yichederrpg.client.gui.screen.SpiritStoneGrindingTableScreen;
import com.yichede.yichederrpg.client.gui.screen.SpiritOreWasherScreen;
import com.yichede.yichederrpg.client.gui.screen.SpiritStoneLiquefierScreen;
import com.yichede.yichederrpg.client.gui.screen.SpiritTemperingScreen;
import com.yichede.yichederrpg.client.gui.screen.SpiritVeinStabilizerScreen;
import com.yichede.yichederrpg.client.gui.screen.SupplyTicketScreen;
import com.yichede.yichederrpg.compat.EnchantingInfuserCompat;
import com.yichede.yichederrpg.compat.EnchantingInfuserMenuBridge;
import com.yichede.yichederrpg.client.particle.RpgParticle;
import com.yichede.yichederrpg.client.renderer.AlchemyFurnaceRenderer;
import com.yichede.yichederrpg.client.renderer.AncientCaveLordRenderer;
import com.yichede.yichederrpg.client.renderer.BandageProjectileRenderer;
import com.yichede.yichederrpg.client.renderer.BindingTrapRenderer;
import com.yichede.yichederrpg.client.renderer.BlizzardEffectRenderer;
import com.yichede.yichederrpg.client.renderer.CondensedChestRenderer;
import com.yichede.yichederrpg.client.renderer.FirearmBulletRenderer;
import com.yichede.yichederrpg.client.renderer.FiveDomainAltarRenderer;
import com.yichede.yichederrpg.client.renderer.FiveDomainGuardianRenderer;
import com.yichede.yichederrpg.client.renderer.FiveDomainPortalRenderer;
import com.yichede.yichederrpg.client.renderer.FrostBoltRenderer;
import com.yichede.yichederrpg.client.renderer.HerbEssenceExtractorRenderer;
import com.yichede.yichederrpg.client.renderer.HubRaidBossRenderer;
import com.yichede.yichederrpg.client.renderer.HubRaidCoreRenderer;
import com.yichede.yichederrpg.client.renderer.HubRaidGuardRenderer;
import com.yichede.yichederrpg.client.renderer.MagicFireballRenderer;
import com.yichede.yichederrpg.client.renderer.ManaBoltRenderer;
import com.yichede.yichederrpg.client.renderer.MeteorGeoRenderer;
import com.yichede.yichederrpg.client.renderer.MummyCaptainRenderer;
import com.yichede.yichederrpg.client.renderer.MummyRenderer;
import com.yichede.yichederrpg.client.renderer.NestCoreRenderer;
import com.yichede.yichederrpg.client.renderer.NestEliteRenderer;
import com.yichede.yichederrpg.client.renderer.NestRiftRenderer;
import com.yichede.yichederrpg.client.renderer.PsynergyTeleportArrayRenderer;
import com.yichede.yichederrpg.client.renderer.PsynergyCompressorRenderer;
import com.yichede.yichederrpg.client.renderer.RiftWeaponEffectRenderer;
import com.yichede.yichederrpg.client.renderer.SpiritGatheringPlatformRenderer;
import com.yichede.yichederrpg.client.renderer.SpiritEnergyFurnaceRenderer;
import com.yichede.yichederrpg.client.renderer.SpiritFluidPipeRenderer;
import com.yichede.yichederrpg.client.renderer.SpiritFluidPumpRenderer;
import com.yichede.yichederrpg.client.renderer.SpiritStoneGrindingTableRenderer;
import com.yichede.yichederrpg.client.renderer.WarriorSkillEffectRenderer;
import com.yichede.yichederrpg.client.renderer.WorldBossAvatarRenderer;
import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.event.ItemDurabilityHandler;
import com.yichede.yichederrpg.registry.ModEntities;
import com.yichede.yichederrpg.registry.ModMenuTypes;
import com.yichede.yichederrpg.registry.ModBlockEntities;
import com.yichede.yichederrpg.registry.ModParticles;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.event.RenderHudLayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

import java.util.List;
import java.util.ArrayList;

@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public class ClientModEvents {

    @SubscribeEvent
    public static void registerGuiLayers(RegisterHudLayersEvent event) {
        // 註冊 RPG HUD（HP/MP/SP/飽食度）
        event.registerAbove(VanillaHudLayers.PLAYER_HEALTH, 
                RPGHudOverlay.HUD_LAYER, 
                RPGHudOverlay::render);
        
        // 註冊技能快捷欄（物品欄右側）
        event.registerAbove(VanillaHudLayers.HOTBAR, 
                SkillHotbarOverlay.SKILL_HOTBAR_LAYER, 
                SkillHotbarOverlay::render);

        // 註冊怪物頭頂血條（依準星目標投影到怪物頭上）
        event.registerAbove(VanillaHudLayers.CROSSHAIR,
                MobTargetOverlay.TARGET_LAYER,
                MobTargetOverlay::render);

        event.registerAbove(VanillaHudLayers.CROSSHAIR,
                VirtualBowChargeOverlay.VIRTUAL_BOW_CHARGE_LAYER,
                VirtualBowChargeOverlay::render);

        event.registerAbove(VanillaHudLayers.CROSSHAIR,
                FirearmHudOverlay.FIREARM_AIM_LAYER,
                FirearmHudOverlay::render);

        event.registerAbove(VanillaHudLayers.HOTBAR,
                QuestHudOverlay.QUEST_HUD_LAYER,
                QuestHudOverlay::render);

        // 註冊武器欄位HUD（在熱鍵欄上方）
    }

    public static void registerClientRegistries(IEventBus modEventBus) {
        registerMenuScreens(modEventBus);
        registerEntityRenderers(modEventBus);
        registerParticleProviders(modEventBus);
    }

    private static void registerMenuScreens(IEventBus modEventBus) {
        var screens = DependentDeferredRegister.createMenuScreens(YiCheDeRPG.MOD_ID);
        screens.registerScreen(ModMenuTypes.REFINE_MASTER, RefineMasterScreen::new);
        screens.registerScreen(ModMenuTypes.DISMANTLE_MASTER, DismantleMasterScreen::new);
        screens.registerScreen(ModMenuTypes.POTENTIAL_CUBE, PotentialCubeScreen::new);
        screens.registerScreen(ModMenuTypes.ENHANCEMENT_TICKET, EnhancementTicketScreen::new);
        screens.registerScreen(ModMenuTypes.SUPPLY_TICKET, SupplyTicketScreen::new);
        screens.registerScreen(ModMenuTypes.HERB_STORAGE, HerbStorageScreen::new);
        screens.registerScreen(ModMenuTypes.QUIVER, QuiverScreen::new);
        screens.registerScreen(ModMenuTypes.CHAOS_GOURD, ChaosGourdScreen::new);
        screens.registerScreen(ModMenuTypes.MAI_LOTTERY, MaiLotteryScreen::new);
        screens.registerScreen(ModMenuTypes.LOOT_CHEST, LootChestScreen::new);
        screens.registerScreen(ModMenuTypes.ACCESSORY, AccessoryScreen::new);
        screens.registerScreen(ModMenuTypes.ALCHEMY_FURNACE, AlchemyFurnaceScreen::new);
        screens.registerScreen(ModMenuTypes.HERB_ESSENCE_EXTRACTOR, HerbEssenceExtractorScreen::new);
        screens.registerScreen(ModMenuTypes.SPIRIT_GATHERING_PLATFORM, SpiritGatheringPlatformScreen::new);
        screens.registerScreen(ModMenuTypes.SPIRIT_STONE_GRINDING_TABLE, SpiritStoneGrindingTableScreen::new);
        screens.registerScreen(ModMenuTypes.SPIRIT_ORE_WASHER, SpiritOreWasherScreen::new);
        screens.registerScreen(ModMenuTypes.SPIRIT_STONE_LIQUEFIER, SpiritStoneLiquefierScreen::new);
        screens.registerScreen(ModMenuTypes.SPIRIT_ENERGY_FURNACE, SpiritEnergyFurnaceScreen::new);
        screens.registerScreen(ModMenuTypes.PSYNERGY_COMPRESSOR, PsynergyCompressorScreen::new);
        screens.registerScreen(ModMenuTypes.PSYNERGY_TURRET, PsynergyTurretScreen::new);
        screens.registerScreen(ModMenuTypes.CONDENSED_CHEST, CondensedChestScreen::new);
        screens.registerScreen(ModMenuTypes.SPIRIT_FORGING_ANVIL, SpiritForgingAnvilScreen::new);
        screens.registerScreen(ModMenuTypes.SPIRIT_FARMLAND_INFUSER, SpiritFarmlandInfuserScreen::new);
        screens.registerScreen(ModMenuTypes.SPIRIT_VEIN_STABILIZER, SpiritVeinStabilizerScreen::new);
        screens.registerScreen(ModMenuTypes.SPIRIT_TEMPERING, SpiritTemperingScreen::new);
        screens.registerScreen(ModMenuTypes.SPIRIT_POOL, SpiritPoolScreen::new);
        screens.registerScreen(ModMenuTypes.DORMANT_CHAOS_FRUIT_TREE_CORE, DormantChaosFruitTreeCoreScreen::new);
        screens.registerScreen(ModMenuTypes.AWAKENED_CHAOS_FRUIT_TREE_CORE, AwakenedChaosFruitTreeCoreScreen::new);
        screens.registerScreen(ModMenuTypes.GROWN_CHAOS_FRUIT_TREE_CORE, GrownChaosFruitTreeCoreScreen::new);
        screens.register(modEventBus);
    }

    private static void registerEntityRenderers(IEventBus modEventBus) {
        var entities = DependentDeferredRegister.createEntityRenderers(YiCheDeRPG.MOD_ID);
        entities.registerRenderer(ModEntities.MUMMY, MummyRenderer::new);
        entities.registerRenderer(ModEntities.MUMMY_CAPTAIN, MummyCaptainRenderer::new);
        entities.registerRenderer(ModEntities.BANDAGE_PROJECTILE, BandageProjectileRenderer::new);
        entities.registerRenderer(ModEntities.PESTICIDE_PROJECTILE, ThrownItemRenderer::new);
        entities.registerRenderer(ModEntities.MAGIC_FIREBALL, MagicFireballRenderer::new);
        entities.registerRenderer(ModEntities.FROST_BOLT, FrostBoltRenderer::new);
        entities.registerRenderer(ModEntities.MANA_BOLT, ManaBoltRenderer::new);
        entities.registerRenderer(ModEntities.BINDING_TRAP, BindingTrapRenderer::new);
        entities.registerRenderer(FirearmEntities.FIREARM_BULLET, FirearmBulletRenderer::new);
        entities.registerRenderer(ModEntities.METEOR, MeteorGeoRenderer::new);
        entities.registerRenderer(ModEntities.BLIZZARD_EFFECT, BlizzardEffectRenderer::new);
        entities.registerRenderer(ModEntities.WARRIOR_SKILL_EFFECT, WarriorSkillEffectRenderer::new);
        entities.registerRenderer(ModEntities.RIFT_WEAPON_EFFECT, RiftWeaponEffectRenderer::new);
        entities.registerRenderer(ModEntities.NEST_RIFT, NestRiftRenderer::new);
        entities.registerRenderer(ModEntities.FIVE_DOMAIN_PORTAL, FiveDomainPortalRenderer::new);
        entities.registerRenderer(ModEntities.NEST_CORE, NestCoreRenderer::new);
        entities.registerRenderer(ModEntities.NEST_ELITE, NestEliteRenderer::new);
        entities.registerRenderer(ModEntities.NEST_ELITE_BRUTE, NestEliteRenderer::new);
        entities.registerRenderer(ModEntities.NEST_ELITE_VOID_CASTER, NestEliteRenderer::new);
        entities.registerRenderer(ModEntities.NEST_ELITE_STORM_HUNTER, NestEliteRenderer::new);
        entities.registerRenderer(ModEntities.NEST_ELITE_FROST_GOLEM, NestEliteRenderer::new);
        entities.registerRenderer(ModEntities.FIVE_DOMAIN_GUARDIAN, FiveDomainGuardianRenderer::new);
        entities.registerRenderer(ModEntities.HUB_RAID_BOSS, HubRaidBossRenderer::new);
        entities.registerRenderer(ModEntities.ANCIENT_CAVE_LORD, AncientCaveLordRenderer::new);
        entities.registerRenderer(ModEntities.WORLD_BOSS_AVATAR, WorldBossAvatarRenderer::new);
        entities.registerRenderer(ModEntities.HUB_RAID_GUARD, HubRaidGuardRenderer::new);
        entities.register(modEventBus);

        var blocks = DependentDeferredRegister.createBlockEntityRenderers(YiCheDeRPG.MOD_ID);
        blocks.registerRenderer(ModBlockEntities.ALCHEMY_FURNACE, AlchemyFurnaceRenderer::new);
        blocks.registerRenderer(ModBlockEntities.HERB_ESSENCE_EXTRACTOR, HerbEssenceExtractorRenderer::new);
        blocks.registerRenderer(ModBlockEntities.SPIRIT_ENERGY_FURNACE, SpiritEnergyFurnaceRenderer::new);
        blocks.registerRenderer(ModBlockEntities.PSYNERGY_COMPRESSOR, PsynergyCompressorRenderer::new);
        blocks.registerRenderer(ModBlockEntities.SPIRIT_STONE_GRINDING_TABLE, SpiritStoneGrindingTableRenderer::new);
        blocks.registerRenderer(ModBlockEntities.SPIRIT_STONE_LIQUEFIER, context -> new com.yichede.yichederrpg.client.renderer.SpiritMachineRenderer<>(context, "spirit_stone_liquefier"));
        blocks.registerRenderer(ModBlockEntities.SPIRIT_ORE_WASHER, context -> new com.yichede.yichederrpg.client.renderer.SpiritMachineRenderer<>(context, "spirit_ore_washer"));
        blocks.registerRenderer(ModBlockEntities.SPIRIT_GATHERING_PLATFORM, SpiritGatheringPlatformRenderer::new);
        blocks.registerRenderer(ModBlockEntities.FIVE_DOMAIN_ALTAR, FiveDomainAltarRenderer::new);
        blocks.registerRenderer(ModBlockEntities.PSYNERGY_TELEPORT_ARRAY, PsynergyTeleportArrayRenderer::new);
        blocks.registerRenderer(ModBlockEntities.HUB_RAID_CORE, HubRaidCoreRenderer::new);
        blocks.registerRenderer(ModBlockEntities.CONDENSED_CHEST, CondensedChestRenderer::new);
        blocks.registerRenderer(ModBlockEntities.SPIRIT_FLUID_PIPE, SpiritFluidPipeRenderer::new);
        blocks.registerRenderer(ModBlockEntities.SPIRIT_FLUID_PUMP, SpiritFluidPumpRenderer::new);
        blocks.register(modEventBus);
    }

    private static void registerParticleProviders(IEventBus modEventBus) {
        var particles = DependentDeferredRegister.createParticleProviders(YiCheDeRPG.MOD_ID);
        particles.registerSpriteRegistration(ModParticles.RPG_SPARK,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.SPARK));
        particles.registerSpriteRegistration(ModParticles.RPG_ICE_SHARD,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.ICE_SHARD));
        particles.registerSpriteRegistration(ModParticles.RPG_VOID_MOTE,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.VOID_MOTE));
        particles.registerSpriteRegistration(ModParticles.RPG_EMBER,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.EMBER));
        particles.registerSpriteRegistration(ModParticles.RPG_SMOKE_WISP,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.SMOKE_WISP));
        particles.registerSpriteRegistration(ModParticles.RPG_SNOW_WISP,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.SNOW_WISP));
        particles.registerSpriteRegistration(ModParticles.RPG_LIGHTNING_SPARK,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.LIGHTNING_SPARK));
        particles.registerSpriteRegistration(ModParticles.RPG_EARTH_CHIP,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.EARTH_CHIP));
        particles.registerSpriteRegistration(ModParticles.RPG_HEAL_MOTE,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.HEAL_MOTE));
        particles.registerSpriteRegistration(ModParticles.RPG_POISON_MOTE,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.POISON_MOTE));
        particles.registerSpriteRegistration(ModParticles.RPG_ARCANE_MOTE,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.ARCANE_MOTE));
        particles.registerSpriteRegistration(ModParticles.RPG_WATER_DROP,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.WATER_DROP));
        particles.registerSpriteRegistration(ModParticles.RPG_STEAM_WISP,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.STEAM_WISP));
        particles.registerSpriteRegistration(ModParticles.RPG_BLOOD_MOTE,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.BLOOD_MOTE));
        particles.registerSpriteRegistration(ModParticles.RPG_HOLY_MOTE,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.HOLY_MOTE));
        particles.registerSpriteRegistration(ModParticles.RPG_WIND_SLIVER,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.WIND_SLIVER));
        particles.registerSpriteRegistration(ModParticles.RPG_METAL_SPARK,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.METAL_SPARK));
        particles.registerSpriteRegistration(ModParticles.RPG_LEAF_MOTE,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.LEAF_MOTE));
        particles.registerSpriteRegistration(ModParticles.RPG_RUNE_GLYPH,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.RUNE_GLYPH));
        particles.registerSpriteRegistration(ModParticles.RPG_SHOCKWAVE_RING,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.SHOCKWAVE_RING));
        particles.registerSpriteRegistration(ModParticles.RPG_SAND_DUST,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.SAND_DUST));
        particles.registerSpriteRegistration(ModParticles.RPG_ASH_FLAKE,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.ASH_FLAKE));
        particles.registerSpriteRegistration(ModParticles.RPG_STAR_MOTE,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.STAR_MOTE));
        particles.registerSpriteRegistration(ModParticles.RPG_MOON_MOTE,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.MOON_MOTE));
        particles.registerSpriteRegistration(ModParticles.RPG_SUN_FLARE,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.SUN_FLARE));
        particles.registerSpriteRegistration(ModParticles.RPG_SPIRIT_MOTE,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.SPIRIT_MOTE));
        particles.registerSpriteRegistration(ModParticles.RPG_QI_STREAM,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.QI_STREAM));
        particles.registerSpriteRegistration(ModParticles.RPG_SWORD_GLINT,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.SWORD_GLINT));
        particles.registerSpriteRegistration(ModParticles.RPG_BULLET_SPARK,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.BULLET_SPARK));
        particles.registerSpriteRegistration(ModParticles.RPG_LAVA_SPARK,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.LAVA_SPARK));
        particles.registerSpriteRegistration(ModParticles.RPG_FROST_MIST,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.FROST_MIST));
        particles.registerSpriteRegistration(ModParticles.RPG_SHADOW_WISP,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.SHADOW_WISP));
        particles.registerSpriteRegistration(ModParticles.RPG_CRYSTAL_SHARD,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.CRYSTAL_SHARD));
        particles.registerSpriteRegistration(ModParticles.RPG_PETAL_MOTE,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.PETAL_MOTE));
        particles.registerSpriteRegistration(ModParticles.RPG_BARRIER_SHARD,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.BARRIER_SHARD));
        particles.registerSpriteRegistration(ModParticles.RPG_CURSE_MOTE,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.CURSE_MOTE));
        particles.registerSpriteRegistration(ModParticles.RPG_GOLDEN_SPARK,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.GOLDEN_SPARK));
        particles.registerSpriteRegistration(ModParticles.RPG_SPATIAL_RIFT,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.SPATIAL_RIFT));
        particles.registerSpriteRegistration(ModParticles.RPG_IMPACT_DUST,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.IMPACT_DUST));
        particles.registerSpriteRegistration(ModParticles.RPG_BUBBLE_MOTE,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.BUBBLE_MOTE));
        particles.registerSpriteRegistration(ModParticles.RPG_MANA_SPARK,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.MANA_SPARK));
        particles.registerSpriteRegistration(ModParticles.RPG_SONIC_RING,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.SONIC_RING));
        particles.registerSpriteRegistration(ModParticles.RPG_KNIFE_FLASH,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.KNIFE_FLASH));
        particles.registerSpriteRegistration(ModParticles.RPG_ARROW_TRAIL,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.ARROW_TRAIL));
        particles.registerSpriteRegistration(ModParticles.RPG_GUARD_SPARK,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.GUARD_SPARK));
        particles.registerSpriteRegistration(ModParticles.RPG_HEAVY_SLASH,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.HEAVY_SLASH));
        particles.registerSpriteRegistration(ModParticles.RPG_LIGHT_SLASH,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.LIGHT_SLASH));
        particles.registerSpriteRegistration(ModParticles.RPG_TOTEM_GLOW,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.TOTEM_GLOW));
        particles.registerSpriteRegistration(ModParticles.RPG_LUCK_STAR,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.LUCK_STAR));
        particles.registerSpriteRegistration(ModParticles.RPG_SPIRIT_VEIN,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.SPIRIT_VEIN));
        particles.registerSpriteRegistration(ModParticles.RPG_ALCHEMY_BUBBLE,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.ALCHEMY_BUBBLE));
        particles.registerSpriteRegistration(ModParticles.RPG_TALISMAN_GLYPH,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.TALISMAN_GLYPH));
        particles.registerSpriteRegistration(ModParticles.RPG_PORTAL_SHARD,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.PORTAL_SHARD));
        particles.registerSpriteRegistration(ModParticles.RPG_CHAIN_LINK,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.CHAIN_LINK));
        particles.registerSpriteRegistration(ModParticles.RPG_SOUL_FLAME,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.SOUL_FLAME));
        particles.registerSpriteRegistration(ModParticles.RPG_SPORE_MOTE,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.SPORE_MOTE));
        particles.registerSpriteRegistration(ModParticles.RPG_BONE_SHARD,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.BONE_SHARD));
        particles.registerSpriteRegistration(ModParticles.RPG_WEB_THREAD,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.WEB_THREAD));
        particles.registerSpriteRegistration(ModParticles.RPG_DRAGON_FLAME,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.DRAGON_FLAME));
        particles.registerSpriteRegistration(ModParticles.RPG_DRAGON_SCALE,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.DRAGON_SCALE));
        particles.registerSpriteRegistration(ModParticles.RPG_METEOR_TRAIL,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.METEOR_TRAIL));
        particles.registerSpriteRegistration(ModParticles.RPG_THUNDER_ARC,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.THUNDER_ARC));
        particles.registerSpriteRegistration(ModParticles.RPG_ROCK_FRAGMENT,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.ROCK_FRAGMENT));
        particles.registerSpriteRegistration(ModParticles.RPG_BLOOD_DROP,
                sprites -> new RpgParticle.Provider(sprites, RpgParticle.Style.BLOOD_DROP));
        particles.register(modEventBus);
    }

    @SubscribeEvent
    public static void onContainerForeground(ScreenEvent.Render.Foreground event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)) return;
        // Foreground is posted after the container pose has been restored to screen space.
        for (Slot slot : screen.getMenu().slots) {
            if (!slot.isActive()) continue;
            ItemStack stack = slot.getItem();
            if (ItemDurabilityHandler.isBroken(stack)) {
                drawBrokenSlotOverlay(event.getGuiGraphics(), screen.getLeftPos() + slot.x, screen.getTopPos() + slot.y);
            }
        }
    }

    @SubscribeEvent
    public static void onHotbarRender(RenderHudLayerEvent.Post event) {
        if (!VanillaHudLayers.HOTBAR.equals(event.getName())) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || RpgClientBridge.hasScreen()) {
            return;
        }
        int baseX = mc.getWindow().getGuiScaledWidth() / 2 - 91;
        int y = mc.getWindow().getGuiScaledHeight() - 19;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (ItemDurabilityHandler.isBroken(stack)) {
                drawBrokenSlotOverlay(event.getGuiGraphics(), baseX + i * 20 + 3, y);
            }
        }
    }

    private static void drawBrokenSlotOverlay(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 16, y + 16, 0x66AA0000);
        graphics.fill(x, y, x + 16, y + 1, 0xFFFF4444);
        graphics.fill(x, y + 15, x + 16, y + 16, 0xFF660000);
        graphics.fill(x, y, x + 1, y + 16, 0xFFFF4444);
        graphics.fill(x + 15, y, x + 16, y + 16, 0xFF660000);
        graphics.drawCenteredString(Minecraft.getInstance().font, "!", x + 8, y + 4, 0xFFFF5555);
    }

    private static void drawBrokenSlotOverlay(GuiGraphicsExtractor graphics, int x, int y) {
        drawBrokenSlotOverlay(new GuiGraphics(graphics), x, y);
    }

    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!(event.getScreen() instanceof EnchantmentScreen screen)) return;
        if (!RPGConfig.INSTANCE.disableEnchantXpCost.get()) return;

        int mouseX = event.getGuiGraphics().mouseX();
        int mouseY = event.getGuiGraphics().mouseY();
        int leftPos = screen.getLeftPos();
        int topPos = screen.getTopPos();

        for (int i = 0; i < 3; i++) {
            int bx = leftPos + 60;
            int by = topPos + 14 + (19 * i);
            if (mouseX >= bx && mouseX <= bx + 108 && mouseY >= by && mouseY <= by + 19) {
                // 直接在滑鼠位置附近渲染文字提示 (作為 Tooltip 的補充)
                List<Component> extraLines = new ArrayList<>();
                extraLines.add(Component.translatable("tooltip.yichederrpg.enchant.extra_cost_title"));
                
                Component materialName = i == 0
                        ? Component.translatable("tooltip.yichederrpg.enchant.material_iron")
                        : i == 1
                                ? Component.translatable("tooltip.yichederrpg.enchant.material_gold")
                                : Component.translatable("tooltip.yichederrpg.enchant.material_diamond");
                Item item = i == 0 ? Items.IRON_INGOT : i == 1 ? Items.GOLD_INGOT : Items.DIAMOND;
                int req = i == 0 ? 3 : i == 1 ? 2 : 1;
                int owned = countInInventory(item);
                int lineColor = owned >= req ? 0x55FF55 : 0xFF5555;
                
                extraLines.add(Component.translatable("tooltip.yichederrpg.enchant.material_owned", materialName, owned).withStyle(style -> style.withColor(lineColor)));
                extraLines.add(Component.translatable("tooltip.yichederrpg.enchant.no_xp_cost"));
                
                int textX = leftPos + 174;
                int textY = by + 2;
                int panelWidth = 118;
                int panelHeight = 34;
                if (textX + panelWidth > mc.getWindow().getGuiScaledWidth() - 4) {
                    textX = leftPos - panelWidth - 6;
                }
                GuiGraphics graphics = new GuiGraphics(event.getGuiGraphics());
                graphics.fill(textX - 4, textY - 4, textX + panelWidth, textY + panelHeight, 0xDD120A18);
                graphics.fill(textX - 4, textY - 4, textX + panelWidth, textY - 3, 0xFF5A2A74);
                graphics.fill(textX - 4, textY + panelHeight - 1, textX + panelWidth, textY + panelHeight, 0xFF2A1238);
                for (Component line : extraLines) {
                    graphics.drawString(mc.font, line, textX, textY, 0xFFFFFF);
                    textY += 10;
                }
                break;
            }
        }
    }

    @SubscribeEvent
    public static void onInfuserScreenRender(ScreenEvent.Render.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!RPGConfig.INSTANCE.disableEnchantXpCost.get()) {
            return;
        }
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)
                || !(screen.getMenu() instanceof EnchantingInfuserMenuBridge infuserMenu)) {
            return;
        }
        if (mc.player == null || infuserMenu.yichederrpg$getEnchantableStack().isEmpty()) {
            return;
        }

        EnchantingInfuserCompat.CostBasis basis = EnchantingInfuserCompat.costBasis(
                infuserMenu.yichederrpg$getItemEnchantments(),
                infuserMenu.yichederrpg$getOriginalEnchantments());
        if (!basis.hasAnyChange()) {
            return;
        }

        EnchantingInfuserCompat.MaterialCost cost = EnchantingInfuserCompat.costFor(basis);
        int leftPos = screen.getLeftPos();
        int topPos = screen.getTopPos();
        int imageWidth = screen.getImageWidth();
        int panelWidth = 146;
        int panelHeight = 68;
        int x = leftPos + imageWidth + 6;
        if (x + panelWidth > mc.getWindow().getGuiScaledWidth() - 4) {
            x = leftPos - panelWidth - 6;
        }
        int y = topPos + 54;

        GuiGraphics graphics = new GuiGraphics(event.getGuiGraphics());
        drawEnchantCostPanel(graphics, mc, x, y, panelWidth, panelHeight);
        drawMaterialCostLine(graphics, mc, Items.IRON_INGOT, cost.iron(), x, y + 12);
        drawMaterialCostLine(graphics, mc, Items.GOLD_INGOT, cost.gold(), x, y + 22);
        drawMaterialCostLine(graphics, mc, Items.DIAMOND, cost.diamond(), x, y + 32);
        drawMaterialCostLine(graphics, mc, Items.LAPIS_LAZULI, cost.lapis(), x, y + 42);
        graphics.drawString(mc.font, Component.literal("不再扣除經驗等級"), x, y + 54, 0xFFE6D6FF);
    }

    private static void drawEnchantCostPanel(GuiGraphics graphics, Minecraft mc, int x, int y, int width, int height) {
        graphics.fill(x - 4, y - 4, x + width, y + height, 0xDD120A18);
        graphics.fill(x - 4, y - 4, x + width, y - 3, 0xFF5A2A74);
        graphics.fill(x - 4, y + height - 1, x + width, y + height, 0xFF2A1238);
        graphics.drawString(mc.font, Component.literal("RPG 額外材料"), x, y, 0xFFFFD37A);
    }

    private static void drawMaterialCostLine(GuiGraphics graphics, Minecraft mc, Item item, int required, int x, int y) {
        int owned = countInInventory(item);
        int color = owned >= required ? 0xFF66FF88 : 0xFFFF6670;
        Component line = Component.empty()
                .append(Component.translatable(item.getDescriptionId()))
                .append(Component.literal(" x" + required + "（持有：" + owned + "）"));
        graphics.drawString(mc.font, line, x, y, color);
    }

    private static int countInInventory(Item item) {
        var player = Minecraft.getInstance().player;
        if (player == null) return 0;
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            var stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.is(item)) count += stack.getCount();
        }
        return count;
    }
}
