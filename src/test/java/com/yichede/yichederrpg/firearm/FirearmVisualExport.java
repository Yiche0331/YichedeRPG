package com.yichede.yichederrpg.firearm;

import com.geckolib.loading.definition.geometry.Geometry;
import com.google.gson.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.yichede.yichederrpg.firearm.client.FirearmAnimationPose;
import net.minecraft.resources.Identifier;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.zip.ZipFile;

/** Before/after uses delivered JAR geometry, not a manually reconstructed approximation. */
public final class FirearmVisualExport {
    public static void main(String[] args) throws Exception {
        Path baseline=Path.of("build/libs/yichederrpg-1.1.181.jar");
        try(var zip=new ZipFile(baseline.toFile())){
            JsonArray output=new JsonArray();
            var entries=JsonParser.parseString(Files.readString(Path.of("build/reports/named-equipment-models.json"))).getAsJsonArray();
            for(var entry:entries){
                var e=entry.getAsJsonObject();if(!e.get("kind").getAsString().equals("gun"))continue;
                String id=e.get("id").getAsString();JsonObject row=new JsonObject();row.addProperty("id",id);
                for(String version:new String[]{"before","after"}){
                    String assets="assets/yichederrpg/",geoPath=assets+"geo/firearm/"+id+".geo.json";
                    String geo=version.equals("before")?new String(zip.getInputStream(zip.getEntry(geoPath)).readAllBytes(),java.nio.charset.StandardCharsets.UTF_8)
                            :Files.readString(Path.of("build/resources/main",geoPath));
                    var model=Geometry.GSON.fromJson(geo,Geometry.class).bake(Identifier.fromNamespaceAndPath("yichederrpg","geo/firearm/"+id));
                    JsonArray faces=new JsonArray();FirearmAnimationTest.collect(model.topLevelBones()[0],new PoseStack(),FirearmAnimationPose.sample(id,-1,0),faces,new ArrayList<>());
                    row.add(version,faces);
                    Path png=Path.of("build/reports/firearm-comparison-textures",version,id+".png");Files.createDirectories(png.getParent());
                    if(version.equals("before"))Files.write(png,zip.getInputStream(zip.getEntry(assets+"textures/item/firearm_surface/"+id+".png")).readAllBytes());
                    else Files.copy(Path.of("build/resources/main",assets+"textures/item/firearm_surface/"+id+".png"),png,StandardCopyOption.REPLACE_EXISTING);
                }
                output.add(row);
            }
            Files.writeString(Path.of("build/reports/firearm-visual-comparison.json"),new Gson().toJson(output));
        }
        System.out.println("Exported real 1.1.181/current GeckoLib faces and textures for 9-firearm comparison");
    }
}
