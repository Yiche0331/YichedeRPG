package com.yichede.yichederrpg.dungeon;

import com.google.gson.JsonParser;
import com.yichede.yichederrpg.warship.MaintenanceRegressionTest;
import net.neoforged.fml.loading.mixin.FMLMixinService;
import net.neoforged.fml.loading.mixin.MixinFacade;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.service.IClassBytecodeProvider;
import org.spongepowered.asm.service.MixinService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

/** Apply the production common dragon hooks to copies of the actual NeoForge classes.
 * This process never defines the rewritten classes or opens a client, server or level. */
public final class DragonHookTest implements IClassBytecodeProvider {
    private static final String BASE = "net.minecraft.world.entity.boss.enderdragon.";
    private static final String ROOT = "com/yichede/yichederrpg/";
    private static final String BATTLE = ROOT + "dungeon/DragonBattle";

    private static byte[] read(String resource) throws IOException {
        try (var input = DragonHookTest.class.getClassLoader().getResourceAsStream(resource)) {
            if (input == null) throw new IOException(resource);
            return input.readAllBytes();
        }
    }

    @Override public ClassNode getClassNode(String name) throws ClassNotFoundException {
        return getClassNode(name, true, 0);
    }
    @Override public ClassNode getClassNode(String name, boolean transform) throws ClassNotFoundException {
        return getClassNode(name, transform, 0);
    }
    @Override public ClassNode getClassNode(String name, boolean transform, int flags) throws ClassNotFoundException {
        try {
            var result = new ClassNode();
            new ClassReader(read(name.replace('.', '/') + ".class")).accept(result, flags);
            return result;
        } catch (IOException e) {
            throw new ClassNotFoundException(name, e);
        }
    }

    public static void main(String[] args) throws Exception {
        MaintenanceRegressionTest.bootstrapRegistries();
        try (var facade = new MixinFacade()) {
            var service = (FMLMixinService)MixinService.getService();
            service.setBytecodeProvider(new DragonHookTest());
            var config = JsonParser.parseString(new String(read("yichederrpg.mixins.json"), StandardCharsets.UTF_8)).getAsJsonObject();
            var common = config.getAsJsonArray("mixins");
            var required = Set.of("DungeonDragonMixin", "DungeonCrystalMixin", "DragonPhaseAccess", "MinecraftServerAccessor");
            common.asList().removeIf(e -> !required.contains(e.getAsString()));
            if (common.size() != required.size()) throw new AssertionError("missing production dragon mixin");
            config.remove("client");
            String key = "dragon-hooks-test.mixins.json";
            service.addMixinConfigContent(key, config.toString().getBytes(StandardCharsets.UTF_8));
            Mixins.addConfiguration(key);
            var advance = MixinFacade.class.getDeclaredMethod("gotoPhase", MixinEnvironment.Phase.class);
            advance.setAccessible(true);
            advance.invoke(facade, MixinEnvironment.Phase.INIT);
            advance.invoke(facade, MixinEnvironment.Phase.DEFAULT);
            check(service,"phases.EnderDragonPhaseManager",Set.of());
            check(service,"EnderDragon",Set.of("pause","handleCrystals","deathEvent","animationEnded"));
            check(service,"EndCrystal",Set.of("rejectHit","destroyed"));
            checkIdleTimer(service);
            System.out.println("PASS: FML transformed the three dragon targets and server idle accessor in memory; no game or world launched.");
        }
    }

    private static void checkIdleTimer(FMLMixinService service) throws Exception {
        String name = "net.minecraft.server.MinecraftServer";
        var node = new DragonHookTest().getClassNode(name);
        if (!service.getMixinTransformer().transformClass(MixinEnvironment.getCurrentEnvironment(),name,node)
                || !node.interfaces.contains(ROOT + "mixin/MinecraftServerAccessor"))
            throw new AssertionError("missing server accessor");
        for (var method : node.methods) {
            if (!method.name.equals("yichederrpg$setEmptyTicks") || !method.desc.equals("(I)V")) continue;
            for (var insn : method.instructions)
                if (insn instanceof FieldInsnNode f && f.getOpcode()==org.objectweb.asm.Opcodes.PUTFIELD
                        && f.name.equals("emptyTicks") && f.owner.equals(node.name) && f.desc.equals("I")) return;
        }
        throw new AssertionError("server idle countdown setter");
    }

    private static void check(FMLMixinService service, String suffix, Set<String> expected) throws Exception {
        String name = BASE + suffix;
        var node = new DragonHookTest().getClassNode(name);
        if (!service.getMixinTransformer().transformClass(MixinEnvironment.getCurrentEnvironment(),name,node))
            throw new AssertionError("no changes to " + name);
        if (expected.isEmpty()) {
            if (!node.interfaces.contains(ROOT + "mixin/DragonPhaseAccess")
                    || node.methods.stream().noneMatch(m -> m.name.equals("yichederrpg$phases") && m.instructions.size() > 0))
                throw new AssertionError("missing per-dragon phase array access");
            return;
        }
        var calls = new HashSet<String>();
        for (var method : node.methods) for (var instruction : method.instructions) {
            if (!(instruction instanceof MethodInsnNode call)) continue;
            if (BATTLE.equals(call.owner)) calls.add(call.name);
            if (call.name.equals("globalLevelEvent") && method.name.equals("tickDeath"))
                throw new AssertionError("unscoped death sound");
        }
        if (!calls.equals(expected)) throw new AssertionError(name + " hooks: " + calls);
    }
}
