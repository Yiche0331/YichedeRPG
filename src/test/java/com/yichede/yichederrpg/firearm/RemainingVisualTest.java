package com.yichede.yichederrpg.firearm;

import com.google.gson.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Vector3f;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;

/** Actual 26.4.1 native model parsing/rotation/UV export, not an alternate preview-only mesh. */
public final class RemainingVisualTest {
    static void require(boolean v,String m){if(!v)throw new AssertionError(m);}
    static JsonObject read(Path p)throws Exception{return JsonParser.parseString(Files.readString(p)).getAsJsonObject();}
    static String rounded(JsonArray a){var v=new ArrayList<Double>();for(var n:a)v.add(Math.round(n.getAsDouble()*100)/100.0);return v.toString();}
    static JsonObject harvestPoses(CuboidModel model,List<Vector3f> points,String id){
        var poses=new JsonObject();
        for(var context:List.of(ItemDisplayContext.GUI,ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                ItemDisplayContext.FIRST_PERSON_LEFT_HAND,ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                ItemDisplayContext.THIRD_PERSON_LEFT_HAND,ItemDisplayContext.GROUND,ItemDisplayContext.FIXED,ItemDisplayContext.ON_SHELF)){
            var transform=model.transforms().getTransform(context);
            require(transform!=ItemTransform.NO_TRANSFORM,"missing harvest pose "+context);
            var stack=new PoseStack();
            transform.apply(context.leftHand(),stack.last());
            var matrix=stack.last().pose();
            var min=new Vector3f(Float.POSITIVE_INFINITY);var max=new Vector3f(Float.NEGATIVE_INFINITY);
            for(var p:points){
                var v=matrix.transformPosition(new Vector3f(p).div(16)).mul(16);
                require(v.isFinite(),"finite pose "+context);
                if(context.firstPerson()){
                    // 26.4.1 FirstPersonHandsAndItemsRenderer at rest, vanilla 70 degree vertical HUD FOV.
                    int hand=context.leftHand()?-1:1;
                    double halfHeight=(.72-v.z/16)*Math.tan(Math.toRadians(35));
                    double y=(v.y/16-.52)/halfHeight;
                    require(y>-.95 && y<-.05,id+" outside idle vertical framing "+context+" "+y);
                    for(double aspect:new double[]{4.0/3,16.0/9}){
                        double x=(hand*v.x/16+.56)/(halfHeight*aspect);
                        require(x>.2 && x<.96,id+" outside idle side framing "+context+" "+x);
                    }
                }
                min.min(v);max.max(v);
            }
            if(context==ItemDisplayContext.GUI){
                require(min.x>=-7.95&&min.y>=-7.95&&max.x<=7.95&&max.y<=7.95,id+" clips slot "+min+" "+max);
                float minHeight=id.equals("chaos_dao_fruit")?12:10;
                require(max.y-min.y>minHeight && max.x-min.x>9,id+" must fill the slot "+min+" "+max);
            }
            if(context.firstPerson()||context==ItemDisplayContext.THIRD_PERSON_LEFT_HAND||context==ItemDisplayContext.THIRD_PERSON_RIGHT_HAND){
                var extent=new Vector3f(max).sub(min);
                float length=extent.get(extent.maxComponent());
                require(length>4 && length<9,id+" hand size "+context);
            }
            poses.add(context.getSerializedName(),new Gson().toJsonTree(matrix.get(new float[16])));
        }
        return poses;
    }
    public static void main(String[] args)throws Exception{
        Path assets=Path.of("build/resources/main/assets/yichederrpg");
        var manifest=read(Path.of("scripts/remaining-remake-manifest.json"));
        var baseline=read(Path.of("docs/model-remake/remaining-baseline.json"));
        Set<String> expected=new HashSet<>(),seen=new HashSet<>();
        for(var raw:baseline.getAsJsonArray("items"))expected.add(raw.getAsJsonObject().get("id").getAsString());
        var structures=new LinkedHashMap<String,Set<String>>();var families=new HashMap<String,String>();
        var herbs=new MedicinalHerbVisualTest();
        JsonArray output=new JsonArray();int functional=0,count=0,cubes=0,preserved=0,eggs=0,books=0,papers=0;
        for(var raw:manifest.getAsJsonArray("items")){
            var row=raw.getAsJsonObject();String id=row.get("id").getAsString();require(seen.add(id),"duplicate "+id);
            if(row.get("action").getAsString().equals("retired")){
                require(id.equals("spirit_tempering_table"),"only merged workstation retired");
                require(!Files.exists(assets.resolve("items/"+id+".json"))&&!Files.exists(assets.resolve("blockstates/"+id+".json")),"retired block has no active definitions");
                continue;
            }
            if(row.get("action").getAsString().equals("functional")){
                require(id.matches("(rough|bronze|black_iron|spirit|heavenly|chaos)_alchemy_furnace|(qiankun|xumi)_chest_i{1,3}|jiezi_chest|spirit_(farmland(_infuser)?|fluid_(pipe|pump)|gathering_platform)"), "delegated to functional block suite "+id);
                functional++;continue;
            }
            if(row.get("action").getAsString().equals("reviewed_preserved")){preserved++;require(row.has("reason")&&row.has("evidence")&&row.getAsJsonArray("preservedResources").size()>0,"preservation evidence "+id);continue;}
            count++;String path=row.get("modelPath").getAsString();var json=read(assets.resolve("models/"+path+".json"));
            var model=CuboidModel.GSON.fromJson(json,CuboidModel.class);
            var item=read(assets.resolve("items/"+id+".json")).getAsJsonObject("model");
            require(item.get("type").getAsString().equals("minecraft:model")&&item.get("model").getAsString().equals("yichederrpg:item/"+id),"active inventory reference "+id);
            if("medicinal_crop".equals(row.get("scope").getAsString())){
                var herb=herbs.check(assets,row,json,model);
                cubes+=row.get("cubes").getAsInt();output.add(herb);continue;
            }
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
            boolean fruit=id.equals("chaos_dao_fruit");
            if(fruit){
                var states=read(assets.resolve("blockstates/chaos_dao_fruit_block.json")).getAsJsonObject("variants");
                String ripe=states.getAsJsonObject("mature=true").get("model").getAsString();
                require(ripe.equals("yichederrpg:"+row.get("parent").getAsString()) && ripe.equals(String.valueOf(model.parent()))
                        && !ripe.equals(states.getAsJsonObject("mature=false").get("model").getAsString()),"harvest must use ripe fruit");
                require(model.geometry()==null && !json.has("textures") && model.transforms()!=null,"inherit the entire fruit, not a copy");
                json=read(assets.resolve("models/"+row.get("parent").getAsString()+".json"));
                require(CuboidModel.GSON.fromJson(json,CuboidModel.class).geometry()!=null,"ripe geometry");
            }
            int size=fruit?16:128;
            var materials=new HashMap<String,BufferedImage>();
            var slots=fruit?Map.of("fruit","block/chaos_grove/ripe","stem","block/chaos_grove/bark",
                    "tip","block/chaos_grove/gold","leaf","block/chaos_grove/sepal"):Map.of("surface",(row.get("materialScheme").getAsString().equals("facility")?"block/functional/":"item/remaining_surface/")+id);
            for(var slot:slots.entrySet()){
                require(json.getAsJsonObject("textures").get(slot.getKey()).getAsString().equals("yichederrpg:"+slot.getValue()),"material wiring "+id);
                var png=ImageIO.read(assets.resolve("textures/"+slot.getValue()+".png").toFile());
                require(png.getWidth()==size&&png.getHeight()==size,"material size "+id);
                materials.put("#"+slot.getKey(),png);
            }
            int meshSize=json.getAsJsonArray("elements").size();require(meshSize>0&&meshSize<=60&&meshSize==row.get("cubes").getAsInt(),"mesh budget "+id);
            Set<String> primitives=new HashSet<>();families.put(id,row.get("family").getAsString());
            for(var eRaw:json.getAsJsonArray("elements")){
                var e=eRaw.getAsJsonObject();cubes++;primitives.add(rounded(e.getAsJsonArray("from"))+"/"+rounded(e.getAsJsonArray("to"))+"/"+e.get("rotation"));
                for(int a=0;a<3;a++)require(e.getAsJsonArray("to").get(a).getAsDouble()>e.getAsJsonArray("from").get(a).getAsDouble(),"positive volume "+id);
                for(var fRaw:e.getAsJsonObject("faces").asMap().values()){
                    var f=fRaw.getAsJsonObject();var png=materials.get(f.get("texture").getAsString());require(png!=null,"face texture "+id);var uv=f.getAsJsonArray("uv");
                    double scale=size/16.0;
                    int x0=(int)Math.floor(uv.get(0).getAsDouble()*scale),y0=(int)Math.floor(uv.get(1).getAsDouble()*scale);
                    int x1=(int)Math.ceil(uv.get(2).getAsDouble()*scale),y1=(int)Math.ceil(uv.get(3).getAsDouble()*scale);
                    require(x0>=0&&y0>=0&&x1<=size&&y1<=size&&x1>x0&&y1>y0,"UV bounds "+id);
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
            var exported=row.deepCopy();exported.add("faces",faces);
            if(fruit)exported.add("poses",harvestPoses(model,points,id));
            output.add(exported);
        }
        herbs.finish();
        require(seen.equals(expected)&&count==125&&functional==18&&preserved==164&&eggs==15&&books==1&&papers==13,"96 native models + 15 pixel eggs + one pixel book + 13 paper items; 18 functional upgrades, retain 164 earlier decisions and retire merged workstation");
        double maxOverlap=0;String pair="";
        for(var a:structures.entrySet())for(var b:structures.entrySet())if(a.getKey().compareTo(b.getKey())<0&&!families.get(a.getKey()).equals(families.get(b.getKey()))){
            double overlap=LightCharmVisualTest.overlap(a.getValue(),b.getValue());if(overlap>maxOverlap){maxOverlap=overlap;pair=a.getKey()+" / "+b.getKey();}require(overlap<.55,"shared scaffold outside declared series: "+a.getKey()+" / "+b.getKey()+" "+overlap);
        }
        // The multitile teleporter still renders its original center/floor; only its inventory thumbnail is replaced.
        for(String id:List.of("psynergy_teleport_array","broken_psynergy_teleport_array"))require(read(assets.resolve("models/block/"+id+".json")).has("parent"),"retain tiled teleporter "+id);
        Files.createDirectories(Path.of("build/reports"));Files.writeString(Path.of("build/reports/remaining-visuals.json"),new Gson().toJson(output));
        System.out.println("PASS: "+count+" remade assets / "+cubes+" model elements; "+functional+" functional upgrades; "+preserved+" preservation records; native model, active references, rotated bounds, UV and material checks; max cross-family overlap="+maxOverlap+" ("+pair+")");
    }
}
