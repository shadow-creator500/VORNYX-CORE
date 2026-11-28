package br.vornyx.core.storage;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class AtomicYamlStorage {
    private AtomicYamlStorage() {
    }

    public static boolean save(JavaPlugin plugin, YamlConfiguration data, File destination, String label) {
        if (plugin == null || data == null || destination == null) return false;

        Path target = destination.toPath();
        Path temporary = target.resolveSibling(target.getFileName().toString() + ".tmp");

        try {
            File parent = destination.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs() && !parent.isDirectory()) {
                throw new IOException("Could not create data directory " + parent);
            }

            data.save(temporary.toFile());
            try {
                Files.move(temporary, target,
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException exception) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            plugin.getLogger().severe("Could not save " + label + ": " + exception.getMessage());
            return false;
        }
    }
}
