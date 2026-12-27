package com.yichede.yichederrpg.client.gui;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.config.RPGConfig;
import com.yichede.yichederrpg.equipment.EquipmentProgression;
import com.yichede.yichederrpg.entity.FiveDomainGuardianEntity;
import com.yichede.yichederrpg.entity.HubRaidBossEntity;
import com.yichede.yichederrpg.monster.client.MonsterClientData;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import com.yichede.yichederrpg.client.gui.GuiGraphics;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

@SuppressWarnings("nullness")
public class MobTargetOverlay {

    public static final Identifier TARGET_LAYER = Identifier.fromNamespaceAndPath(
            YiCheDeRPG.MOD_ID, "mob_target");

    private static final int MAX_DISTANCE = 32;
    private static final int CARD_W = 220;
    private static final int CARD_H = 28;
    private static final int BAR_H = 9;
    private static final int PAD = 6;
    // 基準位置（再加上 BossBar 佔用高度自動下推）
    private static final int BASE_Y = 10;
    // 每條 BossBar 保守估算的垂直占用（含名稱/間距），用來避免重疊
    private static final int BOSS_ROW_HEIGHT = 38;
    private static Field BOSS_EVENTS_FIELD;

    public static void render(GuiGraphicsExtractor graphics) {
        render(new GuiGraphics(graphics), graphics.deltaTracker());
    }

    public static void render(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        var levelObj = mc.level;
        var font = mc.font;
        if (com.yichede.yichederrpg.client.RpgClientBridge.hideGui() || player == null || levelObj == null || font == null) {
            return;
        }

        String mode = overlayMode();
        if ("off".equals(mode)) {
            return;
        }

        Mob mob = getCrosshairMob(mc);
        if (mob == null) {
            return;
        }
        if (player.distanceTo(mob) > MAX_DISTANCE) {
            return;
        }

        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        int extraYOffset = configYOffset() + compatYOffset();
        int x;
        int y;
        if ("crosshair".equals(mode)) {
            x = sw / 2 + 16;
            y = sh / 2 + 16 + extraYOffset;
        } else {
            x = (sw - CARD_W) / 2;
            y = computeAutoY(mc, mob) + extraYOffset;
        }
        x = Math.max(2, Math.min(x, sw - CARD_W - 2));
        y = Math.max(2, Math.min(y, sh - CARD_H - 2));

        var cached = MonsterClientData.get(mob.getId());

        int border = cached == null ? 0xFFBFBFBF : rarityBorderColor(cached.rarity());
        int bg = 0xAA000000;
        int barBg = 0xFF1A1A1A;

        float hp = mob.getHealth();
        float max = Math.max(1.0f, mob.getMaxHealth());
        float pct = Math.max(0.0f, Math.min(hp / max, 1.0f));

        // 背景卡片 + 外框
        if (showBackground()) {
            g.fill(x, y, x + CARD_W, y + CARD_H, bg);
        }
        drawOutline(g, x, y, CARD_W, CARD_H, border);

        Component name = getOverlayName(mob);
        if (cached != null) {
            name = Component.translatable("entity.yichederrpg.rpg_monster_name",
                    EquipmentProgression.formatMonsterLevel(cached.level()), name);
        }
        Component title;
        if (cached == null) {
            title = name;
        } else {
            title = Component.translatable("entity.yichederrpg.rarity_name", cached.rarity().getDisplayComponent(), name);
        }
        g.drawString(font, title, x + PAD, y + 4, 0xFFFFFFFF, true);

        // 血條
        int bx = x + PAD;
        int by = y + CARD_H - PAD - BAR_H + 2;
        int bw = CARD_W - PAD * 2;
        g.fill(bx, by, bx + bw, by + BAR_H, barBg);
        int fillW = (int) Math.floor((bw - 2) * pct);
        g.fill(bx + 1, by + 1, bx + 1 + fillW, by + BAR_H - 1, healthFillColor(pct));
        drawOutline(g, bx, by, bw, BAR_H, 0xFF333333);

        // 血量字
        String hpText = ((int) hp) + "/" + ((int) max);
        int tw = font.width(hpText);
        g.drawString(font, hpText, x + CARD_W - PAD - tw, by - 9, 0xFFEFEFEF, true);
    }

    private static int computeAutoY(Minecraft mc, Mob target) {
        int bossCount = 0;
        try {
            if (mc.gui != null) {
                Object events = bossEventsField().get(mc.gui.hud.getBossOverlay());
                if (events instanceof Map<?, ?> map) {
                    bossCount = map.size();
                }
            }
        } catch (ReflectiveOperationException | SecurityException | java.lang.reflect.InaccessibleObjectException ignored) {
            // 若反射失敗，至少仍用 BASE_Y（不至於完全不顯示）
        }
        if (bossCount == 0 && hasOwnBossBar(target)) {
            bossCount = 1;
        }
        return BASE_Y + bossCount * BOSS_ROW_HEIGHT;
    }

    private static Field bossEventsField() throws NoSuchFieldException {
        Field cached = BOSS_EVENTS_FIELD;
        if (cached != null) {
            return cached;
        }
        try {
            Field field = BossHealthOverlay.class.getDeclaredField("events");
            field.setAccessible(true);
            BOSS_EVENTS_FIELD = field;
            return field;
        } catch (NoSuchFieldException ignored) {
        }
        for (Field field : BossHealthOverlay.class.getDeclaredFields()) {
            if (Map.class.isAssignableFrom(field.getType())) {
                field.setAccessible(true);
                BOSS_EVENTS_FIELD = field;
                return field;
            }
        }
        throw new NoSuchFieldException("BossHealthOverlay events map");
    }

    private static boolean hasOwnBossBar(Mob target) {
        return target instanceof HubRaidBossEntity || target instanceof FiveDomainGuardianEntity;
    }

    private static String overlayMode() {
        try {
            return RPGConfig.INSTANCE.mobTargetOverlayMode.get().trim().toLowerCase();
        } catch (Throwable ignored) {
            return "top";
        }
    }

    private static boolean showBackground() {
        try {
            return RPGConfig.INSTANCE.mobTargetOverlayShowBackground.get();
        } catch (Throwable ignored) {
            return true;
        }
    }

    private static int configYOffset() {
        try {
            return RPGConfig.INSTANCE.mobTargetOverlayYOffset.get();
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static int compatYOffset() {
        try {
            if (!RPGConfig.INSTANCE.mobTargetOverlayCompatAutoOffset.get()) {
                return 0;
            }
            for (String modId : RPGConfig.INSTANCE.mobTargetOverlayCompatModIds.get()) {
                if (modId != null && !modId.isBlank() && ModList.get().isLoaded(modId.trim())) {
                    return RPGConfig.INSTANCE.mobTargetOverlayCompatYOffset.get();
                }
            }
        } catch (Throwable ignored) {
            return 0;
        }
        return 0;
    }

    public static void clearCaches() {
        BOSS_EVENTS_FIELD = null;
    }

    private static Mob getCrosshairMob(Minecraft mc) {
        HitResult hr = mc.hitResult;
        if (!(hr instanceof EntityHitResult ehr)) {
            return null;
        }
        if (ehr.getEntity() instanceof EnderDragonPart part) {
            return part.parentMob;
        }
        if (!(ehr.getEntity() instanceof Mob mob)) {
            return null;
        }
        return mob;
    }

    private static Component getOverlayName(Mob mob) {
        Component cobblemonName = tryGetCobblemonName(mob);
        if (cobblemonName != null) {
            return cobblemonName;
        }

        Component typeName = mob.getType().getDescription();
        if (typeName != null) {
            return typeName;
        }

        return mob.getName();
    }

    private static Component tryGetCobblemonName(Mob mob) {
        Identifier typeId = mob.getType().builtInRegistryHolder().key().identifier();
        if (!"cobblemon".equals(typeId.getNamespace())) {
            return null;
        }

        Component reflectedName = tryGetCobblemonReflectedName(mob);
        if (reflectedName != null) {
            return reflectedName;
        }

        String speciesId = typeId.getPath();
        String[] translationKeys = {
                "cobblemon.species." + speciesId + ".name",
                "species.cobblemon." + speciesId,
                "entity.cobblemon." + speciesId
        };
        Language language = Language.getInstance();
        for (String key : translationKeys) {
            if (language.has(key)) {
                return Component.translatable(key);
            }
        }

        return null;
    }

    private static Component tryGetCobblemonReflectedName(Mob mob) {
        if (!ModList.get().isLoaded("cobblemon")) {
            return null;
        }
        try {
            Object pokemon = invokeNoArg(mob, "getPokemon");
            if (pokemon == null) {
                return null;
            }
            Object species = invokeNoArg(pokemon, "getSpecies");
            if (species == null) {
                return null;
            }
            Object translatedName = invokeFirstExistingNoArg(species, "getTranslatedName", "getDisplayName");
            if (translatedName instanceof Component component) {
                return component;
            }
            if (translatedName instanceof String key && Language.getInstance().has(key)) {
                return Component.translatable(key);
            }
        } catch (Throwable ignored) {
            return null;
        }
        return null;
    }

    private static Object invokeFirstExistingNoArg(Object target, String... methodNames) {
        for (String methodName : methodNames) {
            Object value = invokeNoArg(target, methodName);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private static Object invokeNoArg(Object target, String methodName) {
        try {
            Method method = target.getClass().getMethod(methodName);
            return method.invoke(target);
        } catch (ReflectiveOperationException ignored) {
            return null;
        }
    }

    private static void drawOutline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    private static int rarityBorderColor(Rarity rarity) {
        return switch (rarity) {
            case COMMON -> 0xFFBFBFBF;
            case UNCOMMON -> 0xFF33CC66;
            case RARE -> 0xFF3A7BFF;
            case EPIC -> 0xFFB05CFF;
            case LEGENDARY -> 0xFFFFC44D;
        };
    }

    private static int healthFillColor(float pct) {
        if (pct >= 0.66f) return 0xFF33CC66;
        if (pct >= 0.33f) return 0xFFFFB020;
        return 0xFFFF3B30;
    }
}
