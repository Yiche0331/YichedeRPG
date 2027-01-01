package com.yichede.yichederrpg.firearm;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import org.joml.Vector3f;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static com.yichede.yichederrpg.firearm.RemainingVisualTest.read;
import static com.yichede.yichederrpg.firearm.RemainingVisualTest.require;

/** Native 26.4.1 geometry and actual decoded texture pixels, including both sides of each cutout. */
final class MedicinalHerbVisualTest {
    private static final String NS = "yichederrpg:";
    private final Set<String> plants = new TreeSet<>();
    private final Set<BitSet> silhouettes = new HashSet<>();
    private final Set<String> meshes = new HashSet<>();
    private int sprites, immatureFaces, matureFaces;

    private BufferedImage sprite(Path assets, String id, String key) throws Exception {
        String folder = "block/herbs/" + id + "/";
        var sprite = ImageIO.read(assets.resolve("textures/" + folder + key + ".png").toFile());
        require(sprite != null && sprite.getWidth() == 32 && sprite.getHeight() == 32, "herb size " + id);
        var src = Path.of("src/main/texture_sources").resolve(folder);
        var palette = read(src.resolve("herb.palette.json"));
        var rows = Files.readAllLines(src.resolve(key + ".txt"));
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) {
            int pixel = sprite.getRGB(x,y);
            require((pixel >>> 24) == 0 || (pixel >>> 24) == 255, "cutout alpha " + id);
            String swatch = String.valueOf(rows.get(y).charAt(x));
            int expected = (int) Long.parseLong(palette.get(swatch).getAsString(), 16);
            require(pixel == expected, "pixel drift " + id + " " + key + " " + x + "," + y);
        }
        sprites++;
        return sprite;
    }

    // Transparent corners of a plant quad must not enlarge the measured inventory silhouette.
    private static List<Vector3f> visiblePixels(JsonArray faces, Map<String,BufferedImage> materials) {
        List<Vector3f> out = new ArrayList<>();
        for (var raw : faces) {
            var face = raw.getAsJsonObject();
            var image = materials.get(face.get("texture").getAsString());
            require(image != null, "unbound herb face");
            var corners = new Vector3f[4];
            for (var v : face.getAsJsonArray("vertices")) {
                var p = v.getAsJsonArray();
                float u = p.get(3).getAsFloat(), t = p.get(4).getAsFloat();
                require((u == 0 || u == 1) && (t == 0 || t == 1), "full herb UV");
                int i = (int)u + (int)t * 2;
                require(corners[i] == null, "unique herb UVs");
                corners[i] = new Vector3f(p.get(0).getAsFloat(),p.get(1).getAsFloat(),p.get(2).getAsFloat());
            }
            for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) {
                if ((image.getRGB(x,y) >>> 24) == 0) continue;
                for (int d = 0; d < 4; d++) {
                    out.add(new Vector3f(corners[0])
                            .lerp(corners[1], (x+(d&1))/32f)
                            .add(new Vector3f(corners[2]).sub(corners[0]).mul((y+d/2)/32f)));
                }
            }
        }
        return out;
    }

    private static void checkFlatViews(String id, JsonArray faces, JsonObject poses) {
        // The profile and crown should project edge-on, not cut across the front in a slot.
        for (String name : List.of("gui", "fixed", "on_shelf")) {
            float[] values = new float[16];
            for (int i=0;i<16;i++) values[i] = poses.getAsJsonArray(name).get(i).getAsFloat();
            var transform = new org.joml.Matrix4f().set(values);
            for (var raw : faces) {
                var face = raw.getAsJsonObject();
                var corners = new ArrayList<Vector3f>();
                for (var v : face.getAsJsonArray("vertices")) {
                    var p = v.getAsJsonArray();
                    corners.add(transform.transformPosition(new Vector3f(p.get(0).getAsFloat(),p.get(1).getAsFloat(),p.get(2).getAsFloat()).div(16)));
                }
                var side = corners.get(1).sub(corners.get(0));
                float area = Math.abs(side.cross(corners.get(3).sub(corners.get(0))).z());
                boolean front = "#crop".equals(face.get("texture").getAsString());
                require(front ? area>.5 : area<.0001, "profile seam "+name+" "+id+" "+area);
            }
        }
    }

    JsonObject check(Path assets, JsonObject row, JsonObject item, CuboidModel model) throws Exception {
        String id = row.get("id").getAsString(), base = "block/" + id;
        require(plants.add(id) && id.equals(row.get("family").getAsString()), "distinct herb " + id);
        require(model.geometry() == null && !item.has("textures") && model.transforms() != null,
                "harvested herb must inherit ripe plant " + id);
        var states = read(assets.resolve("blockstates/" + id + ".json")).getAsJsonObject("variants");
        require(states.size() == 8, "8 ages " + id);
        var stages = new HashSet<BitSet>();
        var export = row.deepCopy();
        int prevTop = 32, prevArea = 0;
        for (int age = 0; age < 8; age++) {
            boolean ripe = age == 7;
            String path = base + "_stage" + age;
            String ref = states.getAsJsonObject("age=" + age).get("model").getAsString();
            require(ref.equals(NS + path), "stage wiring " + id);
            var variant = read(assets.resolve("models/" + path + ".json"));
            var parsed = CuboidModel.GSON.fromJson(variant, CuboidModel.class);
            String parent = String.valueOf(parsed.parent());
            require(parsed.geometry() == null && (ripe ? parent.startsWith(NS+base+"_") : parent.equals(NS+base)), "crop model " + ref);
            var plant = read(assets.resolve("models/" + parent.substring(NS.length()) + ".json"));
            require(CuboidModel.GSON.fromJson(plant, CuboidModel.class).geometry() != null, "no crop geometry " + ref);
            var slots = plant.getAsJsonObject("textures").deepCopy();
            if (variant.has("textures")) variant.getAsJsonObject("textures").entrySet().forEach(e->slots.add(e.getKey(),e.getValue()));
            require(slots.get("particle").getAsString().equals("#crop"), "particle alias " + ref);
            var materials = new HashMap<String,BufferedImage>();
            for (var entry : slots.entrySet()) {
                String key = entry.getKey();
                if (key.equals("particle")) continue;
                String texture = key.equals("crop") ? Integer.toString(age) : key;
                require(entry.getValue().getAsString().equals(NS+"block/herbs/"+id+"/"+texture), "wrong texture "+ref);
                materials.put("#"+key, sprite(assets, id, texture));
            }
            var img = materials.get("#crop");
            var mask = new BitSet(1024);
            for(int i=0;i<1024;i++) if(img.getRGB(i%32,i/32) != 0) mask.set(i);
            require(mask.nextSetBit(31*32) >= 0, "crop floats " + ref);
            require(stages.add(mask), "duplicate growth silhouette " + ref);
            int top = mask.nextSetBit(0)/32;
            require(top <= prevTop, "crop shrinks " + ref + " " + prevTop + " -> " + top);
            var faces = EquipmentVisualTest.faces(plant);
            require(faces.size() == materials.size()*2 + (ripe ? 0 : 2), "two faces per card " + ref);
            for (var v : SpiritWorkshopVisualTest.points(faces)) {
                require(v.x>=0 && v.z>=0 && v.x<=16 && v.z<=16 && v.y>=-1.001 && v.y<=15.001, "field overflow "+ref);
            }
            if (ripe) {
                require(mask.cardinality()>prevArea && silhouettes.add(mask), "distinct mature silhouette " + id);
                require(ref.equals(String.valueOf(model.parent())) && ref.equals(NS+row.get("parent").getAsString()), "wrong harvest " + id);
                require(faces.size() == 2 * row.get("cubes").getAsInt() && faces.size() <= 6, "ripe budget " + id);
                require(meshes.add(faces.toString()), "reused herb mesh " + id);
                matureFaces += faces.size();
                export.add("faces",faces);
                export.add("materials",slots);
                var poses = RemainingVisualTest.harvestPoses(model, visiblePixels(faces,materials), id);
                checkFlatViews(id,faces,poses);
                export.add("poses",poses);
            } else {
                require(faces.size() == 4, "seedling budget " + ref);
                immatureFaces += faces.size();
            }
            prevTop = top;
            prevArea = mask.cardinality();
        }
        return export;
    }

    void finish() {
        require(plants.size()==12 && sprites==120 && immatureFaces==336 && matureFaces==72,"medicinal crop coverage");
        System.out.println("PASS: 12 herbs, 96 ages, 120 pixel-checked materials, 8 display contexts each; mature faces " + matureFaces);
    }
}
