package com.yichede.yichederrpg.firearm;

import com.geckolib.loading.definition.geometry.Geometry;
import com.google.gson.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.resources.Identifier;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.util.*;

/** Actual GeckoLib geometry bake and textured pose export. No Minecraft client or world. */
public final class MonsterVisualTest {
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args) throws Exception {
        Path assets=Path.of("build/resources/main/assets/yichederrpg");
        var rigs=JsonParser.parseString(Files.readString(Path.of("scripts/monster-rig-contracts.json"))).getAsJsonObject();
        var manifest=JsonParser.parseString(Files.readString(Path.of("build/reports/monster-remake-manifest.json"))).getAsJsonArray();
        JsonArray previews=new JsonArray();int cubeCount=0,poseCount=0;Set<String> signatures=new HashSet<>();
        for(String model:List.of("Mummy","MummyCaptain","NestElite","FiveDomainGuardian","HubRaidBoss","AncientCaveLord","WorldBossAvatar")) {
            String source=Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/client/model/"+model+"Model.java"));
            require(source.contains("textures/entity/monster_surface/"),"unwired texture "+model);
        }
        for(var row:manifest){
            var entry=row.getAsJsonObject();String id=entry.get("id").getAsString();
            String raw=Files.readString(assets.resolve("geo/entity/"+id+".geo.json"));
            require(raw.equals(Files.readString(assets.resolve("geckolib/models/geo/entity/"+id+".geo.json"))),"runtime Gecko geometry alias "+id);
            var geometry=JsonParser.parseString(raw).getAsJsonObject().getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
            var bones=geometry.getAsJsonArray("bones");var contract=rigs.getAsJsonObject(id).getAsJsonArray("bones");
            require(bones.size()==contract.size(),"bone count "+id);
            var png=ImageIO.read(assets.resolve("textures/entity/monster_surface/"+id+".png").toFile());
            require(png.getWidth()==64&&png.getHeight()==64,"texture size "+id);
            int count=0;StringBuilder shape=new StringBuilder();
            for(int i=0;i<bones.size();i++){
                var bone=bones.get(i).getAsJsonObject();var old=contract.get(i).getAsJsonObject();
                var header=bone.deepCopy();header.remove("cubes");require(header.equals(old),"rig changed "+id);
                for(var c:bone.getAsJsonArray("cubes")){
                    count++;var cube=c.getAsJsonObject();shape.append(cube.get("origin")).append(cube.get("size"));
                    for(var dim:cube.getAsJsonArray("size"))require(dim.getAsDouble()>0,"zero thickness "+id);
                    for(var uv:cube.getAsJsonObject("uv").entrySet()){
                        var p=uv.getValue().getAsJsonObject();int x=p.getAsJsonArray("uv").get(0).getAsInt(),y=p.getAsJsonArray("uv").get(1).getAsInt();
                        int w=p.getAsJsonArray("uv_size").get(0).getAsInt(),h=p.getAsJsonArray("uv_size").get(1).getAsInt();
                        require(x>=0&&y>=0&&x+w<=64&&y+h<=64,"UV bounds "+id);
                        Set<Integer> colors=new HashSet<>();for(int Y=y;Y<y+h;Y++)for(int X=x;X<x+w;X++){int pixel=png.getRGB(X,Y);require((pixel>>>24)==255,"transparent face "+id);colors.add(pixel);}
                        require(colors.size()>1,"untextured face "+id);
                    }
                }
            }
            cubeCount+=count;require(count<=100,"per-monster geometry budget "+id);
            if(entry.get("active").getAsBoolean())require(signatures.add(shape.toString()),"duplicate silhouette "+id);
            var baked=Geometry.GSON.fromJson(raw,Geometry.class).bake(Identifier.fromNamespaceAndPath("yichederrpg","geo/entity/"+id));
            String animation=id.startsWith("nest_elite_")?"nest_elite":id.startsWith("five_domain_guardian")?"five_domain_guardian":id;
            require(Files.exists(assets.resolve("geckolib/animations/entity/"+animation+".animation.json")),"runtime animation path "+id);
            var animations=JsonParser.parseString(Files.readString(assets.resolve("animations/entity/"+animation+".animation.json"))).getAsJsonObject().getAsJsonObject("animations");
            JsonArray neutral=new JsonArray();for(var bone:baked.topLevelBones())SpiritWorkshopVisualTest.collect(bone,new PoseStack(),new JsonObject(),0,neutral);
            JsonArray poses=new JsonArray();JsonArray poseNames=new JsonArray();poses.add(neutral);poseNames.add("rest");
            for(var anim:animations.entrySet()){
                var value=anim.getValue().getAsJsonObject();var channels=value.getAsJsonObject("bones");float length=value.has("animation_length")?value.get("animation_length").getAsFloat():1;
                for(int sample=0;sample<=8;sample++){
                    JsonArray faces=new JsonArray();for(var bone:baked.topLevelBones())SpiritWorkshopVisualTest.collect(bone,new PoseStack(),channels,length*sample/8,faces);
                    for(var v:SpiritWorkshopVisualTest.points(faces))require(v.isFinite()&&Math.abs(v.x)<120&&Math.abs(v.y)<160&&Math.abs(v.z)<120,"pose bounds "+id+" "+anim.getKey());
                    poseCount++;
                    if(sample==4){poses.add(faces);poseNames.add(anim.getKey().substring(anim.getKey().lastIndexOf('.')+1));}
                }
            }
            if(entry.get("active").getAsBoolean()){
                var preview=new JsonObject();preview.addProperty("id",id);preview.add("faces",neutral);preview.add("poses",poses);preview.add("poseNames",poseNames);previews.add(preview);
            }
        }
        require(signatures.size()==14,"full monster coverage");
        Files.writeString(Path.of("build/reports/monster-remake-visuals.json"),new Gson().toJson(previews));
        System.out.println("PASS: 14 unique active monster silhouettes + compatibility model, "+cubeCount+" cuboids, "+poseCount+" posed samples, preserved rig contracts and textured UVs");
    }
}
