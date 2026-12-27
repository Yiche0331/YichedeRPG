package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.effect.BreakthroughVisuals;
import com.yichede.yichederrpg.effect.ParticlePolicy;
import com.yichede.yichederrpg.network.packet.RpgEffectPacket;
import com.yichede.yichederrpg.progression.LifeRank;
import io.netty.buffer.Unpooled;
import net.minecraft.world.phys.Vec3;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import static com.yichede.yichederrpg.warship.MaintenanceRegressionTest.require;

final class BreakthroughVisualRegressionTest {
    private static final UUID OWNER = UUID.fromString("12345678-1234-1234-1234-123456789abc");
    private static final String DIM = "minecraft:overworld";
    private static RpgEffectPacket packet(LifeRank rank, long now) {
        return BreakthroughVisuals.packet(OWNER,17,DIM,new Vec3(100,64,-90),rank,now);
    }
    private static String source(String path) throws Exception {
        return Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/"+path+".java"));
    }
    static void run() throws Exception {
        int before = MaintenanceRegressionTest.checks;
        Set<Object> geometries = new HashSet<>(), badges = new HashSet<>();
        for (LifeRank rank:LifeRank.values()) {
            var badge = BreakthroughVisuals.badge(rank);
            require(badge == BreakthroughVisuals.badge(rank),"badge geometry cached outside per-frame rendering");
            require(badges.add(badge),"all seven static rank badges distinct");
            require(badge.size()==25+4*rank.ordinal(),"one notch per completed breakthrough");
            for(var pixel:badge)require(pixel.x()>=0 && pixel.x()<16 && pixel.y()>=0 && pixel.y()<16,"badge stays in reserved 16px box");
            var p = packet(rank,1000);
            if(rank==LifeRank.MORTAL) {
                require(BreakthroughVisuals.owner(p,DIM,1000)==null,"no success celebration for default state");
                require(BreakthroughVisuals.samples(rank,0).isEmpty(),"baseline has no particles");
                continue;
            }
            require(OWNER.equals(BreakthroughVisuals.owner(p,DIM,1000)),"valid rank and owner metadata");
            var bytes = Unpooled.buffer();
            try {
                RpgEffectPacket.STREAM_CODEC.encode(bytes,p);
                require(p.equals(RpgEffectPacket.STREAM_CODEC.decode(bytes)) && bytes.readableBytes()==0,"native existing codec includes UUID entity dimension rank deadline");
            } finally {bytes.release();}
            int emissions=0;
            var offsets = new ArrayList<Vec3>();
            for(int age=-1;age<=60;age++) {
                var samples = BreakthroughVisuals.samples(rank,age);
                require(samples.size()<=24,"bounded choreography per frame");
                if(age<0 || age>=50) require(samples.isEmpty(),"no particles outside timeline");
                emissions+=samples.size();
                for(var sample:samples) {
                    offsets.add(sample.offset());
                    require(Double.isFinite(sample.offset().lengthSqr()) && Double.isFinite(sample.velocity().lengthSqr()),"finite choreography");
                    require(sample.offset().length()<2.1 && sample.offset().y<=1.01,"contained under eye line");
                    int lifetime=ParticlePolicy.clampedLifetime(36,Math.min(12,50-age));
                    require(age+lifetime<=50,"last particle cannot outlive ceremony deadline");
                    if(age<16) require(sample.velocity().x*sample.offset().x + sample.velocity().z*sample.offset().z <0,"gather moves inward");
                    else if(age<28)require(sample.velocity().x*sample.offset().x + sample.velocity().z*sample.offset().z>0,"release moves outward");
                }
            }
            require(emissions==192,"higher rank adds shape detail, never extra particle load");
            require(geometries.add(offsets),"all six breakthrough trajectories differ beyond color");
        }
        require(BreakthroughVisuals.phase(15)==BreakthroughVisuals.Phase.GATHER,"gather ends at 15");
        require(BreakthroughVisuals.phase(16)==BreakthroughVisuals.Phase.RELEASE,"release starts at 16");
        require(BreakthroughVisuals.phase(28)==BreakthroughVisuals.Phase.FADE,"fade starts at 28");
        require(BreakthroughVisuals.phase(50)==BreakthroughVisuals.Phase.DONE,"end at 50 ticks");
        for(int original=1;original<=100;original++) {
            require(ParticlePolicy.clampedLifetime(original,Integer.MAX_VALUE)==original,"ordinary particle lifetime unchanged");
            for(int remaining=1;remaining<=50;remaining++)require(ParticlePolicy.clampedLifetime(original,remaining)<=remaining,"timed effect lifetime upper bound");
        }

        var p=packet(LifeRank.AWAKENED,1000);
        var sessions=new BreakthroughVisuals.Sessions();
        require(!sessions.receive(p,"minecraft:the_nether",1000),"cross dimension rejected");
        require(!sessions.receive(p,DIM,1050),"expired packet cannot replay");
        require(!sessions.receive(p,DIM,900),"far future deadline rejected");
        require(sessions.receive(p,DIM,1010),"late delivery accepted without restarting");
        require(!sessions.receive(p,DIM,1011) && sessions.entries().size()==1,"duplicate deadline does not retrigger");
        var s=sessions.entries().iterator().next();
        require(!s.ended(1010,false,false,false),"brief wait for matching entity spawn");
        require(s.frame(1010,false,false)==-1,"never render at stale packet coordinate before owner appears");
        require(s.frame(1010,true,true)==10,"late delivery resumes original phase");
        require(s.frame(1010,true,true)==-1,"one emission per game tick");
        require(s.frame(1012,true,false)==-1,"invisible viewer suppresses drawing");
        require(s.frame(1012,true,true)==-1,"visibility changes cannot burst replay same frame");
        require(s.ended(1013,false,false,false),"seen owner unload cancels");
        require(s.ended(1013,true,false,true),"death cancels");
        require(s.ended(1013,true,true,false),"reused entity id cannot attach to a different UUID");
        require(s.ended(1050,true,true,true),"absolute expiration");
        require(s.frame(1050,true,true)==-1,"no late frame");
        require(sessions.receive(packet(LifeRank.TRANSCENDENT,1020),DIM,1020),"new breakthrough replaces older session for same owner");
        require(sessions.entries().size()==1,"no stacked sessions per owner");
        require(!sessions.receive(p,DIM,1021),"out of order older success ignored");
        sessions.clear(); require(sessions.entries().isEmpty(),"world reset clears all sessions");
        for(int i=0;i<100;i++) {
            var many=BreakthroughVisuals.packet(new UUID(0,i),i,DIM,Vec3.ZERO,LifeRank.ORIGIN,1000);
            require(sessions.receive(many,DIM,1000),"bounded celebration admission");
            require(sessions.entries().size()<=32,"bounded multiplayer session count");
        }
        sessions.expire(1050); require(sessions.entries().isEmpty(),"all sessions expire");
        for(String key:new String[]{"","broken","1-1-1-1-1"}) {
            var malformed=new RpgEffectPacket(p.effectId(),p.x(),p.y(),p.z(),0,0,0,p.radius(),p.scale(),p.durationTicks(),0,key,DIM,p.endsAt(),17);
            require(!sessions.receive(malformed,DIM,1000),"noncanonical owner rejected");
        }
        for(float rank:new float[]{0,1.5f,7,Float.NaN}) {
            var malformed=new RpgEffectPacket(p.effectId(),p.x(),p.y(),p.z(),0,0,0,p.radius(),rank,p.durationTicks(),0,OWNER.toString(),DIM,p.endsAt(),17);
            require(!sessions.receive(malformed,DIM,1000),"invalid completed rank rejected");
        }
        require(!sessions.receive(null,DIM,1000),"null rejected");

        String life=source("progression/LifeProgression");
        int trigger=life.indexOf("BreakthroughVisuals.play(player, state.rank());");
        require(trigger>life.indexOf("if (carry < 0) return;") && trigger>life.indexOf("consumeMaterials(player, trial.rank);"),"visual trigger after authoritative success only");
        require(trigger==life.lastIndexOf("BreakthroughVisuals.play("),"single success call site");
        require(!life.substring(life.indexOf("public static void login")).contains("BreakthroughVisuals.play"),"login respawn dimension logout never celebrate");
        for(String path:List.of("event/CommonEvents","job/ClassQuestManager","job/ClassQuestEventHandler")) {
            String code=source(path);
            require(!code.contains("SyncPlayerClassAuraPacket") && !code.contains("syncVisibleClassAurasTo"),"retired aura sends removed from "+path);
        }
        require(!Files.exists(Path.of("src/main/java/com/yichede/yichederrpg/client/PlayerClassAuraRenderer.java")),"no permanent aura event subscriber");
        require(!Files.exists(Path.of("src/main/java/com/yichede/yichederrpg/client/PlayerClassAuraClientData.java")),"no permanent aura cache");
        String retired=source("network/packet/SyncPlayerClassAuraPacket");
        require(!retired.contains("RpgNetworkBridge") && !retired.contains("packetFor"),"legacy API entry points send nothing");
        String render=source("client/effect/BreakthroughEffectRenderer");
        require(render.contains("player.position().add(sample.offset())") && render.contains("session.owner.equals(entity.getUUID())"),"live owner position and identity required");
        require(render.contains("player.isInvisibleTo(viewer)") && render.contains("player.isSpectator()"),"invisibility and spectator guards");
        require(render.contains("world != level") && render.contains("ACTIVE.clear()"),"renderer resets across level identity");
        require(render.contains("ClientParticleBudget.addTimed") && !render.contains("addAlwaysVisibleParticle"),"normal particle visibility and budget retained");
        require(source("client/particle/ClientParticleBudget").contains("finally { lifetimeLimit = previous; }"),"scoped override restored even when provider fails");
        require(source("client/particle/RpgParticle").contains("ClientParticleBudget.particleLifetime(style.minLifetime"),"actual particle constructor observes scoped deadline");
        require(source("client/gui/screen/LifeProgressionScreen").contains("BreakthroughVisuals.badge(rank)"),"static badge uses completed rank snapshot");
        require(source("job/client/ClassProgressText").contains("LifeProgressionClient.rank().translationKey()"),"existing HUD displays life rank name");
        exportBadgePreview();
        System.out.println("Breakthrough visual regression PASS: "+(MaintenanceRegressionTest.checks-before)+" assertions / 6 ceremonies / 7 badges; offline only");
    }
    private static void exportBadgePreview() throws Exception {
        var image = new java.awt.image.BufferedImage(560,110,java.awt.image.BufferedImage.TYPE_INT_ARGB);
        var g = image.createGraphics();
        try {
            g.setColor(new java.awt.Color(0x14222A)); g.fillRect(0,0,560,110);
            g.setFont(new java.awt.Font("SansSerif",java.awt.Font.PLAIN,12));
            g.setColor(java.awt.Color.WHITE); g.drawString("Offline UI badge pixels (4x) - not an in-game screenshot",10,17);
            for(var rank:LifeRank.values()) {
                int x = 8 + rank.ordinal()*80;
                for(var p:BreakthroughVisuals.badge(rank)) {
                    g.setColor(new java.awt.Color(p.color(),true)); g.fillRect(x+p.x()*4,26+p.y()*4,4,4);
                }
                g.setColor(java.awt.Color.WHITE); g.drawString("Rank "+rank.ordinal(),x+9,101);
            }
        } finally {g.dispose();}
        Path output=Path.of("build/reports/breakthrough-badges-1.1.179.png");
        Files.createDirectories(output.getParent());
        require(javax.imageio.ImageIO.write(image,"png",output.toFile()),"offline badge preview exported");
    }
}
