package br.vornyx.core.protection;

import org.bukkit.Chunk;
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
        file = new File(plugin.getDataFolder(), "claims.yml");
        if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
        data = YamlConfiguration.loadConfiguration(file);
    }

    private String key(Chunk chunk) {
        return chunk.getWorld().getUID() + ":" + chunk.getX() + ":" + chunk.getZ();
    }

    public UUID owner(Chunk chunk) {
        String raw = data.getString(key(chunk));
        if (raw == null) return null;
        try { return UUID.fromString(raw); } catch (IllegalArgumentException ex) { return null; }
    }

    public boolean isClaimed(Chunk chunk) {
        return data.contains(key(chunk));
    }

    public int count(UUID uuid) {
        int total = 0;
        for (String k : data.getKeys(false)) if (uuid.toString().equals(data.getString(k))) total++;
        return total;
    }

    public boolean claim(Chunk chunk, UUID uuid, int limit) {
        if (isClaimed(chunk) || count(uuid) >= limit) return false;
        data.set(key(chunk), uuid.toString());
        save();
        return true;
    }

    public boolean unclaim(Chunk chunk, UUID uuid) {
        if (!uuid.equals(owner(chunk))) return false;
        data.set(key(chunk), null);
        save();
        return true;
    }

    private void save() {
        try { data.save(file); }
        catch (IOException e) { plugin.getLogger().severe("Could not save claims.yml: " + e.getMessage()); }
    }
}
