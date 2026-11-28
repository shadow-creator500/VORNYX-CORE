package br.vornyx.core.warps;

import br.vornyx.core.storage.AtomicYamlStorage;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

public final class WarpManager {
    private final JavaPlugin plugin;
    private final File file;
    private final YamlConfiguration data;

    public WarpManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "locations.yml");
        if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    public boolean setSpawn(Location location) {
        if (!validLocation(location)) return false;
        boolean existed = data.contains("spawn");
        Object previous = data.get("spawn");
        data.set("spawn", location.clone());
        if (save()) return true;
        data.set("spawn", existed ? previous : null);
        return false;
    }

    public Location getSpawn() {
        Location location = data.getLocation("spawn");
        return location == null ? null : location.clone();
    }

    public boolean setWarp(String name, Location location) {
        if (!validName(name) || !validLocation(location)) return false;
        String path = warpPath(name);
        boolean existed = data.contains(path);
        Object previous = data.get(path);
        data.set(path, location.clone());
        if (save()) return true;
        data.set(path, existed ? previous : null);
        removeEmptyWarpsSection();
        return false;
    }

    public Location getWarp(String name) {
        if (!validName(name)) return null;
        Location location = data.getLocation(warpPath(name));
        return location == null ? null : location.clone();
    }

    public boolean removeWarp(String name) {
        if (!validName(name)) return false;
        String path = warpPath(name);
        if (!data.contains(path)) return false;

        Object previous = data.get(path);
        data.set(path, null);
        removeEmptyWarpsSection();
        if (save()) return true;

        data.set(path, previous);
        return false;
    }

    public int spawnProtectionRadius() {
        return Math.max(0, plugin.getConfig().getInt("spawn.protection-radius", 32));
    }

    public boolean isSpawnProtected(Location location) {
        Location spawn = getSpawn();
        int radius = spawnProtectionRadius();
        if (spawn == null || location == null || spawn.getWorld() == null
                || location.getWorld() == null || !spawn.getWorld().equals(location.getWorld())) {
            return false;
        }
        double dx = location.getX() - spawn.getX();
        double dz = location.getZ() - spawn.getZ();
        return dx * dx + dz * dz <= (double) radius * radius;
    }

    public boolean intersectsArea(Location first, Location second) {
        if (first == null || second == null || first.getWorld() == null
                || !first.getWorld().equals(second.getWorld())) return true;

        int minX = Math.min(first.getBlockX(), second.getBlockX());
        int maxX = Math.max(first.getBlockX(), second.getBlockX());
        int minZ = Math.min(first.getBlockZ(), second.getBlockZ());
        int maxZ = Math.max(first.getBlockZ(), second.getBlockZ());

        Location spawn = getSpawn();
        int radius = Math.max(0, plugin.getConfig().getInt("spawn.protection-radius", 32));
        if (spawn != null && spawn.getWorld() != null && spawn.getWorld().equals(first.getWorld())) {
            double closestX = Math.max(minX, Math.min(spawn.getX(), maxX));
            double closestZ = Math.max(minZ, Math.min(spawn.getZ(), maxZ));
            double dx = spawn.getX() - closestX;
            double dz = spawn.getZ() - closestZ;
            if (dx * dx + dz * dz <= (double) radius * radius) return true;
        }

        for (String name : listWarps()) {
            if (insideArea(getWarp(name), first.getWorld(), minX, maxX, minZ, maxZ)) return true;
        }
        return false;
    }

    private boolean insideArea(Location location, org.bukkit.World world,
                               int minX, int maxX, int minZ, int maxZ) {
        if (location == null || location.getWorld() == null || !location.getWorld().equals(world)) {
            return false;
        }
        int x = location.getBlockX();
        int z = location.getBlockZ();
        return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    }

    public boolean intersectsChunk(Chunk chunk) {
        if (chunk == null) return false;

        Location spawn = getSpawn();
        int radius = Math.max(0, plugin.getConfig().getInt("spawn.protection-radius", 32));
        if (spawn != null && spawn.getWorld() != null && spawn.getWorld().equals(chunk.getWorld())) {
            int minX = chunk.getX() << 4;
            int maxX = minX + 15;
            int minZ = chunk.getZ() << 4;
            int maxZ = minZ + 15;
            double closestX = Math.max(minX, Math.min(spawn.getX(), maxX));
            double closestZ = Math.max(minZ, Math.min(spawn.getZ(), maxZ));
            double dx = spawn.getX() - closestX;
            double dz = spawn.getZ() - closestZ;
            if (dx * dx + dz * dz <= (double) radius * radius) return true;
        }

        for (String name : listWarps()) {
            if (sameChunk(getWarp(name), chunk)) return true;
        }
        return false;
    }

    private boolean sameChunk(Location location, Chunk chunk) {
        return location != null && location.getWorld() != null
                && location.getWorld().equals(chunk.getWorld())
                && location.getBlockX() >> 4 == chunk.getX()
                && location.getBlockZ() >> 4 == chunk.getZ();
    }

    public Set<String> listWarps() {
        ConfigurationSection section = data.getConfigurationSection("warps");
        if (section == null) return Collections.emptySet();
        return Collections.unmodifiableSet(new TreeSet<>(section.getKeys(false)));
    }

    private void removeEmptyWarpsSection() {
        ConfigurationSection section = data.getConfigurationSection("warps");
        if (section != null && section.getKeys(false).isEmpty()) data.set("warps", null);
    }

    private boolean validName(String name) {
        if (name == null || !name.matches("[a-zA-Z0-9_-]{1,24}")) return false;
        return !Set.of("list", "set", "remove").contains(name.toLowerCase(java.util.Locale.ROOT));
    }

    private boolean validLocation(Location location) {
        return location != null && location.getWorld() != null
                && Double.isFinite(location.getX())
                && Double.isFinite(location.getY())
                && Double.isFinite(location.getZ())
                && Float.isFinite(location.getYaw())
                && Float.isFinite(location.getPitch());
    }

    private String warpPath(String name) {
        return "warps." + name.toLowerCase(java.util.Locale.ROOT);
    }

    private boolean save() {
        return AtomicYamlStorage.save(plugin, data, file, "locations.yml");
    }
}
