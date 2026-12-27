package com.yichede.yichederrpg.client.model;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.ModelPart;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import java.util.Map;
import static java.util.Map.entry;

/** Original slot-local armor geometry. Existing 64x32 armor textures and vanilla limb poses are retained. */
public final class NamedArmorGeometry {
    private enum Family { PLATE, SHADOW, HUNTER, GUNNER, ROBE, SOVEREIGN, TRAINING }
    private enum Motif { CHEVRON, RIVETS, FLAME, DRAGON, STAR, CLOTH, MOON, FANG, RIFT, FEATHER,
        EYE, COMET, CARTRIDGE, COIL, ORBIT, SPIRE, CRYSTAL, RUNES, BOOK, SWORD, ECLIPSE, WINGS, CROWN }
    private record Profile(Family family, Motif motif, int rank) {}
    private static Profile p(Family f, Motif m, int rank) { return new Profile(f, m, rank); }
    private static final Map<String, Profile> PROFILES = Map.ofEntries(
        entry("warrior_warpattern", p(Family.PLATE, Motif.CHEVRON, 1)),
        entry("warrior_darkiron", p(Family.PLATE, Motif.RIVETS, 2)),
        entry("warrior_redsteel", p(Family.PLATE, Motif.FLAME, 3)),
        entry("warrior_dragonbone", p(Family.PLATE, Motif.DRAGON, 4)),
        entry("warrior_heavenly", p(Family.PLATE, Motif.STAR, 5)),
        entry("assassin_shadow", p(Family.SHADOW, Motif.CHEVRON, 1)),
        entry("assassin_nightwalker", p(Family.SHADOW, Motif.CLOTH, 2)),
        entry("assassin_bloodshadow", p(Family.SHADOW, Motif.FLAME, 3)),
        entry("assassin_ghostblade", p(Family.SHADOW, Motif.FANG, 4)),
        entry("assassin_voidshadow", p(Family.SHADOW, Motif.RIFT, 5)),
        entry("hunter_tracker", p(Family.HUNTER, Motif.EYE, 1)),
        entry("hunter_windfeather", p(Family.HUNTER, Motif.FEATHER, 2)),
        entry("hunter_thunderfeather", p(Family.HUNTER, Motif.COIL, 3)),
        entry("hunter_eagleeye", p(Family.HUNTER, Motif.EYE, 4)),
        entry("hunter_starfall", p(Family.HUNTER, Motif.COMET, 5)),
        entry("spirit_gunner_copperbore", p(Family.GUNNER, Motif.CARTRIDGE, 1)),
        entry("spirit_gunner_silverbarrel", p(Family.GUNNER, Motif.RIVETS, 2)),
        entry("spirit_gunner_thunderchamber", p(Family.GUNNER, Motif.COIL, 3)),
        entry("spirit_gunner_starcaliber", p(Family.GUNNER, Motif.ORBIT, 4)),
        entry("spirit_gunner_heavenpiercer", p(Family.GUNNER, Motif.SPIRE, 5)),
        entry("mage_apprentice", p(Family.ROBE, Motif.CRYSTAL, 1)),
        entry("mage_starweave", p(Family.ROBE, Motif.STAR, 2)),
        entry("mage_moonlight", p(Family.ROBE, Motif.MOON, 3)),
        entry("mage_spiritweave", p(Family.ROBE, Motif.RUNES, 4)),
        entry("mage_heavenbook", p(Family.ROBE, Motif.BOOK, 5)),
        entry("sword_guard_oathsteel", p(Family.PLATE, Motif.SWORD, 6)),
        entry("shadow_blade_moonveil", p(Family.SHADOW, Motif.MOON, 6)),
        entry("ranger_stormfeather", p(Family.HUNTER, Motif.FEATHER, 6)),
        entry("spirit_bullet_expert_arcbarrel", p(Family.GUNNER, Motif.ORBIT, 6)),
        entry("arcanist_runeweave", p(Family.ROBE, Motif.RUNES, 6)),
        entry("sword_saint_celestial", p(Family.PLATE, Motif.STAR, 7)),
        entry("shadow_dancer_eclipse", p(Family.SHADOW, Motif.ECLIPSE, 7)),
        entry("wind_marksman_skyreign", p(Family.HUNTER, Motif.WINGS, 7)),
        entry("spirit_gun_judicator_starcore", p(Family.GUNNER, Motif.STAR, 7)),
        entry("archmage_astral", p(Family.ROBE, Motif.ORBIT, 7)),
        entry("myriad_sovereign", p(Family.SOVEREIGN, Motif.CROWN, 7)),
        entry("training", p(Family.TRAINING, Motif.CLOTH, 0))
    );
    private NamedArmorGeometry() {}

    public static Model<?> bake(String name, EquipmentSlot slot) {
        Profile p = PROFILES.get(name);
        if (p == null) throw new IllegalArgumentException("Missing named armor profile: " + name);
        boolean heavy = p.family == Family.PLATE || p.family == Family.SOVEREIGN;
        MeshDefinition mesh = HumanoidModel.createArmorMeshSet(new CubeDeformation(.3F),
                new CubeDeformation(heavy ? .8F : .5F)).get(slot);
        PartDefinition root = mesh.getRoot();
        if (slot == EquipmentSlot.HEAD) {
            // Open-front construction, not another full helmet cube with a painted face hole.
            root.clearChild("head").clearChild("hat");
        }
        if (slot == EquipmentSlot.CHEST && !heavy && p.family != Family.TRAINING) {
            root.clearChild("left_arm");
            root.clearChild("right_arm");
        }
        switch (slot) {
            case HEAD -> head(root.getChild("head"), p);
            case CHEST -> chest(root, p);
            case LEGS, FEET -> legs(root, p, slot);
            default -> throw new IllegalArgumentException("Unsupported armor slot " + slot);
        }
        ModelPart baked = LayerDefinition.create(mesh,64,32).bakeRoot();
        mapDetailUvs(baked, slot);
        return new HumanoidModel<HumanoidRenderState>(baked);
    }

    /**
     * Added pieces use solid material samples from the existing atlas, never the transparent
     * face opening. Keep the original parent cubes' UVs untouched. This runs only at bake time,
     * not per frame, and also works with the vanilla iron training equipment texture.
     */
    private static void mapDetailUvs(ModelPart root, EquipmentSlot slot) {
        root.visit(new PoseStack(), (pose, path, index, cube) -> {
            if (path.lastIndexOf('/') <= 0) return;
            String detail = path.substring(path.lastIndexOf('/') + 1);
            // Leave the (now empty) vanilla hat node available to HumanoidModel.
            if (detail.equals("hat")) return;
            boolean trim = detail.matches(".*(horn|dragon_tip|spine_|feather|coronet|crown|crest|seal|star|clasp|stroke|lightning|sigil|hem|instep|vent|conduit|optic_rim|blade|cuff_trim).*");
            boolean dark = detail.matches(".*(strap|harness|scabbard|pouch|hood|mask|belt|binding|collar|lapel|robe_panel|power_pack).*");
            // Pixel centers deliberately avoid bleeding into neighbouring transparent islands.
            int u = slot == EquipmentSlot.LEGS ? (trim ? 5 : dark ? 1 : 6) : (trim ? 10 : dark ? 25 : 17);
            int v = slot == EquipmentSlot.LEGS ? (trim ? 17 : 23) : (trim ? 2 : 11);
            for (var polygon : cube.polygons) {
                var vertices = polygon.vertices();
                for (int i = 0; i < vertices.length; i++) {
                    // Narrow the upper rim of cloth meshes; bottom corners remain full-width.
                    if (vertices[i].y() < 0 && (detail.equals("bell_sleeve") || detail.startsWith("robe_panel_"))) {
                        var vertex = vertices[i];
                        vertices[i] = new ModelPart.Vertex(vertex.x() * .7F, vertex.y(),
                                detail.equals("bell_sleeve") ? vertex.z() * .7F : vertex.z(), vertex.u(), vertex.v());
                    }
                    vertices[i] = vertices[i].remap((u + (i == 0 || i == 3 ? .75F : .25F)) / 64F,
                            (v + (i < 2 ? .25F : .75F)) / 32F);
                }
            }
            ArmorMeshNormals.recalculate(cube);
        });
    }

    private static void head(PartDefinition h, Profile p) {
        if (p.family == Family.PLATE || p.family == Family.SHADOW || p.family == Family.SOVEREIGN) {
            box(h,"open_helmet_top",0,-8.4F,.3F,8.9F,.65F,8.8F,0,0);
            box(h,"open_helmet_back",0,-4.2F,4.4F,8.9F,8.1F,.65F,0,0);
            for (int s : new int[]{-1,1}) box(h,"open_helmet_side_"+s,s*4.35F,-4.5F,1,.6F,7,6.3F,0,0);
        }
        switch(p.family) {
            case PLATE, SOVEREIGN -> {
                box(h,"brow",0,-7.5F,-4.85F,8.7F,1,.6F,8,8);
                for(int s:new int[]{-1,1}) {
                    tilt(h,"cheek_"+s,s*4.2F,-3.5F,-3.8F,1,4,2,8,8,0,0,s*-.16F);
                    box(h,"temple_"+s,s*4.45F,-6,-1,1,2.2F,4,8,8);
                }
                if(p.rank>=4)box(h,"neck_guard",0,-1,4.6F,8.5F,2.1F,.65F,8,8);
            }
            case SHADOW -> {
                box(h,"hood_brim",0,-8.5F,-3.7F,9,.8F,2.4F,0,0);
                box(h,"hood_back",0,-4,4.5F,9,8.5F,.8F,8,8);
                for(int s:new int[]{-1,1})tilt(h,"hood_fold_"+s,s*4.25F,-4,-1,1.1F,8,6,0,0,0,0,s*.08F);
                box(h,"lower_mask",0,-1.8F,-4.7F,7.8F,2.4F,.45F,8,10);
                tilt(h,"scarf_tail",3.7F,1.7F,3.8F,1.4F,4,.4F,8,8,.18F,0,-.2F);
            }
            case HUNTER -> {
                tilt(h,"ranger_cap",0,-8.35F,1,8.8F,.9F,7,0,0,0,0,-.1F);
                box(h,"cap_band",0,-7.5F,-4.6F,8.7F,1.1F,.6F,8,8);
                tilt(h,"short_brim",0,-6.9F,-5.2F,8.4F,.45F,1.6F,8,8,-.18F,0,0);
                feathers(h,"cap_feather",4.9F,-10,1.2F,2+Math.min(3,p.rank/2),4.1F,8,8);
            }
            case GUNNER -> {
                box(h,"visor_mount",0,-6.6F,-4.6F,8.5F,.6F,.7F,8,8);
                box(h,"monocle",-3.25F,-5.2F,-4.55F,1.2F,1.4F,.6F,10,8);
                box(h,"optic_rim",-3.25F,-5.2F,-4.9F,.9F,1,.2F,8,8);
                box(h,"headset_band",0,-8.25F,1,8.7F,.5F,1.1F,0,0);
                box(h,"ear_receiver",4.7F,-4.9F,.8F,1.2F,2.8F,2.8F,8,8);
                tilt(h,"receiver_aerial",4.9F,-8.3F,1.5F,.4F,3.4F,.4F,8,8,0,0,-.15F);
            }
            case ROBE -> {
                if(p.rank==1) {
                    box(h,"soft_hat_brim",0,-8.5F,0,10,.65F,10,0,0);
                    box(h,"hat_crown",0,-10,0,7,2.5F,7,0,0);
                    tilt(h,"hat_tip",1,-12.2F,0,4,2.5F,4,0,0,0,0,-.25F);
                } else {
                    box(h,"circlet",0,-7.9F,-4.65F,8.7F,.7F,.65F,8,8);
                    for(int s:new int[]{-1,1})tilt(h,"temple_talisman_"+s,s*4.5F,-5.8F,0,.6F,3.7F,1.3F,8,8,0,0,s*.1F);
                }
            }
            case TRAINING -> box(h,"training_band",0,-7.5F,-4.5F,8.3F,.6F,.35F,8,8);
        }
        if(p.rank>0) crest(h,p);
    }

    private static void crest(PartDefinition h, Profile p) {
        float y=p.family==Family.GUNNER?-7.6F:-9.3F;
        switch(p.motif) {
            case DRAGON -> {
                for(int s:new int[]{-1,1}) {
                    tilt(h,"dragon_horn_"+s,s*4.4F,-10.7F,.8F,1.2F,4,1.4F,8,8,.25F,0,s*.35F);
                    tilt(h,"dragon_tip_"+s,s*5.4F,-12.8F,1.5F,.65F,2.2F,.8F,8,8,.35F,0,s*.5F);
                }
            }
            case MOON, ECLIPSE -> {
                arc(h,"crescent",0,y-.3F,-4.7F,1.7F,8,8,p.motif==Motif.ECLIPSE);
                if(p.motif==Motif.ECLIPSE)diamond(h,"eclipse_core",0,y-.3F,-4.75F,1.15F,8,8);
            }
            case STAR, COMET, ORBIT, CROWN -> {
                if(p.family==Family.GUNNER) {
                    diamond(h,"optic_star",2.7F,-5.2F,-5,1.2F,10,8);
                    if(p.rank>=6)box(h,"twin_optic",2.7F,-5.2F,-4.8F,2.4F,2,1,8,8);
                } else {
                    diamond(h,"brow_star",0,y,-4.7F,1.6F,10,8);
                    if(p.motif==Motif.ORBIT)arc(h,"astral_orbit",0,y,-4.6F,2.3F,8,8,true);
                    if(p.rank>=5)for(int s:new int[]{-1,1})tilt(h,"coronet_"+s,s*2.9F,y-.2F,-4.4F,.8F,2.7F,.8F,8,8,0,0,s*.3F);
                    if(p.motif==Motif.CROWN)for(int s:new int[]{-1,1})feathers(h,"crown_"+s,s*4.8F,y+.8F,1.2F,3,2.2F,8,8);
                }
            }
            case FEATHER, WINGS -> {
                if(p.motif==Motif.WINGS)for(int s:new int[]{-1,1})feathers(h,"wing_"+s,s*4.8F,-7.8F,-1,3,2.2F,8,8);
            }
            case FANG, SPIRE, SWORD -> {
                int n=p.motif==Motif.SWORD?1:2;
                for(int i=0;i<n;i++)tilt(h,"blade_crest_"+i,(i-(n-1)/2F)*2.2F,y-.1F,-3.7F,.6F,3.7F,1,8,8,-.2F,0,0);
            }
            case EYE -> {
                box(h,"eye_brow",0,-6.1F,-5.1F,3.2F,.5F,.3F,8,8);
                diamond(h,"eye_focus",0,-5.8F,-5.25F,.75F+p.rank*.1F,10,8);
            }
            case COIL -> {
                for(int i=0;i<3;i++)tilt(h,"lightning_"+i,(i%2)*.55F,y+i*.65F,-4.8F,.45F,1.25F,.4F,10,8,0,0,(i%2==0?1:-1)*.45F);
            }
            case BOOK, RUNES -> {
                box(h,"rune_seal",0,y+.1F,-4.8F,2.3F,2.5F,.5F,8,8);
                for(int i=0;i<2;i++)box(h,"seal_stroke_"+i,0,y-.4F+i*.8F,-5.1F,1.7F,.18F,.15F,10,8);
            }
            case RIFT -> {
                for(int s:new int[]{-1,1})tilt(h,"rift_edge_"+s,s*1.2F,y,-4.7F,.7F,3.1F,.5F,8,8,0,0,s*.27F);
            }
            case FLAME -> {
                for(int i=-1;i<=1;i++)tilt(h,"flame_"+i,i*1.1F,y-.2F,-4.6F,.65F,2.3F-Math.abs(i)*.6F,.6F,8,8,0,0,i*.25F);
            }
            case RIVETS, CARTRIDGE -> {
                for(int i=-1;i<=1;i++)box(h,"forehead_stud_"+i,i*2,-7.2F,-5,.55F,.55F,.3F,10,8);
            }
            case CHEVRON -> {
                for(int s:new int[]{-1,1})tilt(h,"brow_chevron_"+s,s*.6F,-7.8F,-5,.5F,1.7F,.3F,8,8,0,0,s*.65F);
            }
            case CLOTH, CRYSTAL -> { /* intentionally restrained early equipment */ }
        }
    }

    private static void chest(PartDefinition root, Profile p) {
        PartDefinition body=root.getChild("body");
        switch(p.family) {
            case PLATE, SOVEREIGN -> {
                for(int s:new int[]{-1,1})tilt(body,"breast_plate_"+s,s*2.05F,3.2F,-3.2F,3.8F,4.5F,.9F,20,20,0,0,s*.1F);
                for(int i=0;i<3;i++)box(body,"abdominal_lame_"+i,0,6.3F+i*1.5F,-3.1F,7.5F-i*.5F,1.2F,.7F,20,20);
                box(body,"gorget_back",0,0,2.7F,8.8F,1.5F,1.1F,20,20);
            }
            case SHADOW -> {
                tilt(body,"diagonal_harness",-.2F,4.2F,-3.1F,1.05F,8.5F,.35F,20,20,0,0,-.55F);
                box(body,"scarf_collar",0,.2F,-2.8F,8.4F,1.3F,.8F,20,20);
                box(body,"left_pouch",-3.7F,8.8F,-3.35F,1.5F,2,1.2F,20,20);
                tilt(body,"back_scabbard",1.6F,5.1F,3.2F,1,8.5F,1.25F,20,20,0,0,.35F);
            }
            case HUNTER -> {
                tilt(body,"quiver_strap",0,4.6F,-3,1.15F,9,.35F,20,20,0,0,.5F);
                tilt(body,"ranger_half_cloak",-3.6F,5.4F,3.6F,6.2F,11,.5F,20,16,-.12F,0,-.16F);
                for(int i=0;i<3;i++)tilt(body,"cloak_feather_"+i,-5.5F+i*1.3F,10.5F,4.2F,.6F,3,.4F,20,20,0,0,-.22F+i*.15F);
                tilt(body,"back_quiver",-1.5F,4.9F,3.8F,2.4F,7.8F,2.5F,20,16,0,0,.2F);
                for(int i=0;i<3;i++)tilt(body,"quiver_arrow_"+i,-2.4F+i*.65F,-.2F,3.9F,.35F,3.8F,.35F,20,20,0,0,.2F);
                box(body,"field_pouch",3.5F,8.8F,-3.2F,2,2.1F,1.2F,20,20);
            }
            case GUNNER -> {
                box(body,"carrier_plate",0,3.5F,-3.15F,6.8F,4.6F,.9F,20,20);
                for(int i=0;i<3;i++)box(body,"magazine_pouch_"+i,-2.4F+i*2.3F,7.7F,-3.45F,1.55F,2.5F,1.2F,20,20);
                box(body,"power_pack",0,4.4F,3.6F,5.2F,6.4F,2.1F,20,16);
                for(int s:new int[]{-1,1})box(body,"reactor_cylinder_"+s,s*2,4.8F,5.2F,1.5F,6.5F,1.5F,20,16);
                for(int i=0;i<3;i++)box(body,"pack_vent_"+i,0,2.5F+i*1.3F,4.75F,3.6F,.25F,.25F,20,20);
                for(int s:new int[]{-1,1})box(body,"power_conduit_"+s,s*3.5F,3.5F,2.5F,.55F,5,.65F,20,20);
            }
            case ROBE -> {
                for(int s:new int[]{-1,1})tilt(body,"folded_lapel_"+s,s*2.1F,2.7F,-3,1.65F,6,.45F,20,20,0,0,s*.33F);
                box(body,"high_collar_back",0,-.3F,2.6F,8.8F,2.1F,.75F,20,20);
                tilt(body,"robe_back_mantle",0,3.1F,3.4F,10.2F,7.8F,.5F,20,16,-.09F,0,0);
                box(body,"grimoire_cover",3.2F,8.5F,-3.8F,2.5F,3.5F,.75F,20,20);
                box(body,"grimoire_spine",2.1F,8.5F,-4.25F,.35F,3.6F,.3F,20,20);
            }
            case TRAINING -> {
                for(int s:new int[]{-1,1})box(body,"training_strap_"+s,s*2.6F,4.6F,-2.8F,.8F,8,.35F,20,20);
            }
        }
        box(body,"belt",0,10,-2.9F,8.6F,.8F,.55F,20,20);
        if(p.rank>0) {
            diamond(body,"clasp",0,9.9F,-3.3F,1.1F,22,21);
            emblem(body,p);
        }
        for(int s:new int[]{-1,1}) {
            PartDefinition arm=root.getChild(s<0?"right_arm":"left_arm");
            float x=s<0?-1:1;
            if(p.family==Family.PLATE||p.family==Family.SOVEREIGN) {
                tilt(arm,"faceted_pauldron",x+s*.8F,-1.9F,0,6.7F,3.2F,6.6F,0,0,0,0,s*.28F);
                for(int i=0;i<2;i++)tilt(arm,"pauldron_lame_"+i,x+s*(1.2F+i*.2F),.4F+i*1.2F,0,6.1F-i*.5F,.7F,6.4F,0,0,0,0,s*.17F);
                box(arm,"vambrace",x,7.8F,-2.6F,3.5F,3.4F,.65F,44,20);
            } else if(p.family==Family.ROBE) {
                tilt(arm,"mantle",x+s*.55F,-1.9F,0,5.8F,1.2F,5.5F,40,16,0,0,s*.22F);
                box(arm,"robe_upper_sleeve",x,1.4F,0,4.4F,6,4.4F,0,0);
                box(arm,"bell_sleeve",x+s*.4F,6.3F,0,6.2F,5.8F,6.2F,0,0);
                box(arm,"sleeve_cuff_trim",x+s*.4F,9.15F,0,6.35F,.5F,6.35F,0,0);
            } else if(p.family==Family.HUNTER) {
                for(int i=0;i<3;i++)tilt(arm,"shoulder_feather_"+i,x+s*(2.1F+i*.65F),-.8F+i*.6F,0,.8F,4.5F,3.7F,0,0,0,0,s*.52F);
                box(arm,"archer_bracer",x,7.3F,0,4.35F,4.2F,4.35F,0,0);
            } else if(p.family==Family.SHADOW) {
                tilt(arm,"leather_shoulder",x,-1.5F,0,4.2F,.7F,4.5F,44,20,0,0,s*.16F);
                for(int i=0;i<2;i++)box(arm,"wrist_binding_"+i,x,7.6F+i*1.25F,0,4.3F,.45F,4.3F,40,16);
                if(s<0&&p.rank>=4)tilt(arm,"wrist_blade",x,8,-3,.5F,4.5F,.45F,44,20,.12F,0,0);
                box(arm,"leather_vambrace",x,7.8F,0,4.25F,3,4.25F,0,0);
            } else if(p.family==Family.GUNNER) {
                tilt(arm,"segmented_shoulder",x,-1.5F,0,4.5F,1.1F,4.8F,44,20,0,0,s*.18F);
                box(arm,"gauntlet_console",x,7.5F,-3,2.5F,2.4F,1.1F,44,20);
                box(arm,"tactical_gauntlet",x,7.5F,0,4.45F,4.2F,4.45F,0,0);
                if(s>0)box(arm,"uplink_receiver",x+s*2.5F,0,0,1.4F,3.8F,2.4F,0,0);
            }
            if(p.motif==Motif.DRAGON||p.family==Family.SOVEREIGN)for(int i=0;i<3;i++)tilt(arm,"spine_"+i,x+s*(1.3F+i*.25F),-2.8F-i*.4F,1-i*1.1F,.65F,2.1F,.8F,44,20,.2F,0,s*.4F);
            if(p.rank>=6&&p.family!=Family.SHADOW&&p.family!=Family.GUNNER)tilt(arm,"ceremonial_fin",x+s*2.2F,-.6F,1,.6F,3.5F,2,44,20,0,0,s*.28F);
        }
    }

    private static void emblem(PartDefinition body, Profile p) {
        float z=p.family==Family.GUNNER?-3.75F:-3.85F;
        switch(p.motif) {
            case BOOK -> {
                for(int s:new int[]{-1,1})tilt(body,"open_book_"+s,s*.95F,3.6F,z,1.8F,2.6F,.35F,20,20,0,s*.17F,0);
            }
            case ORBIT, ECLIPSE, CROWN -> {
                arc(body,"core_ring",0,3.5F,z,1.6F,20,20,true);
                diamond(body,"core",0,3.5F,z-.15F,1.15F,22,21);
            }
            case MOON -> arc(body,"moon_seal",0,3.5F,z,1.55F,20,20,false);
            case SWORD, SPIRE, FANG -> {
                box(body,"blade_seal",0,3.5F,z,.55F,3.8F,.3F,22,21);
                box(body,"seal_guard",0,2.6F,z-.03F,2.1F,.35F,.3F,20,20);
            }
            case FEATHER, WINGS, COMET -> feathers(body,"wing_seal",0,3.1F,z,3,1.6F,20,20);
            case STAR, CRYSTAL -> diamond(body,"star_seal",0,3.4F,z,1.9F,22,21);
            case COIL, RUNES, RIFT, FLAME -> {
                for(int i=0;i<3;i++)tilt(body,"rune_stroke_"+i,(i%2)*.7F-.3F,2.3F+i*.9F,z,.45F,1.7F,.3F,22,21,0,0,(i%2==0?1:-1)*.45F);
            }
            case DRAGON -> {
                diamond(body,"dragon_scale",0,3.2F,z,2.1F,22,21);
                for(int s:new int[]{-1,1})tilt(body,"fang_seal_"+s,s*.9F,4.6F,z,.55F,1.9F,.4F,20,20,0,0,s*.2F);
            }
            default -> {
                for(int i=0;i<Math.max(1,p.rank);i++)box(body,"rank_stitch_"+i,-2+i*.6F,1.7F,z,.25F,.65F,.2F,22,21);
            }
        }
    }

    private static void legs(PartDefinition root, Profile p, EquipmentSlot slot) {
        for(int s:new int[]{-1,1}) {
            PartDefinition leg=root.getChild(s<0?"right_leg":"left_leg");
            if(slot==EquipmentSlot.LEGS) {
                if(p.family==Family.ROBE||p.family==Family.SOVEREIGN) {
                    // Flared thin panels stay attached to each leg, keeping a centre walking split.
                    for(int front:new int[]{-1,1})tilt(leg,"robe_panel_"+front,s*.55F,5.1F,front*3.1F,4.8F,9.8F,.45F,0,16,front*.12F,0,0);
                    tilt(leg,"robe_side_panel",s*2.9F,5.1F,0,.45F,9.8F,6.3F,0,0,0,0,-s*.14F);
                    box(leg,"robe_hem",s*.55F,9.95F,-3.72F,4.85F,.5F,.5F,4,20);
                    if(p.rank>=5)box(leg,"hanging_sigil",s*.8F,5,-3.5F,.65F,6.2F,.3F,4,20);
                } else {
                    tilt(leg,"thigh_panel",s*1.1F,1.8F,-2.75F,2.3F,3.1F,.55F,4,20,0,0,s*.1F);
                    if(p.family==Family.PLATE)for(int i=0;i<2;i++)tilt(leg,"hip_lame_"+i,s*2.2F,1.3F+i*1.5F,0,2.4F,1.5F,5.2F,0,16,0,0,-s*.2F);
                    diamond(leg,"kneecap",0,6,-2.9F,p.family==Family.PLATE?2.3F:1.6F,4,20);
                    if(p.family==Family.GUNNER)box(leg,"utility_pocket",s*2.45F,2.5F,0,.7F,2.7F,2.4F,0,16);
                }
                if(p.rank>=4)box(leg,"upper_leg_binding",0,.5F,-2.8F,4.1F,.45F,.45F,4,20);
            } else {
                boolean heavy=p.family==Family.PLATE||p.family==Family.SOVEREIGN;
                box(leg,"shin_guard",0,8.3F,-2.75F,heavy?3.8F:3.25F,3.3F,.6F,4,20);
                for(int i=0;i<(heavy?3:2);i++)box(leg,"instep_lame_"+i,0,10.7F+i*.4F,-2.7F-i*.35F,3.8F-i*.2F,.45F,1.35F,4,26);
                box(leg,"ankle_band",0,8.4F,0,4.4F,.55F,4.4F,0,16);
                if(p.family==Family.HUNTER)tilt(leg,"heel_feather",s*2.6F,8.8F,1.5F,.4F,2.9F,1,4,20,.2F,0,s*.2F);
                if(p.rank>=5)diamond(leg,"boot_seal",0,7.7F,-3.13F,.85F,4,20);
            }
        }
    }

    private static void feathers(PartDefinition parent,String name,float x,float y,float z,int count,float length,int u,int v) {
        for(int i=0;i<count;i++)tilt(parent,name+"_"+i,x+(i-(count-1)/2F)*.72F,y+i*.38F,z+i*.42F,.65F,length,.45F,u,v,.18F,0,-.5F+i*.18F);
    }
    private static void arc(PartDefinition parent,String name,float x,float y,float z,float radius,int u,int v,boolean closed) {
        for(int i=0;i<(closed?8:6);i++) {
            double a=(i+(closed?0:1))*Math.PI/4;
            tilt(parent,name+"_"+i,x+(float)Math.sin(a)*radius,y+(float)Math.cos(a)*radius,z,.48F,radius*.85F,.4F,u,v,0,0,(float)-a);
        }
    }
    private static void diamond(PartDefinition parent,String name,float x,float y,float z,float size,int u,int v) {
        tilt(parent,name,x,y,z,size,size,.35F,u,v,0,0,(float)Math.PI/4);
    }
    private static void box(PartDefinition parent,String name,float x,float y,float z,float w,float h,float d,int u,int v) {
        tilt(parent,name,x,y,z,w,h,d,u,v,0,0,0);
    }
    private static void tilt(PartDefinition parent,String name,float x,float y,float z,float w,float h,float d,int u,int v,float rx,float ry,float rz) {
        if(u+2*w+2*d>64||v+h+d>32)throw new IllegalArgumentException("Armor UV overflow: "+name);
        parent.addOrReplaceChild(name,CubeListBuilder.create().texOffs(u,v).addBox(-w/2,-h/2,-d/2,w,h,d),
                PartPose.offsetAndRotation(x,y,z,rx,ry,rz));
    }
}
