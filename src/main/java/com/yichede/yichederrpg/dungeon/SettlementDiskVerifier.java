package com.yichede.yichederrpg.dungeon;

import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;

/** Read-only durability check. Vanilla SavedData can log an IOException yet complete its save future normally. */
public final class SettlementDiskVerifier {
    private static final long MAX_COMPRESSED_BYTES = 64L * 1024 * 1024;
    private static final long MAX_NBT_BYTES = 128L * 1024 * 1024;
    private SettlementDiskVerifier() {}
    public static void requireClosedScope(Path worldRoot, Identifier dataId, UUID scope) throws IOException {
        Path root = worldRoot.toAbsolutePath().normalize().toRealPath();
        Path expected = dataId.withSuffix(".dat").resolveAgainst(root.resolve("data"));
        Path actual = expected.toRealPath();
        if (!actual.startsWith(root) || !actual.equals(expected.toAbsolutePath().normalize()))
            throw new IOException("Redirected settlement data path");
        if (!Files.isRegularFile(actual) || Files.size(actual) > MAX_COMPRESSED_BYTES)
            throw new IOException("Settlement file is absent or exceeds bounded verification size");
        var rootTag = NbtIo.readCompressed(actual, NbtAccounter.create(MAX_NBT_BYTES));
        var data = rootTag.getCompoundOrEmpty("data");
        if (!data.contains("lootStorage") || !data.contains("receiptScopes")
                || !RewardReceiptScopes.load(data.getCompoundOrEmpty("receiptScopes")).knownClosed(scope))
            throw new IOException("Settlement scope has not reached disk");
    }
}
