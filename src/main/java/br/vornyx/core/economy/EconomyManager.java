package br.vornyx.core.economy;

import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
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
        if (uuid == null) return 0.0;
        double stored = data.getDouble(uuid.toString(), 0.0);
        if (!Double.isFinite(stored) || stored < 0) return 0.0;
        return BigDecimal.valueOf(stored).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public double getBalance(OfflinePlayer player) {
        return player == null ? 0.0 : getBalance(player.getUniqueId());
    }

    public boolean setBalance(UUID uuid, double amount) {
        if (uuid == null || !validNonNegativeAmount(amount)) return false;

        String key = uuid.toString();
        boolean existed = data.contains(key);
        Object previous = data.get(key);
        data.set(key, money(amount).doubleValue());

        if (save()) return true;
        data.set(key, existed ? previous : null);
        return false;
    }

    public boolean deposit(UUID uuid, double amount) {
        if (uuid == null || !validAmount(amount)) return false;
        BigDecimal updated = money(getBalance(uuid)).add(money(amount));
        if (updated.compareTo(BigDecimal.valueOf(Double.MAX_VALUE)) > 0) return false;
        return setBalance(uuid, updated.doubleValue());
    }

    public boolean withdraw(UUID uuid, double amount) {
        if (uuid == null || !validAmount(amount)) return false;
        BigDecimal current = money(getBalance(uuid));
        BigDecimal requested = money(amount);
        if (current.compareTo(requested) < 0) return false;
        return setBalance(uuid, current.subtract(requested).doubleValue());
    }

    public boolean transfer(UUID sender, UUID recipient, double amount) {
        if (sender == null || recipient == null || sender.equals(recipient) || !validAmount(amount)) {
            return false;
        }

        BigDecimal senderBalance = money(getBalance(sender));
        BigDecimal recipientBalance = money(getBalance(recipient));
        BigDecimal transferAmount = money(amount);
        if (senderBalance.compareTo(transferAmount) < 0) return false;

        BigDecimal newRecipientBalance = recipientBalance.add(transferAmount);
        if (newRecipientBalance.compareTo(BigDecimal.valueOf(Double.MAX_VALUE)) > 0) return false;

        String senderKey = sender.toString();
        String recipientKey = recipient.toString();
        boolean senderExisted = data.contains(senderKey);
        boolean recipientExisted = data.contains(recipientKey);
        Object oldSender = data.get(senderKey);
        Object oldRecipient = data.get(recipientKey);

        data.set(senderKey, senderBalance.subtract(transferAmount).doubleValue());
        data.set(recipientKey, newRecipientBalance.doubleValue());
        if (save()) return true;

        data.set(senderKey, senderExisted ? oldSender : null);
        data.set(recipientKey, recipientExisted ? oldRecipient : null);
        return false;
    }

    private BigDecimal money(double amount) {
        return BigDecimal.valueOf(amount).setScale(2, RoundingMode.UNNECESSARY);
    }

    private boolean validAmount(double amount) {
        return amount > 0 && validNonNegativeAmount(amount);
    }

    private boolean validNonNegativeAmount(double amount) {
        if (!Double.isFinite(amount) || amount < 0) return false;
        try {
            money(amount);
            return true;
        } catch (ArithmeticException exception) {
            return false;
        }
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
