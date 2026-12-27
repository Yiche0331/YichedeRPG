package com.yichede.yichederrpg.firearm;

import com.google.gson.*;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.util.*;

/** Actual 26.4.1 native model parsing/rotation/UV export, not an alternate preview-only mesh. */
public final class RemainingVisualTest {
    static void require(boolean v,String m){if(!v)throw new AssertionError(m);}
    static JsonObject read(Path p)throws Exception{return JsonParser.parseString(Files.readString(p)).getAsJsonObject();}
    static String rounded(JsonArray a){var v=new ArrayList<Double>();for(var n:a)v.add(Math.round(n.getAsDouble()*100)/100.0);return v.toString();}
    public static void main(String[] args)throws Exception{
        Path assets=Path.of("build/resources/main/assets/yichederrpg");
        var manifest=read(Path.of("scripts/remaining-remake-manifest.json"));
        var baseline=read(Path.of("docs/model-remake/remaining-baseline.json"));
        Set<String> expected=new HashSet<>(),seen=new HashSet<>();
        for(var raw:baseline.getAsJsonArray("items"))expected.add(raw.getAsJsonObject().get("id").getAsString());
        var structures=new LinkedHashMap<String,Set<String>>();var families=new HashMap<String,String>();
        JsonArray output=new JsonArray();int count=0,cubes=0,preserved=0,eggs=0,books=0,papers=0;
        for(var raw:manifest.getAsJsonArray("items")){
            var row=raw.getAsJsonObject();String id=row.get("id").getAsString();require(seen.add(id),"duplicate "+id);
            if(row.get("action").getAsString().equals("retired")){
                require(id.equals("spirit_tempering_table"),"only merged workstation retired");
                require(!Files.exists(assets.resolve("items/"+id+".json"))&&!Files.exists(assets.resolve("blockstates/"+id+".json")),"retired block has no active definitions");
                continue;
            }
            if(row.get("action").getAsString().equals("reviewed_preserved")){preserved++;require(row.has("reason")&&row.has("evidence")&&row.getAsJsonArray("preservedResources").size()>0,"preservation evidence "+id);continue;}
            count++;String path=row.get("modelPath").getAsString();var json=read(assets.resolve("models/"+path+".json"));
            CuboidModel.GSON.fromJson(json,CuboidModel.class);
            var item=read(assets.resolve("items/"+id+".json")).getAsJsonObject("model");
            require(item.get("type").getAsString().equals("minecraft:model")&&item.get("model").getAsString().equals("yichederrpg:item/"+id),"active inventory reference "+id);
            if(row.get("generated").getAsBoolean()){
                boolean paper=row.get("materialScheme").getAsString().equals("ink_on_fibrous_paper");
                if(paper){
                    papers++;
                    require(id.endsWith("_skill_page")||id.endsWith("_skill_page_pack")||id.endsWith("_ticket")||id.equals("mai_lottery"),"known paper item "+id);
                    require(!json.has("elements")&&!json.has("display")&&json.get("parent").getAsString().equals("minecraft:item/generated"),"paper uses native item silhouette and hand transforms "+id);
                    require(json.getAsJsonObject("textures").get("layer0").getAsString().equals("yichederrpg:item/remaining_surface/"+id),"paper texture wiring "+id);
                    var sprite=ImageIO.read(assets.resolve("textures/item/remaining_surface/"+id+".png").toFile());
                    require(sprite.getWidth()==32&&sprite.getHeight()==32,"32px paper art "+id);
                    int area=0;Set<Integer> colors=new HashSet<>();
                    for(int y=0;y<32;y++)for(int x=0;x<32;x++){int c=sprite.getRGB(x,y);require((c>>>24)==0||(c>>>24)==255,"crisp paper alpha "+id);if((c>>>24)==255){area++;colors.add(c);}}
                    require(area>=280&&area<=800&&colors.size()>=9,"paper texture, printed inks and transparent tears "+id);
                    var pixelSource=Path.of("src/main/texture_sources/item/remaining_surface/"+id);
                    var rows=Files.readAllLines(Path.of(pixelSource+".txt"));
                    var palette=read(Path.of(pixelSource+".palette.json"));
                    for(int y=0;y<32;y++)for(int x=0;x<32;x++){
                        int expectedPixel=(int)Long.parseLong(palette.get(String.valueOf(rows.get(y).charAt(x))).getAsString(),16);
                        require(sprite.getRGB(x,y)==expectedPixel,"actual PNG matches reviewed source pixels "+id+" "+x+","+y);
                    }
                    output.add(row.deepCopy());continue;
                }
                boolean book=id.equals("teleport_book");if(book)books++;else{eggs++;require(id.endsWith("_spawn_egg"),"known generated item "+id);}
                require(!json.has("elements")&&!json.has("display")&&json.get("parent").getAsString().equals("minecraft:item/generated"),"vanilla generated item and inherited hand transforms "+id);
                require(json.getAsJsonObject("textures").get("layer0").getAsString().equals("yichederrpg:item/remaining_surface/"+id),"egg texture wiring "+id);
                var sprite=ImageIO.read(assets.resolve("textures/item/remaining_surface/"+id+".png").toFile());require(sprite.getWidth()==16&&sprite.getHeight()==16,"vanilla pixel scale "+id);
                int opaque=0;var colors=new HashSet<Integer>();for(int y=0;y<16;y++)for(int x=0;x<16;x++){int c=sprite.getRGB(x,y);if((c>>>24)>0){opaque++;colors.add(c);require((c>>>24)==255,"no smoothed egg alpha "+id);}}
                require(opaque>100&&opaque<180&&colors.size()>=6,"shaded pixel item, transparent outline "+id);
                if(book){
                    require(sprite.getRGB(8,2)==0xFFCBAC63,"book gold corner");
                    require(sprite.getRGB(8,4)==0xFF68D9CC,"cyan portal seal");
                    require(sprite.getRGB(9,10)==0xFF242333&&sprite.getRGB(10,10)==0xFFE2DCCB,"separate cover edge and paper pages");
                    require((sprite.getRGB(0,0)>>>24)==0&&(sprite.getRGB(8,1)>>>24)==255&&(sprite.getRGB(6,14)>>>24)==255,"diagonal book silhouette");
                }else require((sprite.getRGB(0,0)>>>24)==0&&(sprite.getRGB(7,2)>>>24)==255,"egg outline "+id);
                output.add(row.deepCopy());continue;
            }
            if(row.get("block").getAsBoolean()){
                require(read(assets.resolve("models/item/"+id+".json")).get("parent").getAsString().equals("yichederrpg:"+path),"item/block wiring "+id);
                require(Files.readString(assets.resolve("blockstates/"+id+".json")).contains("yichederrpg:"+path),"blockstate wiring "+id);
            }
            require(json.getAsJsonObject("textures").get("surface").getAsString().equals("yichederrpg:item/remaining_surface/"+id),"material wiring "+id);
            var png=ImageIO.read(assets.resolve("textures/item/remaining_surface/"+id+".png").toFile());require(png.getWidth()==128&&png.getHeight()==128,"per-object detailed atlas size "+id);
            int meshSize=json.getAsJsonArray("elements").size();require(meshSize>0&&meshSize<=60&&meshSize==row.get("cubes").getAsInt(),"mesh budget "+id);
            Set<String> primitives=new HashSet<>();families.put(id,row.get("family").getAsString());
            for(var eRaw:json.getAsJsonArray("elements")){
                var e=eRaw.getAsJsonObject();cubes++;primitives.add(rounded(e.getAsJsonArray("from"))+"/"+rounded(e.getAsJsonArray("to"))+"/"+e.get("rotation"));
                for(int a=0;a<3;a++)require(e.getAsJsonArray("to").get(a).getAsDouble()>e.getAsJsonArray("from").get(a).getAsDouble(),"positive volume "+id);
                for(var fRaw:e.getAsJsonObject("faces").asMap().values()){
                    var f=fRaw.getAsJsonObject();require(f.get("texture").getAsString().equals("#surface"),"face texture "+id);var uv=f.getAsJsonArray("uv");
                    int x0=(int)(uv.get(0).getAsDouble()*8),y0=(int)(uv.get(1).getAsDouble()*8),x1=(int)(uv.get(2).getAsDouble()*8),y1=(int)(uv.get(3).getAsDouble()*8);
                    require(x0>=0&&y0>=0&&x1<=128&&y1<=128&&x1>x0&&y1>y0,"UV bounds "+id);
                    Set<Integer> colors=new HashSet<>();for(int y=y0;y<y1;y++)for(int x=x0;x<x1;x++){int c=png.getRGB(x,y);require((c>>>24)==255,"opaque atlas "+id);colors.add(c);}require(colors.size()>1,"non-flat material "+id);
                }
            }
            structures.put(id,primitives);var faces=EquipmentVisualTest.faces(json);var points=SpiritWorkshopVisualTest.points(faces);
            for(var v:points)require(v.isFinite()&&v.x>=-.001&&v.x<=16.001&&v.y>=-.001&&v.y<=16.001&&v.z>=-.001&&v.z<=16.001,"rotated bounds "+id+" "+v);
            if(id.equals("spirit_guiding_relay"))for(var v:points)require(v.y<=2.001,"relay matches existing low collision height");
            if(id.equals("psynergy_turret")){
                var muzzle=json.getAsJsonArray("elements").asList().stream().map(JsonElement::getAsJsonObject).filter(e->e.get("name").getAsString().equals("muzzle")).findFirst().orElseThrow();
                var lo=muzzle.getAsJsonArray("from");var hi=muzzle.getAsJsonArray("to");require(Math.abs((lo.get(0).getAsDouble()+hi.get(0).getAsDouble())/2-8)<.001&&Math.abs((lo.get(1).getAsDouble()+hi.get(1).getAsDouble())/2-10)<.001&&lo.get(2).getAsDouble()<.01,"north muzzle anchor retained");
            }
            if(id.endsWith("_skill_page")){
                double depth=points.stream().mapToDouble(v->v.z).max().orElseThrow()-points.stream().mapToDouble(v->v.z).min().orElseThrow();require(depth<.3,"thin loose page "+id);
                require(json.getAsJsonArray("elements").asList().stream().map(e->e.getAsJsonObject().get("name").getAsString()).noneMatch(n->n.contains("frame")||n.contains("rod")),"no framed page "+id);
            }
            var exported=row.deepCopy();exported.add("faces",faces);output.add(exported);
        }
        require(seen.equals(expected)&&count==113&&preserved==194&&eggs==15&&books==1&&papers==13,"84 native models + 15 pixel eggs + one pixel book + 13 paper items; retain 194 earlier decisions and retire merged workstation");
        double maxOverlap=0;String pair="";
        for(var a:structures.entrySet())for(var b:structures.entrySet())if(a.getKey().compareTo(b.getKey())<0&&!families.get(a.getKey()).equals(families.get(b.getKey()))){
            double overlap=LightCharmVisualTest.overlap(a.getValue(),b.getValue());if(overlap>maxOverlap){maxOverlap=overlap;pair=a.getKey()+" / "+b.getKey();}require(overlap<.55,"shared scaffold outside declared series: "+a.getKey()+" / "+b.getKey()+" "+overlap);
        }
        // The multitile teleporter still renders its original center/floor; only its inventory thumbnail is replaced.
        for(String id:List.of("psynergy_teleport_array","broken_psynergy_teleport_array"))require(read(assets.resolve("models/block/"+id+".json")).has("parent"),"retain tiled teleporter "+id);
        Files.createDirectories(Path.of("build/reports"));Files.writeString(Path.of("build/reports/remaining-visuals.json"),new Gson().toJson(output));
        System.out.println("PASS: "+count+" remade assets / "+cubes+" cuboids; 194 preservation records; native model, active references, rotated bounds, UV and material checks; max cross-family overlap="+maxOverlap+" ("+pair+")");
    }
}
