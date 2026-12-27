package com.yichede.yichederrpg.worldgen;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;

/** Cross-reference the shipped 26.4.1 schema without loading a world or starting Minecraft. */
public final class WorldgenSchemaTest {
    private static final Path DATA = Path.of("src/main/resources/data/yichederrpg");
    private static final String NS = "yichederrpg:";

    public static void main(String[] args) throws IOException {
        var features = files("worldgen/feature");
        var placed = files("worldgen/placed_feature");
        var injected = new HashSet<String>();
        for (Path file : files("neoforge/biome_modifier")) {
            var modifier = read(file);
            if (!modifier.get("type").getAsString().equals("neoforge:add_features")) continue;
            var id = modifier.get("features").getAsString();
            require(injected.add(id), "Duplicate injection " + id);
            var step = id.equals(NS + "spirit_stone_ore") ? "underground_ores" : "vegetal_decoration";
            require(step.equals(modifier.get("step").getAsString()), "Wrong step: " + file);
            var biomes = modifier.get("biomes").getAsString();
            if (biomes.startsWith("#" + NS)) {
                var tag = DATA.resolve("tags/worldgen/biome/" + biomes.substring(NS.length() + 1) + ".json");
                require(!read(tag).getAsJsonArray("values").isEmpty(), "Empty biome tag " + tag);
            }
        }
        for (Path file : placed) {
            String name = file.getFileName().toString();
            String id = NS + name.substring(0, name.length() - ".json".length());
            require(injected.remove(id), "Missing modifier for " + id);
            require(id.equals(read(file).get("feature").getAsString()), "Wrong feature link: " + file);
            var feature = read(DATA.resolve("worldgen/feature").resolve(name));
            require(!feature.has("config"), "Legacy feature config: " + file);
            if (id.startsWith(NS + "wild_")) {
                require(feature.get("type").getAsString().equals(NS + "wild_herb_patch"), "Wrong herb type " + id);
                var state = feature.getAsJsonObject("to_place");
                String crop = id.substring((NS + "wild_").length(), id.length() - "_patch".length());
                require(state.get("id").getAsString().equals(NS + crop), "Wrong herb " + id);
                require(state.getAsJsonObject("properties").get("age").getAsInt() == 7, "Immature herb " + id);
            } else if (id.equals(NS + "spirit_stone_ore")) {
                require(feature.get("type").getAsString().equals("minecraft:ore"), "Wrong ore type");
                for (var target : feature.getAsJsonArray("targets"))
                    require(target.getAsJsonObject().get("state").isJsonPrimitive(), "Legacy ore state");
            } else if (id.equals(NS + "chaos_fruit_tree")) {
                require(feature.get("type").getAsString().equals(id), "Wrong tree type");
            }
        }
        require(injected.isEmpty() && features.size() == placed.size() && placed.size() >= 14, "Incomplete feature graph");
        for (Path file : files("dimension")) {
            String id = read(file).get("type").getAsString();
            if (id.startsWith(NS)) require(Files.isRegularFile(DATA.resolve("dimension_type/" + id.substring(NS.length()) + ".json")), id);
        }
        System.out.println("PASS: " + features.size() + " feature / placement / modifier links and dimension types (offline).");
    }

    /** Called after the existing maintenance fixture bootstraps the vanilla registries. */
    public static void verifyCodecs() throws IOException {
        int placements = 0;
        for (Path file : files("worldgen/placed_feature")) {
            for (var modifier : read(file).getAsJsonArray("placement")) {
                PlacementModifier.CODEC.parse(JsonOps.INSTANCE, modifier).getOrThrow();
                placements++;
            }
        }
        for (Path file : files("neoforge/biome_modifier")) {
            var modifier = read(file);
            if (modifier.has("step")) GenerationStep.Decoration.CODEC.parse(JsonOps.INSTANCE, modifier.get("step")).getOrThrow();
        }
        for (Path file : files("dimension_type")) {
            var attributes = read(file).getAsJsonObject("attributes");
            for (var key : List.of("minecraft:gameplay/bed_rule", "minecraft:gameplay/straw_bed_rule")) {
                if (!attributes.has(key)) continue;
                var rule = attributes.getAsJsonObject(key);
                require(!rule.has("explodes"), "Ignored legacy bed rule: " + file);
                BedRule.CODEC.parse(JsonOps.INSTANCE, rule).getOrThrow();
            }
        }
        System.out.println("PASS: native codecs for " + placements + " placement modifiers, generation steps and bed rules (offline).");
    }

    private static List<Path> files(String folder) throws IOException {
        try (var paths = Files.list(DATA.resolve(folder))) {
            return paths.filter(path -> path.toString().endsWith(".json")).sorted().toList();
        }
    }

    private static JsonObject read(Path path) throws IOException {
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
