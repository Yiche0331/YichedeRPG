package com.yichede.yichederrpg.dimension;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Guard the expensive call edges. World readiness and NPC identity are verified separately on a server. */
public final class HubMaintenanceTest {
    private static final Set<String> FULL_REFRESH = Set.of("ensureIslandExists", "refreshExistingHubIfNeeded",
            "refreshServiceNPCs", "auditServiceNPCsNow", "auditServiceNPCs", "loadServiceNpcArea",
            "requestServiceChunks", "preload", "getChunk", "getChunkAt");

    public static void main(String[] args) throws IOException {
        var core = methods("hubraid/HubServiceUnsealManager");
        var npc = methods("dimension/NPCRespawnHandler");
        var island = methods("dimension/HubIslandGenerator");
        var raid = methods("hubraid/HubRaidManager");
        var volley = methods("hubraid/TurretVolley");
        var pool = methods("blockentity/SpiritPoolBlockEntity");
        var window = methods("dimension/HubBuildPlan$Window");

        reject(core, FULL_REFRESH, "tick", "ensureCoreBlock");
        reject(island, FULL_REFRESH, "isIslandReady");
        reject(npc, FULL_REFRESH, "onEntityJoinLevel", "ready", "ensurePresent", "auditServiceNPCs", "drainCleanup");
        reject(npc, Set.of("ensurePresent", "getEntitiesOfClass", "addFreshEntity"), "onEntityJoinLevel");

        ordered(core, "tick", "players", "isEmpty", "ensureCoreBlock");
        ordered(core, "ensureCoreBlock", "isIslandReady", "getChunkNow", "getBlockState");
        ordered(npc, "onLevelTick", "players", "isEmpty", "isIslandReady", "auditServiceNPCs");
        ordered(npc, "ready", "getChunkNow", "areEntitiesLoaded");
        ordered(npc, "ensurePresent", "ready", "getEntitiesOfClass", "addFreshEntity");
        reject(raid, Set.of("getBlockState", "getChunk", "getChunkAt", "getChunkFuture", "getBlockEntity"),
                "defenseBlockPositions");
        reject(volley, Set.of("getChunk", "getChunkAt", "getChunkFuture", "join"), "prepare");
        reject(window, Set.of("getChunk", "getChunkAt", "getChunkFuture", "join"), "ready");
        ordered(window, "ready", "getChunkNow", "preload");
        ordered(raid, "syncMirrorDefense", "getChunkNow", "getBlockState");
        ordered(raid, "shouldUpdateRaidPath", "isPositionEntityTicking", "putLong");
        ordered(raid, "tickPsynergyTurrets", "turretTarget", "getBlockEntity", "isAlive",
                "consumeEnergy", "turretShot", "hurt", "renderTurretShot");
        ordered(pool, "serverTick", "isRPGHubMirror", "tickPool");
        ordered(methods("block/SpiritPoolCoreBlock"), "getTicker", "isRPGHubMirror");
        reject(methods("dimension/HubRaidMirrorPortalHandler"), Set.of("sendParticles"), "onLevelTick");
        System.out.println("PASS: hub construction, defense, pool, portal and NPC check boundaries; no server launched");
    }

    private static List<MethodNode> methods(String type) throws IOException {
        String name = "com/yichede/yichederrpg/" + type + ".class";
        try (var in = Objects.requireNonNull(HubMaintenanceTest.class.getClassLoader().getResourceAsStream(name), name)) {
            var node = new ClassNode();
            new ClassReader(in).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return node.methods;
        }
    }

    private static void reject(List<MethodNode> list, Set<String> denied, String... methods) {
        for (String name : methods) {
            for (var source : list) {
                if (!name.equals(source.name)) continue;
                for (var insn : source.instructions) {
                    if (insn instanceof MethodInsnNode call && denied.contains(call.name))
                        throw new AssertionError(name + " must not call " + call.owner + "." + call.name);
                }
            }
        }
    }

    private static void ordered(List<MethodNode> list, String method, String... expected) {
        for (var source : list) {
            if (!source.name.equals(method)) continue;
            int i = 0;
            for (var insn : source.instructions) {
                if (insn instanceof MethodInsnNode call && expected[i].equals(call.name) && ++i == expected.length)
                    return;
            }
        }
        throw new AssertionError(method + " missing ordered checks " + List.of(expected));
    }
}
