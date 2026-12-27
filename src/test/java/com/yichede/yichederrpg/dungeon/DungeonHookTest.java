package com.yichede.yichederrpg.dungeon;

import com.google.gson.JsonParser;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Objects;

/** Verify the pinned bytecode contract without starting a game or claiming that mixins were applied. */
final class DungeonHookTest {
    private static final String SERVER = "net/minecraft/server/MinecraftServer";
    private static final String LEVEL = "net/minecraft/server/level/ServerLevel";
    private static final String STEM = "net/minecraft/world/level/dimension/LevelStem";
    private static final String ROOT = "com/yichede/yichederrpg/";
    private DungeonHookTest() {}

    static void verify() throws IOException {
        String mixin = "DungeonLevelSeedMixin";
        try (InputStream stream = resource("yichederrpg.mixins.json")) {
            var config = JsonParser.parseString(new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            if (config.getAsJsonArray("mixins").asList().stream().noneMatch(e -> mixin.equals(e.getAsString())))
                throw new AssertionError("common seed hook missing");
        }
        MethodNode handler = method(ROOT + "mixin/" + mixin, "yichederrpg$dungeonSeed");
        AnnotationNode modify = handler.visibleAnnotations.stream().filter(a -> a.desc.endsWith("/ModifyArgs;"))
                .findFirst().orElseThrow();
        var point = (AnnotationNode) ((List<?>) value(modify,"at")).getFirst();
        String descriptor = (String) value(point,"target");
        if (!List.of("createLevels").equals(value(modify,"method")) || !"INVOKE".equals(value(point,"value")))
            throw new AssertionError("seed hook method selector");
        int hits = 0;
        for (var instruction : method(SERVER,"createLevels").instructions) {
            if (instruction instanceof MethodInsnNode call && descriptor.equals("L"+call.owner+";"+call.name+call.desc)) {
                Type[] parameters = Type.getArgumentTypes(call.desc);
                if (!parameters[4].getInternalName().equals("net/minecraft/resources/ResourceKey")
                        || !parameters[5].getInternalName().equals(STEM)) throw new AssertionError("wrong seed argument");
                hits++;
            }
        }
        if (hits != 2 || !Integer.valueOf(hits).equals(value(modify, "require")))
            throw new AssertionError("seed constructor sites: " + hits);
        for (String target : List.of("net/minecraft/server/dedicated/DedicatedServer", "net/minecraft/client/server/IntegratedServer"))
            order(method(target,"initServer"), "handleServerAboutToStart", "loadLevel");
        order(method(SERVER,"loadLevel"), "createLevels", "prepareLevels");
        order(method(LEVEL,"<init>"), "seedOverride", "generator");
        order(method("net/minecraft/server/level/ChunkMap","<init>"),"getSeed","createForGenerator","createState");
        System.out.println("PASS: dedicated/integrated seed ordering and both pinned constructor descriptors (bytecode only)");
    }

    private static Object value(AnnotationNode a, String key) {
        for (int i = 0; i < a.values.size(); i += 2)
            if (key.equals(a.values.get(i))) return a.values.get(i+1);
        throw new AssertionError("missing " + key + " from " + a.desc);
    }

    private static InputStream resource(String path) {
        return Objects.requireNonNull(DungeonHookTest.class.getClassLoader().getResourceAsStream(path), path);
    }

    private static MethodNode method(String path, String name) throws IOException {
        try (var stream = resource(path + ".class")) {
            ClassNode node = new ClassNode();
            new ClassReader(stream).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return node.methods.stream().filter(m -> name.equals(m.name)).findFirst().orElseThrow();
        }
    }

    private static void order(MethodNode method, String... names) {
        int i = 0;
        for (var instruction : method.instructions) {
            if (instruction instanceof MethodInsnNode call && names[i].equals(call.name) && ++i == names.length) return;
        }
        throw new AssertionError(method.name + " missing ordered call to " + names[i]);
    }
}
