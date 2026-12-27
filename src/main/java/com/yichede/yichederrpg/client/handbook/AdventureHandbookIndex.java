package com.yichede.yichederrpg.client.handbook;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

import java.io.Reader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class AdventureHandbookIndex {
    private static final String RESOURCE_ROOT = "adventure_handbook";
    private static final int MAX_RECIPE_LINES_PER_ENTRY = 24;
    private static List<AdventureHandbookEntry> cachedEntries;

    private AdventureHandbookIndex() {
    }

    public static List<AdventureHandbookEntry> entries() {
        if (cachedEntries == null) {
            cachedEntries = loadEntries();
        }
        return cachedEntries;
    }

    public static void reload() {
        cachedEntries = loadEntries();
    }

    private static List<AdventureHandbookEntry> loadEntries() {
        Map<String, AdventureHandbookEntry> entries = new LinkedHashMap<>();
        loadJsonEntries(entries);
        addAutomaticModItemEntries(entries);
        addRecipeDetails(entries);
        return entries.values().stream()
                .sorted(Comparator
                        .comparingInt(AdventureHandbookIndex::categoryOrder)
                        .thenComparing(AdventureHandbookEntry::title, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private static void loadJsonEntries(Map<String, AdventureHandbookEntry> entries) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.getResourceManager() == null) {
            return;
        }
        Map<Identifier, Resource> resources = minecraft.getResourceManager().listResources(
                RESOURCE_ROOT,
                location -> location.getPath().endsWith(".json")
        );
        for (Map.Entry<Identifier, Resource> resourceEntry : resources.entrySet()) {
            Identifier source = resourceEntry.getKey();
            try (Reader reader = resourceEntry.getValue().openAsReader()) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                JsonArray array = root.has("entries") && root.get("entries").isJsonArray()
                        ? root.getAsJsonArray("entries")
                        : new JsonArray();
                for (JsonElement element : array) {
                    if (!element.isJsonObject()) {
                        continue;
                    }
                    AdventureHandbookEntry entry = parseEntry(element.getAsJsonObject(), source);
                    entries.put(entry.id(), entry);
                }
            } catch (Exception ex) {
                YiCheDeRPG.LOGGER.warn("Failed to load adventure handbook entries from {}", source, ex);
            }
        }
    }

    private static AdventureHandbookEntry parseEntry(JsonObject json, Identifier source) {
        String id = string(json, "id", source.toString());
        String category = string(json, "category", "其他");
        String title = string(json, "title", id);
        String iconId = string(json, "icon", "");
        String itemId = string(json, "item", iconId);
        String summary = string(json, "summary", "");
        String howToGet = string(json, "how_to_get", "");
        List<String> details = stringList(json, "details");
        List<String> keywords = new ArrayList<>(stringList(json, "keywords"));
        if (!itemId.isBlank()) {
            addItemKeywords(keywords, itemId);
        }
        for (String groupedItemId : stringList(json, "items")) {
            addItemKeywords(keywords, groupedItemId);
        }
        ItemStack icon = iconStack(iconId.isBlank() ? itemId : iconId);
        return new AdventureHandbookEntry(id, category, title, summary, howToGet,
                List.copyOf(details), List.copyOf(keywords), icon);
    }

    private static void addAutomaticModItemEntries(Map<String, AdventureHandbookEntry> entries) {
        for (Identifier itemId : RpgRegistryBridge.itemIds()) {
            if (!YiCheDeRPG.MOD_ID.equals(itemId.getNamespace())) {
                continue;
            }
            String entryId = "auto_item:" + itemId;
            if (entries.containsKey(entryId) || hasItemEntry(entries, itemId)) {
                continue;
            }
            Item item = RpgRegistryBridge.itemOrAir(itemId);
            if (item == Items.AIR) {
                continue;
            }
            ItemStack stack = new ItemStack(item);
            String title = stack.getHoverName().getString();
            if (title.isBlank()) {
                title = titleFromPath(itemId.getPath());
            }
            String category = inferCategory(itemId.getPath());
            entries.put(entryId, new AdventureHandbookEntry(
                    entryId,
                    category,
                    title,
                    autoSummary(category, title),
                    autoHowToGet(category),
                    autoDetails(itemId, category),
                    List.of(itemId.toString(), itemId.getPath(), titleFromPath(itemId.getPath()), category),
                    stack
            ));
        }
    }

    private static void addRecipeDetails(Map<String, AdventureHandbookEntry> entries) {
        Map<Item, List<String>> recipeIndex = buildRecipeIndex();
        if (recipeIndex.isEmpty()) {
            return;
        }
        entries.replaceAll((id, entry) -> withRecipeDetails(entry, recipeIndex));
    }

    private static AdventureHandbookEntry withRecipeDetails(
            AdventureHandbookEntry entry,
            Map<Item, List<String>> recipeIndex
    ) {
        Set<String> recipeLines = new LinkedHashSet<>();
        for (Item item : targetItems(entry)) {
            List<String> lines = recipeIndex.get(item);
            if (lines != null) {
                recipeLines.addAll(lines);
            }
        }
        if (recipeLines.isEmpty()) {
            return entry;
        }

        List<String> details = new ArrayList<>(entry.details());
        details.add("合成配方：");
        int shown = 0;
        for (String line : recipeLines) {
            if (shown >= MAX_RECIPE_LINES_PER_ENTRY) {
                break;
            }
            details.add(line);
            shown++;
        }
        if (recipeLines.size() > shown) {
            details.add("尚有 " + (recipeLines.size() - shown) + " 個配方，請用 JEI 或配方書查看。");
        }
        return new AdventureHandbookEntry(entry.id(), entry.category(), entry.title(), entry.summary(),
                entry.howToGet(), List.copyOf(details), entry.keywords(), entry.icon());
    }

    private static Map<Item, List<String>> buildRecipeIndex() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.level == null) {
            return Map.of();
        }
        ContextMap displayContext = SlotDisplayContext.fromLevel(minecraft.level);
        RecipeManager recipeManager = minecraft.getSingleplayerServer() == null
                ? null
                : minecraft.getSingleplayerServer().getRecipeManager();
        if (recipeManager == null) {
            return buildClientRecipeIndex(minecraft, displayContext);
        }
        Map<Item, List<String>> recipesByResult = new LinkedHashMap<>();
        for (RecipeHolder<?> holder : recipeManager.getRecipes()) {
            try {
                Recipe<?> recipe = holder.value();
                ItemStack result = firstResultStack(recipe, displayContext);
                if (result.isEmpty()) {
                    continue;
                }
                recipesByResult.computeIfAbsent(result.getItem(), item -> new ArrayList<>())
                        .add(recipeLine(holder, recipe, result));
            } catch (Exception ex) {
                YiCheDeRPG.LOGGER.debug("Failed to summarize recipe {} for adventure handbook", holder.id(), ex);
            }
        }
        return recipesByResult;
    }

    private static Map<Item, List<String>> buildClientRecipeIndex(Minecraft minecraft, ContextMap displayContext) {
        if (minecraft.player == null) {
            return Map.of();
        }
        Map<Item, List<String>> recipesByResult = new LinkedHashMap<>();
        for (RecipeCollection collection : minecraft.player.getRecipeBook().getCollections()) {
            for (RecipeDisplayEntry entry : collection.getRecipes()) {
                try {
                    List<ItemStack> results = entry.resultItems(displayContext);
                    if (results.isEmpty()) {
                        continue;
                    }
                    ItemStack result = results.get(0);
                    if (result.isEmpty()) {
                        continue;
                    }
                    recipesByResult.computeIfAbsent(result.getItem(), item -> new ArrayList<>())
                            .add(recipeLine(entry, result));
                } catch (Exception ex) {
                    YiCheDeRPG.LOGGER.debug("Failed to summarize client recipe display {} for adventure handbook", entry.id(), ex);
                }
            }
        }
        return recipesByResult;
    }

    private static ItemStack firstResultStack(Recipe<?> recipe, ContextMap displayContext) {
        for (RecipeDisplay display : recipe.display()) {
            ItemStack result = display.result().resolveForFirstStack(displayContext);
            if (!result.isEmpty()) {
                return result;
            }
        }
        return ItemStack.EMPTY;
    }

    private static String recipeLine(RecipeHolder<?> holder, Recipe<?> recipe, ItemStack result) {
        String ingredients = ingredientsText(recipe);
        String output = stackName(result);
        if (result.getCount() > 1) {
            output += " x" + result.getCount();
        }
        String type = recipeTypeName(recipe);
        if (ingredients.isBlank()) {
            return "配方 " + holder.id() + " [" + type + "] -> " + output;
        }
        return "配方 " + holder.id() + " [" + type + "]：" + ingredients + " -> " + output;
    }

    private static String recipeLine(RecipeDisplayEntry entry, ItemStack result) {
        String ingredients = entry.craftingRequirements()
                .map(AdventureHandbookIndex::ingredientsText)
                .orElse("");
        String output = stackName(result);
        if (result.getCount() > 1) {
            output += " x" + result.getCount();
        }
        String type = entry.category().toString();
        if (ingredients.isBlank()) {
            return "配方 display:" + entry.id().index() + " [" + type + "] -> " + output;
        }
        return "配方 display:" + entry.id().index() + " [" + type + "]：" + ingredients + " -> " + output;
    }

    private static String ingredientsText(Recipe<?> recipe) {
        return ingredientsText(recipe.placementInfo().ingredients());
    }

    private static String ingredientsText(List<Ingredient> ingredients) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Ingredient ingredient : ingredients) {
            List<ItemStack> stacks = ingredient.items()
                    .map(holder -> new ItemStack(holder.value()))
                    .toList();
            if (stacks.isEmpty()) {
                continue;
            }
            counts.merge(ingredientLabel(stacks), 1, Integer::sum);
        }
        List<String> parts = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            parts.add(entry.getValue() > 1 ? entry.getKey() + " x" + entry.getValue() : entry.getKey());
        }
        return String.join("、", parts);
    }

    private static String ingredientLabel(List<ItemStack> stacks) {
        String label = stackName(stacks.get(0));
        return stacks.size() > 1 ? label + " 等" : label;
    }

    private static String stackName(ItemStack stack) {
        if (stack.isEmpty()) {
            return "空";
        }
        return stack.getHoverName().getString();
    }

    private static String recipeTypeName(Recipe<?> recipe) {
        Identifier typeId = RpgRegistryBridge.recipeTypeId(recipe.getType());
        return typeId == null ? recipe.getType().toString() : typeId.toString();
    }

    private static Set<Item> targetItems(AdventureHandbookEntry entry) {
        Set<Item> items = new LinkedHashSet<>();
        for (String keyword : entry.keywords()) {
            Identifier itemId = itemLocationFromKeyword(keyword);
            if (itemId == null) {
                continue;
            }
            Item item = RpgRegistryBridge.itemOrAir(itemId);
            if (item != Items.AIR) {
                items.add(item);
            }
        }
        if (items.isEmpty() && !entry.icon().isEmpty()) {
            items.add(entry.icon().getItem());
        }
        return items;
    }

    private static Identifier itemLocationFromKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        String normalized = keyword.trim().toLowerCase(Locale.ROOT);
        try {
            return Identifier.parse(normalized.contains(":")
                    ? normalized
                    : YiCheDeRPG.MOD_ID + ":" + normalized);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static boolean hasItemEntry(Map<String, AdventureHandbookEntry> entries, Identifier itemId) {
        String fullId = itemId.toString().toLowerCase(Locale.ROOT);
        String path = itemId.getPath().toLowerCase(Locale.ROOT);
        for (AdventureHandbookEntry entry : entries.values()) {
            for (String keyword : entry.keywords()) {
                String normalized = keyword.toLowerCase(Locale.ROOT);
                if (normalized.equals(fullId) || normalized.equals(path)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void addItemKeywords(List<String> keywords, String itemId) {
        keywords.add(itemId);
        try {
            keywords.add(Identifier.parse(itemId).getPath());
        } catch (Exception ignored) {
            // Plain path keywords are still useful for grouped entries.
        }
    }

    private static String inferCategory(String path) {
        if (path.equals("adventure_handbook")) {
            return "系統";
        }
        if (path.contains("spirit_pistol")
                || path.contains("spirit_rifle")
                || path.contains("spirit_revolver")
                || path.contains("spirit_shotgun")
                || path.contains("spirit_smg")
                || path.contains("spirit_sniper")
                || path.contains("spirit_grenade_launcher")
                || path.contains("spirit_machine_gun")
                || path.contains("spirit_bullet")) {
            return "槍械";
        }
        if (path.contains("rift")
                || path.contains("void_")
                || path.contains("abyss_")
                || path.contains("gatebreaker")
                || path.contains("shadowstep")
                || path.contains("venomfang")
                || path.contains("bloodtrace")
                || path.contains("nightcrow")
                || path.contains("soulbreaker")
                || path.contains("phantom_fang")
                || path.contains("starfall")
                || path.contains("frostmoon_string")
                || path.contains("thunderfeather")
                || path.contains("bloodthorn")
                || path.contains("miasma_vine")
                || path.contains("dawnstar")) {
            return "裂隙";
        }
        if (path.contains("skill")) {
            return "技能";
        }
        if (path.startsWith("first_job_")) {
            return "進階";
        }
        if (path.contains("ring") || path.contains("necklace") || path.contains("accessory")) {
            return "飾品";
        }
        if (path.contains("spirit_vein")
                || path.contains("spirit_guiding")
                || path.contains("spirit_stone")
                || path.contains("spirit_farmland")
                || path.contains("spirit_gathering")
                || path.contains("spirit_tempering")
                || path.contains("spirit_energy")
                || path.contains("low_spirit")
                || path.contains("mid_spirit")
                || path.contains("high_spirit")
                || path.contains("peak_spirit")
                || path.contains("heavenly_spirit")) {
            return "靈脈";
        }
        if (path.contains("alchemy")
                || path.contains("pill")
                || path.contains("essence")
                || path.contains("furnace")
                || path.contains("herb")
                || path.contains("flower")
                || path.contains("fungus")
                || path.contains("root")
                || path.contains("leaf")
                || path.contains("blossom")
                || path.contains("powder")
                || path.contains("lotus")
                || path.contains("jade")
                || path.contains("marrow")) {
            return "煉丹";
        }
        if (path.contains("arrow")
                || path.contains("pesticide")
                || path.contains("mummy_spawn_egg")
                || path.contains("mummy_captain_spawn_egg")) {
            return "戰鬥";
        }
        if (path.contains("refine") || path.contains("repair") || path.contains("fragment") || path.contains("stone_dust")) {
            return "材料";
        }
        if (path.contains("animal") || path.contains("feed") || path.contains("charm")
                || path.contains("scroll") || path.contains("ticket") || path.contains("potion")
                || path.contains("cube") || path.contains("lottery") || path.contains("teleport")) {
            return "物品";
        }
        return "未整理物品";
    }

    private static String autoSummary(String category, String title) {
        return switch (category) {
            case "技能" -> title + " 屬於技能養成類物品，通常與技能學習、殘頁、進階養成或技能重置相關。";
            case "煉丹" -> title + " 屬於煉丹類物品，可從煉丹、草藥、丹方、萃取或丹爐流程查起。";
            case "靈脈" -> title + " 屬於靈脈類物品，通常與靈石、靈脈探索、靈田或導引裝置相關。";
            case "裂隙" -> title + " 屬於裂隙類物品，通常與裂隙副本、裂隙裝備、核心事件或後段主線相關。";
            case "進階" -> title + " 屬於冒險者階級成長類物品，通常是進階任務、階級補給或實戰訓練獎勵。";
            case "飾品" -> title + " 屬於飾品類物品，通常可裝備為戒指或項鍊並提供 RPG 屬性。";
            case "戰鬥" -> title + " 屬於戰鬥類物品，通常用於戰鬥、召喚測試、箭矢或副本準備。";
            case "槍械" -> title + " 屬於槍械類物品，會與槍械流派、彈藥、裝填和槍械戰鬥流程互相搭配。";
            case "材料" -> title + " 屬於材料類物品，可先從任務、副本、拆解、裂隙或製作流程查起。";
            case "物品" -> title + " 屬於功能物品，可從任務、商店、製作、副本獎勵或管理員發放查起。";
            default -> title + " 是可被冒險手冊搜尋到的物品；可依配方、任務、副本、商店與管理員發放來源追查用途。";
        };
    }

    private static String autoHowToGet(String category) {
        return switch (category) {
            case "技能" -> "優先查看技能教官、技能殘頁商店、技能書包、主線任務與副本事件獎勵。";
            case "煉丹" -> "優先查看靈草萃取器、丹爐、丹方、靈脈草藥、主線靈脈任務與副本事件獎勵。";
            case "靈脈" -> "優先查看靈脈主線、靈池、靈脈探索、靈脈工藝與相關工作方塊製作。";
            case "裂隙" -> "優先查看裂隙副本、裂隙核心事件、裂隙追獵者、裂隙守衛與後段主線獎勵。";
            case "進階" -> "優先查看進階任務、技能教官、冒險者試煉與補給發放流程。";
            case "飾品" -> "優先查看裂隙飾品箱、裂隙碎片兌換、主線後段、活動與高階副本獎勵。";
            case "戰鬥" -> "優先查看製作、戰鬥補給、活動、創造測試物品或副本準備來源。";
            case "槍械" -> "優先查看槍械流派補給、槍械商店、彈藥補給與槍械子系統獎勵。";
            case "材料" -> "優先查看日常任務、副本事件、怪物巢穴、裂隙內容、拆解與抽獎獎勵。";
            case "物品" -> "優先查看任務獎勵、主城 NPC、製作、商店、副本事件與管理員發放。";
            default -> "目前沒有明確來源資料；可先從任務、副本、製作、商店或管理員發放紀錄查起。";
        };
    }

    private static List<String> autoDetails(Identifier itemId, String category) {
        List<String> details = new ArrayList<>();
        details.add("物品 ID: " + itemId);
        details.add(switch (category) {
            case "技能" -> "技能物品通常要確認冒險者階級、武器需求與兌換來源，避免過早消耗。";
            case "煉丹" -> "煉丹物品常會同時受到丹方、丹爐階級、材料槽位與成丹品質影響。";
            case "裂隙" -> "裂隙物品建議與裂隙副本、核心事件、巢穴任務與主線後段一起規劃。";
            case "飾品" -> "飾品通常需要關注部位、套裝、屬性與是否能由飾品箱開出。";
            case "槍械" -> "槍械類物品通常需要搭配彈藥、裝填與槍械技能線使用。";
            default -> "可透過本條目的關鍵字、配方摘要與相關系統條目追查用途；若有明確任務節點，會優先在任務或來源條目中說明。";
        });
        return List.copyOf(details);
    }

    private static ItemStack iconStack(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return ItemStack.EMPTY;
        }
        try {
            Item item = RpgRegistryBridge.itemOrAir(Identifier.parse(itemId));
            return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
        } catch (Exception ignored) {
            return ItemStack.EMPTY;
        }
    }

    private static String string(JsonObject json, String key, String fallback) {
        JsonElement element = json.get(key);
        return element != null && element.isJsonPrimitive() ? element.getAsString() : fallback;
    }

    private static List<String> stringList(JsonObject json, String key) {
        JsonElement element = json.get(key);
        if (element == null || !element.isJsonArray()) {
            return List.of();
        }
        List<String> values = new ArrayList<>();
        for (JsonElement value : element.getAsJsonArray()) {
            if (value.isJsonPrimitive()) {
                values.add(value.getAsString());
            }
        }
        return values;
    }

    private static int categoryOrder(AdventureHandbookEntry entry) {
        return switch (entry.category()) {
            case "系統" -> 0;
            case "NPC" -> 1;
            case "任務" -> 2;
            case "任務流程" -> 3;
            case "副本" -> 4;
            case "進階" -> 5;
            case "取得來源" -> 6;
            case "配方" -> 7;
            case "物品" -> 8;
            case "材料" -> 9;
            case "技能" -> 10;
            case "煉丹" -> 11;
            case "靈脈" -> 12;
            case "裂隙" -> 13;
            case "飾品" -> 14;
            case "戰鬥" -> 15;
            case "槍械" -> 16;
            case "未整理物品" -> 99;
            default -> 50;
        };
    }

    private static String titleFromPath(String path) {
        String[] parts = path.split("_");
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part.isBlank()) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(' ');
            }
            builder.append(part.substring(0, 1).toUpperCase(Locale.ROOT));
            if (part.length() > 1) {
                builder.append(part.substring(1));
            }
        }
        return builder.isEmpty() ? path : builder.toString();
    }
}
