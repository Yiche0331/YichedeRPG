package com.yichede.yichederrpg.client;

import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

public final class AccessoryDynamicLightCompat {

    private static boolean attempted;

    private AccessoryDynamicLightCompat() {
    }

    public static void register() {
        if (attempted) {
            return;
        }
        attempted = true;

        try {
            Class<?> handlerType = Class.forName("dev.lambdaurora.lambdynlights.api.DynamicLightHandler");
            Class<?> handlersType = Class.forName("dev.lambdaurora.lambdynlights.api.DynamicLightHandlers");
            Method register = handlersType.getMethod("registerDynamicLightHandler", EntityType.class, handlerType);
            Object handler = Proxy.newProxyInstance(
                    AccessoryDynamicLightCompat.class.getClassLoader(),
                    new Class<?>[]{handlerType},
                    new PlayerLightInvocationHandler()
            );
            register.invoke(null, EntityTypes.PLAYER, handler);
            YiCheDeRPG.LOGGER.info("Registered accessory lantern dynamic light compatibility.");
        } catch (ClassNotFoundException ignored) {
            YiCheDeRPG.LOGGER.debug("No legacy LambDynamicLights/RyoamicLights handler API found; using resource/mixin compatibility when available.");
        } catch (Throwable throwable) {
            YiCheDeRPG.LOGGER.warn("Failed to register accessory lantern dynamic light compatibility.", throwable);
        }
    }

    private static final class PlayerLightInvocationHandler implements InvocationHandler {
        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            String name = method.getName();
            if ("getLuminance".equals(name) && args != null && args.length == 1 && args[0] instanceof Player player) {
                return luminanceFor(player);
            }
            if ("isWaterSensitive".equals(name)) {
                return false;
            }
            if ("toString".equals(name)) {
                return "YiCheDeRPG accessory lantern dynamic light handler";
            }
            if ("hashCode".equals(name)) {
                return System.identityHashCode(proxy);
            }
            if ("equals".equals(name)) {
                return proxy == (args == null ? null : args[0]);
            }
            return defaultValue(method.getReturnType());
        }

        private int luminanceFor(Player player) {
            return AccessoryLightClientData.getForPlayer(player);
        }

        private Object defaultValue(Class<?> returnType) {
            if (returnType == Boolean.TYPE) {
                return false;
            }
            if (returnType == Integer.TYPE) {
                return 0;
            }
            return null;
        }
    }
}
