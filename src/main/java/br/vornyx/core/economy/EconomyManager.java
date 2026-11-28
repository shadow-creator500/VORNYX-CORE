package br.vornyx.core.economy;

import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

public final class EconomyManager {
    private final JavaPlugin plugin;
    private final File file;
    private final YamlConfiguration data;

    public EconomyManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "balances.yml");
        if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs();
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    public double getBalance(UUID uuid) {
        return uuid == null ? 0.0 : data.getDouble(uuid.toString(), 0.0);
    }

    public double getBalance(OfflinePlayer player) {
        return player == null ? 0.0 : getBalance(player.getUniqueId());
    }

    public boolean setBalance(UUID uuid, double amount) {
        if (uuid == null || !Double.isFinite(amount) || amount < 0) return false;

        String key = uuid.toString();
        boolean existed = data.contains(key);
        Object previous = data.get(key);
        data.set(key, amount);

        if (save()) return true;
        data.set(key, existed ? previous : null);
        return false;
    }

    public boolean deposit(UUID uuid, double amount) {
        if (!validAmount(amount)) return false;
        double updated = getBalance(uuid) + amount;
        if (!Double.isFinite(updated)) return false;
        return setBalance(uuid, updated);
    }

    public boolean withdraw(UUID uuid, double amount) {
        if (!validAmount(amount)) return false;
        double current = getBalance(uuid);
        if (current < amount) return false;
        return setBalance(uuid, current - amount);
    }

    public boolean transfer(UUID sender, UUID recipient, double amount) {
        if (sender == null || recipient == null || sender.equals(recipient) || !validAmount(amount)) {
            return false;
        }

        double senderBalance = getBalance(sender);
        double recipientBalance = getBalance(recipient);
        if (senderBalance < amount || !Double.isFinite(recipientBalance + amount)) return false;

        String senderKey = sender.toString();
        String recipientKey = recipient.toString();
        boolean senderExisted = data.contains(senderKey);
        boolean recipientExisted = data.contains(recipientKey);
        Object oldSender = data.get(senderKey);
        Object oldRecipient = data.get(recipientKey);

        data.set(senderKey, senderBalance - amount);
        data.set(recipientKey, recipientBalance + amount);
        if (save()) return true;

        data.set(senderKey, senderExisted ? oldSender : null);
        data.set(recipientKey, recipientExisted ? oldRecipient : null);
        return false;
    }

    private boolean validAmount(double amount) {
        return Double.isFinite(amount) && amount > 0;
    }

    private boolean save() {
        try {
            data.save(file);
            return true;
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save balances.yml: " + exception.getMessage());
            return false;
        }
    }
}
