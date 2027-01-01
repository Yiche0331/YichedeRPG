package com.yichede.yichederrpg.firearm;

import com.google.gson.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.JsonOps;
import com.yichede.yichederrpg.client.renderer.CondensedChestItemModel;
import com.yichede.yichederrpg.client.renderer.CondensedChestModels;
import com.yichede.yichederrpg.storage.StorageChestTier;
import net.minecraft.client.model.object.chest.ChestModel;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.joml.Vector3f;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;

import static com.yichede.yichederrpg.firearm.RemainingVisualTest.require;
import static com.yichede.yichederrpg.firearm.RemainingVisualTest.read;

/** 26.4.1 native meshes, active blockstate and item links, and real single/double chest rigs.
 * No game launch. The same sampled vertices drive the offline contact sheets. */
public final class FunctionalBlockVisualTest {
    private static final Path ROOT = Path.of("build/resources/main/assets/yichederrpg");
    private static final String PREFIX = "yichederrpg:";
    private final JsonObject samples = new JsonObject();
    private final Set<String> visited = new HashSet<>();
    private final Set<String> liveItems = new HashSet<>();
    private final Map<String, BufferedImage> materials = new HashMap<>();
    private int poses;
    private int chestFrames;

    public static void main(String[] args) throws Exception {
        new FunctionalBlockVisualTest().run();
    }

    private void run() throws Exception {
        var blocks = new TreeSet<String>();
        try (var files = Files.list(ROOT.resolve("blockstates"))) {
            for (Path path : files.filter(f -> f.toString().endsWith(".json")).toList()) {
                String id = path.getFileName().toString().replace(".json", "");
                if (id.contains("chaos_fruit_tree") || id.equals("chaos_dao_fruit_block")
                        || id.endsWith("stone_ore") || id.equals("dungeon_reward_chest")
                        || Files.readString(path).contains("stage0")) continue;
                blocks.add(id);
                var state = read(path);
                var references = new HashSet<String>();
                collect(state, references);
                require(!references.isEmpty(), "unresolved blockstate " + id);
                for (String ref : references) inspect(ref);
                if (id.equals("spirit_fluid_pipe")) require(references.size() == 7, "all six connections");
                if (id.equals("spirit_farmland") || id.equals("spirit_pool_liquid")) require(references.size() == 8, id);
                if (id.equals("spirit_vein_node")) require(references.size() == 5, id);
                if (id.endsWith("_alchemy_furnace")) require(references.size() == 4, "three damage stages " + id);
                if (id.equals("psynergy_teleport_array_part")) require(references.size() == 19, "complete teleporter");
                if (id.equals("spirit_fluid_pump")) {
                    require(references.size() == 2, "active pump");
                    for (boolean on : List.of(false,true)) directions(state, id + (on ? "_active" : ""), ",lit=" + on);
                }
                if (id.startsWith("spirit_warship_engine_") || id.equals("spirit_warship_helm")) directions(state, id, "");
                Path pathItem = ROOT.resolve("items/" + id + ".json");
                if (Files.exists(pathItem)) {
                    liveItems.add(id);
                    var item = read(pathItem).getAsJsonObject("model");
                    if (id.contains("_chest")) chest(id, item);
                    else {
                        require(item.get("type").getAsString().equals("minecraft:model"), "item type " + id);
                        inspect(item.get("model").getAsString());
                    }
                }
            }
        }
        require(blocks.size() == 61 && liveItems.size() == 52, "check feature block scope: " + blocks + ", " + liveItems);
        require(chestFrames == 7 * 3 * 9, "open and closed rigs");
        require(CondensedChestItemModel.MAP_CODEC.codec().parse(JsonOps.INSTANCE,
                JsonParser.parseString("{\"tier\":\"not_a_chest\"}")).error().isPresent(), "reject unknown tiers");
        Files.createDirectories(Path.of("build/reports"));
        Files.writeString(Path.of("build/reports/functional-visuals.json"), new Gson().toJson(samples));
        System.out.println("PASS functional visuals: " + blocks.size() + " registered blockstates, " + liveItems.size()
                + " item links, " + visited.size() + " native links, " + materials.size() + " textures, "
                + poses + " inventory projections, " + chestFrames + " animated chest poses");
    }

    private static void directions(JsonObject state, String name, String suffix) {
        int rotation = 0;
        for (String direction : List.of("north", "east", "south", "west")) {
            var value = state.getAsJsonObject("variants").getAsJsonObject("facing=" + direction + suffix);
            require((value.has("y") ? value.get("y").getAsInt() : 0) == rotation &&
                    value.get("model").getAsString().equals(PREFIX + "block/" + name), "orientation " + name);
            rotation += 90;
        }
    }

    private static void collect(JsonElement el, Set<String> refs) {
        if (el.isJsonObject()) {
            var obj = el.getAsJsonObject();
            if (obj.has("model")) refs.add(obj.get("model").getAsString());
            else for (var value : obj.entrySet()) collect(value.getValue(), refs);
        } else if (el.isJsonArray()) for (var part : el.getAsJsonArray()) collect(part, refs);
    }

    private BufferedImage texture(String path) throws Exception {
        if (materials.containsKey(path)) return materials.get(path);
        var image = ImageIO.read(ROOT.resolve("textures/" + path + ".png").toFile());
        require(image != null && image.getWidth() == image.getHeight(), path);
        materials.put(path, image);
        return image;
    }

    private void inspect(String ref) throws Exception {
        require(ref.startsWith(PREFIX), "external facility model " + ref);
        if (!visited.add(ref)) return;
        var name = ref.substring(PREFIX.length());
        var json = read(ROOT.resolve("models/" + name + ".json"));
        var nativeModel = CuboidModel.GSON.fromJson(json, CuboidModel.class);
        if (json.has("parent") && json.get("parent").getAsString().startsWith(PREFIX)) {
            inspect(json.get("parent").getAsString());
        }
        var slots = new JsonObject();
        if (json.has("textures")) for (var slot : json.getAsJsonObject("textures").entrySet()) {
            var value = slot.getValue().getAsString();
            if (value.startsWith("#")) continue;
            require(value.startsWith(PREFIX), "own material " + name + " " + value);
            var path = value.substring(PREFIX.length());
            if (name.startsWith("block/")) require(path.startsWith("block/"), "wrong block atlas: " + name + " " + path);
            texture(path);
            slots.addProperty("#" + slot.getKey(), path);
        }
        if (!json.has("elements") || json.getAsJsonArray("elements").isEmpty()) {
            require(json.has("parent") || name.contains("_chest") || name.endsWith("_empty")
                    || name.equals("block/warship_weapon_anchor"), "missing mesh " + name);
            return;
        }
        var faces = EquipmentVisualTest.faces(json);
        require(!faces.isEmpty() && faces.size() <= 600, "mesh budget " + name);
        var points = SpiritWorkshopVisualTest.points(faces);
        for (var p : points) require(p.isFinite() && p.x >= -.001 && p.y >= -.001 && p.z >= -.001
                && p.x <= 16.001 && p.y <= 16.001 && p.z <= 16.001, name + " outside block " + p);
        var sample = new JsonObject();
        sample.add("slots", slots);
        sample.add("faces", faces);
        if (json.has("display")) {
            var gui = nativeModel.transforms().getTransform(ItemDisplayContext.GUI);
            var stack = new PoseStack();
            gui.apply(false, stack.last());
            float max = 0;
            for (var p : points) {
                var pos = stack.last().pose().transformPosition(new Vector3f(p).div(16)).mul(16);
                max = Math.max(max, Math.max(Math.abs(pos.x), Math.abs(pos.y)));
            }
            require(max > 5.5 && max < 7.98, "slot framing " + name + " " + max);
            sample.add("display", json.getAsJsonObject("display").get("gui"));
            poses++;
        }
        for (var raw : faces) {
            var face = raw.getAsJsonObject();
            require(slots.has(face.get("texture").getAsString()), "material " + name);
            for (var vertex : face.getAsJsonArray("vertices")) {
                var v = vertex.getAsJsonArray();
                checkUv(v.get(3).getAsFloat(),v.get(4).getAsFloat(),name);
            }
        }
        samples.add(name, sample);
    }

    private static void checkUv(float u, float v, String id) {
        require(u >= 0 && u <= 1 && v >= 0 && v <= 1, "invalid UV " + id);
    }

    private void chest(String id, JsonObject item) throws Exception {
        require(item.get("type").getAsString().equals("minecraft:special"), "special item " + id);
        var data = item.getAsJsonObject("model");
        require(data.get("type").getAsString().equals(PREFIX + "condensed_chest"), "chest model " + id);
        var unbaked = CondensedChestItemModel.MAP_CODEC.codec().parse(JsonOps.INSTANCE, data).getOrThrow();
        StorageChestTier tier = unbaked.tier();
        require(tier.id().equals(id), "tier " + id);
        var image = texture("entity/chest/" + id);
        require(image.getWidth() == 128, "chest atlas " + id);
        var models = CondensedChestModels.variants(tier);
        // The two halves must share precisely the same y/z outline while opening.
        record SeamPoint(int y, int z) {}
        var leftEdges = new HashMap<Integer, Set<SeamPoint>>();
        var rightEdges = new HashMap<Integer, Set<SeamPoint>>();
        for (ChestType type : ChestType.values()) {
            ChestModel model = models.select(type);
            for (int i = 0; i <= 8; i++) {
                model.setupAnim(i / 8F);
                var lid = model.root().getChild("lid");
                var lock = model.root().getChild("lock");
                require(Math.abs(lid.xRot + i * Math.PI / 16) < .0001 && lock.xRot == lid.xRot
                        && lid.y == 9 && lid.z == 1 && lock.y == lid.y && lock.z == lid.z, id + " hinge");
                JsonArray faces = new JsonArray();
                var seam = new HashSet<SeamPoint>();
                model.root().visit(new PoseStack(), (pose, path, index, cube) -> {
                    for (var poly : cube.polygons) {
                        JsonArray vertices = new JsonArray();
                        int onSeam = 0;
                        for (var v : poly.vertices()) {
                            var p = pose.pose().transformPosition(v.worldX(), v.worldY(), v.worldZ(), new Vector3f()).mul(16);
                            require(p.isFinite() && p.x >= -.001 && p.x <= 16.001 && p.y >= -.001 && p.y < 26 &&
                                    p.z > -7 && p.z < 17, id + " chest vertex " + p);
                            if (Math.abs(p.x - (type == ChestType.LEFT ? 0 : 16)) < .001) {
                                seam.add(new SeamPoint(Math.round(p.y * 10000), Math.round(p.z * 10000)));
                                onSeam++;
                            }
                            checkUv(v.u(), v.v(), id);
                            var vertex = new JsonArray();
                            vertex.add(p.x); vertex.add(p.y); vertex.add(p.z); vertex.add(v.u()); vertex.add(v.v());
                            vertices.add(vertex);
                        }
                        require(onSeam < vertices.size(), id + " interior cap at double chest seam");
                        var face = new JsonObject();
                        face.add("vertices", vertices);
                        face.addProperty("texture", "#chest");
                        faces.add(face);
                    }
                });
                require(!faces.isEmpty() && (type == ChestType.SINGLE) == seam.isEmpty(), id + " seam");
                if (type == ChestType.LEFT) leftEdges.put(i, seam);
                if (type == ChestType.RIGHT) rightEdges.put(i, seam);
                chestFrames++;
                if (i == 0 || i == 5 || i == 8) {
                    JsonObject slots = new JsonObject(), sample = new JsonObject();
                    slots.addProperty("#chest","entity/chest/" + id);
                    sample.add("slots",slots);
                    sample.add("faces",faces);
                    samples.add("chest/" + id + "/" + type.getSerializedName() + i, sample);
                }
            }
        }
        require(leftEdges.size() == 9 && leftEdges.equals(rightEdges), id + " mismatched double chest edges");
    }
}
