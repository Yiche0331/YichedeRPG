package com.yichede.yichederrpg.firearm;

import com.geckolib.loading.definition.geometry.Geometry;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.util.RenderUtil;
import com.google.gson.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.resources.model.cuboid.*;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.util.*;

/** CPU-only native/Gecko bake, real UV coverage and animation-keyframe export. */
public final class SpiritWorkshopVisualTest {
    public static void main(String[] args) throws Exception {
        Path assets=Path.of("build/resources/main/assets/yichederrpg");
        var manifest=JsonParser.parseString(Files.readString(Path.of("build/reports/spirit-machines.json"))).getAsJsonArray();
        JsonArray previews=new JsonArray();int machines=0,tools=0,cubes=0,frames=0;
        for(var row:manifest){
            var e=row.getAsJsonObject();String id=e.get("id").getAsString();boolean machine=e.get("machine").getAsBoolean();
            var json=JsonParser.parseString(Files.readString(assets.resolve("models/"+(machine?"block/":"item/")+id+".json"))).getAsJsonObject();
            CuboidModel.GSON.fromJson(json,CuboidModel.class);
            var png=ImageIO.read(assets.resolve("textures/"+(machine?"block/functional/":"item/spirit_machine_surface/")+id+".png").toFile());
            require(png.getWidth()==64&&png.getHeight()==64,"atlas size");
            require(json.getAsJsonArray("elements").size()<=100,"geometry budget "+id);
            for(var raw:json.getAsJsonArray("elements")){
                cubes++;
                var element=CuboidModel.GSON.fromJson(raw,CuboidModelElement.class);
                for(var f:element.faces().values()){
                    var uv=f.uvs();require(uv!=null&&uv.minU()>=0&&uv.maxU()<=16&&uv.minV()>=0&&uv.maxV()<=16,"UV bounds");
                    var colors=new HashSet<Integer>();
                    for(int y=(int)(uv.minV()*4);y<(int)(uv.maxV()*4);y++)for(int x=(int)(uv.minU()*4);x<(int)(uv.maxU()*4);x++){
                        int pixel=png.getRGB(x,y);require((pixel>>>24)==255,"opaque UV");colors.add(pixel);
                    }
                    require(colors.size()>1,"textured face "+id);
                }
            }
            var nativeFaces=EquipmentVisualTest.faces(json);
            JsonObject preview=new JsonObject();preview.addProperty("id",id);preview.addProperty("machine",machine);
            preview.add("faces",nativeFaces);
            if(machine){
                machines++;
                var g=Geometry.GSON.fromJson(Files.readString(assets.resolve("geo/block/"+id+".geo.json")),Geometry.class);
                var baked=g.bake(Identifier.fromNamespaceAndPath("yichederrpg","geo/block/"+id));
                var animations=JsonParser.parseString(Files.readString(assets.resolve("animations/block/"+id+".animation.json"))).getAsJsonObject().getAsJsonObject("animations");
                var idle=animations.getAsJsonObject("animation.yichederrpg."+id+".idle");
                var work=animations.getAsJsonObject("animation.yichederrpg."+id+".working");
                require(idle!=null&&work!=null,"idle/work animations");
                JsonArray idleFaces=new JsonArray();
                for(var b:baked.topLevelBones())collect(b,new PoseStack(),idle.getAsJsonObject("bones"),0,idleFaces);
                List<Vector3f> expected=points(nativeFaces),actual=points(idleFaces);
                for(var v:expected)v.add(-8,0,-8);
                for(var v:expected)require(actual.stream().anyMatch(a->a.distanceSquared(v)<1e-7),"native/Gecko mismatch "+id+" "+v);
                for(var v:actual)require(expected.stream().anyMatch(a->a.distanceSquared(v)<1e-7),"extra Gecko vertex "+id);
                JsonArray samples=new JsonArray();samples.add(idleFaces);
                for(int i=0;i<=12;i++){
                    JsonArray faces=new JsonArray();for(var b:baked.topLevelBones())collect(b,new PoseStack(),work.getAsJsonObject("bones"),i/4F,faces);
                    for(var v:points(faces))require(v.isFinite()&&Math.abs(v.x)<16&&Math.abs(v.z)<16&&v.y>=-.1&&v.y<24,"animated bounds "+id);
                    if(i==0||i==6||i==12)samples.add(faces);frames++;
                }
                preview.add("frames",samples);
            }else tools++;
            previews.add(preview);
        }
        require(machines==6&&tools==6,"complete coverage");
        Files.writeString(Path.of("build/reports/spirit-workshop-visuals.json"),new Gson().toJson(previews));
        System.out.println("PASS: six machines/six tools, "+cubes+" cuboids, six native/Gecko matches, "+frames+" animation samples and full atlas coverage");
    }
    static List<Vector3f> points(JsonArray faces){
        var p=new ArrayList<Vector3f>();for(var f:faces)for(var v:f.getAsJsonObject().getAsJsonArray("vertices")){
            var a=v.getAsJsonArray();p.add(new Vector3f(a.get(0).getAsFloat(),a.get(1).getAsFloat(),a.get(2).getAsFloat()));
        }return p;
    }
    static float[] sample(JsonElement raw,float t,float defaultValue){
        if(raw==null)return new float[]{defaultValue,defaultValue,defaultValue};
        if(raw.isJsonArray()){var a=raw.getAsJsonArray();return new float[]{a.get(0).getAsFloat(),a.get(1).getAsFloat(),a.get(2).getAsFloat()};}
        var keys=raw.getAsJsonObject().keySet().stream().sorted(Comparator.comparingDouble(Double::parseDouble)).toList();
        String a=keys.getFirst(),b=keys.getLast();for(String k:keys){if(Float.parseFloat(k)<=t)a=k;if(Float.parseFloat(k)>=t){b=k;break;}}
        float start=Float.parseFloat(a),end=Float.parseFloat(b),f=end==start?0:Math.clamp((t-start)/(end-start),0,1);
        float[] x=sample(raw.getAsJsonObject().get(a),t,defaultValue),y=sample(raw.getAsJsonObject().get(b),t,defaultValue);
        for(int i=0;i<3;i++)x[i]+=(y[i]-x[i])*f;return x;
    }
    static void collect(GeoBone bone,PoseStack stack,JsonObject animations,float time,JsonArray output){
        stack.pushPose();var snapshot=BoneSnapshot.create(bone);var pose=animations.getAsJsonObject(bone.name());
        if(pose!=null){var r=sample(pose.get("rotation"),time,0);var t=sample(pose.get("position"),time,0);var s=sample(pose.get("scale"),time,1);
            snapshot.setRotX((float)Math.toRadians(r[0])).setRotY((float)Math.toRadians(r[1])).setRotZ((float)Math.toRadians(r[2]));
            snapshot.setTranslation(t[0],t[1],t[2]).setScaleX(s[0]).setScaleY(s[1]).setScaleZ(s[2]);}
        bone.frameSnapshot=snapshot;RenderUtil.prepMatrixForBone(stack,bone);
        if(bone instanceof CuboidGeoBone cb)for(var cube:cb.cubes){
            stack.pushPose();cube.translateToPivotPoint(stack);cube.rotate(stack);cube.translateAwayFromPivotPoint(stack);
            for(var q:cube.quads())if(q!=null){JsonArray vertices=new JsonArray();for(var v:q.vertices()){
                var point=stack.last().pose().transformPosition(new Vector3f(v.posX(),v.posY(),v.posZ())).mul(16);
                JsonArray a=new JsonArray();a.add(point.x);a.add(point.y);a.add(point.z);a.add(v.texU());a.add(v.texV());vertices.add(a);
            }JsonObject face=new JsonObject();face.add("vertices",vertices);output.add(face);}stack.popPose();
        }
        for(var child:bone.children())collect(child,stack,animations,time,output);
        stack.popPose();bone.frameSnapshot=null;
    }
    static void require(boolean b,String message){if(!b)throw new AssertionError(message);}
}
