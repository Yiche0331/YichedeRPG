package com.yichede.yichederrpg.firearm;

import com.google.gson.*;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.util.*;

/** Native item meshes, actual UV atlas coverage and linked definitions; no client startup. */
public final class AccessoryVisualTest {
    static void require(boolean v,String m){if(!v)throw new AssertionError(m);}
    public static void main(String[] args)throws Exception{
        Path assets=Path.of("build/resources/main/assets/yichederrpg");
        var manifest=JsonParser.parseString(Files.readString(Path.of("scripts/accessory-remake-manifest.json"))).getAsJsonObject().getAsJsonArray("items");
        JsonArray output=new JsonArray();var shapes=new HashSet<String>();int cubes=0;
        var structures=new LinkedHashMap<String,Set<String>>();
        for(var raw:manifest){var row=raw.getAsJsonObject();String id=row.get("id").getAsString();
            var json=JsonParser.parseString(Files.readString(assets.resolve("models/item/"+id+".json"))).getAsJsonObject();
            CuboidModel.GSON.fromJson(json,CuboidModel.class);
            var def=JsonParser.parseString(Files.readString(assets.resolve("items/"+id+".json"))).getAsJsonObject().getAsJsonObject("model");
            require(def.get("type").getAsString().equals("minecraft:model")&&def.get("model").getAsString().equals("yichederrpg:item/"+id),"item reference "+id);
            require(json.getAsJsonObject("textures").get("surface").getAsString().equals("yichederrpg:item/accessory_surface/"+id),"atlas reference");
            var png=ImageIO.read(assets.resolve("textures/item/accessory_surface/"+id+".png").toFile());require(png.getWidth()==64&&png.getHeight()==64,"atlas size");
            var primitives=new HashSet<String>();
            for(var element:json.getAsJsonArray("elements")){var e=element.getAsJsonObject();cubes++;
                primitives.add(e.get("from")+"/"+e.get("to")+"/"+e.get("rotation"));
                for(int a=0;a<3;a++)require(e.getAsJsonArray("to").get(a).getAsDouble()>e.getAsJsonArray("from").get(a).getAsDouble(),"zero box "+id);
                for(var value:e.getAsJsonObject("faces").asMap().values()){
                    var uv=value.getAsJsonObject().getAsJsonArray("uv");var colors=new HashSet<Integer>();
                    int x0=(int)(uv.get(0).getAsDouble()*4),y0=(int)(uv.get(1).getAsDouble()*4),x1=(int)(uv.get(2).getAsDouble()*4),y1=(int)(uv.get(3).getAsDouble()*4);
                    require(x0>=0&&y0>=0&&x1<=64&&y1<=64&&x1>x0&&y1>y0,"UV bounds");
                    for(int y=y0;y<y1;y++)for(int x=x0;x<x1;x++){int c=png.getRGB(x,y);require((c>>>24)==255,"transparent face");colors.add(c);}require(colors.size()>1,"flat single color UV");
                }
            }
            require(json.getAsJsonArray("elements").size()<=60,"mesh budget");
            structures.put(id,primitives);
            var faces=EquipmentVisualTest.faces(json);var points=SpiritWorkshopVisualTest.points(faces);
            for(var v:points)require(v.isFinite()&&v.x>=0&&v.x<=16&&v.y>=0&&v.y<=16&&v.z>=0&&v.z<=16,"posed boundary "+id+" "+v);
            var signature=points.stream().map(v->String.format(Locale.ROOT,"%.4f,%.4f,%.4f",v.x,v.y,v.z)).sorted().toList().toString();require(shapes.add(signature),"duplicate geometry "+id);
            var preview=row.deepCopy();preview.add("faces",faces);output.add(preview);
        }
        // Reject a reused majority scaffold even when ornaments and materials differ.
        // This is a regression guard, not a substitute for silhouette and visual review.
        double maxShared=0;
        for(var a:structures.entrySet())for(var b:structures.entrySet()){
            if(a.getKey().compareTo(b.getKey())>=0)continue;
            var common=new HashSet<>(a.getValue());common.retainAll(b.getValue());
            double fraction=(double)common.size()/Math.min(a.getValue().size(),b.getValue().size());
            maxShared=Math.max(maxShared,fraction);
            require(fraction<.45,"shared base geometry: "+a.getKey()+" / "+b.getKey()+" = "+fraction);
        }
        System.out.println("Maximum pairwise shared primitive ratio: "+maxShared);
        require(output.size()==19,"all 19 jewelry items");Files.writeString(Path.of("build/reports/accessory-remake-visuals.json"),new Gson().toJson(output));
        System.out.println("PASS: 19 distinct accessories, "+cubes+" cuboids, native parsing, rotated bounds, textured opaque UVs and item wiring");
    }
}
