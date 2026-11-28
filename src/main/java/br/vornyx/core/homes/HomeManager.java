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
        file = new File(plugin.getDataFolder(), "homes.yml");
        if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
        data = YamlConfiguration.loadConfiguration(file);
    }

    public List<String> list(UUID uuid) {
        ConfigurationSection section = data.getConfigurationSection(uuid.toString());
        return section == null ? new ArrayList<>() : new ArrayList<>(section.getKeys(false));
    }

    public boolean set(UUID uuid, String name, Location location, int limit) {
        if (!name.matches("[a-zA-Z0-9_-]{1,16}")) return false;
        ConfigurationSection section = data.getConfigurationSection(uuid.toString());
        if (section == null) section = data.createSection(uuid.toString());
        if (!section.contains(name) && section.getKeys(false).size() >= limit) return false;
        section.set(name, location);
        save();
        return true;
    }

    public Location get(UUID uuid, String name) {
        return data.getLocation(uuid.toString() + "." + name);
    }

    public boolean delete(UUID uuid, String name) {
        if (!data.contains(uuid.toString() + "." + name)) return false;
        data.set(uuid.toString() + "." + name, null);
        if (data.getConfigurationSection(uuid.toString()) != null &&
                data.getConfigurationSection(uuid.toString()).getKeys(false).isEmpty()) {
            data.set(uuid.toString(), null);
        }
        save();
        return true;
    }

    private void save() {
        try {
            data.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save homes.yml: " + e.getMessage());
        }
    }
}
