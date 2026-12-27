package com.yichede.yichederrpg.compute;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Locale;

/** Select the optional accelerator once, outside the refit transaction. */
final class AdaptiveHullConnectivity implements HullConnectivity {
    private static final System.Logger LOG = System.getLogger("yichederrpg.hull");
    private static final int NATIVE_MIN = 8192;
    private volatile HullConnectivity accelerator;

    AdaptiveHullConnectivity(HullConnectivity accelerator) {
        this.accelerator = accelerator;
    }

    static HullConnectivity load() {
        if (Boolean.getBoolean("yichederrpg.hull.javaOnly")
                || !System.getProperty("os.name", "").startsWith("Windows")
                || !java.util.Set.of("amd64", "x86_64").contains(System.getProperty("os.arch", "").toLowerCase(Locale.ROOT)))
            return GridHullConnectivity.INSTANCE;
        try (var in = AdaptiveHullConnectivity.class.getResourceAsStream("win64/yiche_hull.dll")) {
            if (in == null) return GridHullConnectivity.INSTANCE;
            // Only load the package resource, never a DLL found on PATH or in the game directory.
            var dir = Files.createTempDirectory("yiche-hull-");
            var file = dir.resolve("yiche_hull.dll");
            try {
                Files.copy(in, file);
                var rust = new RustHullConnectivity(file);
                try {
                    int[] sample = {0,0,0, 2,0,0, 1,0,0, 2,0,1};
                    if (!rust.allReachSeeds(sample, 1)) throw new IllegalStateException("connected self-test");
                    sample[6] = 5;
                    if (rust.allReachSeeds(sample, 1)) throw new IllegalStateException("disconnected self-test");
                    // Windows holds the DLL open: release the FFM scope before removing its private copy.
                    Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                        rust.close();
                        removeCopy(file);
                    }, "yiche-hull-unload"));
                } catch (RuntimeException | LinkageError failure) {
                    rust.close();
                    throw failure;
                }
                LOG.log(System.Logger.Level.INFO, "Rust hull accelerator ready for large batches");
                return new AdaptiveHullConnectivity(rust);
            } catch (IOException | RuntimeException | LinkageError failure) {
                removeCopy(file);
                throw failure;
            }
        } catch (IOException | RuntimeException | LinkageError failure) {
            LOG.log(System.Logger.Level.WARNING, "Native hull unavailable; using Java", failure);
            return GridHullConnectivity.INSTANCE;
        }
    }

    private static void removeCopy(java.nio.file.Path file) {
        try {
            Files.deleteIfExists(file);
            Files.deleteIfExists(file.getParent());
        } catch (IOException | SecurityException ignored) {
            LOG.log(System.Logger.Level.WARNING, "Unable to remove temporary hull library");
        }
    }

    @Override public boolean allReachSeeds(int[] xyz, int seeds) {
        HullConnectivity nativeBackend = accelerator;
        if (nativeBackend != null && xyz.length >= NATIVE_MIN * 3 && xyz.length <= 32_768 * 3
                && xyz.length % 3 == 0 && seeds > 0 && seeds < xyz.length / 3) {
            try {
                return nativeBackend.allReachSeeds(xyz, seeds);
            } catch (RuntimeException | LinkageError failure) {
                accelerator = null;
                LOG.log(System.Logger.Level.WARNING, "Disabled Rust after call failure; retrying in Java: " + failure);
            }
        }
        return GridHullConnectivity.INSTANCE.allReachSeeds(xyz, seeds);
    }
}
