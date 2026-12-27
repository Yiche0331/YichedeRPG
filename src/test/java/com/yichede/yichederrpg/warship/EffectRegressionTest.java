package com.yichede.yichederrpg.warship;

import com.yichede.yichederrpg.effect.*;
import com.yichede.yichederrpg.network.packet.RpgEffectPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.world.phys.Vec3;
import java.nio.file.*;
import java.util.*;
import static com.yichede.yichederrpg.warship.MaintenanceRegressionTest.require;

/** Native codec and production policy/geometry. Does not claim GPU or multiplayer acceptance. */
final class EffectRegressionTest {
    private static String source(String path) throws Exception {
        return Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/" + path + ".java"));
    }
    private static void near(double actual, double expected, String label) {
        require(Math.abs(actual - expected) < 1e-5, label);
    }
    static void run() throws Exception {
        int before = MaintenanceRegressionTest.checks;
        for (float initial : new float[]{0, .58f, .72f, .95f, 1}) for (boolean mist : new boolean[]{false, true}) {
            near(ParticlePolicy.alpha(initial, 0, mist), initial, "initial translucency retained");
            float previous = initial;
            for (int i=1;i<=100;i++) {
                float next=ParticlePolicy.alpha(initial,i/100f,mist);
                require(next <= previous && next >= 0, "monotonic alpha, no opaque first tick"); previous=next;
            }
            near(previous, 0, "fully faded");
        }
        near(ParticlePolicy.alpha(.58f,.5f,true),.145,"mist quadratic fade retains initial alpha");
        for (int quality=0;quality<3;quality++) {
            var budget=new ParticlePolicy.Budget();
            int count=0; for(int i=0;i<10000;i++)if(budget.emit(5,quality))count++;
            require(count==ParticlePolicy.tickLimit(quality),"per tick hard ceiling");
            require(budget.emit(6,quality),"next tick resets emission budget");
            count=0;for(int i=0;i<10000;i++)if(budget.acquire(quality))count++;
            require(count==ParticlePolicy.liveLimit(quality),"live ceiling");
            budget.release();require(budget.acquire(quality),"removed particle releases capacity");
            for(int i=0;i<10000;i++)budget.release();require(budget.live()==0,"counter cannot go negative");
            require(ParticlePolicy.stride(25*25,quality)>ParticlePolicy.stride(10,quality),"distance LOD");
        }
        require(ParticlePolicy.stride(97*97,0)==Integer.MAX_VALUE,"distant decoration culled");
        require(ParticlePolicy.stride(Double.NaN,0)==Integer.MAX_VALUE,"invalid distance denied");
        var oldWorld=new ParticlePolicy.Budget();var nextWorld=new ParticlePolicy.Budget();
        var old=oldWorld.lease(0,10,5);nextWorld.lease(0,0,5);old.release();old.release();
        require(oldWorld.live()==0 && nextWorld.live()==1,"old world release cannot corrupt new world; idempotent removal");
        var leases=new ParticlePolicy.Budget();
        for(int i=0;i<768;i++)require(leases.lease(2,0,5)!=null,"fill lease budget");
        require(leases.lease(2,6,5)==null,"cannot overflow live cap");
        require(leases.lease(2,7,5)!=null && leases.live()==1,"discarded engine queues cannot leak capacity forever");

        var packet=new RpgEffectPacket("boss_warn|five0|box",120,64,-87,0,0,1,5.2f,0,30,42,
                "test-owner:cast","minecraft:overworld",1030,71);
        var bytes=Unpooled.buffer();
        try {
            RpgEffectPacket.STREAM_CODEC.encode(bytes,packet);
            require(packet.equals(RpgEffectPacket.STREAM_CODEC.decode(bytes)),"native network codec roundtrip includes owner, dimension, key, expiry");
            require(bytes.readableBytes()==0,"codec reads exactly one packet");
        } finally { bytes.release(); }
        require(EffectPolicy.valid(packet),"valid packet admitted");
        require(!EffectPolicy.valid(new RpgEffectPacket("x",Double.NaN,0,0,0,0,0,1,1,1,0)),"NaN blocked");
        require(!EffectPolicy.valid(new RpgEffectPacket("x",0,0,0,0,0,0,Float.POSITIVE_INFINITY,1,1,0)),"unbounded geometry blocked");
        require(!EffectPolicy.valid(new RpgEffectPacket("__cancel",0,0,0,0,0,0,0,0,0,0)),"empty cancellation cannot wipe registry");
        require(EffectPolicy.endTick(1020,30,1030)==1030,"late packet uses server deadline, not receipt plus duration");
        require(EffectPolicy.expired(1030,1030,false,false,false),"deadline expires exactly");
        require(!EffectPolicy.expired(1,30,false,false,false),"tracking packet can precede entity spawn");
        require(EffectPolicy.expired(1,30,true,false,false),"owner unload cancels");
        require(EffectPolicy.expired(1,30,true,true,false),"owner death cancels");
        Map<String,Integer> instances=new HashMap<>(Map.of("a:1",1,"a:2",2,"b:1",3));
        EffectPolicy.cancel(instances,"a:1",true);require(instances.size()==2 && instances.containsKey("a:2"),"one rift strike leaves other pending strikes");
        EffectPolicy.cancel(instances,"",false);require(instances.size()==2,"empty prefix ignored");
        EffectPolicy.cancel(instances,"a:",false);require(instances.size()==1 && instances.containsKey("b:1"),"caster control cancels own strikes only");

        Vec3 center=new Vec3(12,70,-4);
        var box=WarningGeometry.edges("box",center,Vec3.ZERO,5.2,0);
        require(box.size()==4,"AABB gets box, not circle");
        for(var edge:box){near(Math.abs(edge.a().x-center.x),5.2,"box x boundary");near(Math.abs(edge.a().z-center.z),5.2,"box z boundary");}
        var line=WarningGeometry.edges("line",center,new Vec3(1,0,0),1.35,18);
        require(line.size()==4,"line four borders");
        for(var edge:line){near(Math.abs(edge.a().z-center.z),1.35,"raid actual half width");require(edge.a().x>=center.x && edge.a().x<=center.x+18,"forward range");}
        var cone=WarningGeometry.edges("cone",center,new Vec3(0,0,1),.58,13);
        require(cone.size()==50,"fan bounded tessellation");
        for(var edge:cone){var delta=edge.a().subtract(center);if(delta.lengthSqr()>1e-6){near(delta.length(),13,"fan radius");require(delta.normalize().z>=.58-1e-6,"fan angle matches dot test");}}
        var cross=WarningGeometry.edges("cross",center,Vec3.ZERO,1.6,10);
        require(cross.size()==12,"cross perimeter without false full-square danger");
        for(var edge:cross){var d=edge.a().subtract(center);require(Math.abs(d.x)<=10 && Math.abs(d.z)<=10,"cross outer bound");require(Math.abs(d.x)<=1.60001 || Math.abs(d.z)<=1.60001,"cross lane width");}
        var calamity=WarningGeometry.edges("calamity",center,Vec3.ZERO,30,3.2);
        require(calamity.size()==132,"calamity square and two safe circles");
        for(var edge:calamity)if(edge.safe())near(Math.min(edge.a().distanceTo(center.add(7.5,0,7.5)),edge.a().distanceTo(center.add(-7.5,0,-7.5))),3.2,"safe hole exact radius");
        require(WarningGeometry.edges("ring",center,Vec3.ZERO,9,4).size()==128,"legacy ring keeps inner boundary");
        List<Vec3> strip = new ArrayList<>();
        strip.addAll(WarningGeometry.stripQuad(Vec3.ZERO,new Vec3(1,0,0),new Vec3(1,0,1),new Vec3(0,0,1)));
        strip.addAll(WarningGeometry.stripQuad(new Vec3(100,0,0),new Vec3(101,0,0),new Vec3(101,0,1),new Vec3(100,0,1)));
        int triangles=0;double area=0;
        for(int i=2;i<strip.size();i++){
            double triangleArea=strip.get(i-1).subtract(strip.get(i-2)).cross(strip.get(i).subtract(strip.get(i-2))).length()*.5;
            if(triangleArea>1e-8)triangles++; area+=triangleArea;
        }
        require(triangles==4,"two disconnected strips, no giant connecting triangles");near(area,2,"native triangle strip preserves quad surface area");
        require(!EffectPolicy.valid(new RpgEffectPacket("boss_x",0,0,0,0,0,0,1,1,20,0)),"malformed boss ID cannot crash renderer");
        var rotated=WarningGeometry.edges("cross",Vec3.ZERO,new Vec3(1,0,1),1,8);
        near(rotated.getFirst().a().length(),Math.sqrt(65),"oriented legacy cross");

        String client=source("client/effect/ClientRpgEffects"), renderer=source("client/effect/BossEffectRenderer");
        require(client.indexOf("BossEffectRenderer.accepts")<client.indexOf("ACTIVE.size() >= MAX_ACTIVE_EFFECTS"),"critical registry precedes decorative eviction");
        require(!client.contains("addAlwaysVisibleParticle"),"decorative effects obey native visibility");
        require(renderer.contains("RenderTypes.leash()") && renderer.contains("WarningGeometry.edges"),"critical boundary not a particle");
        require(renderer.contains("WARNINGS.clear(); HITS.clear()"),"world identity reset");
        for(String boss:List.of("FiveDomainGuardian","HubRaidBoss","WorldBossAvatar","AncientCaveLord")){
            String code=source("entity/"+boss+"Entity");
            require(code.contains("BossVisuals.warning(this") && code.contains("BossVisuals.cancel(this)"),"tracked boss lifecycle "+boss);
            require(code.contains("BossVisuals.impact(this"),"boss impact choreography "+boss);
        }
        String rift=source("dungeon/RiftGuardianTelegraphManager");
        require(rift.contains("BossVisuals.cancelSlot") && !rift.contains("playRedCarpet"),"rift parallel instance ownership");
        require(source("effect/BossVisuals").contains("PlayerEvent.StartTracking"),"late tracker replay");
        require(!source("effect/BossVisuals").contains("net.minecraft.client"),"common server code has no client dependency");
        System.out.println("Effect regression PASS: " + (MaintenanceRegressionTest.checks-before) + " assertions");
    }
}
