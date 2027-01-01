package com.yichede.yichederrpg.firearm;

import com.google.gson.*;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;

/** Native resource checks and exact piecewise containment within the unchanged altar collision union. */
public final class TalismanVisualTest {
    static void require(boolean v,String m){if(!v)throw new AssertionError(m);}
    static List<double[]> altarShape()throws Exception{
        var source=Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/block/SpiritTalismanAltarBlock.java"));
        var section=source.substring(source.indexOf("SHAPE ="),source.indexOf("public SpiritTalismanAltarBlock("));
        var boxes=new ArrayList<double[]>();var m=Pattern.compile("box\\(([^)]+)\\)").matcher(section);
        while(m.find())boxes.add(Arrays.stream(m.group(1).split(",")).map(String::trim).map(s->s.replace("D","")).mapToDouble(Double::parseDouble).toArray());
        require(boxes.size()==5,"original collision union");return boxes;
    }
    static void contained(JsonObject element,List<double[]> shape){
        require(!element.has("rotation"),"altar containment assumes axis-aligned elements");
        var cuts=new ArrayList<List<Double>>();
        for(int a=0;a<3;a++){
            double lo=element.getAsJsonArray("from").get(a).getAsDouble(),hi=element.getAsJsonArray("to").get(a).getAsDouble();
            var axis=new TreeSet<Double>();axis.add(lo);axis.add(hi);
            for(var b:shape)for(double v:new double[]{b[a],b[a+3]})if(v>lo&&v<hi)axis.add(v);
            var sorted=new ArrayList<>(axis);var sample=new ArrayList<Double>();for(int i=1;i<sorted.size();i++)sample.add((sorted.get(i-1)+sorted.get(i))/2);cuts.add(sample);
        }
        for(double x:cuts.get(0))for(double y:cuts.get(1))for(double z:cuts.get(2))
            require(shape.stream().anyMatch(b->x>=b[0]&&x<=b[3]&&y>=b[1]&&y<=b[4]&&z>=b[2]&&z<=b[5]),"altar outside existing collision: "+element.get("name"));
    }
    public static void main(String[] args)throws Exception{
        Path assets=Path.of("build/resources/main/assets/yichederrpg");
        var manifest=JsonParser.parseString(Files.readString(Path.of("scripts/talisman-remake-manifest.json"))).getAsJsonObject().getAsJsonArray("items");
        var ids=new HashSet<String>();var expected=new HashSet<String>();for(var tier:List.of("low","mid","high")){expected.add("skill_talisman_"+tier);expected.add("blank_skill_talisman_"+tier);}expected.addAll(List.of("skill_rune","hub_barrier_repair_charm","spirit_talisman_altar"));
        var structures=new LinkedHashMap<String,Set<String>>();var family=new HashMap<String,String>();var shapes=new HashSet<String>();var collision=altarShape();JsonArray output=new JsonArray();int cubes=0;
        for(var raw:manifest){var row=raw.getAsJsonObject();String id=row.get("id").getAsString(),path=row.get("modelPath").getAsString();boolean block=row.get("block").getAsBoolean();require(ids.add(id),"duplicate ID");
            String declared=row.get("family").getAsString();family.put(id,declared);
            String expectedFamily=id.contains("skill_talisman_")?id.replaceFirst("^blank_",""):switch(id){case "skill_rune"->"five_domain_rune";case "hub_barrier_repair_charm"->"barrier_repair";case "spirit_talisman_altar"->"imprint_altar";default->"invalid";};require(declared.equals(expectedFamily),"family exception scope");
            var json=JsonParser.parseString(Files.readString(assets.resolve("models/"+path+".json"))).getAsJsonObject();CuboidModel.GSON.fromJson(json,CuboidModel.class);
            var def=JsonParser.parseString(Files.readString(assets.resolve("items/"+id+".json"))).getAsJsonObject().getAsJsonObject("model");require(def.get("type").getAsString().equals("minecraft:model")&&def.get("model").getAsString().equals("yichederrpg:item/"+id),"item reference");
            if(block){
                var wrapper=JsonParser.parseString(Files.readString(assets.resolve("models/item/"+id+".json"))).getAsJsonObject();require(wrapper.get("parent").getAsString().equals("yichederrpg:"+path),"block item inheritance");
                var state=JsonParser.parseString(Files.readString(assets.resolve("blockstates/"+id+".json"))).getAsJsonObject();require(state.getAsJsonObject("variants").getAsJsonObject("").get("model").getAsString().equals("yichederrpg:"+path),"placed block reference");
            }
            String pathPrefix=block?"block/functional/":"item/talisman_surface/";
            require(json.getAsJsonObject("textures").get("surface").getAsString().equals("yichederrpg:"+pathPrefix+id),"atlas reference");
            var png=ImageIO.read(assets.resolve("textures/"+pathPrefix+id+".png").toFile());require(png.getWidth()==64&&png.getHeight()==64,"atlas size");var primitives=new HashSet<String>();
            for(var eRaw:json.getAsJsonArray("elements")){var e=eRaw.getAsJsonObject();cubes++;primitives.add(e.get("from")+"/"+e.get("to")+"/"+e.get("rotation"));
                if(block)contained(e,collision);
                if(id.contains("skill_talisman_")){
                    String part=e.get("name").getAsString();
                    require(part.startsWith("paper_")||part.startsWith("ink_"),"paper talismans cannot contain frames, rods, cords or ornaments: "+part);
                    double thickness=e.getAsJsonArray("to").get(2).getAsDouble()-e.getAsJsonArray("from").get(2).getAsDouble();
                    require(thickness<=(part.startsWith("paper_")?.09:.02),"paper/ink thickness "+id);
                }
                if(id.startsWith("blank_"))require(!e.get("name").getAsString().contains("spell"),"blank writing area");
                for(int a=0;a<3;a++)require(e.getAsJsonArray("to").get(a).getAsDouble()>e.getAsJsonArray("from").get(a).getAsDouble(),"positive volume");
                for(var face:e.getAsJsonObject("faces").asMap().values()){
                    var f=face.getAsJsonObject();require(f.get("texture").getAsString().equals("#surface"),"face texture");var uv=f.getAsJsonArray("uv");var colors=new HashSet<Integer>();
                    int x0=(int)(uv.get(0).getAsDouble()*4),y0=(int)(uv.get(1).getAsDouble()*4),x1=(int)(uv.get(2).getAsDouble()*4),y1=(int)(uv.get(3).getAsDouble()*4);
                    require(x0>=0&&y0>=0&&x1<=64&&y1<=64&&x1>x0&&y1>y0,"UV bounds");
                    for(int y=y0;y<y1;y++)for(int x=x0;x<x1;x++){int c=png.getRGB(x,y);require((c>>>24)==255,"opaque UV");colors.add(c);}require(colors.size()>1,"material variation");
                }
            }
            int count=json.getAsJsonArray("elements").size();require(count<=60&&count==row.get("cubes").getAsInt(),"mesh budget/count");structures.put(id,primitives);
            var faces=EquipmentVisualTest.faces(json);var points=SpiritWorkshopVisualTest.points(faces);
            for(var v:points)require(v.isFinite()&&v.x>=0&&v.x<=16&&v.y>=0&&v.y<=16&&v.z>=0&&v.z<=16,"bounds "+id+" "+v);
            if(id.contains("skill_talisman_")){
                double zMin=points.stream().mapToDouble(v->v.z).min().orElseThrow(),zMax=points.stream().mapToDouble(v->v.z).max().orElseThrow();
                require(zMax-zMin<.25,"entire talisman must remain paper-thin, including curled edges: "+id);
                double w=points.stream().mapToDouble(v->v.x).max().orElseThrow()-points.stream().mapToDouble(v->v.x).min().orElseThrow();
                double h=points.stream().mapToDouble(v->v.y).max().orElseThrow()-points.stream().mapToDouble(v->v.y).min().orElseThrow();
                require(h/w>2.3,"long narrow paper silhouette: "+id);
            }
            require(shapes.add(points.stream().map(v->String.format(Locale.ROOT,"%.4f,%.4f,%.4f",v.x,v.y,v.z)).sorted().toList().toString()),"identical model "+id);
            var preview=row.deepCopy();preview.add("faces",faces);output.add(preview);
        }
        require(ids.equals(expected),"complete batch");double maxOverlap=0;
        for(var a:structures.entrySet())for(var b:structures.entrySet())if(a.getKey().compareTo(b.getKey())<0&&!family.get(a.getKey()).equals(family.get(b.getKey()))){double overlap=LightCharmVisualTest.overlap(a.getValue(),b.getValue());maxOverlap=Math.max(maxOverlap,overlap);require(overlap<.45,"shared scaffold outside family");}
        for(var tier:List.of("low","mid","high"))require(LightCharmVisualTest.overlap(structures.get("blank_skill_talisman_"+tier),structures.get("skill_talisman_"+tier))>.9,"blank/imprinted structural correspondence");
        Files.writeString(Path.of("build/reports/talisman-visuals.json"),new Gson().toJson(output));
        System.out.println("PASS: 9 talisman assets / "+cubes+" cuboids, native meshes, UV coverage, three blank/imprinted pairs, placed/item altar wiring and collision containment; max cross-family overlap="+maxOverlap);
    }
}
