package com.yichede.yichederrpg.firearm;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.loading.definition.geometry.Geometry;
import com.geckolib.util.RenderUtil;
import com.google.gson.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.yichede.yichederrpg.client.bow.BowDrawPose;
import com.yichede.yichederrpg.client.bow.BowViewmodel;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;
import java.nio.file.*;
import java.util.*;

public final class BowAnimationTest {
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        Path assets=Path.of("build/resources/main/assets/yichederrpg");JsonArray previews=new JsonArray();int samples=0;
        for(String id:BowViewmodel.IDS.stream().sorted().toList()){
            var geo=Geometry.GSON.fromJson(Files.readString(assets.resolve("geo/bow/"+id+".geo.json")),Geometry.class);
            var baked=geo.bake(Identifier.fromNamespaceAndPath("yichederrpg","geo/bow/"+id));var root=baked.topLevelBones()[0];
            require(Files.exists(assets.resolve("geckolib/models/geo/bow/"+id+".geo.json")),"runtime path");
            JsonArray frames=new JsonArray();
            for(int stage=0;stage<=3;stage++){
                float p=stage/3F;JsonArray faces=new JsonArray();collect(root,new PoseStack(),p,stage>0,faces);
                var nativeJson=JsonParser.parseString(Files.readString(assets.resolve("models/item/"+id+(stage==0?"":"_pulling_"+(stage-1))+".json"))).getAsJsonObject();
                var nativeFaces=EquipmentVisualTest.faces(nativeJson);var expected=SpiritWorkshopVisualTest.points(nativeFaces);var actual=SpiritWorkshopVisualTest.points(faces);
                for(var v:expected)v.add(-8,-8,-8);
                for(var v:expected)require(actual.stream().anyMatch(a->a.distanceSquared(v)<.000002),"native/Gecko pose mismatch "+id+" stage "+stage+" "+v);
                for(var v:actual)require(expected.stream().anyMatch(a->a.distanceSquared(v)<.000002),"extra animated vertex "+id+" stage "+stage+" "+v);
                frames.add(faces);
            }
            float previousZ=-Float.MAX_VALUE;
            for(int i=0;i<=100;i++){
                float p=i/100F;var n=BowDrawPose.nock(p);require(n[0]==0&&n[1]==1.6F&&n[2]>=previousZ,"sideways draw");previousZ=n[2];
                for(int s:new int[]{-1,1}){
                    var tip=BowDrawPose.tip(s,p);String limb=s>0?"upper":"lower",string=s>0?"string_upper":"string_lower";
                    GeoBone limbBone=baked.getBone(limb).orElseThrow(),stringBone=baked.getBone(string).orElseThrow();
                    var l=BoneSnapshot.create(limbBone);BowDrawPose.apply(limb,l,p,true);limbBone.frameSnapshot=l;
                    var matrix=new PoseStack();RenderUtil.prepMatrixForBone(matrix,limbBone);
                    var end=matrix.last().pose().transformPosition(new Vector3f(0,s*12/16F,2.5F/16)).mul(16);
                    require(end.distanceSquared(new Vector3f(tip))<1e-8,"limb endpoint "+id);limbBone.frameSnapshot=null;
                    var snap=BoneSnapshot.create(stringBone);BowDrawPose.apply(string,snap,p,true);stringBone.frameSnapshot=snap;
                    matrix=new PoseStack();RenderUtil.prepMatrixForBone(matrix,stringBone);
                    var a=matrix.last().pose().transformPosition(new Vector3f(0,-.5F/16,0)).mul(16);
                    var b=matrix.last().pose().transformPosition(new Vector3f(0,.5F/16,0)).mul(16);
                    var start=new Vector3f(s>0?n:tip);var finish=new Vector3f(s>0?tip:n);
                    require(a.distanceSquared(start)<1e-8&&b.distanceSquared(finish)<1e-8,"disconnected string "+id+" p="+p+" side="+s+" actual="+a+"/"+b+" expected="+start+"/"+finish);stringBone.frameSnapshot=null;
                }
                for(int hand:new int[]{-1,1}){
                    var view=new PoseStack();BowDrawPose.applyView(view,hand>0);
                    var direction=view.last().pose().transformDirection(new Vector3f(0,0,-1)).normalize();
                    require(direction.distanceSquared(new Vector3f(0,0,-1))<1e-10,"leftward aim");
                    var nock=view.last().pose().transformPosition(new Vector3f(n).div(16));
                    require(Math.abs(nock.x-hand*.22)<1e-6&&nock.z<-.35,"lateral nock or near plane");samples++;
                }
            }
            var idle=new JsonArray();collect(root,new PoseStack(),0,false,idle);require(idle.equals(frames.get(0)),"pose reset");
            var row=new JsonObject();row.addProperty("id",id);row.add("frames",frames);
            JsonArray views=new JsonArray();
            for(boolean rightHand:new boolean[]{true,false}){
                var matrix=new PoseStack();BowDrawPose.applyView(matrix,rightHand);JsonArray states=new JsonArray();
                for(var frame:frames){var copy=frame.deepCopy().getAsJsonArray();for(var face:copy)for(var point:face.getAsJsonObject().getAsJsonArray("vertices")){
                    var a=point.getAsJsonArray();var v=matrix.last().pose().transformPosition(new Vector3f(a.get(0).getAsFloat(),a.get(1).getAsFloat(),a.get(2).getAsFloat()).div(16));
                    a.set(0,new JsonPrimitive(v.x));a.set(1,new JsonPrimitive(v.y));a.set(2,new JsonPrimitive(v.z));
                }states.add(copy);}views.add(states);
            }
            row.add("views",views);previews.add(row);
        }
        require(BowDrawPose.clamp(Float.NaN)==0&&BowDrawPose.clamp(-2)==0&&BowDrawPose.clamp(2)==1,"clamps");
        var old=new org.joml.Matrix4f().rotateX((float)Math.toRadians(-13.935)).rotateY((float)Math.toRadians(35.3))
                .rotateZ((float)Math.toRadians(-9.785)).scale(1,1,1.2F).rotateY((float)Math.toRadians(-45)).rotateY((float)Math.toRadians(-30));
        var oldArrow=old.transformDirection(new Vector3f(-1,0,0)).normalize();require(oldArrow.x<-.2,"historical leftward axis evidence");
        System.out.println("Historical right-hand arrow axis: "+oldArrow+"; new: (0, 0, -1)");
        Files.writeString(Path.of("build/reports/bow-remake-visuals.json"),new Gson().toJson(previews));
        System.out.println("PASS: eight GeckoLib/native bow matches at 32 states, "+samples+" left/right draw-axis checks, continuous string anchors and idle reset");
    }
    static void collect(GeoBone bone,PoseStack stack,float progress,boolean drawing,JsonArray output){
        stack.pushPose();var snapshot=BoneSnapshot.create(bone);BowDrawPose.apply(bone.name(),snapshot,progress,drawing);bone.frameSnapshot=snapshot;RenderUtil.prepMatrixForBone(stack,bone);
        if(!snapshot.isHidden()&&bone instanceof CuboidGeoBone cb)for(var cube:cb.cubes){
            stack.pushPose();cube.translateToPivotPoint(stack);cube.rotate(stack);cube.translateAwayFromPivotPoint(stack);
            for(var q:cube.quads())if(q!=null){JsonArray vertices=new JsonArray();for(var v:q.vertices()){
                var p=stack.last().pose().transformPosition(new Vector3f(v.posX(),v.posY(),v.posZ())).mul(16);
                JsonArray a=new JsonArray();a.add(p.x);a.add(p.y);a.add(p.z);a.add(v.texU());a.add(v.texV());vertices.add(a);
            }var face=new JsonObject();face.add("vertices",vertices);output.add(face);}stack.popPose();
        }
        for(var child:bone.children())collect(child,stack,progress,drawing,output);stack.popPose();bone.frameSnapshot=null;
    }
}
