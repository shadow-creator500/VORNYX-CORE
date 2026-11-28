package br.vornyx.core.property;

import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

public final class PropertyManager {
    private final JavaPlugin plugin;
    private final YamlConfiguration data;
    private final File file;
    private final Map<UUID, Location[]> selections = new HashMap<>();

    public PropertyManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "properties.yml");
        if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    public void setPos(UUID playerId, int position, Location location) {
        if (position < 0 || position > 1 || location == null || location.getWorld() == null) return;
        Location[] points = selections.computeIfAbsent(playerId, ignored -> new Location[2]);
        points[position] = location.clone();
    }

    public Location[] selection(UUID playerId) {
        Location[] points = selections.get(playerId);
        return points == null ? null : points.clone();
    }

    public boolean create(String id, String type, double price, Location first, Location second) {
        if (!validId(id) || (!"popular".equals(type) && !"mansion".equals(type))
                || !Double.isFinite(price) || price <= 0 || first == null || second == null
                || first.getWorld() == null || !first.getWorld().equals(second.getWorld())
                || data.contains(path(id))) {
            return false;
        }

        int minX = Math.min(first.getBlockX(), second.getBlockX());
        int maxX = Math.max(first.getBlockX(), second.getBlockX());
        int minY = Math.min(first.getBlockY(), second.getBlockY());
        int maxY = Math.max(first.getBlockY(), second.getBlockY());
        int minZ = Math.min(first.getBlockZ(), second.getBlockZ());
        int maxZ = Math.max(first.getBlockZ(), second.getBlockZ());

        for (String otherId : ids()) {
            ConfigurationSection other = data.getConfigurationSection(path(otherId));
            if (other == null) continue;
            String otherWorld = other.getString("world");
            if (first.getWorld().getName().equals(otherWorld)
                    && minX <= other.getInt("maxX") && maxX >= other.getInt("minX")
                    && minY <= other.getInt("maxY") && maxY >= other.getInt("minY")
                    && minZ <= other.getInt("maxZ") && maxZ >= other.getInt("minZ")) {
                return false;
            }
        }

        ConfigurationSection section = data.createSection(path(id));
        section.set("type", type);
        section.set("price", price);
        section.set("world", first.getWorld().getName());
        section.set("minX", minX);
        section.set("maxX", maxX);
        section.set("minY", minY);
        section.set("maxY", maxY);
        section.set("minZ", minZ);
        section.set("maxZ", maxZ);

        if (save()) return true;
        data.set(path(id), null);
        return false;
    }

    public Set<String> ids() {
        ConfigurationSection section = data.getConfigurationSection("properties");
        if (section == null) return Collections.emptySet();
        return new TreeSet<>(section.getKeys(false));
    }

    public String type(String id) {
        return data.getString(path(id) + ".type", "");
    }

    public double price(String id) {
        return data.getDouble(path(id) + ".price");
    }

    public UUID owner(String id) {
        String raw = data.getString(path(id) + ".owner");
        if (raw == null) return null;
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public boolean buy(String id, UUID buyer) {
        if (buyer == null || !data.contains(path(id)) || owner(id) != null) return false;
        data.set(path(id) + ".owner", buyer.toString());
        if (save()) return true;
        data.set(path(id) + ".owner", null);
        return false;
    }

    public boolean setOwner(String id, UUID newOwner) {
        if (!data.contains(path(id))) return false;
        String oldOwner = data.getString(path(id) + ".owner");
        data.set(path(id) + ".owner", newOwner == null ? null : newOwner.toString());
        if (save()) return true;
        data.set(path(id) + ".owner", oldOwner);
        return false;
    }

    public boolean remove(String id) {
        if (!data.contains(path(id))) return false;
        ConfigurationSection old = data.getConfigurationSection(path(id));
        if (old == null) return false;
        Map<String, Object> snapshot = old.getValues(true);
        data.set(path(id), null);
        if (save()) return true;
        data.createSection(path(id), snapshot);
        return false;
    }

    public boolean inside(String id, Location location) {
        ConfigurationSection section = data.getConfigurationSection(path(id));
        if (section == null || location == null || location.getWorld() == null
                || !location.getWorld().getName().equals(section.getString("world"))) {
            return false;
        }
        int x = location.getBlockX();
        int y = location.getBlockY();
        int z = location.getBlockZ();
        return x >= section.getInt("minX") && x <= section.getInt("maxX")
                && y >= section.getInt("minY") && y <= section.getInt("maxY")
                && z >= section.getInt("minZ") && z <= section.getInt("maxZ");
    }

    public String propertyAt(Location location) {
        for (String id : ids()) {
            if (inside(id, location)) return id;
        }
        return null;
    }

    public boolean intersectsChunk(Chunk chunk) {
        if (chunk == null) return false;
        int minX = chunk.getX() << 4;
        int maxX = minX + 15;
        int minZ = chunk.getZ() << 4;
        int maxZ = minZ + 15;
        String worldName = chunk.getWorld().getName();

        for (String id : ids()) {
            ConfigurationSection section = data.getConfigurationSection(path(id));
            if (section == null || !worldName.equals(section.getString("world"))) continue;
            if (minX <= section.getInt("maxX") && maxX >= section.getInt("minX")
                    && minZ <= section.getInt("maxZ") && maxZ >= section.getInt("minZ")) {
                return true;
            }
        }
        return false;
    }

    public boolean allowed(UUID playerId, Location location) {
        String id = propertyAt(location);
        if (id == null) return true;
        UUID propertyOwner = owner(id);
        return propertyOwner != null && propertyOwner.equals(playerId);
    }

    private boolean validId(String id) {
        return id != null && id.matches("[a-zA-Z0-9_-]{1,32}");
    }

    private String path(String id) {
        return "properties." + id;
    }

    private boolean save() {
        try {
            data.save(file);
            return true;
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save properties.yml: " + exception.getMessage());
            return false;
        }
    }
}
