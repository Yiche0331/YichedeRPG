package com.yichede.yichederrpg.firearm;

import com.google.gson.JsonParser;
import com.yichede.yichederrpg.firearm.client.FirearmThirdPersonRenderer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Pattern;

/** Offline production-math, native AABB/shape rays, bytecode signature and source-contract checks. */
public final class FirearmCombatTest {
    private static int checks;
    public static void main(String[] args) throws Exception {
        checkBudgets();
        checkTrigger();
        checkGeometry();
        checkIntegration();
        System.out.println("PASS: " + checks + " firearm combat checks (offline; no Minecraft client/server launched)");
    }

    private static void checkBudgets() throws Exception {
        // Parse the actual registered weapon cadence, not a second copied balance table.
        String items = source("firearm/registry/FirearmItems.java");
        var pattern = Pattern.compile("registerItem\\(\\s*\"([^\"]+)\",\\s*props -> new FirearmItem\\((.*?)props", Pattern.DOTALL);
        var matcher = pattern.matcher(items);
        int weapons = 0;
        StringBuilder report = new StringBuilder("Weapon,BaseShot,ShotsPerSecondIncludingIdealReload,GrowthBudgetPerShot,Pellets\n");
        while (matcher.find()) {
            String id = matcher.group(1);
            String[] fields = matcher.group(2).split(",");
            int mag = (int) number(fields[0]), cd = (int) number(fields[5]), reload = (int) number(fields[11]);
            int pellets = (int) number(fields[12]);
            require(pellets == (id.equals("spirit_shotgun") ? 7 : 1) && reload >= 24, "registration field schema " + id);
            float base = (float) number(fields[1]);
            double rate = FirearmCombatRules.sustainedShotsPerSecond(mag, cd, reload);
            float budget = FirearmCombatRules.growthPerShot(mag, cd, reload, "yichederrpg:" + id);
            float share = FirearmCombatRules.perPellet(budget, pellets);
            require(rate > 0 && rate <= 20.0 / cd, "reload-inclusive cadence " + id);
            require(Math.abs(share * pellets - budget) < 1e-5, "shot budget conserved " + id);
            require(budget * rate >= 3.59 && budget * rate <= 4.61, "bounded growth throughput " + id);
            for (double stats : new double[]{0, 1, 50, 100, 500, 1500, 5000}) {
                double flat = stats * .1 + stats * .18 + stats; // physical, INT and accessory samples
                double expected = budget * flat;
                double total = 0;
                for (int i = 0; i < pellets; i++) total += share * flat;
                require(Math.abs(total - expected) <= Math.max(1e-5, expected * 1e-6), "no pellet gain duplication");
            }
            report.append(String.format(Locale.ROOT, "%s,%.3f,%.3f,%.3f,%d%n", id, base * pellets, rate, budget, pellets));
            weapons++;
        }
        require(weapons == 9, "all nine actual registrations parsed");
        Files.createDirectories(Path.of("build/reports"));
        Files.writeString(Path.of("build/reports/firearm-combat-budget.csv"), report);
    }

    private static double number(String token) { return Double.parseDouble(token.trim().replaceAll("[FfDd]$", "")); }

    private static void checkTrigger() {
        Object player = new Object(), gun = new Object();
        for (int cooldown : new int[]{2, 3, 4, 9, 14, 18, 28, 34}) {
            FirearmTrigger trigger = new FirearmTrigger();
            int requests = 0;
            long last = -cooldown;
            for (int tick = 0; tick < 200; tick++) {
                if (trigger.request(player, gun, 0, tick, true, true, cooldown, false)) {
                    require(tick - last >= cooldown, "no automatic packet spam");
                    last = tick;
                    requests++;
                }
            }
            require(requests == (199 / cooldown) + 1, "exact automatic request pacing");
        }
        FirearmTrigger semi = new FirearmTrigger();
        require(semi.request(player, gun, 0, 0, true, false, 9, false), "first press");
        require(!semi.request(player, gun, 0, 20, true, false, 9, false), "held semiauto never repeats");
        require(!semi.request(player, gun, 0, 21, false, false, 9, false), "release never shoots");
        require(semi.request(player, gun, 0, 22, true, false, 9, false), "second distinct click");
        require(!semi.request(player, gun, 0, 23, true, false, 9, true), "reload suppresses input");
        require(semi.request(player, new Object(), 1, 24, true, false, 9, false), "new weapon resets trigger");
        semi.reset();
        require(semi.request(player, gun, 0, 0, true, false, 9, false), "disconnect/UI reset");
        require(FirearmCombatRules.canBuffer(6, 9), "three-tick input buffer");
        require(!FirearmCombatRules.canBuffer(5, 9), "too early click discarded");
        require(!FirearmCombatRules.canBuffer(9, 9), "ready shot never queued");
        require(!FirearmCombatRules.canBuffer(10, 9), "stale deadline never queued");
    }

    private static void checkGeometry() {
        AABB target = new AABB(-.3, -.3, .4, .3, .3, 1);
        require(FirearmHitGeometry.intersect(target, new Vec3(0, 0, .5), new Vec3(0, 0, 5)).orElseThrow()
                .equals(new Vec3(0, 0, .5)), "start inside target hits immediately");
        require(FirearmHitGeometry.intersect(target, Vec3.ZERO, new Vec3(0, 0, .2)).isEmpty(), "wall-clipped segment cannot hit beyond wall");
        for (double yaw : new double[]{0, 45, 90, 180, 270}) for (double pitch : new double[]{-89.9, -45, 0, 45, 89.9}) {
            Vec3 look = Vec3.directionFromRotation((float) pitch, (float) yaw).normalize();
            Vec3 right = Vec3.directionFromRotation(0, (float) yaw).cross(new Vec3(0, 1, 0)).normalize();
            Vec3 up = right.cross(look).normalize();
            for (double forward : new double[]{.98, 1.05, 1.22, 1.48, 1.42, 1.76, 1.34, 1.68, 1.56}) {
                for (int hand : new int[]{-1, 1}) for (double distance : new double[]{0, .1, .5, 1, 3, 8}) {
                    Vec3 desired = look.scale(forward).add(right.scale(.34 * hand)).add(up.scale(-.36));
                    Vec3 muzzle = FirearmHitGeometry.retract(Vec3.ZERO, desired, look, look.scale(distance));
                    require(muzzle.dot(look) <= Math.max(0, distance - .08) + 1e-6, "muzzle before near target");
                    require(muzzle.length() <= desired.length() + 1e-6, "retraction never extends barrel");
                    var localLip = new Vector3f(0, 0, (float) -(forward - .35));
                    FirearmThirdPersonRenderer.barrelBasis(right, look).transformPosition(localLip);
                    Vec3 origin = muzzle.add(look.scale(-(forward - .35)));
                    require(new Vec3(localLip.x, localLip.y, localLip.z).add(origin).distanceTo(muzzle) < 1e-6,
                            "third-person native lip matches shared ballistic anchor");
                }
            }
        }
        AABB body = new AABB(-.3, 0, 2, .3, 1.8, 2.6);
        Vec3 blast = new Vec3(0, .9, 0);
        AABB wall = new AABB(-2, -2, .8, 2, 3, 1.2);
        AABB lowWall = new AABB(-2, -2, .8, 2, .9, 1.2);
        require(FirearmHitGeometry.exposure(body, p -> true) == 1, "uncovered full blast");
        require(FirearmHitGeometry.exposure(body, p -> wall.clip(blast, p).isEmpty()) == 0, "wall blocks all blast growth and base damage");
        float partial = FirearmHitGeometry.exposure(body, p -> lowWall.clip(blast, p).isEmpty());
        require(partial > 0 && partial < 1, "partial cover attenuates");
    }

    private static void checkIntegration() throws Exception {
        String input = source("client/KeyInputHandler.java");
        String controls = input.substring(input.indexOf("private static void handleFirearmControls"), input.indexOf("private static void clearWeaponSlotCombatVisual"));
        require(!controls.contains("isMiningBlockWithHeldItem"), "block target no longer swallows gun input");
        require(controls.contains("FIREARM_TRIGGER.request"), "client request pacing integrated");
        require(source("firearm/FirearmMeleeAttackBlocker.java").contains("LeftClickBlock"), "gun mining also blocked on server");
        String shots = source("firearm/FirearmUseHandler.java");
        require(shots.contains("bullet.setGrowthPerPellet(growthPerPellet)"), "shot budget stored on projectile");
        require(shots.contains("ammo.damageBonus() * growthPerPellet"), "ammo shares same budget");
        require(shots.contains("containerMenu != player.inventoryMenu") && shots.contains("!player.isAlive()") && shots.contains("player.isSpectator()"), "server guard");
        String server = source("firearm/FirearmServerState.java");
        for (String guard : new String[]{"player.level() != shot.level", "player.getMainHandItem() != shot.stack", "shot.slot", "RELOADING.containsKey", "BUFFERED_SHOTS.remove(id)", "putIfAbsent"})
            require(server.contains(guard), "pending request lifecycle: " + guard);
        String bullet = source("firearm/entity/FirearmBulletEntity.java");
        require(!bullet.contains("invulnerableTime"), "never erase shared entity immunity");
        require(bullet.contains("target == directTarget"), "no direct plus splash double dip");
        require(bullet.contains("exposure <= 0.0F") && bullet.contains("falloff * exposure"), "cover applied before hurt");
        require(bullet.contains("putFloat(\"GrowthPerPellet\"") && bullet.contains("getFloatOr(\"GrowthPerPellet\""), "projectile growth survives save/load");
        for (String tag : new String[]{"is_projectile", "bypasses_cooldown"}) {
            var json = JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/minecraft/tags/damage_type/" + tag + ".json"))).getAsJsonObject();
            require(!json.get("replace").getAsBoolean(), "do not overwrite vanilla damage tags");
            require(json.getAsJsonArray("values").toString().equals("[\"yichederrpg:firearm\"]"), "only firearm bypasses cooldown");
        }
        var damage = JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/yichederrpg/damage_type/firearm.json"))).getAsJsonObject();
        require(damage.get("message_id").getAsString().equals("arrow"), "uses translated vanilla death messages");
        var node = new ClassNode();
        try (var stream = FirearmCombatTest.class.getClassLoader().getResourceAsStream("net/minecraft/client/renderer/entity/layers/ItemInHandLayer.class")) {
            require(stream != null, "exact native target class available");
            new ClassReader(stream).accept(node, ClassReader.SKIP_CODE);
        }
        String desc = "(Lnet/minecraft/client/renderer/entity/state/ArmedEntityRenderState;Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V";
        require(node.methods.stream().anyMatch(m -> m.name.equals("submitArmWithItem") && m.desc.equals(desc)), "26.4.1 mixin method descriptor matches");
        require(Files.readString(Path.of("src/main/resources/yichederrpg.mixins.json")).contains("ItemInHandLayerFirearmMixin"), "combat render mixin registered");
    }

    private static String source(String file) throws Exception { return Files.readString(Path.of("src/main/java/com/yichede/yichederrpg/" + file)); }
    private static void require(boolean condition, String message) { checks++; if (!condition) throw new AssertionError(message); }
}
