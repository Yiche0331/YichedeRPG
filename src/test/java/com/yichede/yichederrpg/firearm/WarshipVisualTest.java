package com.yichede.yichederrpg.firearm;

import com.geckolib.loading.definition.geometry.Geometry;
import com.google.gson.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.yichede.yichederrpg.warship.WarshipWeaponType;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.resources.Identifier;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.util.*;

/** Actual native/Gecko readers and baked UVs, without a running client or world. */
public final class WarshipVisualTest {
    static void require(boolean v,String message){if(!v)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        Path assets=Path.of("build/resources/main/assets/yichederrpg");
        var manifest=JsonParser.parseString(Files.readString(Path.of("build/reports/warship-remake.json"))).getAsJsonArray();
        var animations=JsonParser.parseString(Files.readString(assets.resolve("animations/warship/warship_weapon.animation.json"))).getAsJsonObject().getAsJsonObject("animations");
        var idle=animations.getAsJsonObject("animation.yichederrpg.warship_weapon.idle").getAsJsonObject("bones");
        var fire=animations.getAsJsonObject("animation.yichederrpg.warship_weapon.fire").getAsJsonObject("bones");
        require(!fire.has("barrel")&&!fire.has("muzzle"),"authoritative muzzle cannot recoil");
        var rows=new JsonArray();var shapes=new HashSet<String>();int count=0,weaponCount=0,frames=0;
        for(var raw:manifest){
            var entry=raw.getAsJsonObject();String id=entry.get("id").getAsString(),kind=entry.get("kind").getAsString();
            boolean block=kind.equals("block"),weapon=kind.equals("weapon");
            var nativeJson=JsonParser.parseString(Files.readString(assets.resolve("models/"+(block?"block/":"item/")+id+".json"))).getAsJsonObject();
            CuboidModel.GSON.fromJson(nativeJson,CuboidModel.class);
            require(nativeJson.getAsJsonObject("textures").get("surface").getAsString().equals("yichederrpg:block/warship_surface/"+id),"block atlas path "+id);
            require(shapes.add(nativeJson.get("elements").toString()),"duplicate model "+id);
            for(var element:nativeJson.getAsJsonArray("elements")){
                var e=element.getAsJsonObject();for(int a=0;a<3;a++)require(e.getAsJsonArray("to").get(a).getAsDouble()>e.getAsJsonArray("from").get(a).getAsDouble(),"degenerate box "+id);
            }
            var itemPath=assets.resolve("items/"+id+".json");
            if(!id.endsWith("_part")){
                require(Files.exists(itemPath),"item definition "+id);
                var item=JsonParser.parseString(Files.readString(itemPath)).getAsJsonObject().getAsJsonObject("model");
                require(item.get("model").getAsString().equals("yichederrpg:item/"+id),"item wiring "+id);
                if(block){var parent=JsonParser.parseString(Files.readString(assets.resolve("models/item/"+id+".json"))).getAsJsonObject();require(parent.get("parent").getAsString().equals("yichederrpg:block/"+id),"inventory block "+id);}
            }
            var png=ImageIO.read(assets.resolve("textures/block/warship_surface/"+id+".png").toFile());
            require(png.getWidth()==64&&png.getHeight()==64,"64px atlas "+id);
            var nativeFaces=EquipmentVisualTest.faces(nativeJson);
            validateFaces(nativeFaces,png,id);
            for(var v:SpiritWorkshopVisualTest.points(nativeFaces))require(v.x>=-.01&&v.y>=-.01&&v.z>=-.01&&v.x<=16.01&&v.y<=16.01&&v.z<=16.01,"native bounds "+id+" "+v);
            var row=new JsonObject();row.addProperty("id",id);row.addProperty("kind",kind);row.add("faces",nativeFaces);
            count+=nativeJson.getAsJsonArray("elements").size();
            if(weapon){
                weaponCount++;String type=entry.get("type").getAsString();
                var text=Files.readString(assets.resolve("geo/warship/"+type+".geo.json"));
                require(text.equals(Files.readString(assets.resolve("geckolib/models/geo/warship/"+type+".geo.json"))),"runtime geometry copy");
                var rawGeo=JsonParser.parseString(text).getAsJsonObject().getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
                var bones=new HashMap<String,JsonObject>();for(var b:rawGeo.getAsJsonArray("bones"))bones.put(b.getAsJsonObject().get("name").getAsString(),b.getAsJsonObject());
                var c=entry.getAsJsonObject("contract");
                require(bones.get("barrel").get("pivot").equals(c.get("barrel"))&&bones.get("energy_ring").get("pivot").equals(c.get("ring")),"preserved rig "+id);
                require(bones.get("muzzle").get("pivot").equals(c.get("muzzle"))&&bones.get("muzzle").get("parent").getAsString().equals("barrel"),"preserved muzzle parent "+id);
                var wt=WarshipWeaponType.valueOf(type.toUpperCase(Locale.ROOT));var muzzle=c.getAsJsonArray("muzzle");
                require(muzzle.get(0).getAsDouble()==0&&muzzle.get(1).getAsDouble()==wt.muzzleHeight()*16&&muzzle.get(2).getAsDouble()==wt.barrelLength()*16,"server muzzle agreement "+id);
                for(var poses:List.of(idle,fire))for(String name:poses.keySet())require(bones.containsKey(name),"animation bone "+name);
                var baked=Geometry.GSON.fromJson(text,Geometry.class).bake(Identifier.fromNamespaceAndPath("yichederrpg","geo/warship/"+type));
                JsonArray samples=new JsonArray();
                for(int animation=0;animation<2;animation++)for(int i=0;i<=16;i++){
                    float time=animation==0?i/4F:i*.45F/16;var faces=new JsonArray();
                    for(var b:baked.topLevelBones())SpiritWorkshopVisualTest.collect(b,new PoseStack(),animation==0?idle:fire,time,faces);
                    validateFaces(faces,png,id);frames++;
                    for(var v:SpiritWorkshopVisualTest.points(faces))require(v.isFinite()&&Math.abs(v.x)<80&&v.y>-.01&&v.y<90&&v.z>-40&&v.z<=wt.barrelLength()*16+.01,"animated bounds "+id+" "+v);
                    if(animation==0&&i==0){row.add("faces",faces);samples.add(faces);}
                    if(animation==1&&(i==3||i==8||i==16))samples.add(faces);
                }
                row.add("frames",samples);
            }
            rows.add(row);
        }
        require(rows.size()==19&&weaponCount==4,"18 obtainable assets plus shield structure");
        // Verify the five directional blockstates still put the modeled +Z nozzle opposite facing.
        for(String tier:List.of("low","middle","high","peak","heavenly")){
            var variants=JsonParser.parseString(Files.readString(assets.resolve("blockstates/spirit_warship_engine_"+tier+".json"))).getAsJsonObject().getAsJsonObject("variants");
            for(int i=0;i<4;i++){var state=variants.getAsJsonObject("facing="+List.of("north","east","south","west").get(i));require((state.has("y")?state.get("y").getAsInt():0)==i*90,"engine nozzle orientation");}
        }
        Files.writeString(Path.of("build/reports/warship-remake-visuals.json"),new Gson().toJson(rows));
        System.out.println("PASS: 19 warship assets, "+count+" cuboids, "+frames+" baked animation samples, four server muzzle contracts, atlas UVs and five engine orientations");
    }
    static void validateFaces(JsonArray faces,java.awt.image.BufferedImage png,String id){
        for(var face:faces)for(var point:face.getAsJsonObject().getAsJsonArray("vertices")){
            var a=point.getAsJsonArray();double u=a.get(3).getAsDouble(),v=a.get(4).getAsDouble();
            require(Double.isFinite(u)&&Double.isFinite(v)&&u>=0&&u<=1&&v>=0&&v<=1,"UV "+id);
            int x=Math.min(63,(int)(u*64)),y=Math.min(63,(int)(v*64));require((png.getRGB(x,y)>>>24)==255,"transparent UV "+id);
        }
    }
}
