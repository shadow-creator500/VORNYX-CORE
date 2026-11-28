package br.vornyx.core.homes;

import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class HomeManager {
    private final JavaPlugin plugin;
    private final File file;
    private final YamlConfiguration data;

    public HomeManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "homes.yml");
        if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    public List<String> list(UUID uuid) {
        if (uuid == null) return new ArrayList<>();
        ConfigurationSection section = data.getConfigurationSection(uuid.toString());
        return section == null ? new ArrayList<>() : new ArrayList<>(section.getKeys(false));
    }

    public boolean set(UUID uuid, String name, Location location, int limit) {
        if (uuid == null || name == null || !name.matches("[a-zA-Z0-9_-]{1,16}")
                || location == null || location.getWorld() == null || limit < 1) {
            return false;
        }

        String path = uuid + "." + name;
        ConfigurationSection section = data.getConfigurationSection(uuid.toString());
        int currentCount = section == null ? 0 : section.getKeys(false).size();
        boolean existed = data.contains(path);
        if (!existed && currentCount >= limit) return false;

        Object previous = data.get(path);
        data.set(path, location.clone());
        if (save()) return true;

        data.set(path, existed ? previous : null);
        ConfigurationSection rollbackSection = data.getConfigurationSection(uuid.toString());
        if (rollbackSection != null && rollbackSection.getKeys(false).isEmpty()) {
            data.set(uuid.toString(), null);
        }
        return false;
    }

    public Location get(UUID uuid, String name) {
        if (uuid == null || name == null) return null;
        Location location = data.getLocation(uuid + "." + name);
        return location == null ? null : location.clone();
    }

    public boolean delete(UUID uuid, String name) {
        if (uuid == null || name == null) return false;
        String path = uuid + "." + name;
        if (!data.contains(path)) return false;

        Object previous = data.get(path);
        data.set(path, null);
        ConfigurationSection section = data.getConfigurationSection(uuid.toString());
        if (section != null && section.getKeys(false).isEmpty()) {
            data.set(uuid.toString(), null);
        }

        if (save()) return true;
        data.set(path, previous);
        return false;
    }

    private boolean save() {
        try {
            data.save(file);
            return true;
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save homes.yml: " + exception.getMessage());
            return false;
        }
    }
}
