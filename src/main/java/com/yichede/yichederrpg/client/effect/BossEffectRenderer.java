package com.yichede.yichederrpg.client.effect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.effect.WarningGeometry;
import com.yichede.yichederrpg.effect.EffectPolicy;
import com.yichede.yichederrpg.network.packet.RpgEffectPacket;
import com.yichede.yichederrpg.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import java.util.*;

/** Gameplay boundaries are geometry, independent of decorative particle budgets and particle settings. */
@EventBusSubscriber(modid = YiCheDeRPG.MOD_ID, value = Dist.CLIENT)
public final class BossEffectRenderer {
    private static ClientLevel world;
    private static final Map<String, State> WARNINGS = new LinkedHashMap<>(), HITS = new LinkedHashMap<>();
    private BossEffectRenderer() {}
    public static void world(ClientLevel level) {
        if (world != level) { world=level; WARNINGS.clear(); HITS.clear(); }
    }
    public static boolean accepts(String id) {
        return id.startsWith("boss_") || id.startsWith("__cancel")
                || (id.startsWith("red_carpet_") && !id.endsWith("_impact"));
    }
    public static void receive(ClientLevel level, RpgEffectPacket packet) {
        world(level);
        if (packet.effectId().startsWith("__cancel")) {
            boolean exact=packet.effectId().equals("__cancel_exact");
            EffectPolicy.cancel(WARNINGS, packet.instanceKey(), exact);
            return;
        }
        String key=packet.instanceKey().isEmpty() ? packet.effectId()+":"+packet.seed() : packet.instanceKey();
        boolean warning=!packet.effectId().startsWith("boss_hit");
        Map<String,State> map=warning?WARNINGS:HITS;
        State old=map.get(key);
        State next=new State(level,packet);
        if(old!=null){ next.birth=old.birth; next.seenOwner=old.seenOwner; }
        if(next.end<=level.getGameTime()) return;
        int limit=warning?256:48;
        if(old==null && map.size()>=limit){
            var camera=Minecraft.getInstance().getCameraEntity();
            Vec3 eye=camera==null?Vec3.ZERO:camera.position();
            String far=map.entrySet().stream().max(Comparator.comparingDouble(e->e.getValue().pos.distanceToSqr(eye))).orElseThrow().getKey();
            if(map.get(far).pos.distanceToSqr(eye)<next.pos.distanceToSqr(eye)) return;
            map.remove(far);
        }
        map.put(key,next);
    }
    public static void tick(ClientLevel level) {
        world(level);
        if(level==null)return;
        long now=level.getGameTime();
        WARNINGS.values().removeIf(s->expired(level,s,now)); HITS.values().removeIf(s->expired(level,s,now));
        // Warning ornament has a separate path; geometry remains visible even when this budget is exhausted.
        if(now%3==0) for(State state:WARNINGS.values()) decorate(level,state,false,now);
        for(State state:HITS.values()) decorate(level,state,true,now);
    }
    private static boolean expired(ClientLevel level, State s, long now) {
        if(now>=s.end)return true;
        if(s.packet.ownerId()<0)return false;
        var owner=level.getEntity(s.packet.ownerId());
        if(owner!=null)s.seenOwner=true;
        return EffectPolicy.expired(now, s.end, s.seenOwner, owner != null,
                !(owner instanceof LivingEntity living) || living.isAlive());
    }
    private static void decorate(ClientLevel level, State s, boolean hit, long now) {
        var camera=Minecraft.getInstance().getCameraEntity();
        if(camera!=null && camera.position().distanceToSqr(s.pos)>96*96)return;
        String style=s.style;
        if (style.equals("legacy")) return;
        double age=now-s.birth, t=Math.min(1,age/16), r=Math.max(0.6,Math.min(16,Math.abs(s.packet.radius())));
        ParticleOptions particle=material(style);
        int n=hit?20:8;
        for(int i=0;i<n;i++){
            double a=2*Math.PI*i/n, u=i/(double)n;
            Vec3 p, velocity=Vec3.ZERO;
            if(style.equals("five0")) { // Tendrils twist upward from multiple roots.
                double ring=r*(hit?0.3+0.55*u:0.65);
                p=s.pos.add(Math.cos(a+age*.12)*ring,hit?t*2.2+u*.8:.12,Math.sin(a+age*.12)*ring);
                velocity=new Vec3(0,.025,0);
            } else if(style.equals("five1")) { // Frost converges; cage columns fracture outward on impact.
                double ring=r*(hit?0.7:1-age%12/20);
                p=s.pos.add(Math.cos(a)*ring,hit?(i%4)*.55:.10,Math.sin(a)*ring);
                velocity=new Vec3(Math.cos(a)*.025,.01,Math.sin(a)*.025);
            } else if(style.equals("five2")) { // Four branching fissures, not a recolored vortex.
                double arm=(i%4)*Math.PI/2, d=r*(hit?t:u);
                p=s.pos.add(Math.cos(arm)*d+Math.sin(i*3.1)*.2,.08,Math.sin(arm)*d+Math.cos(i*2.3)*.2);
                velocity=new Vec3(0,hit?.08:.005,0);
            } else if(style.equals("five3")) {
                p=s.pos.add(Math.cos(a)*r*.38,hit?t*3.6+u:.08,Math.sin(a)*r*.38);
                velocity=new Vec3(Math.cos(a)*.025,.09,Math.sin(a)*.025);
            } else if(style.equals("five4") || style.equals("raid_gravity")) {
                double ring=r*(1-t*.8), angle=a+age*.22;
                p=s.pos.add(Math.cos(angle)*ring,.15+u*(hit?2.5:.3),Math.sin(angle)*ring);
                velocity=s.pos.add(0,.8,0).subtract(p).scale(.03);
            } else if(style.equals("raid_lance") || style.startsWith("rift_skeleton")) {
                Vec3 end=s.target(hit);
                p=s.pos.lerp(end,u).add(0,Math.sin(u*Math.PI*8+age)*.10,0);
                velocity=end.subtract(s.pos).normalize().scale(.09);
            } else if(style.equals("raid_slam") || style.equals("rift_warden")) {
                double ring=r*(hit?t:.5+.1*Math.sin(age*.3));
                p=s.pos.add(Math.cos(a)*ring,.08+(i%2)*.12,Math.sin(a)*ring);
                velocity=new Vec3(Math.cos(a)*.06,.012,Math.sin(a)*.06);
            } else if(style.equals("world_calamity")) {
                double extent = Math.min(32, Math.abs(s.packet.radius()));
                double x=((i%5)/4.0*2-1)*extent*.8, z=((i/5)/3.0*2-1)*extent*.75;
                if ((x-7.5)*(x-7.5)+(z-7.5)*(z-7.5)<3.2*3.2
                        || (x+7.5)*(x+7.5)+(z+7.5)*(z+7.5)<3.2*3.2) continue;
                p=s.pos.add(x,hit?(1-t)*6:.15,z);
                velocity=new Vec3(0,hit?-.22:0,0);
            } else if(style.equals("world_rain")) {
                p=s.pos.add((i%2==0?u*2-1:0)*r,hit?(1-t)*5:.15,(i%2!=0?u*2-1:0)*r);
                velocity=new Vec3(0,hit?-.22:0,0);
            } else if(style.equals("cave_rune")) {
                double step=(i%4)*Math.PI/2;
                p=s.pos.add(Math.cos(step)*r*(.3+.5*u),.12+(hit?t*1.8:0),Math.sin(step)*r*(.3+.5*u));
                velocity=new Vec3(0,.015,0);
            } else if(style.equals("cave_step") || style.equals("world_clone")) {
                Vec3 end=s.target(hit);
                p=s.pos.lerp(end,u).add(Math.sin(age*.2+u*8)*.2,u*1.2,0);
            } else if(style.startsWith("rift_witch") || style.startsWith("rift_evoker")) {
                p=s.pos.add(Math.cos(a+age*.07)*r*.55,.15+(hit?Math.sin(u*Math.PI)*2:0),Math.sin(a+age*.07)*r*.55);
                velocity=new Vec3(0,.02,0);
            } else if (style.equals("rift_wither")) {
                double orb = (i%3)*Math.PI*2/3;
                p=s.pos.add(Math.cos(orb)*r*.55+Math.cos(a+age*.1)*.45,
                        1.2+Math.sin(a+age*.1)*.45,Math.sin(orb)*r*.55);
                velocity=new Vec3(0,.025,0);
            } else if (style.equals("rift_enderman")) {
                double column=(i%4)*Math.PI/2;
                p=s.pos.add(Math.cos(column)*r*.6,hit?u*3:.1,Math.sin(column)*r*.6);
                velocity=new Vec3(0,hit?.06:0,0);
            } else if (style.equals("rift_zombie")) {
                p=s.pos.add(Math.cos(a)*r*u,hit?Math.sin(t*Math.PI)*1.2:.1,Math.sin(a)*r*u);
                velocity=new Vec3(Math.cos(a)*.025,.05,Math.sin(a)*.025);
            } else { // A directed sword sweep follows the cast axis rather than world north.
                Vec3 axis=hit?s.target(true).subtract(s.pos):new Vec3(s.packet.targetX(),0,s.packet.targetZ());
                axis=new Vec3(axis.x,0,axis.z);
                axis=axis.lengthSqr()<1e-6?new Vec3(0,0,1):axis.normalize();
                Vec3 side=new Vec3(-axis.z,0,axis.x);
                double sweep=(u-.5)*2.4, reach=r*(hit?.25+.75*t:.65);
                Vec3 offset=axis.scale(Math.cos(sweep)*reach).add(side.scale(Math.sin(sweep)*reach));
                p=s.pos.add(offset).add(0,.3+Math.sin(u*Math.PI)*.9,0);
                velocity=offset.normalize().scale(.04);
            }
            ClientRpgEffects.addParticle(level,particle,p,velocity.x,velocity.y,velocity.z);
        }
    }
    private static ParticleOptions material(String style) {
        return switch(style){
            case "five0" -> ModParticles.RPG_LEAF_MOTE.get();
            case "five1" -> ModParticles.RPG_ICE_SHARD.get();
            case "five2" -> ModParticles.RPG_EARTH_CHIP.get();
            case "five3" -> ModParticles.RPG_LAVA_SPARK.get();
            case "five4", "raid_gravity", "cave_step", "world_clone" -> ModParticles.RPG_SPATIAL_RIFT.get();
            case "raid_lance" -> ModParticles.RPG_MANA_SPARK.get();
            case "raid_slam", "rift_warden" -> ModParticles.RPG_SHOCKWAVE_RING.get();
            case "cave_rune" -> ModParticles.RPG_RUNE_GLYPH.get();
            case "rift_skeleton" -> ModParticles.RPG_ARROW_TRAIL.get();
            case "rift_witch" -> ModParticles.RPG_POISON_MOTE.get();
            case "rift_evoker" -> ModParticles.RPG_CURSE_MOTE.get();
            case "rift_wither" -> ModParticles.RPG_SOUL_FLAME.get();
            case "rift_enderman" -> ModParticles.RPG_VOID_MOTE.get();
            case "rift_zombie" -> ModParticles.RPG_ROCK_FRAGMENT.get();
            default -> ModParticles.RPG_SWORD_GLINT.get();
        };
    }
    @SubscribeEvent
    public static void render(SubmitCustomGeometryEvent event) {
        var level=Minecraft.getInstance().level; world(level);
        if(level==null || WARNINGS.isEmpty())return;
        Vec3 camera=event.getLevelRenderState().cameraRenderState.pos;
        long now=level.getGameTime();
        List<State> visible=WARNINGS.values().stream().filter(s->!expired(level,s,now)
                && s.pos.distanceToSqr(camera)<192*192).toList();
        if(visible.isEmpty())return;
        event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(),RenderTypes.leash(),(pose,buffer)->{
            var matrix=new PoseStack().last().pose();
            for(State state:visible)for(var strip:state.strips){
                int color=strip.safe()?0xFF5CFFE1:0xFFFF714F;
                for (Vec3 p : strip.vertices()) vertex(buffer,matrix,p,camera,color);
            }
        });
    }
    private static void vertex(VertexConsumer buffer,org.joml.Matrix4f pose,Vec3 p,Vec3 camera,int color){
        buffer.addVertex(pose,(float)(p.x-camera.x),(float)(p.y-camera.y),(float)(p.z-camera.z)).setColor(color).setLight(0x00F000F0);
    }
    private static final class State {
        final RpgEffectPacket packet; final Vec3 pos; final String style; final long end;
        long birth; boolean seenOwner; final List<WarningGeometry.Strip> strips;
        Vec3 target(boolean hit) {
            Vec3 value = new Vec3(packet.targetX(), packet.targetY(), packet.targetZ());
            return hit ? value : pos.add(value.normalize().scale(Math.max(0, packet.scale())));
        }
        State(ClientLevel level,RpgEffectPacket packet){
            this.packet=packet;pos=new Vec3(packet.x(),packet.y(),packet.z());birth=level.getGameTime();
            end=EffectPolicy.endTick(birth, packet.durationTicks(), packet.endsAt());
            String[] parts=packet.effectId().split("\\|");style=parts.length>1?parts[1]:"legacy";
            String shape=parts.length>2?parts[2]:packet.effectId().substring("red_carpet_".length());
            Vec3 direction=new Vec3(packet.targetX(),packet.targetY(),packet.targetZ());
            double r=packet.radius(),length=packet.scale();
            if(parts.length==1){direction=direction.subtract(pos);if(shape.equals("line"))r*=.5;
                if(shape.equals("cross")){r*=.5;length*=.5;}
                if(shape.equals("cone")){r=Math.cos(Math.toRadians(r));}}
            strips=packet.effectId().startsWith("boss_hit")?List.of():WarningGeometry.edges(shape,pos,direction,r,length)
                    .stream().map(edge -> WarningGeometry.ribbon(edge,.15)).toList();
        }
    }
}
