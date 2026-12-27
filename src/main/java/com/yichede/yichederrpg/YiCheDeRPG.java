package com.yichede.yichederrpg;

import com.yichede.yichederrpg.client.ClientSetup;
import com.yichede.yichederrpg.client.keybind.ModKeyBindings;
import com.yichede.yichederrpg.chaos.ChaosDaoFruitDropHighlighter;
import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.core.ContentBootstrap;
import com.yichede.yichederrpg.core.ModuleManager;
import com.yichede.yichederrpg.event.CommonEvents;
import com.yichede.yichederrpg.network.ModNetworking;
import com.yichede.yichederrpg.warship.WarshipEvents;
import com.yichede.yichederrpg.warship.network.WarshipNetworking;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(YiCheDeRPG.MOD_ID)
public class YiCheDeRPG {

    public static final String MOD_ID = "yichederrpg";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static YiCheDeRPG instance;
    private final ModuleManager moduleManager;

    public YiCheDeRPG(IEventBus modEventBus, ModContainer modContainer) {
        instance = this;

        LOGGER.info("==============================================");
        LOGGER.info("  YiCheDe RPG System - 初始化中...");
        LOGGER.info("  YichedeRPG {}", modContainer.getModInfo().getVersion());
        LOGGER.info("==============================================");

        // 註冊配置
        modContainer.registerConfig(ModConfig.Type.LOCAL, RPGConfig.SPEC, "yichederrpg-common.toml");
        modContainer.registerConfig(ModConfig.Type.LOCAL, com.yichede.yichederrpg.dungeon.DungeonConfig.SPEC, "yichederrpg-dungeons.toml");

        // 註冊所有 Registry
        ContentBootstrap.register(modEventBus);

        // 初始化模組管理器
        moduleManager = new ModuleManager();

        // 註冊 Mod 事件
        modEventBus.addListener(this::commonSetup);

        // 註冊客戶端事件（僅客戶端）
        if (FMLEnvironment.getDist().isClient()) {
            com.yichede.yichederrpg.client.ClientModEvents.registerClientRegistries(modEventBus);
            com.yichede.yichederrpg.warship.client.WarshipClientEvents.registerClientRegistries(modEventBus);
            modEventBus.addListener(ModKeyBindings::registerKeyMappings);
            // ClientModEvents 已改為 @EventBusSubscriber（會自動掛到對應的 event bus），
            // HUD 事件由訂閱器處理，這裡不可重複註冊。
            modEventBus.register(ClientSetup.class);
        }

        // ⭐ 註冊網路封包處理器（MOD 事件）
        modEventBus.register(ModNetworking.class);
        modEventBus.register(WarshipNetworking.class);

        // 註冊遊戲事件處理器（通用事件、戰利品、NPC 等）
        registerEventHandlers();

        LOGGER.info("YiCheDe RPG System - 註冊完成！");
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            LOGGER.info("YiCheDe RPG System - 通用設置...");
            // 移除原版 MAX_HEALTH 1024 上限，使用設定檔的數值
            double healthCap = RPGConfig.INSTANCE.monsterMaxHealthCap.get();
            com.yichede.yichederrpg.attribute.AttributeRangePatcher.expandMaxHealth(healthCap);
            moduleManager.loadAllModules();
            LOGGER.info("YiCheDe RPG System - 通用設置完成！");
        });
    }

    private void registerEventHandlers() {
        LOGGER.info("註冊事件處理器...");

        // 通用事件
        NeoForge.EVENT_BUS.register(new CommonEvents());
        NeoForge.EVENT_BUS.register(new ChaosDaoFruitDropHighlighter());
        NeoForge.EVENT_BUS.register(WarshipEvents.class);

        // ⭐ 診斷工具（用於調試）
        NeoForge.EVENT_BUS.register(com.yichede.yichederrpg.debug.RPGSystemDiagnostics.class);

        LOGGER.info("所有事件處理器註冊完成！");
    }

    public static YiCheDeRPG getInstance() {
        return instance;
    }

    public ModuleManager getModuleManager() {
        return moduleManager;
    }
}
