package com.yichede.yichederrpg.firearm;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.loading.definition.geometry.Geometry;
import com.geckolib.util.RenderUtil;
import com.google.gson.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.yichede.yichederrpg.firearm.client.FirearmAnimationPose;
import net.minecraft.resources.Identifier;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import org.joml.Vector3f;
import java.nio.file.*;
import java.util.*;

/** Real GeckoLib CPU bake and transform checks. No client, window, network or world. */
public final class FirearmAnimationTest {
    public static void main(String[] args) throws Exception {
        String[] ids={"spirit_pistol","spirit_revolver","spirit_smg","spirit_rifle","spirit_shotgun",
                "spirit_sniper","spirit_grenade_launcher","spirit_machine_gun","starpath_spirit_gun"};
        JsonArray previews=new JsonArray(); int cubes=0, samples=0;
        for(String id:ids) {
            Path assets=Path.of("build/resources/main/assets/yichederrpg");
            var geometry=Geometry.GSON.fromJson(Files.readString(assets.resolve("geo/firearm/"+id+".geo.json")),Geometry.class);
            var baked=geometry.bake(Identifier.fromNamespaceAndPath("yichederrpg","geo/firearm/"+id));
            var nativeJson=JsonParser.parseString(Files.readString(assets.resolve("models/item/"+id+".json"))).getAsJsonObject();
            if(id.equals("spirit_pistol")) {
                JsonObject internal=null;
                for(var raw:nativeJson.getAsJsonArray("elements"))if(raw.getAsJsonObject().get("name").getAsString().startsWith("angled_grip"))internal=raw.deepCopy().getAsJsonObject();
                if(internal==null)throw new AssertionError("missing grip");
                for(int i=0;i<3;i++){
                    internal.getAsJsonArray("from").set(i,new JsonPrimitive(internal.getAsJsonArray("from").get(i).getAsFloat()+.18F));
                    internal.getAsJsonArray("to").set(i,new JsonPrimitive(internal.getAsJsonArray("to").get(i).getAsFloat()-.18F));
                }
                nativeJson.getAsJsonArray("elements").add(internal);
            }
            List<Vector3f> expected=new ArrayList<>();
            for(var element:nativeJson.getAsJsonArray("elements")) {
                var e=CuboidModel.GSON.fromJson(element,CuboidModelElement.class);
                var raw=element.getAsJsonObject();float[] from=vec(raw.getAsJsonArray("from")),to=vec(raw.getAsJsonArray("to"));
                for(int n=0;n<8;n++){
                    var v=new Vector3f((n&1)==0?from[0]:to[0],(n&2)==0?from[1]:to[1],(n&4)==0?from[2]:to[2]).div(16);
                    if(e.rotation()!=null){v.sub(e.rotation().origin());e.rotation().transform().transformPosition(v);v.add(e.rotation().origin());}
                    expected.add(v.sub(.5F,.5F,.5F));
                }
            }
            List<Vector3f> actual=new ArrayList<>();
            var idle=FirearmAnimationPose.sample(id,-1,0);
            JsonArray idleFaces=new JsonArray();
            collect(baked.topLevelBones()[0],new PoseStack(),idle,idleFaces,actual);
            for(var point:expected) if(actual.stream().noneMatch(v->v.distanceSquared(point)<1e-9))
                throw new AssertionError("Gecko conversion changed native geometry "+id+" "+point+" nearest "+actual.stream().min(Comparator.comparingDouble(v->v.distanceSquared(point))).orElseThrow());
            for(var point:actual) if(expected.stream().noneMatch(v->v.distanceSquared(point)<1e-9))
                throw new AssertionError("Unexpected Gecko vertex "+id+" "+point);
            int modelCubes=baked.boneLookup().get().values().stream().mapToInt(b->b instanceof CuboidGeoBone c?c.cubes.length:0).sum();
            if(modelCubes!=nativeJson.getAsJsonArray("elements").size())throw new AssertionError("lost cuboids");
            cubes+=modelCubes;
            var root=baked.getBone("root").orElseThrow();
            var muzzle=baked.getBone("muzzle").orElseThrow();
            if(muzzle.parent()!=root || ((CuboidGeoBone)muzzle).cubes.length!=9)throw new AssertionError("unprotected muzzle");
            Vector3f muzzlePos=new Vector3f(root.pivotX()/16,root.pivotY()/16,root.pivotZ()/16);
            for(int i=0;i<=100;i++)for(boolean reload:new boolean[]{false,true}){
                var p=FirearmAnimationPose.sample(id,reload?-1:i/20F,reload?i/100F:0);
                root.frameSnapshot=BoneSnapshot.create(root).setRotZ(p.roll());
                PoseStack matrix=new PoseStack(); RenderUtil.prepMatrixForBone(matrix,root);
                var transformed=matrix.last().pose().transformPosition(new Vector3f(muzzlePos));
                var axis=matrix.last().pose().transformDirection(new Vector3f(0,0,-1));
                if(transformed.distanceSquared(muzzlePos)>1e-10||axis.distanceSquared(new Vector3f(0,0,-1))>1e-10)
                    throw new AssertionError("animation moves muzzle or bore axis "+id);
                for(float v:new float[]{p.roll(),p.actionZ(),p.actionXRotation(),p.magazineX(),p.magazineY(),p.magazineXRotation()})
                    if(!Float.isFinite(v)||Math.abs(v)>7)throw new AssertionError("unbounded animation");
                samples++;
            }
            if(!idle.equals(FirearmAnimationPose.sample(id,6,1))||!idle.equals(FirearmAnimationPose.sample(id,-1,2)))
                throw new AssertionError("animation failed to reset");
            JsonObject preview=new JsonObject();preview.addProperty("id",id);JsonArray frames=new JsonArray();
            for(float[] sample:new float[][]{{-1,0},{2.5F,0},{-1,.25F},{-1,.5F},{-1,.8F},{-1,1}}){
                JsonArray faces=new JsonArray();collect(root,new PoseStack(),FirearmAnimationPose.sample(id,sample[0],sample[1]),faces,new ArrayList<>());
                frames.add(faces);
            }
            preview.add("frames",frames);previews.add(preview);
        }
        Files.createDirectories(Path.of("build/reports"));
        Files.writeString(Path.of("build/reports/firearm-animation-geometry.json"),new Gson().toJson(previews));
        System.out.println("PASS: 9 GeckoLib models / "+cubes+" cuboids matched to current native models including concealed magazine / "+samples+" muzzle and reset checks");
    }
    private static float[] vec(JsonArray a){return new float[]{a.get(0).getAsFloat(),a.get(1).getAsFloat(),a.get(2).getAsFloat()};}
    static void collect(GeoBone bone,PoseStack stack,FirearmAnimationPose p,JsonArray out,List<Vector3f> points){
        stack.pushPose(); var snapshot=BoneSnapshot.create(bone);
        switch(bone.name()){
            case "root" -> snapshot.setRotZ(p.roll());
            case "action" -> snapshot.setTranslateZ(p.actionZ()).setRotX(p.actionXRotation());
            case "magazine" -> snapshot.setTranslation(p.magazineX(),p.magazineY(),0).setRotX(p.magazineXRotation());
        }
        bone.frameSnapshot=snapshot;RenderUtil.prepMatrixForBone(stack,bone);
        if(bone instanceof CuboidGeoBone b)for(var cube:b.cubes){
            stack.pushPose();cube.translateToPivotPoint(stack);cube.rotate(stack);cube.translateAwayFromPivotPoint(stack);
            for(var quad:cube.quads())if(quad!=null){
                JsonObject f=new JsonObject();JsonArray vertices=new JsonArray();
                for(var v:quad.vertices()){
                    var point=stack.last().pose().transformPosition(new Vector3f(v.posX(),v.posY(),v.posZ()));points.add(point);
                    if(!point.isFinite())throw new AssertionError("invalid vertex");
                    JsonArray a=new JsonArray();a.add(point.x*16);a.add(point.y*16);a.add(point.z*16);a.add(v.texU());a.add(v.texV());vertices.add(a);
                }
                f.add("vertices",vertices);f.addProperty("bone",bone.name());out.add(f);
            }
            stack.popPose();
        }
        for(var child:bone.children())collect(child,stack,p,out,points);
        stack.popPose();bone.frameSnapshot=null;
    }
}
