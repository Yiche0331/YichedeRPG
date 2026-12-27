package com.yichede.yichederrpg.platform;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.yichede.yichederrpg.YiCheDeRPG;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.SavedDataStorage;

import java.util.Objects;
import java.util.function.Supplier;
import java.util.stream.Stream;

public final class RpgSavedDataBridge {
    private RpgSavedDataBridge() {
    }

    public static SavedDataStorage overworldStorage(MinecraftServer server) {
        Objects.requireNonNull(server, "server");
        return server.overworld().getDataStorage();
    }

    public static SavedDataStorage overworldStorage(ServerLevel level) {
        Objects.requireNonNull(level, "level");
        return overworldStorage(level.getServer());
    }

    public static <T extends SavedData> T overworld(MinecraftServer server, SavedDataType<T> type) {
        Objects.requireNonNull(type, "type");
        return overworldStorage(server).computeIfAbsent(type);
    }

    public static <T extends SavedData> T overworld(ServerLevel level, SavedDataType<T> type) {
        return overworld(level.getServer(), type);
    }

    /** Data whose coordinates are local to this dimension must not share the overworld store. */
    public static <T extends SavedData> T dimension(ServerLevel level, SavedDataType<T> type) {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(type, "type");
        return level.getDataStorage().computeIfAbsent(type);
    }

    public static <T extends SavedData> SavedDataType<T> type(
            String legacyName,
            Supplier<T> constructor,
            Loader<T> loader,
            Saver<T> saver
    ) {
        Objects.requireNonNull(legacyName, "legacyName");
        Objects.requireNonNull(constructor, "constructor");
        Objects.requireNonNull(loader, "loader");
        Objects.requireNonNull(saver, "saver");
        return new SavedDataType<>(
                savedDataId(legacyName),
                constructor,
                legacyNbtCodec(loader, saver)
        );
    }

    private static Identifier savedDataId(String legacyName) {
        String prefix = YiCheDeRPG.MOD_ID + "_";
        String path = legacyName.startsWith(prefix) ? legacyName.substring(prefix.length()) : legacyName;
        return Identifier.fromNamespaceAndPath(YiCheDeRPG.MOD_ID, path);
    }

    private static HolderLookup.Provider registryProvider(DynamicOps<?> ops) {
        // SavedDataStorage supplies the active world's registry context on every operation.
        if (ops instanceof RegistryOps<?> registries && registries.getterProvider instanceof HolderLookup.Provider provider) {
            return provider;
        }
        return HolderLookup.Provider.create(Stream.empty());
    }

    private static <T extends SavedData> Codec<T> legacyNbtCodec(
            Loader<T> loader,
            Saver<T> saver
    ) {
        return new Codec<>() {
            @Override
            public <V> DataResult<Pair<T, V>> decode(DynamicOps<V> ops, V input) {
                Tag converted = ops.convertTo(NbtOps.INSTANCE, input);
                if (converted instanceof CompoundTag tag) {
                    return DataResult.success(Pair.of(loader.load(tag, registryProvider(ops)), input));
                }
                return DataResult.error(() -> "Expected saved data compound tag, got " + converted.getType().getName());
            }

            @Override
            public <V> DataResult<V> encode(T input, DynamicOps<V> ops, V prefix) {
                CompoundTag tag = saver.save(input, new CompoundTag(), registryProvider(ops));
                return DataResult.success(NbtOps.INSTANCE.convertTo(ops, tag));
            }
        };
    }

    @FunctionalInterface
    public interface Loader<T extends SavedData> {
        T load(CompoundTag tag, HolderLookup.Provider provider);
    }

    @FunctionalInterface
    public interface Saver<T extends SavedData> {
        CompoundTag save(T data, CompoundTag tag, HolderLookup.Provider provider);
    }
}
