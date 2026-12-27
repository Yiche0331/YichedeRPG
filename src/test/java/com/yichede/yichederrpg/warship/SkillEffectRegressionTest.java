package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.effect.SkillEffectChoreography;
import com.yichede.yichederrpg.effect.SkillEffectChoreography.*;
import com.yichede.yichederrpg.network.packet.SkillVisualEffectPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.world.phys.Vec3;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import static com.yichede.yichederrpg.skill.SkillVisualEffects.*;
import static com.yichede.yichederrpg.warship.MaintenanceRegressionTest.require;

final class SkillEffectRegressionTest {
    private static SkillVisualEffectPacket packet(int type, Vec3 a, Vec3 b, float radius) {
        return new SkillVisualEffectPacket(type,a.x,a.y,a.z,b.x,b.y,b.z,radius,1.5f,20);
    }
    private static String source(String path) throws Exception {
        return Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/"+path+".java"));
    }
    static void run() throws Exception {
        int before = MaintenanceRegressionTest.checks;
        int recipes = 0;
        var forms = EnumSet.noneOf(Form.class);
        for (int id=1; id<=RIFT_WEAPON_SIGNATURE; id++) {
            var f = SkillEffectChoreography.form(id);
            if(f==null) continue;
            recipes++; forms.add(f);
            for (float radius : new float[]{0,.1f,1,5,256}) {
                var p = packet(id,new Vec3(100,64,-30),new Vec3(107,65,-34),radius);
                require(SkillEffectChoreography.valid(p),"valid recipe packet");
                for (int age=0;age<=SkillEffectChoreography.lifetime(f);age++) {
                    var samples = SkillEffectChoreography.samples(p,age);
                    require(samples.size()<=SkillEffectChoreography.MAX_SAMPLES,"bounded production generation");
                    require(samples.equals(SkillEffectChoreography.samples(p,age)),"deterministic geometry and phases");
                    if(age==0) require(!samples.isEmpty(),"every routed effect visible immediately");
                    if(age==SkillEffectChoreography.lifetime(f)) require(samples.isEmpty(),"exclusive visual deadline");
                    for(var s:samples) {
                        require(Double.isFinite(s.position().lengthSqr()) && Double.isFinite(s.velocity().lengthSqr()),"finite positions and velocity");
                        require(s.velocity().length()<=.4,"short contained motion, no screen filling burst");
                    }
                }
            }
        }
        require(forms.size()==Form.values().length,"no orphan choreography");
        require(recipes==56,"targeted distinct skill event coverage");
        for(int id: new int[]{MONSTER_BRUTE_WARNING,MONSTER_VOID_WARNING,MONSTER_STORM_WARNING,MONSTER_FROST_WARNING,
                MONSTER_ENRAGE,ALCHEMY_TRIBULATION_WARNING,RIFT_WEAPON_SIGNATURE,SHADOW_LOTUS,GRAVITY_WELL,STARBURST_STREAM_SLASH})
            require(SkillEffectChoreography.form(id)==null,"preserve independent specialized effect "+id);

        Vec3 a = new Vec3(9,3,-2), b = Vec3.ZERO;
        for(int id: new int[]{FIREBALL_CAST,FROST_CAST,HUNTER_CHARGED_SHOT_TRAIL,SPIRIT_GUNNER_BULLET_TRAIL,
                NOVICE_STONE_THROW_TRAIL,MANA_BOLT_TRAIL,TRACKING_SHOT_TRAIL,SPIRIT_GUNNER_RICOCHET_TRAIL}) {
            for(Vec3 endpoint: new Vec3[]{b,a,a.add(0,50,0),new Vec3(-3e7,0,0)}) {
                var samples=SkillEffectChoreography.samples(packet(id,a,endpoint,1),0);
                require(samples.size()<=64,"long and vertical traces bounded");
                require(samples.getFirst().position().distanceTo(a)<1e-8,"exact emitter origin");
                require(samples.getLast().position().distanceTo(endpoint)<1e-8,"exact endpoint including world origin");
                Vec3 delta=endpoint.subtract(a);
                for(var sample:samples) require(sample.position().subtract(a).cross(delta).length()<1e-6,"narrow collinear shot");
            }
        }
        var drain = SkillEffectChoreography.samples(packet(LIFE_STEAL_DRAIN,a,b,1),0);
        for(int id: new int[]{LIGHTNING_CAST,THUNDER_CAST,LIGHTNING_ARC,THUNDER_CHAIN_ARC}) {
            var lightning = SkillEffectChoreography.samples(packet(id,a,b,1),0);
            require(lightning.getFirst().position().equals(a) && lightning.getLast().position().distanceTo(b)<1e-8,"lightning preserves emitter and endpoint");
            require(lightning.size()<=49 && lightning.stream().anyMatch(s->s.position().subtract(a).cross(b.subtract(a)).length()>.01),"bounded zigzag lightning, not dense straight beam");
        }
        require(drain.stream().allMatch(s->s.velocity().dot(b.subtract(a))>0),"life drain flows target to recipient");
        var rain = SkillEffectChoreography.samples(packet(HUNTER_ARROW_RAIN,a,b,1),0);
        require(rain.stream().allMatch(s->s.position().y>a.y && s.velocity().y<0 && s.ink()==Ink.ARROW),"arrow rain descends, not melee slash");
        var bleed = SkillEffectChoreography.samples(packet(BLEEDING_CUT_WOUND,a,b,1),0);
        require(bleed.stream().allMatch(s->s.ink()==Ink.BLOOD && s.velocity().y<0),"bleeding uses localized blood, not slash flash");
        var regen = SkillEffectChoreography.samples(packet(HEALTH_REGEN_TICK,a,b,1),0);
        require(regen.size()==6 && regen.stream().allMatch(s->s.position().y<a.y),"passive heal restrained below center");
        var charge = SkillEffectChoreography.samples(packet(HUNTER_CHARGED_SHOT_CHARGE,a,new Vec3(0,1,0),1),0);
        require(charge.stream().allMatch(s->s.position().distanceTo(a)<.5 && s.velocity().dot(s.position().subtract(a))<0),"vertical charge converges locally; direction not world target");
        var warn=SkillEffectChoreography.samples(packet(METEOR_WARNING,a,b,4),0);
        require(warn.stream().allMatch(s->Math.abs(s.position().subtract(a.add(0,.06,0)).length()-4)<1e-8),"player warning uses supplied radius");
        var fire=packet(FIREBALL_EXPLODE,a,b,3);
        require(SkillEffectChoreography.samples(fire,0).stream().noneMatch(s->s.ink()==Ink.SMOKE),"impact priority before smoke");
        require(SkillEffectChoreography.samples(fire,5).size()==6,"late smoke is sparse");
        require(SkillEffectChoreography.samples(fire,1).isEmpty(),"no emission during phase gaps");

        for(double bad:new double[]{Double.NaN,Double.POSITIVE_INFINITY,Double.NEGATIVE_INFINITY,3.3e7})
            require(!SkillEffectChoreography.valid(packet(FIREBALL_CAST,new Vec3(bad,0,0),b,1)),"reject invalid coordinate before client work");
        for(float bad:new float[]{Float.NaN,Float.POSITIVE_INFINITY,-1,257})
            require(!SkillEffectChoreography.valid(packet(FIREBALL_CAST,a,b,bad)),"reject invalid radius");
        require(!SkillEffectChoreography.valid(packet(0,a,b,1)),"unknown type blocked");
        var bytes=Unpooled.buffer();
        try {
            SkillVisualEffectPacket.STREAM_CODEC.encode(bytes,fire);
            require(fire.equals(SkillVisualEffectPacket.STREAM_CODEC.decode(bytes)) && bytes.readableBytes()==0,"unchanged native packet codec roundtrip");
        } finally {bytes.release();}

        String client=source("client/ClientSkillVisualEffects"),shared=source("client/effect/ClientRpgEffects");
        require(client.indexOf("PlayerSkillEffectRenderer.receive")<client.indexOf("if (renderCustomRpgParticleLayer"),"specific effects before generic mapping");
        require(client.contains("world != level") && client.contains("ACTIVE.clear()"),"legacy world identity reset");
        require(client.contains("ACTIVE.size() >= SkillEffectChoreography.MAX_ACTIVE"),"legacy lifetime registry bounded");
        require(!client.contains("level.addParticle(") && !client.contains("addAlwaysVisibleParticle"),"legacy emissions cannot bypass shared budget");
        require(client.contains("ClientRpgEffects.removeNear(level, RpgEffectManager.ICE_SHELL"),"freeze break reaches active shared shell registry");
        require(shared.contains("startsWith(\"element_wings_\")") && !shared.contains("renderPersistentOverlay("),"only template-exclusive wings retain overlay");
        require(shared.indexOf("BossEffectRenderer.accepts") < shared.indexOf("renderPersistent(level, packet, 0"),"critical boss warnings not throttled by player effects");
        require(!source("effect/SkillEffectChoreography").contains("net.minecraft.client"),"sample generator isolated from client runtime");
        System.out.println("Skill effects regression PASS: "+recipes+" event routes / "+forms.size()+" forms / "+(MaintenanceRegressionTest.checks-before)+" assertions; no client launched");
    }
}
