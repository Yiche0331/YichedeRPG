package com.yichede.yichederrpg.accessory;

import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class AccessoryEffectHelper {

    private static final Pattern PERCENT_PATTERN = Pattern.compile("([+-]?\\d+(?:\\.\\d+)?)\\s*%");
    private static final Pattern FLAT_PATTERN = Pattern.compile("([+-]?\\d+(?:\\.\\d+)?)");
    private static final long CACHE_TTL_TICKS = 20L * 60L;
    private static final int CACHE_CLEANUP_INTERVAL = 40;
    private static final Map<UUID, CachedEffects> PLAYER_EFFECT_CACHE = new ConcurrentHashMap<>();
    private static final ParsedBonuses EMPTY_BONUSES = new ParsedBonuses();

    private AccessoryEffectHelper() {
    }

    public static double getBowDamageBonusPercent(Player player) {
        return getCachedEffects(player).rangedDamagePercent;
    }

    public static double getRangedDamageFlatBonus(Player player) {
        return getCachedEffects(player).rangedDamageFlat;
    }

    public static double getBowDrawSpeedBonusPercent(Player player) {
        return getCachedEffects(player).bowDrawSpeedPercent;
    }

    public static double getMeleeDamageBonusPercent(Player player) {
        return getCachedEffects(player).meleeDamagePercent;
    }

    public static double getMagicDamageBonusPercent(Player player) {
        return getCachedEffects(player).magicDamagePercent;
    }

    public static double getCritRateBonusPercent(Player player) {
        return getCachedEffects(player).critRatePercent;
    }

    public static double getMaxHealthPercentBonus(Player player) {
        return getCachedEffects(player).maxHealthPercent;
    }

    public static double getMaxHealthFlatBonus(Player player) {
        return getCachedEffects(player).maxHealthFlat;
    }

    private static CachedEffects getCachedEffects(Player player) {
        long nowTick = player.level().getGameTime();
        UUID playerId = player.getUUID();
        List<ItemStack> stacks = collectAccessoryStacks(player);
        int fingerprint = computeAccessoryFingerprint(stacks);

        CachedEffects cached = PLAYER_EFFECT_CACHE.get(playerId);
        if (cached != null) {
            cached.lastAccessTick = nowTick;
            if (cached.fingerprint == fingerprint) {
                return cached;
            }
        }

        CachedEffects recalculated = calculateEffects(stacks, fingerprint, nowTick);
        PLAYER_EFFECT_CACHE.put(playerId, recalculated);

        if ((player.tickCount % CACHE_CLEANUP_INTERVAL) == 0) {
            cleanupExpiredCache(nowTick);
        }

        return recalculated;
    }

    private static int computeAccessoryFingerprint(List<ItemStack> stacks) {
        int hash = 1;
        for (ItemStack stack : stacks) {
            hash = 31 * hash + stack.hashCode();
        }
        return hash;
    }

    private static CachedEffects calculateEffects(List<ItemStack> stacks, int fingerprint, long nowTick) {
        CachedEffects effects = new CachedEffects();
        effects.fingerprint = fingerprint;
        effects.lastAccessTick = nowTick;

        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) {
                continue;
            }

            ParsedBonuses bonuses = analyzeItemStack(stack);
            effects.rangedDamagePercent += bonuses.rangedDamagePercent;
            effects.rangedDamageFlat += bonuses.rangedDamageFlat;
            effects.bowDrawSpeedPercent += bonuses.bowDrawSpeedPercent;
            effects.meleeDamagePercent += bonuses.meleeDamagePercent;
            effects.magicDamagePercent += bonuses.magicDamagePercent;
            effects.critRatePercent += bonuses.critRatePercent;
            effects.maxHealthPercent += bonuses.maxHealthPercent;
            effects.maxHealthFlat += bonuses.maxHealthFlat;
        }

        if (hasActiveSet(stacks, AccessoryDefinition.SET_WINDPIERCER)) {
            effects.bowDrawSpeedPercent += 20.0;
        }

        return effects;
    }

    public static ParsedBonuses analyzeItemStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return EMPTY_BONUSES;
        }
        OptionalAccessoryBonuses accessoryBonuses = getDirectAccessoryBonuses(stack);
        if (accessoryBonuses.hasDefinition()) {
            return accessoryBonuses.bonuses();
        }
        if (!isWhitelistedExternalSource(stack)) {
            return EMPTY_BONUSES;
        }

        List<String> lines = collectSearchLines(stack);
        if (lines.isEmpty()) {
            return EMPTY_BONUSES;
        }

        ParsedBonuses bonuses = new ParsedBonuses();
        for (String line : lines) {
            String lower = line.toLowerCase(Locale.ROOT);
            boolean ranged = isRangedDamageLine(lower);
            boolean bowDraw = isBowDrawSpeedLine(lower);
            boolean melee = isMeleeDamageLine(lower);
            boolean magic = isMagicDamageLine(lower);
            boolean crit = isCritRateLine(lower);
            boolean health = isHealthLine(lower);

            if (!ranged && !bowDraw && !melee && !magic && !crit && !health) {
                continue;
            }

            NumberPair sums = extractNumberSums(line);

            if (ranged) {
                bonuses.rangedDamagePercent += sums.percent;
                bonuses.rangedDamageFlat += sums.flat;
            }
            if (bowDraw) {
                bonuses.bowDrawSpeedPercent += sums.percent;
            }
            if (melee) {
                bonuses.meleeDamagePercent += sums.percent;
            }
            if (magic) {
                bonuses.magicDamagePercent += sums.percent;
            }
            if (crit) {
                bonuses.critRatePercent += sums.percent;
            }
            if (health) {
                bonuses.maxHealthPercent += sums.percent;
                bonuses.maxHealthFlat += sums.flat;
            }
        }
        return bonuses;
    }

    private static OptionalAccessoryBonuses getDirectAccessoryBonuses(ItemStack stack) {
        return AccessoryDefinition.fromStack(stack)
                .map(definition -> {
                    ParsedBonuses bonuses = new ParsedBonuses();
                    bonuses.rangedDamagePercent += definition.rangedDamagePercent();
                    bonuses.bowDrawSpeedPercent += definition.bowDrawSpeedPercent();
                    return new OptionalAccessoryBonuses(true, bonuses);
                })
                .orElseGet(() -> new OptionalAccessoryBonuses(false, EMPTY_BONUSES));
    }

    private static boolean hasActiveSet(List<ItemStack> stacks, String setId) {
        boolean ring = false;
        boolean necklace = false;
        for (ItemStack stack : stacks) {
            var definition = AccessoryDefinition.fromStack(stack);
            if (definition.isEmpty() || !setId.equals(definition.get().setId())) {
                continue;
            }
            if (definition.get().slotType() == AccessoryDefinition.SlotType.RING) {
                ring = true;
            } else if (definition.get().slotType() == AccessoryDefinition.SlotType.NECKLACE) {
                necklace = true;
            }
        }
        return ring && necklace;
    }

    private static NumberPair extractNumberSums(String line) {
        double percent = 0.0;
        double flat = 0.0;

        Matcher percentMatcher = PERCENT_PATTERN.matcher(line);
        while (percentMatcher.find()) {
            try {
                percent += parseSignedDouble(percentMatcher.group(1));
            } catch (NumberFormatException ignored) {
            }
        }

        Matcher flatMatcher = FLAT_PATTERN.matcher(line);
        while (flatMatcher.find()) {
            if (isPercentNumber(line, flatMatcher.end())) {
                continue;
            }
            try {
                flat += parseSignedDouble(flatMatcher.group(1));
            } catch (NumberFormatException ignored) {
            }
        }

        return new NumberPair(percent, flat);
    }

    private static boolean isPercentNumber(String line, int numberEnd) {
        int index = numberEnd;
        while (index < line.length() && Character.isWhitespace(line.charAt(index))) {
            index++;
        }
        return index < line.length() && line.charAt(index) == '%';
    }

    private static double parseSignedDouble(String raw) {
        return Double.parseDouble(raw.replace("+", "").trim());
    }

    private record NumberPair(double percent, double flat) {
    }

    private record OptionalAccessoryBonuses(boolean hasDefinition, ParsedBonuses bonuses) {
    }

    private static boolean isWhitelistedExternalSource(ItemStack stack) {
        Identifier itemId = RpgRegistryBridge.itemId(stack.getItem());
        if (itemId == null) {
            return false;
        }
        String namespace = itemId.getNamespace().toLowerCase(Locale.ROOT);
        List<? extends String> whitelist = RPGConfig.INSTANCE.externalAccessoryEffectModWhitelist.get();
        if (whitelist == null || whitelist.isEmpty()) {
            return true;
        }
        for (String entry : whitelist) {
            if (entry == null) {
                continue;
            }
            if (namespace.equals(entry.trim().toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private static void cleanupExpiredCache(long nowTick) {
        PLAYER_EFFECT_CACHE.entrySet().removeIf(entry -> nowTick - entry.getValue().lastAccessTick > CACHE_TTL_TICKS);
    }

    private static final class CachedEffects {
        private int fingerprint;
        private long lastAccessTick;
        private double rangedDamagePercent;
        private double rangedDamageFlat;
        private double bowDrawSpeedPercent;
        private double meleeDamagePercent;
        private double magicDamagePercent;
        private double critRatePercent;
        private double maxHealthPercent;
        private double maxHealthFlat;
    }

    public static final class ParsedBonuses {
        public double rangedDamagePercent;
        public double rangedDamageFlat;
        public double bowDrawSpeedPercent;
        public double meleeDamagePercent;
        public double magicDamagePercent;
        public double critRatePercent;
        public double maxHealthPercent;
        public double maxHealthFlat;

        public boolean hasAnyBonus() {
            return rangedDamagePercent != 0.0
                    || rangedDamageFlat != 0.0
                    || bowDrawSpeedPercent != 0.0
                    || meleeDamagePercent != 0.0
                    || magicDamagePercent != 0.0
                    || critRatePercent != 0.0
                    || maxHealthPercent != 0.0
                    || maxHealthFlat != 0.0;
        }
    }

    private static boolean isRangedDamageLine(String line) {
        return (line.contains("bow") || line.contains("ranged") || line.contains("projectile")
                || line.contains("gun") || line.contains("firearm") || line.contains("bullet")
                || line.contains("laser") || line.contains("ray"))
                && (line.contains("damage") || line.contains("dmg"));
    }


    private static boolean isBowDrawSpeedLine(String line) {
        return line.contains("弓拉弦速度")
                || line.contains("拉弦速度")
                || line.contains("弓蓄力速度")
                || line.contains("蓄力速度")
                || ((line.contains("bow") || line.contains("draw") || line.contains("charge"))
                    && (line.contains("speed") || line.contains("quick") || line.contains("haste")));
    }

    private static boolean isMeleeDamageLine(String line) {
        return (line.contains("melee") || line.contains("physical") || line.contains("近戰") || line.contains("物理"))
                && (line.contains("damage") || line.contains("attack") || line.contains("傷害") || line.contains("攻擊"));
    }

    private static boolean isMagicDamageLine(String line) {
        return (line.contains("magic") || line.contains("spell") || line.contains("element")
                || line.contains("魔法") || line.contains("法術") || line.contains("元素"))
                && (line.contains("damage") || line.contains("attack") || line.contains("傷害") || line.contains("攻擊"));
    }

    private static boolean isCritRateLine(String line) {
        return (line.contains("crit") || line.contains("critical") || line.contains("暴擊") || line.contains("爆擊"))
                && (line.contains("rate") || line.contains("chance") || line.contains("機率"));
    }
    private static boolean isHealthLine(String line) {
        return line.contains("health") || line.contains("max health") || line.contains("hp")
                || line.contains("life");
    }

    private static List<ItemStack> collectAccessoryStacks(Player player) {
        List<ItemStack> result = new ArrayList<>();

        AccessoryContainer container = RpgPlayerBridge.accessories(player);
        for (int slot = 0; slot < AccessoryContainer.SLOT_COUNT; slot++) {
            ItemStack stack = container.getItem(slot);
            if (!stack.isEmpty()) {
                result.add(stack);
            }
        }

        collectCuriosStacksReflectively(player, result);
        return result;
    }

    private static void collectCuriosStacksReflectively(Player player, List<ItemStack> out) {
        try {
            Class<?> curiosApiClass = Class.forName("top.theillusivec4.curios.api.CuriosApi");
            Method getCuriosInventory = curiosApiClass.getMethod("getCuriosInventory", Player.class);
            Object optionalInventory = getCuriosInventory.invoke(null, player);
            Object inventory = unwrapOptionalLike(optionalInventory);
            if (inventory == null) {
                return;
            }

            Object curiosMap = invokeNoArg(inventory, "getCurios");
            if (curiosMap instanceof Map<?, ?> map) {
                for (Object handler : map.values()) {
                    collectStacksFromHandler(handler, out);
                }
            } else {
                collectStacksFromHandler(inventory, out);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void collectStacksFromHandler(Object handler, List<ItemStack> out) {
        if (handler == null) {
            return;
        }

        Object unwrapped = unwrapMapEntryValue(handler);
        Object stacks = invokeNoArg(unwrapped, "getStacks");
        if (stacks == null) {
            stacks = unwrapped;
        }

        Integer slots = (Integer) invokeNoArg(stacks, "getSlots");
        if (slots != null && slots > 0) {
            for (int i = 0; i < slots; i++) {
                ItemStack stack = (ItemStack) invokeWithInt(stacks, "getStackInSlot", i);
                if (stack != null && !stack.isEmpty()) {
                    out.add(stack);
                }
            }
            return;
        }

        if (stacks instanceof Collection<?> collection) {
            for (Object element : collection) {
                if (element instanceof ItemStack stack && !stack.isEmpty()) {
                    out.add(stack);
                }
            }
        }
    }

    private static Object unwrapMapEntryValue(Object maybeEntryValue) {
        if (maybeEntryValue == null) {
            return null;
        }
        Object maybeRight = invokeNoArg(maybeEntryValue, "getRight");
        if (maybeRight != null) {
            return maybeRight;
        }
        Object maybeSecond = invokeNoArg(maybeEntryValue, "getSecond");
        if (maybeSecond != null) {
            return maybeSecond;
        }
        return maybeEntryValue;
    }

    private static Object unwrapOptionalLike(Object value) {
        if (value == null) {
            return null;
        }

        Object resolved = invokeNoArg(value, "orElse", Object.class, null);
        if (resolved != null) {
            return resolved;
        }

        Object optional = invokeNoArg(value, "resolve");
        if (optional != null && optional != value) {
            Object inner = unwrapOptionalLike(optional);
            if (inner != null) {
                return inner;
            }
        }

        Boolean present = (Boolean) invokeNoArg(value, "isPresent");
        if (present != null && present) {
            Object got = invokeNoArg(value, "get");
            if (got != null) {
                return got;
            }
        }

        try {
            Field valueField = value.getClass().getDeclaredField("value");
            valueField.setAccessible(true);
            Object raw = valueField.get(value);
            if (raw != null) {
                return raw;
            }
        } catch (Throwable ignored) {
        }

        return value;
    }

    private static Object invokeNoArg(Object target, String methodName) {
        if (target == null) {
            return null;
        }
        try {
            Method method = target.getClass().getMethod(methodName);
            return method.invoke(target);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Object invokeNoArg(Object target, String methodName, Class<?> paramType, Object arg) {
        if (target == null) {
            return null;
        }
        try {
            Method method = target.getClass().getMethod(methodName, paramType);
            return method.invoke(target, arg);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Object invokeWithInt(Object target, String methodName, int value) {
        if (target == null) {
            return null;
        }
        try {
            Method method = target.getClass().getMethod(methodName, int.class);
            return method.invoke(target, value);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static List<String> collectSearchLines(ItemStack stack) {
        List<String> lines = new ArrayList<>();

        Component hoverName = stack.getHoverName();
        if (hoverName != null) {
            lines.add(hoverName.getString());
        }

        Identifier id = RpgRegistryBridge.itemId(stack.getItem());
        if (id != null) {
            lines.add(id.toString());
            lines.add(id.getPath());
        }

        Object lore = stack.get(DataComponents.LORE);
        if (lore != null) {
            extractLoreLinesByReflection(lore, lines);
        }

        return lines;
    }

    private static void extractLoreLinesByReflection(Object lore, List<String> out) {
        for (String methodName : List.of("lines", "styledLines", "value")) {
            try {
                Method method = lore.getClass().getMethod(methodName);
                Object value = method.invoke(lore);
                appendExtracted(value, out);
            } catch (Exception ignored) {
            }
        }
    }

    private static void appendExtracted(Object value, List<String> out) {
        if (value == null) {
            return;
        }
        if (value instanceof Component component) {
            out.add(component.getString());
            return;
        }
        if (value instanceof List<?> list) {
            for (Object element : list) {
                appendExtracted(element, out);
            }
            return;
        }
        out.add(String.valueOf(value));
    }
}
