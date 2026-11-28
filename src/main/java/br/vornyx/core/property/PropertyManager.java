package br.vornyx.core.property;

import br.vornyx.core.storage.AtomicYamlStorage;

import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

public final class PropertyManager {
    private final JavaPlugin plugin;
    private final YamlConfiguration data;
    private final File file;
    private final Map<UUID, Location[]> selections = new HashMap<>();
    private Set<String> cachedPropertyIds;
    private Set<String> cachedCondominiumIds;

    public PropertyManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "properties.yml");
        if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    public void setPos(UUID playerId, int position, Location location) {
        if (playerId == null || position < 0 || position > 1
                || location == null || location.getWorld() == null) return;
        Location[] points = selections.computeIfAbsent(playerId, ignored -> new Location[2]);
        points[position] = location.clone();
    }

    public Location[] selection(UUID playerId) {
        Location[] points = selections.get(playerId);
        if (points == null) return null;
        return new Location[] {
                points[0] == null ? null : points[0].clone(),
                points[1] == null ? null : points[1].clone()
        };
    }

    public boolean createCondominium(String id, String type, Location first, Location second) {
        if (!validId(id) || !validType(type) || first == null || second == null
                || first.getWorld() == null || !first.getWorld().equals(second.getWorld())
                || data.contains(condoPath(id))) return false;

        int minX = Math.min(first.getBlockX(), second.getBlockX());
        int maxX = Math.max(first.getBlockX(), second.getBlockX());
        int minZ = Math.min(first.getBlockZ(), second.getBlockZ());
        int maxZ = Math.max(first.getBlockZ(), second.getBlockZ());
        String world = first.getWorld().getName();

        for (String otherId : condominiumIds()) {
            ConfigurationSection other = data.getConfigurationSection(condoPath(otherId));
            if (other != null && world.equals(other.getString("world"))
                    && overlapsXZ(minX, maxX, minZ, maxZ,
                    other.getInt("minX"), other.getInt("maxX"),
                    other.getInt("minZ"), other.getInt("maxZ"))) return false;
        }

        List<String> legacyProperties = new ArrayList<>();
        for (String propertyId : ids()) {
            ConfigurationSection property = data.getConfigurationSection(path(propertyId));
            if (property == null || !world.equals(property.getString("world"))) continue;
            boolean overlaps = overlapsXZ(minX, maxX, minZ, maxZ,
                    property.getInt("minX"), property.getInt("maxX"),
                    property.getInt("minZ"), property.getInt("maxZ"));
            if (!overlaps) continue;

            boolean contained = property.getInt("minX") >= minX && property.getInt("maxX") <= maxX
                    && property.getInt("minZ") >= minZ && property.getInt("maxZ") <= maxZ;
            boolean legacy = property.getString("condominium") == null;
            if (!contained || !legacy || !type.equals(property.getString("type"))) return false;
            legacyProperties.add(propertyId);
        }

        for (int i = 0; i < legacyProperties.size(); i++) {
            ConfigurationSection firstProperty = data.getConfigurationSection(path(legacyProperties.get(i)));
            if (firstProperty == null) return false;
            for (int j = i + 1; j < legacyProperties.size(); j++) {
                ConfigurationSection secondProperty = data.getConfigurationSection(path(legacyProperties.get(j)));
                if (secondProperty == null) return false;
                boolean overlaps = firstProperty.getInt("minX") <= secondProperty.getInt("maxX")
                        && firstProperty.getInt("maxX") >= secondProperty.getInt("minX")
                        && firstProperty.getInt("minY") <= secondProperty.getInt("maxY")
                        && firstProperty.getInt("maxY") >= secondProperty.getInt("minY")
                        && firstProperty.getInt("minZ") <= secondProperty.getInt("maxZ")
                        && firstProperty.getInt("maxZ") >= secondProperty.getInt("minZ");
                if (overlaps) return false;
            }
        }

        ConfigurationSection section = data.createSection(condoPath(id));
        section.set("type", type);
        section.set("world", world);
        section.set("minX", minX);
        section.set("maxX", maxX);
        section.set("minZ", minZ);
        section.set("maxZ", maxZ);
        for (String propertyId : legacyProperties) {
            data.set(path(propertyId) + ".condominium", id);
        }

        if (save()) {
            cachedCondominiumIds = null;
            return true;
        }
        data.set(condoPath(id), null);
        for (String propertyId : legacyProperties) {
            data.set(path(propertyId) + ".condominium", null);
        }
        return false;
    }

    public Set<String> condominiumIds() {
        if (cachedCondominiumIds == null) {
            ConfigurationSection section = data.getConfigurationSection("condominiums");
            cachedCondominiumIds = section == null
                    ? new TreeSet<>() : new TreeSet<>(section.getKeys(false));
        }
        return Collections.unmodifiableSet(cachedCondominiumIds);
    }

    public String condominiumType(String id) {
        return validId(id) ? data.getString(condoPath(id) + ".type", "") : "";
    }

    public boolean removeCondominium(String id) {
        if (!validId(id) || !data.contains(condoPath(id))) return false;
        for (String propertyId : ids()) {
            if (id.equals(data.getString(path(propertyId) + ".condominium"))) return false;
        }

        ConfigurationSection section = data.getConfigurationSection(condoPath(id));
        if (section == null) return false;
        Map<String, Object> snapshot = section.getValues(true);
        data.set(condoPath(id), null);
        if (save()) {
            cachedCondominiumIds = null;
            return true;
        }
        data.createSection(condoPath(id), snapshot);
        return false;
    }

    public boolean create(String id, String type, double price, Location first, Location second) {
        if (!validId(id) || !validType(type) || !Double.isFinite(price) || price <= 0
                || first == null || second == null || first.getWorld() == null
                || !first.getWorld().equals(second.getWorld()) || data.contains(path(id))) {
            return false;
        }

        int minX = Math.min(first.getBlockX(), second.getBlockX());
        int maxX = Math.max(first.getBlockX(), second.getBlockX());
        int minY = Math.min(first.getBlockY(), second.getBlockY());
        int maxY = Math.max(first.getBlockY(), second.getBlockY());
        int minZ = Math.min(first.getBlockZ(), second.getBlockZ());
        int maxZ = Math.max(first.getBlockZ(), second.getBlockZ());
        String world = first.getWorld().getName();

        String containingCondominium = null;
        for (String condoId : condominiumIds()) {
            ConfigurationSection condo = data.getConfigurationSection(condoPath(condoId));
            if (condo == null || !type.equals(condo.getString("type"))
                    || !world.equals(condo.getString("world"))) continue;

            boolean contained = minX >= condo.getInt("minX") && maxX <= condo.getInt("maxX")
                    && minZ >= condo.getInt("minZ") && maxZ <= condo.getInt("maxZ");
            if (contained) {
                if (containingCondominium != null) return false;
                containingCondominium = condoId;
            }
        }
        if (containingCondominium == null) return false;

        for (String otherId : ids()) {
            ConfigurationSection other = data.getConfigurationSection(path(otherId));
            if (other == null) continue;
            if (world.equals(other.getString("world"))
                    && minX <= other.getInt("maxX") && maxX >= other.getInt("minX")
                    && minY <= other.getInt("maxY") && maxY >= other.getInt("minY")
                    && minZ <= other.getInt("maxZ") && maxZ >= other.getInt("minZ")) {
                return false;
            }
        }

        ConfigurationSection section = data.createSection(path(id));
        section.set("type", type);
        section.set("price", price);
        section.set("world", world);
        section.set("condominium", containingCondominium);
        section.set("minX", minX);
        section.set("maxX", maxX);
        section.set("minY", minY);
        section.set("maxY", maxY);
        section.set("minZ", minZ);
        section.set("maxZ", maxZ);

        if (save()) {
            cachedPropertyIds = null;
            return true;
        }
        data.set(path(id), null);
        return false;
    }

    public Set<String> ids() {
        if (cachedPropertyIds == null) {
            ConfigurationSection section = data.getConfigurationSection("properties");
            cachedPropertyIds = section == null
                    ? new TreeSet<>() : new TreeSet<>(section.getKeys(false));
        }
        return Collections.unmodifiableSet(cachedPropertyIds);
    }

    public String type(String id) {
        return validId(id) ? data.getString(path(id) + ".type", "") : "";
    }

    public String condominium(String id) {
        return validId(id) ? data.getString(path(id) + ".condominium", "sem-condominio") : "sem-condominio";
    }

    public double price(String id) {
        return validId(id) ? data.getDouble(path(id) + ".price") : 0.0;
    }

    public boolean hasOwnerRecord(String id) {
        return validId(id) && data.contains(path(id) + ".owner");
    }

    public UUID owner(String id) {
        if (!validId(id)) return null;
        String raw = data.getString(path(id) + ".owner");
        if (raw == null) return null;
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public boolean buy(String id, UUID buyer, String transactionId) {
        if (!validId(id) || buyer == null || transactionId == null
                || !data.contains(path(id)) || hasOwnerRecord(id)) return false;
        try {
            UUID.fromString(transactionId);
        } catch (IllegalArgumentException exception) {
            return false;
        }
        data.set(path(id) + ".owner", buyer.toString());
        data.set(path(id) + ".purchaseTransaction", transactionId);
        if (save()) return true;
        data.set(path(id) + ".owner", null);
        data.set(path(id) + ".purchaseTransaction", null);
        return false;
    }

    public boolean isPurchaseTransactionComplete(String id, UUID buyer, String transactionId) {
        if (!validId(id) || buyer == null || transactionId == null) return false;
        try {
            UUID.fromString(transactionId);
        } catch (IllegalArgumentException exception) {
            return false;
        }
        return buyer.equals(owner(id))
                && transactionId.equals(data.getString(path(id) + ".purchaseTransaction"));
    }

    public boolean setOwner(String id, UUID newOwner) {
        if (!validId(id) || !data.contains(path(id))) return false;
        String oldOwner = data.getString(path(id) + ".owner");
        String oldTransaction = data.getString(path(id) + ".purchaseTransaction");
        data.set(path(id) + ".owner", newOwner == null ? null : newOwner.toString());
        data.set(path(id) + ".purchaseTransaction", null);
        if (save()) return true;
        data.set(path(id) + ".owner", oldOwner);
        data.set(path(id) + ".purchaseTransaction", oldTransaction);
        return false;
    }

    public boolean remove(String id) {
        if (!validId(id) || !data.contains(path(id))) return false;
        ConfigurationSection old = data.getConfigurationSection(path(id));
        if (old == null) return false;
        Map<String, Object> snapshot = old.getValues(true);
        data.set(path(id), null);
        if (save()) {
            cachedPropertyIds = null;
            return true;
        }
        data.createSection(path(id), snapshot);
        return false;
    }

    public boolean inside(String id, Location location) {
        if (!validId(id)) return false;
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

    public String condominiumAt(Location location) {
        if (location == null || location.getWorld() == null) return null;
        int x = location.getBlockX();
        int z = location.getBlockZ();
        String world = location.getWorld().getName();
        for (String id : condominiumIds()) {
            ConfigurationSection section = data.getConfigurationSection(condoPath(id));
            if (section == null || !world.equals(section.getString("world"))) continue;
            if (x >= section.getInt("minX") && x <= section.getInt("maxX")
                    && z >= section.getInt("minZ") && z <= section.getInt("maxZ")) return id;
        }
        return null;
    }

    public boolean intersectsArea(Location first, Location second) {
        if (first == null || second == null || first.getWorld() == null
                || !first.getWorld().equals(second.getWorld())) return true;

        int minX = Math.min(first.getBlockX(), second.getBlockX());
        int maxX = Math.max(first.getBlockX(), second.getBlockX());
        int minZ = Math.min(first.getBlockZ(), second.getBlockZ());
        int maxZ = Math.max(first.getBlockZ(), second.getBlockZ());
        String world = first.getWorld().getName();

        for (String id : condominiumIds()) {
            ConfigurationSection section = data.getConfigurationSection(condoPath(id));
            if (section != null && world.equals(section.getString("world"))
                    && overlapsXZ(minX, maxX, minZ, maxZ,
                    section.getInt("minX"), section.getInt("maxX"),
                    section.getInt("minZ"), section.getInt("maxZ"))) return true;
        }

        for (String id : ids()) {
            ConfigurationSection section = data.getConfigurationSection(path(id));
            if (section != null && world.equals(section.getString("world"))
                    && overlapsXZ(minX, maxX, minZ, maxZ,
                    section.getInt("minX"), section.getInt("maxX"),
                    section.getInt("minZ"), section.getInt("maxZ"))) return true;
        }
        return false;
    }

    public boolean intersectsChunk(Chunk chunk) {
        if (chunk == null) return false;
        int minX = chunk.getX() << 4;
        int maxX = minX + 15;
        int minZ = chunk.getZ() << 4;
        int maxZ = minZ + 15;
        String worldName = chunk.getWorld().getName();

        for (String id : condominiumIds()) {
            ConfigurationSection section = data.getConfigurationSection(condoPath(id));
            if (section != null && worldName.equals(section.getString("world"))
                    && overlapsXZ(minX, maxX, minZ, maxZ,
                    section.getInt("minX"), section.getInt("maxX"),
                    section.getInt("minZ"), section.getInt("maxZ"))) return true;
        }

        for (String id : ids()) {
            ConfigurationSection section = data.getConfigurationSection(path(id));
            if (section != null && worldName.equals(section.getString("world"))
                    && overlapsXZ(minX, maxX, minZ, maxZ,
                    section.getInt("minX"), section.getInt("maxX"),
                    section.getInt("minZ"), section.getInt("maxZ"))) return true;
        }
        return false;
    }

    public boolean allowed(UUID playerId, Location location) {
        if (playerId == null || location == null || location.getWorld() == null) return false;
        String propertyId = propertyAt(location);
        if (propertyId != null) {
            UUID propertyOwner = owner(propertyId);
            return propertyOwner != null && propertyOwner.equals(playerId);
        }
        return condominiumAt(location) == null;
    }

    private boolean overlapsXZ(int minX, int maxX, int minZ, int maxZ,
                               int otherMinX, int otherMaxX, int otherMinZ, int otherMaxZ) {
        return minX <= otherMaxX && maxX >= otherMinX
                && minZ <= otherMaxZ && maxZ >= otherMinZ;
    }

    private boolean validId(String id) {
        return id != null && id.matches("[a-zA-Z0-9_-]{1,32}");
    }

    private boolean validType(String type) {
        return "popular".equals(type) || "mansion".equals(type);
    }

    private String path(String id) {
        return "properties." + id;
    }

    private String condoPath(String id) {
        return "condominiums." + id;
    }

    private boolean save() {
        return AtomicYamlStorage.save(plugin, data, file, "properties.yml");
    }
}
