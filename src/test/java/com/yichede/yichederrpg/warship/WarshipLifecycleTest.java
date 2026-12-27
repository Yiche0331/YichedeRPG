package com.yichede.yichederrpg.warship;

import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;
import java.nio.file.*;
import java.util.*;

/** No client, world, network or save is opened. Math, NBT and source-integration contracts only. */
public final class WarshipLifecycleTest {
    private static int checks;
    private static void require(boolean value, String name) { checks++; if (!value) throw new AssertionError(name); }
    private static void near(double a, double b, String name) { require(Math.abs(a - b) < 1e-7, name + ": " + a + " / " + b); }
    private static String source(String name) throws Exception { return Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/warship/" + name + ".java")); }
    public static void main(String[] args) throws Exception {
        for (int state = 0; state < 6; state++) for (int idle : new int[]{0,599,600,6000}) for (boolean occupied : new boolean[]{false,true}) for (boolean damage : new boolean[]{false,true}) {
            require(WarshipOperationalRules.canSleep(state,idle,occupied,damage) == ((state==2||state==3)&&idle>=600&&!occupied&&!damage), "sleep transition");
            require(WarshipOperationalRules.disabled(state)==(state==1||state==2),"park/sleep/recovery not damage-disabled");
        }
        for (int mass : new int[]{1,8192,32768}) {
            int reserve = WarshipOperationalRules.reserve(mass);
            require(reserve == WarshipOperationalRules.cruisePerTick(mass)*600, "30 second reserve");
            require(!WarshipOperationalRules.optionalPower(reserve,1,mass),"reserve protected");
            require(WarshipOperationalRules.optionalPower(reserve+100,100,mass),"exact reserve boundary");
        }
        require(WarshipOperationalRules.enduranceSeconds(100,0)==-1,"idle not infinite estimate");
        require(WarshipOperationalRules.enduranceSeconds(1000,25)==40,"actual draw estimate");
        WarshipEnergyMonitor monitor = new WarshipEnergyMonitor();
        monitor.record(0,20); monitor.record(1,40); monitor.record(2,10); monitor.record(3,120); monitor.sample();
        require(monitor.total()==190&&monitor.rate(1)==40,"separate actual draw"); monitor.sample(); require(monitor.total()==0,"no stale consumption");
        monitor.record(3,Integer.MAX_VALUE); monitor.record(3,100); monitor.sample(); require(monitor.total()==Integer.MAX_VALUE,"saturating telemetry");
        for (WarshipWeaponType type : WarshipWeaponType.values()) {
            var json=JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/yichederrpg/geo/warship/"+type.id()+".geo.json"))).getAsJsonObject();
            var bones=json.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones");
            var baked = com.geckolib.loading.definition.geometry.Geometry.GSON.fromJson(json,
                    com.geckolib.loading.definition.geometry.Geometry.class).bake(
                    net.minecraft.resources.Identifier.fromNamespaceAndPath("yichederrpg", "geo/warship/" + type.id()));
            var barrel = Arrays.stream(baked.topLevelBones()).filter(b -> b.name().equals("barrel")).findFirst().orElseThrow();
            for (int yaw = -180; yaw < 180; yaw += 15) for (float pitch : new float[]{-type.maxPitch(), 0, type.maxPitch()}) {
                var poses = new com.mojang.blaze3d.vertex.PoseStack();
                poses.rotateDegrees(com.mojang.math.Axis.YP, -yaw);
                barrel.frameSnapshot = com.geckolib.animation.state.BoneSnapshot.create(barrel).setRotX((float) Math.toRadians(pitch));
                com.geckolib.util.RenderUtil.prepMatrixForBone(poses, barrel);
                var rendered = poses.last().pose().transformPosition(new org.joml.Vector3f(0, (float)type.muzzleHeight(), (float)type.barrelLength()));
                var server = WarshipAimMath.muzzle(type.muzzleHeight(),type.barrelLength(),type.barrelPivotHeight(),type.barrelPivotForward(),yaw,pitch);
                require(Math.abs(rendered.x-server.x())<0.00001 && Math.abs(rendered.y-server.y())<0.00001 && Math.abs(rendered.z-server.z())<0.00001,
                        "actual GeckoLib matrix / server muzzle " + type + " yaw " + yaw + " pitch " + pitch + " " + rendered + " / " + server);
                barrel.frameSnapshot = null;
            }
            for(var value:bones){var bone=value.getAsJsonObject();String name=bone.get("name").getAsString();if(!name.equals("muzzle")&&!name.equals("barrel"))continue;var p=bone.getAsJsonArray("pivot");
                near(p.get(0).getAsDouble(),0,"centerline");
                near(p.get(1).getAsDouble()/16,name.equals("muzzle")?type.muzzleHeight():type.barrelPivotHeight(),"Y bone contract");
                near(p.get(2).getAsDouble()/16,name.equals("muzzle")?type.barrelLength():type.barrelPivotForward(),"Z bone contract");
            }
            for(int bow=0;bow<360;bow+=90)for(int rotation=-360;rotation<=360;rotation+=30)for(int manual=-180;manual<180;manual+=15)for(float pitch:new float[]{-type.maxPitch(),0,type.maxPitch()}){
                float yaw=WarshipOperationalRules.heading(rotation,bow+manual);
                require(yaw>=-180&&yaw<180,"unrestricted wrapped yaw");
                var p=WarshipAimMath.muzzle(type.muzzleHeight(),type.barrelLength(),type.barrelPivotHeight(),type.barrelPivotForward(),yaw,pitch);
                var opposite=WarshipAimMath.muzzle(type.muzzleHeight(),type.barrelLength(),type.barrelPivotHeight(),type.barrelPivotForward(),yaw+180,pitch);
                near(p.x(),-opposite.x(),"360 x");near(p.z(),-opposite.z(),"360 z");near(p.y(),opposite.y(),"pitch invariant across yaw");
                double expectedY=type.barrelPivotHeight()+(type.muzzleHeight()-type.barrelPivotHeight())*Math.cos(Math.toRadians(pitch))-(type.barrelLength()-type.barrelPivotForward())*Math.sin(Math.toRadians(pitch));
                near(p.y(),expectedY,"pitch around actual barrel pivot");
            }
        }
        var ledger=new WarshipShadowTickets(); UUID id=UUID.randomUUID(); BlockPos anchor=new BlockPos(-8192,64,4096);
        Set<Long> owned=Set.of(ChunkPos.pack(-512,256),ChunkPos.pack(-511,256));
        ledger.claim(id,anchor,owned);require(ledger.occupied(anchor),"sleep keeps cell reserved");
        CompoundTag saved=ledger.save(new CompoundTag(),null);var loaded=WarshipShadowTickets.load(saved,null);
        require(loaded.occupied(anchor)&&loaded.save(new CompoundTag(),null).equals(saved),"lease persistence roundtrip: " + saved + " -> " + loaded.save(new CompoundTag(),null));
        try { ledger.claim(id,anchor.above(),owned);throw new AssertionError("lease relocation accepted"); } catch(IllegalStateException expected){checks++;}
        String entity=source("SpiritWarshipEntity"), scanner=source("WarshipScanner"), mount=source("WarshipWeaponMountEntity");
        require(entity.contains("tickShadowLifecycle();")&&entity.indexOf("tickShadowLifecycle();")>entity.indexOf("public void tick()"),"lifecycle runs every tick, not setter");
        require(entity.contains("if (!shadowAwake) { lastShipMovement = Vec3.ZERO; return; }"),"sleep bypasses network and fuel reads");
        require(source("WarshipAssembler").contains("entity.parkAfterAssembly()"),"assembly parks, no auto launch");
        require(!scanner.contains("return WarshipScanResult.failure(WarshipScanResult.Status.MISSING_FUEL"),"fuel readiness does not reject assembly");
        require(!scanner.contains("facing != Direction.SOUTH"),"no hardcoded south");
        require(mount.contains("return ship.heading()")&&mount.contains("Mth.wrapDegrees(yaw)"),"default bow, manual 360");
        require(mount.contains("Float.isFinite(yaw)")&&entity.contains("Float.isFinite(pitch)"),"reject NaN aim");
        require(source("client/WarshipWeaponMountRenderer").contains("bones.ifPresent(\"barrel\""),"only barrel tilts");
        require(source("WarshipShadowTickets").contains("core.attachedShipId()")&&!source("WarshipShadowTickets").contains("setBlock("),"wake verifies authority without restoring stale blocks");
        require(source("WarshipCrewRecovery").contains("!ship.canModify(player)")&&source("WarshipCrewRecovery").contains("ship.isBedAt"),"respawn rechecks party and bed");
        require(source("WarshipRemoteMenuSession").contains("player.level() == ship.level()"),"remote menus close across dimensions");
        System.out.println("PASS: "+checks+" warship lifecycle, energy, full-yaw muzzle/pivot, lease NBT and source integration assertions (offline only).");
    }
}
