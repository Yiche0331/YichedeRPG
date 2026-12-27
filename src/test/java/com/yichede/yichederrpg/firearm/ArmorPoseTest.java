package com.yichede.yichederrpg.firearm;

import com.mojang.blaze3d.vertex.PoseStack;
import com.yichede.yichederrpg.client.model.NamedArmorGeometry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import org.joml.Vector3f;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;

/** Actual vanilla setupAnim poses plus mixed equipment exports; no window/world/client launch. */
public final class ArmorPoseTest {
    private static final EquipmentSlot[] SLOTS={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
    private static final String[] POSES={"idle","walk","crouch","rifle","bow","ride","swim"};
    private static final Set<String> PREVIEW=Set.of("warrior_dragonbone","assassin_bloodshadow","hunter_thunderfeather",
            "spirit_gunner_starcaliber","mage_heavenbook","myriad_sovereign");
    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        List<String> names=new ArrayList<>();
        var matcher=Pattern.compile("PlayerClass\\.\\w+, \\d+, \\d+, \"([^\"]+)\"")
                .matcher(Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/equipment/FirstJobArmorSeries.java")));
        while(matcher.find())names.add(matcher.group(1));
        names.add("myriad_sovereign");names.add("training");
        StringBuilder json=new StringBuilder("[");
        List<String> contacts=new ArrayList<>(List.of("set,pose,slot_a,slot_b,aabb_overlap_candidates"));
        int checks=0;
        List<String[]> outfits=new ArrayList<>();
        for(String name:names)outfits.add(new String[]{name,name,name,name});
        outfits.add(new String[]{"warrior_dragonbone","mage_heavenbook","assassin_bloodshadow","spirit_gunner_starcaliber"});
        outfits.add(new String[]{"mage_heavenbook","myriad_sovereign","mage_heavenbook","hunter_thunderfeather"});
        for(int outfit=0;outfit<outfits.size();outfit++)for(String poseName:POSES){
            String[] gear=outfits.get(outfit);
            boolean mixed=outfit>=names.size(),export=mixed||PREVIEW.contains(gear[0]);
            String id=mixed?"mixed_"+(outfit-names.size()+1):gear[0];
            if(export){if(json.length()>1)json.append(',');json.append("{\"id\":\"").append(gear[0]).append("\",\"label\":\"").append(id).append("/").append(poseName).append("\",\"faces\":[");}
            int[] faces={0};
            List<List<float[]>> boxes=new ArrayList<>();
            for(int slotIndex=0;slotIndex<4;slotIndex++){
                var slot=SLOTS[slotIndex];String textureId=gear[slotIndex];
                var model=(HumanoidModel<HumanoidRenderState>)NamedArmorGeometry.bake(textureId,slot);
                var state=state(poseName);model.setupAnim(state);
                List<float[]> bounds=new ArrayList<>();boxes.add(bounds);
                model.root().visit(new PoseStack(),(transform,part,index,cube)->{
                    if(cube.maxX<=cube.minX||cube.maxY<=cube.minY||cube.maxZ<=cube.minZ)return;
                    float[] bb={Float.POSITIVE_INFINITY,Float.POSITIVE_INFINITY,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY,Float.NEGATIVE_INFINITY,Float.NEGATIVE_INFINITY};
                    for(var polygon:cube.polygons){
                        if(export){if(faces[0]++>0)json.append(',');json.append("{\"slot\":\"").append(slot.getName()).append("\",\"textureId\":\"").append(textureId).append("\",\"part\":\"").append(part).append("\",\"vertices\":[");}
                        int n=0;
                        for(var vertex:polygon.vertices()){
                            var pos=transform.pose().transformPosition(new Vector3f(vertex.worldX(),vertex.worldY(),vertex.worldZ())).mul(16);
                            if(!pos.isFinite()||pos.length()>65)throw new AssertionError("invalid posed bounds "+id+poseName);
                            bb[0]=Math.min(bb[0],pos.x);bb[1]=Math.min(bb[1],pos.y);bb[2]=Math.min(bb[2],pos.z);
                            bb[3]=Math.max(bb[3],pos.x);bb[4]=Math.max(bb[4],pos.y);bb[5]=Math.max(bb[5],pos.z);
                            if(export){if(n++>0)json.append(',');json.append(String.format(Locale.ROOT,"[%.5f,%.5f,%.5f,%.6f,%.6f]",pos.x,-pos.y,pos.z,vertex.u(),vertex.v()));}
                        }
                        if(export)json.append("]}");
                    }
                    bounds.add(bb);
                });
                if(bounds.isEmpty())throw new AssertionError("empty posed equipment");
                // Reusing a cached model must reset a prior entity's pose on every setupAnim.
                model.setupAnim(state("idle"));
                if(Math.abs(model.body.xRot)>.001F)throw new AssertionError("crouch pose leaked");
                checks++;
            }
            // Broad-phase diagnostics, NOT a collision proof: neighbouring armor intentionally overlaps.
            for(int a=0;a<4;a++)for(int b=a+1;b<4;b++){
                int overlaps=0;
                for(float[] x:boxes.get(a))for(float[] y:boxes.get(b))
                    if(Math.min(x[3],y[3])-Math.max(x[0],y[0])>.2F&&Math.min(x[4],y[4])-Math.max(x[1],y[1])>.2F&&Math.min(x[5],y[5])-Math.max(x[2],y[2])>.2F)overlaps++;
                if(overlaps>0)contacts.add(id+","+poseName+","+SLOTS[a]+","+SLOTS[b]+","+overlaps);
            }
            if(export)json.append("]}");
        }
        json.append(']');
        Files.writeString(Path.of("build/reports/armor-poses.json"),json);
        Files.write(Path.of("build/reports/armor-pose-overlap-candidates.csv"),contacts);
        System.out.println("PASS: "+checks+" actual vanilla posed slot meshes; 37 full sets + 2 mixed outfits; 7 poses; pose reset checked");
    }
    private static HumanoidRenderState state(String name){
        HumanoidRenderState s=new HumanoidRenderState();
        switch(name){
            case "walk"->{s.walkAnimationPos=.8F;s.walkAnimationSpeed=.8F;}
            case "crouch"->s.isCrouching=true;
            case "rifle"->{s.rightArmPose=HumanoidModel.ArmPose.CROSSBOW_HOLD;s.yRot=18;s.xRot=-8;}
            case "bow"->{s.rightArmPose=HumanoidModel.ArmPose.BOW_AND_ARROW;s.isUsingItem=true;s.yRot=25;}
            case "ride"->s.isPassenger=true;
            case "swim"->{s.swimAmount=1;s.walkAnimationPos=9;s.isVisuallySwimming=true;}
        }
        return s;
    }
}
