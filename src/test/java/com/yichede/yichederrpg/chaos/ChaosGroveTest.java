package com.yichede.yichederrpg.chaos;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static com.yichede.yichederrpg.chaos.ChaosOrchard.Part.*;

/** No client: check the shared planting plan and the actual 26.4.1 cuboid parser and transforms. */
public final class ChaosGroveTest {
    private static final Path ASSETS = Path.of("build/resources/main/assets/yichederrpg");

    public static void main(String[] args) throws IOException {
        checkShape();
        checkStates();
        for (String name : List.of("dormant_chaos_fruit_tree_core", "fading_chaos_fruit_tree_core",
                "awakened_chaos_fruit_tree_core", "chaos_dao_fruit", "chaos_dao_fruit_mature")) {
            checkModel(name);
        }
        System.out.println("Chaos grove: connected branches, fruit support, 16 core states and five rotated models OK");
    }

    private static void checkShape() {
        var shape = ChaosOrchard.SHAPE;
        var remaining = new HashSet<BlockPos>();
        int sites = 0;
        for (var e : shape.entrySet()) {
            var p = e.getKey();
            require(Math.abs(p.getX()) <= ChaosFruitTreeGenerator.CROWN_RADIUS
                    && Math.abs(p.getZ()) <= ChaosFruitTreeGenerator.CROWN_RADIUS
                    && p.getY() >= 0 && p.getY() < ChaosFruitTreeGenerator.TRUNK_HEIGHT, "Out of bounds " + p);
            require(!p.equals(BlockPos.ZERO) && !(p.getX() == 0 && p.getY() <= 1 && p.getZ() > 0),
                    "Blocked core or approach " + p);
            if (e.getValue() == FRUIT_SPACE) {
                require(p.getY() >= 6 && shape.get(p.above()) == LEAF, "Missing fruit support " + p);
                sites++;
            } else {
                remaining.add(p);
            }
        }
        require(sites == 240 && ChaosOrchard.FRUIT_SITES.size() == sites, "Changed fruit capacity " + sites);
        var queue = new ArrayDeque<BlockPos>();
        queue.add(BlockPos.ZERO);
        while (!queue.isEmpty()) {
            var p = queue.removeFirst();
            for (var d : Direction.values()) {
                var next = p.relative(d);
                if (remaining.remove(next)) queue.add(next);
            }
        }
        require(remaining.isEmpty(), "Floating branches or leaves " + remaining);
    }

    private static void checkStates() throws IOException {
        var parts = read("blockstates/dormant_chaos_fruit_tree_core").getAsJsonArray("multipart");
        for (int bits = 0; bits < 16; bits++) {
            boolean grown = (bits & 1) != 0, wild = (bits & 2) != 0;
            boolean awake = (bits & 4) != 0, vital = (bits & 8) != 0;
            var flags = Map.of("grown", grown, "wild", wild, "awakened", awake, "vital", vital);
            String expected = wild ? "chaos_fruit_tree_log" : grown ? "chaos_fruit_tree_heart" :
                    (awake ? (vital ? "awakened" : "fading") : "dormant") + "_chaos_fruit_tree_core";
            int count = 0;
            for (var part : parts) {
                var rule = part.getAsJsonObject();
                if (rule.getAsJsonObject("when").entrySet().stream()
                        .anyMatch(e -> !e.getValue().getAsString().equals(String.valueOf(flags.get(e.getKey()))))) continue;
                count++;
                require(rule.getAsJsonObject("apply").get("model").getAsString()
                        .equals("yichederrpg:block/" + expected), "Wrong model " + flags);
            }
            require(count == 1, "Missing or overlapping models " + flags);
        }
    }

    private static void checkModel(String name) throws IOException {
        var json = read("models/block/" + name);
        require(CuboidModel.GSON.fromJson(json, CuboidModel.class).geometry() != null, "No geometry " + name);
        var textures = json.getAsJsonObject("textures");
        for (var entry : textures.entrySet()) {
            var ref = entry.getValue().getAsString();
            if (ref.startsWith("#")) {
                require(textures.has(ref.substring(1)), "Missing texture alias " + ref);
                continue;
            }
            var image = ImageIO.read(ASSETS.resolve("textures/" + ref.substring(ref.indexOf(':') + 1) + ".png").toFile());
            require(image != null && image.getWidth() == 16 && image.getHeight() == 16, "Bad texture " + ref);
        }
        for (var raw : json.getAsJsonArray("elements")) {
            var element = CuboidModel.GSON.fromJson(raw, CuboidModelElement.class);
            require(element.faces().size() == 6, "Incomplete cuboid " + name);
            for (var face : element.faces().entrySet()) {
                var info = FaceInfo.fromFacing(face.getKey());
                var ref = face.getValue().texture();
                require(ref.startsWith("#") && textures.has(ref.substring(1)), "Unbound " + ref);
                for (int i = 0; i < 4; i++) {
                    var v = info.getVertexInfo(i).select(element.from(), element.to()).mul(1 / 16F);
                    var r = element.rotation();
                    if (r != null) {
                        v.sub(r.origin());
                        r.transform().transformPosition(v);
                        v.add(r.origin());
                    }
                    v.mul(16);
                    require(v.isFinite() && v.x >= -0.001 && v.y >= -0.001 && v.z >= -0.001
                            && v.x <= 16.001 && v.y <= 16.001 && v.z <= 16.001, name + " protrudes at " + v);
                }
            }
        }
    }

    private static JsonObject read(String path) throws IOException {
        return JsonParser.parseString(Files.readString(ASSETS.resolve(path + ".json"))).getAsJsonObject();
    }

    private static void require(boolean value, String reason) {
        if (!value) throw new AssertionError(reason);
    }
}
