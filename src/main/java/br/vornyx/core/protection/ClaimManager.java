package br.vornyx.core.protection;

import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

public final class ClaimManager {
    private final JavaPlugin plugin;
    private final File file;
    private final YamlConfiguration data;

    public ClaimManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "claims.yml");
        if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    private String key(Chunk chunk) {
        return key(chunk.getWorld().getUID(), chunk.getX(), chunk.getZ());
    }

    private String key(UUID worldId, int x, int z) {
        return worldId + ":" + x + ":" + z;
    }

    public UUID owner(Chunk chunk) {
        if (chunk == null) return null;
        String raw = data.getString(key(chunk));
        if (raw == null) return null;
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public boolean isClaimed(Chunk chunk) {
        return chunk != null && data.contains(key(chunk));
    }

    public int count(UUID playerId) {
        int total = 0;
        for (String claimKey : data.getKeys(false)) {
            if (playerId.toString().equals(data.getString(claimKey))) total++;
        }
        return total;
    }

    public boolean intersects(Location first, Location second) {
        if (first == null || second == null || first.getWorld() == null
                || !first.getWorld().equals(second.getWorld())) return true;

        int minChunkX = Math.floorDiv(Math.min(first.getBlockX(), second.getBlockX()), 16);
        int maxChunkX = Math.floorDiv(Math.max(first.getBlockX(), second.getBlockX()), 16);
        int minChunkZ = Math.floorDiv(Math.min(first.getBlockZ(), second.getBlockZ()), 16);
        int maxChunkZ = Math.floorDiv(Math.max(first.getBlockZ(), second.getBlockZ()), 16);
        String worldId = first.getWorld().getUID().toString();

        // Iterate existing claims, not every chunk in a potentially enormous selection.
        for (String claimKey : data.getKeys(false)) {
            String[] parts = claimKey.split(":", 3);
            if (parts.length != 3 || !worldId.equals(parts[0])) continue;
            try {
                int x = Integer.parseInt(parts[1]);
                int z = Integer.parseInt(parts[2]);
                if (x >= minChunkX && x <= maxChunkX && z >= minChunkZ && z <= maxChunkZ) {
                    return true;
                }
            } catch (NumberFormatException ignored) {
                plugin.getLogger().warning("Ignoring invalid claim coordinate: " + claimKey);
            }
        }
        return false;
    }

    public boolean claim(Chunk chunk, UUID playerId, int limit) {
        if (chunk == null || playerId == null || limit < 1
                || isClaimed(chunk) || count(playerId) >= limit) return false;
        data.set(key(chunk), playerId.toString());
        if (save()) return true;
        data.set(key(chunk), null);
        return false;
    }

    public boolean unclaim(Chunk chunk, UUID playerId) {
        if (chunk == null || playerId == null || !playerId.equals(owner(chunk))) return false;
        String claimKey = key(chunk);
        data.set(claimKey, null);
        if (save()) return true;
        data.set(claimKey, playerId.toString());
        return false;
    }

    public boolean unclaim(Chunk chunk) {
        if (chunk == null || !isClaimed(chunk)) return false;
        String claimKey = key(chunk);
        Object previous = data.get(claimKey);
        data.set(claimKey, null);
        if (save()) return true;
        data.set(claimKey, previous);
        return false;
    }

    private boolean save() {
        try {
            data.save(file);
            return true;
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save claims.yml: " + exception.getMessage());
            return false;
        }
    }
}
