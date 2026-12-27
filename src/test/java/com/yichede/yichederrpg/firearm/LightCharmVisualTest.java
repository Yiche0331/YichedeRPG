package com.yichede.yichederrpg.firearm;

import com.google.gson.*;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.util.*;

/** Native meshes and material coverage, with explicitly bounded same-family exceptions. */
public final class LightCharmVisualTest {
    static void require(boolean v,String m){if(!v)throw new AssertionError(m);}
    static double overlap(Set<String> a,Set<String> b){var common=new HashSet<>(a);common.retainAll(b);return (double)common.size()/Math.min(a.size(),b.size());}
    public static void main(String[] args)throws Exception{
        Path assets=Path.of("build/resources/main/assets/yichederrpg");
        var manifest=JsonParser.parseString(Files.readString(Path.of("scripts/light-charm-remake-manifest.json"))).getAsJsonObject();
        var items=manifest.getAsJsonArray("items");
        var expectedFamilies=Set.of("lantern","soul_lantern","torch","soul_torch","redstone_torch","glowstone","sea_lantern","ochre_froglight","verdant_froglight","pearlescent_froglight","end_rod","jack_o_lantern","shroomlight");
        var expected=new HashSet<String>();for(var family:expectedFamilies){expected.add(family+"_charm");expected.add("stable_"+family+"_charm");}
        expected.add("shrinking_charm");expected.add("broken_light_charm");
        var ids=new HashSet<String>();var signatures=new HashSet<String>();
        var structures=new LinkedHashMap<String,Set<String>>();var families=new HashMap<String,String>();
        JsonArray output=new JsonArray();int cubes=0;
        require(overlap(Set.of("band1","band2","band3","badgeA"),Set.of("band1","band2","band3","badgeB"))>=.45,"reused scaffold negative fixture");
        for(var raw:items){var row=raw.getAsJsonObject();String id=row.get("id").getAsString(),family=row.get("family").getAsString();
            require(ids.add(id),"duplicate ID");boolean stable=id.startsWith("stable_");
            require(stable==row.get("stable").getAsBoolean(),"stable variant label");
            String expectedFamily=(id.equals("shrinking_charm")||id.equals("broken_light_charm"))?id:id.replaceFirst("^stable_","").replaceFirst("_charm$","");
            require(family.equals(expectedFamily),"unrelated items cannot declare a shared family: "+id);
            families.put(id,family);
            var model=JsonParser.parseString(Files.readString(assets.resolve("models/item/"+id+".json"))).getAsJsonObject();
            CuboidModel.GSON.fromJson(model,CuboidModel.class);
            var def=JsonParser.parseString(Files.readString(assets.resolve("items/"+id+".json"))).getAsJsonObject().getAsJsonObject("model");
            require(def.get("type").getAsString().equals("minecraft:model")&&def.get("model").getAsString().equals("yichederrpg:item/"+id),"item reference "+id);
            require(model.getAsJsonObject("textures").get("surface").getAsString().equals("yichederrpg:item/light_charm_surface/"+id),"material reference");
            var png=ImageIO.read(assets.resolve("textures/item/light_charm_surface/"+id+".png").toFile());require(png.getWidth()==64&&png.getHeight()==64,"atlas size");
            var primitives=new HashSet<String>();
            for(var rawElement:model.getAsJsonArray("elements")){var e=rawElement.getAsJsonObject();cubes++;
                primitives.add(e.get("from")+"/"+e.get("to")+"/"+e.get("rotation"));
                for(int a=0;a<3;a++)require(e.getAsJsonArray("to").get(a).getAsDouble()>e.getAsJsonArray("from").get(a).getAsDouble(),"zero box "+id);
                for(var value:e.getAsJsonObject("faces").asMap().values()){
                    var face=value.getAsJsonObject();require(face.get("texture").getAsString().equals("#surface"),"face reference");
                    var uv=face.getAsJsonArray("uv");var colors=new HashSet<Integer>();
                    int x0=(int)(uv.get(0).getAsDouble()*4),y0=(int)(uv.get(1).getAsDouble()*4),x1=(int)(uv.get(2).getAsDouble()*4),y1=(int)(uv.get(3).getAsDouble()*4);
                    require(x0>=0&&y0>=0&&x1<=64&&y1<=64&&x1>x0&&y1>y0,"UV bounds");
                    for(int y=y0;y<y1;y++)for(int x=x0;x<x1;x++){int c=png.getRGB(x,y);require((c>>>24)==255,"transparent face "+id);colors.add(c);}require(colors.size()>1,"flat material");
                }
            }
            int count=model.getAsJsonArray("elements").size();require(count<=60&&count==row.get("cubes").getAsInt(),"mesh budget/count");
            structures.put(id,primitives);
            var faces=EquipmentVisualTest.faces(model);var points=SpiritWorkshopVisualTest.points(faces);
            for(var v:points)require(v.isFinite()&&v.x>=0&&v.x<=16&&v.y>=0&&v.y<=16&&v.z>=0&&v.z<=16,"posed boundary "+id+" "+v);
            var signature=points.stream().map(v->String.format(Locale.ROOT,"%.4f,%.4f,%.4f",v.x,v.y,v.z)).sorted().toList().toString();require(signatures.add(signature),"identical mesh (even upgrades require differentiation): "+id);
            var preview=row.deepCopy();preview.add("faces",faces);output.add(preview);
        }
        require(ids.equals(expected),"complete 13 light pairs and two utility charms");
        double maxShared=0;
        for(var a:structures.entrySet())for(var b:structures.entrySet()){
            if(a.getKey().compareTo(b.getKey())>=0||families.get(a.getKey()).equals(families.get(b.getKey())))continue;
            double fraction=overlap(a.getValue(),b.getValue());maxShared=Math.max(maxShared,fraction);
            require(fraction<.45,"different families share a scaffold: "+a.getKey()+" / "+b.getKey()+" = "+fraction);
        }
        // Family identity is preserved, while the normal/stable variants must remain distinguishable.
        for(var family:expectedFamilies)require(overlap(structures.get(family+"_charm"),structures.get("stable_"+family+"_charm"))>.6,"base/upgrade relationship "+family);
        Files.createDirectories(Path.of("build/reports"));Files.writeString(Path.of("build/reports/light-charm-visuals.json"),new Gson().toJson(output));
        System.out.println("PASS: 28 light charms, "+cubes+" cuboids, native parsing, rotated bounds, UV coverage, item references, 13 explicit upgrade pairs; max cross-family exact primitive overlap="+maxShared);
    }
}
