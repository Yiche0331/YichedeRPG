package com.yichede.yichederrpg.dungeon;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;

/** Only used before levels open or after they close. Never deletes terrain during gameplay. */
public final class DungeonTerrainStorage {
    private DungeonTerrainStorage() {}

    public static void clean(Path world, String namespace, String dimension) throws IOException {
        if (!namespace.matches("[a-z0-9_]+") || !dimension.matches("[a-z0-9_]+"))
            throw new IOException("Invalid temporary dimension name");
        Path root = world.toAbsolutePath().normalize().toRealPath();
        Path target = root.resolve("dimensions").resolve(namespace).resolve(dimension);
        // Reject redirects at every ancestor, including Windows junctions.
        Path ancestor = root;
        for (Path part : root.relativize(target)) {
            ancestor = ancestor.resolve(part);
            if (!Files.exists(ancestor, LinkOption.NOFOLLOW_LINKS)) return;
            validate(ancestor);
            if (!Files.isDirectory(ancestor, LinkOption.NOFOLLOW_LINKS))
                throw new IOException("Not a dimension directory: " + ancestor);
        }
        // Validate the entire tree before deleting anything. walkFileTree does not follow links.
        Files.walkFileTree(target, new SimpleFileVisitor<>() {
            @Override public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                validate(dir); return FileVisitResult.CONTINUE;
            }
            @Override public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                validate(file); return FileVisitResult.CONTINUE;
            }
        });
        Files.walkFileTree(target, new SimpleFileVisitor<>() {
            @Override public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                validate(dir); return FileVisitResult.CONTINUE;
            }
            @Override public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                validate(file); Files.delete(file); return FileVisitResult.CONTINUE;
            }
            @Override public FileVisitResult postVisitDirectory(Path dir, IOException failure) throws IOException {
                if (failure != null) throw failure;
                validate(dir); Files.delete(dir); return FileVisitResult.CONTINUE;
            }
        });
        if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Dimension cleanup incomplete: " + target);
    }

    private static void validate(Path path) throws IOException {
        if (Files.isSymbolicLink(path) || !path.toRealPath().equals(path.toAbsolutePath().normalize()))
            throw new IOException("Refusing redirected dungeon path: " + path);
    }
}
