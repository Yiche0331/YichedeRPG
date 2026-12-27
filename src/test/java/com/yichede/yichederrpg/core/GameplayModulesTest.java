package com.yichede.yichederrpg.core;

import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.api.RemoteMenuAccess;
import com.yichede.yichederrpg.dimension.DimensionEventHandler;
import com.yichede.yichederrpg.dungeon.*;
import com.yichede.yichederrpg.equipment.WorldBossEquipmentEffectHandler;
import com.yichede.yichederrpg.machine.PipeNetworkAPI;
import com.yichede.yichederrpg.machine.WorkshopEnergy;
import com.yichede.yichederrpg.spiritpool.SpiritPoolProtectionHandler;
import com.yichede.yichederrpg.spiritvein.SpiritVeinNodeProtectionHandler;
import com.yichede.yichederrpg.spiritvein.SpiritVeinVillageScanner;
import com.yichede.yichederrpg.storage.CondensedChestUpgradeHandler;
import com.yichede.yichederrpg.warship.MaintenanceRegressionTest;
import com.yichede.yichederrpg.warship.WarshipEvents;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Exercises production modules on the NeoForge game bus in a separate JVM, with no game or saves. */
public final class GameplayModulesTest {
    public static void main(String[] args) throws Exception {
        MaintenanceRegressionTest.bootstrapRegistries();
        NeoForge.EVENT_BUS.start();
        // This bus exposes no inspection API. Read the actual registrations only in this test.
        var field = NeoForge.EVENT_BUS.getClass().getDeclaredField("listeners");
        field.setAccessible(true);
        var handlers = (Map<?, ?>) field.get(NeoForge.EVENT_BUS);
        var baseline = Set.copyOf(handlers.keySet());
        checkPriority(DungeonSessionEvents.class, "guardDamage", LivingIncomingDamageEvent.class, EventPriority.HIGHEST);
        checkPriority(DungeonSessionEvents.class, "damage", LivingIncomingDamageEvent.class, EventPriority.LOW);
        checkPriority(WorldBossEquipmentEffectHandler.class, "onIncomingDamage", LivingIncomingDamageEvent.class, EventPriority.LOWEST);
        checkPriority(DungeonSessionEvents.class, "interact", PlayerInteractEvent.RightClickBlock.class, EventPriority.HIGHEST);
        checkPriority(CondensedChestUpgradeHandler.class, "onRightClickBlock", PlayerInteractEvent.RightClickBlock.class, EventPriority.HIGH);
        var catalog = new ModuleManager();
        var ids = catalog.getLoadOrder();
        var entries = catalog.getModules();
        require(ids.size() == 14 && ids.indexOf("dimensions") < ids.indexOf("dungeons")
                && ids.indexOf("workshop") < ids.indexOf("warships"), "catalog");
        for (String id : List.of("dungeons", "workshop", "warships")) {
            require(Arrays.asList(entries.get(id).getDependencies()).contains("dimensions"), id + " missing dimensions");
        }
        require(Arrays.asList(entries.get("warships").getDependencies()).containsAll(List.of("parties", "workshop")),
                "warships must wait for parties and workshop");
        checkStopped(catalog, handlers, baseline);
        PipeNetworkAPI previous = null;
        RemoteMenuAccess previousMenus = null;
        Object previousScanner = null;
        for (int pass = 0; pass < 2; pass++) {
            catalog.loadAllModules();
            catalog.loadAllModules();
            require(catalog.getLoadedModuleIds().equals(ids) && RPGSystemAPI.isLoaded(), "not fully loaded");
            var pipes = PipeNetworkAPI.current().orElseThrow();
            require(previous != pipes, "stale pipe manager after reload");
            previous = pipes;
            var menus = RemoteMenuAccess.current().orElseThrow();
            require(menus != previousMenus && !menus.manages(null), "stale session service or unbound level");
            previousMenus = menus;
            var shipHandlers = handlers.keySet().stream().filter(WarshipEvents.class::isInstance).toList();
            require(shipHandlers.size() == 1, "warship handler count");
            var scanners = handlers.keySet().stream().filter(SpiritVeinVillageScanner.class::isInstance).toList();
            require(scanners.size() == 1 && scanners.getFirst() != previousScanner, "stale or missing spirit vein scanner");
            previousScanner = scanners.getFirst();
            for (Object owner : List.of(DimensionEventHandler.class, DungeonSessionEvents.class,
                    DungeonEventHandler.class, DungeonMiningLootHandler.class, LootChestInteractionHandler.class,
                    RiftGuardianCombatRules.class, pipes, shipHandlers.getFirst(), previousScanner,
                    SpiritPoolProtectionHandler.class, SpiritVeinNodeProtectionHandler.class, CondensedChestUpgradeHandler.class)) {
                Class<?> type = owner instanceof Class<?> cls ? cls : owner.getClass();
                require(!type.isAnnotationPresent(EventBusSubscriber.class), "double subscriber " + type);
                long count = Arrays.stream(type.getDeclaredMethods())
                        .filter(method -> method.isAnnotationPresent(SubscribeEvent.class)).count();
                require(handlers.get(owner) instanceof List<?> actual && count > 0 && actual.size() == count,
                        "missing or duplicate handlers for " + type);
            }
            require(WorkshopEnergy.current().isPresent() && RemoteMenuAccess.current().isPresent(), "missing services");
            require(DungeonAPI.get().ancientCaves() != null && DungeonAPI.get().rewards() != null, "dungeon services");
            catalog.unloadAllModules();
            checkStopped(catalog, handlers, baseline);
        }
        // Reject a late module only after the three new production modules have published their services.
        catalog.registerModule(new IRPGModule() {
            @Override public String getModuleId() { return "failed_after_warships"; }
            @Override public void onLoad() {
                require(RemoteMenuAccess.current().isPresent(), "late failure ran too early");
                throw new IllegalStateException("simulated failure");
            }
        });
        try {
            catalog.loadAllModules();
            throw new AssertionError("failed startup was accepted");
        } catch (IllegalStateException expected) {
            require(expected.getMessage().contains("failed_after_warships") && expected.getSuppressed().length == 0,
                    "unexpected rollback failure " + expected);
        }
        checkStopped(catalog, handlers, baseline);
        System.out.println("PASS: 14 production modules, bus ownership, two load/unload cycles and late failure rollback.");
    }

    private static void checkPriority(Class<?> owner, String name, Class<?> event, EventPriority expected)
            throws ReflectiveOperationException {
        var annotation = owner.getDeclaredMethod(name, event).getAnnotation(SubscribeEvent.class);
        require(annotation != null && !annotation.receiveCanceled() && annotation.priority() == expected,
                "dungeon guard ordering or cancellation changed: " + owner.getSimpleName() + "." + name);
    }

    private static void checkStopped(ModuleManager manager, Map<?, ?> handlers, Set<?> baseline) {
        require(manager.getLoadedModuleIds().isEmpty() && !RPGSystemAPI.isLoaded(), "manager still active");
        require(handlers.keySet().equals(baseline), "leaked game bus registrations: " + handlers.keySet());
        require(PipeNetworkAPI.current().isEmpty() && WorkshopEnergy.current().isEmpty()
                && RemoteMenuAccess.current().isEmpty() && RPGSystemAPI.getAPI(DungeonAPI.class).isEmpty(),
                "leaked feature API");
    }

    private static void require(boolean ok, String detail) {
        if (!ok) throw new AssertionError(detail);
    }
}
