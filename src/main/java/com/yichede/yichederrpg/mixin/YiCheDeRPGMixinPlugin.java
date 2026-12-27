package com.yichede.yichederrpg.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public class YiCheDeRPGMixinPlugin implements IMixinConfigPlugin {

    private static final String ENCHANTING_INFUSER_MENU = "fuzs.enchantinginfuser.common.world.inventory.InfuserMenu";
    private static final String IRON_CHEST_MENU = "com.progwml6.ironchest.common.inventory.IronChestMenu";
    private static final String LAMB_DYNAMIC_LIGHTS = "dev.lambdaurora.lambdynlights.LambDynLights";
    private static final String INVENTORY_ESSENTIALS_IGNORES = "net.blay09.mods.inventoryessentials.InventoryEssentialsIgnores";
    private static final String INVENTORY_PROFILES_SLOT_HINTS = "org.anti_ad.mc.ipnext.integration.SlotIntegrationHints";
    private static final String INVENTORY_PROFILES_CRAFT_MONITOR = "org.anti_ad.mc.ipnext.event.ContinuousCraftingHandler$Monitor";

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith("EnchantingInfuserMenuMixin")) {
            return isClassPresent(ENCHANTING_INFUSER_MENU);
        }
        if (mixinClassName.endsWith("IronChestMenuSpaceRingMixin")) {
            return isClassPresent(IRON_CHEST_MENU);
        }
        if (mixinClassName.endsWith("LambDynamicLightsAccessoryMixin")) {
            return isClassPresent(LAMB_DYNAMIC_LIGHTS);
        }
        if (mixinClassName.endsWith("InventoryEssentialsSpaceRingIgnoreMixin")) {
            return isClassPresent(INVENTORY_ESSENTIALS_IGNORES);
        }
        if (mixinClassName.endsWith("InventoryProfilesNextSpaceRingIgnoreMixin")) {
            return isClassPresent(INVENTORY_PROFILES_SLOT_HINTS);
        }
        if (mixinClassName.endsWith("InventoryProfilesNextContinuousCraftingMixin")) {
            return isClassPresent(INVENTORY_PROFILES_CRAFT_MONITOR);
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    private static boolean isClassPresent(String className) {
        String resourcePath = className.replace('.', '/') + ".class";
        return YiCheDeRPGMixinPlugin.class.getClassLoader().getResource(resourcePath) != null;
    }
}
