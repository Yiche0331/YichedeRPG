package com.yichede.yichederrpg.firearm;

import com.google.gson.JsonParser;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import org.joml.Vector3f;
import java.nio.file.Files;
import java.nio.file.Path;

/** Uses the actual 26.4.1 model deserializers, without starting Minecraft or a renderer. */
public final class FirearmModelFormatTest {
    public static void main(String[] args) throws Exception {
        String[] names = {"spirit_pistol", "spirit_revolver", "spirit_smg", "spirit_rifle", "spirit_shotgun",
                "spirit_sniper", "spirit_grenade_launcher", "spirit_machine_gun", "starpath_spirit_gun"};
        int count = 0, rotated = 0;
        for (String name : names) {
            String source = Files.readString(Path.of("build/resources/main/assets/yichederrpg/models/item/" + name + ".json"));
            var json = JsonParser.parseString(source).getAsJsonObject();
            var model = CuboidModel.GSON.fromJson(json, CuboidModel.class);
            if (model.geometry() == null || model.transforms() == null) throw new AssertionError("Missing model content " + name);
            for (var raw : json.getAsJsonArray("elements")) {
                var element = CuboidModel.GSON.fromJson(raw, CuboidModelElement.class);
                if (element.faces().size() != 6) throw new AssertionError("Missing cuboid faces " + name);
                if (element.rotation() != null) {
                    var rotation = element.rotation();
                    // Exercise the same matrix construction used by Minecraft, including cylinder angles.
                    var transformed = rotation.transform().transformPosition(new Vector3f(.2F, .4F, .6F));
                    if (!transformed.isFinite()) throw new AssertionError("Invalid rotation " + name);
                    rotated++;
                }
                count++;
            }
        }
        if (rotated < 80) throw new AssertionError("Expected explicit beveled/angled geometry");
        System.out.println("PASS: 9 firearm models / " + count + " cuboids / " + rotated + " rotations parsed by Minecraft 26.4.1");
    }
}
