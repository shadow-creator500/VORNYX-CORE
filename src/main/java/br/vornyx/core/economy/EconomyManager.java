package br.vornyx.core.economy;

import br.vornyx.core.storage.AtomicYamlStorage;

import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import br.vornyx.core.property.PropertyManager;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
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

    public boolean hasAccount(UUID uuid) {
        return uuid != null && data.contains(uuid.toString());
    }

    public long dailyCooldownRemaining(UUID uuid, long cooldownSeconds, long nowEpochSeconds) {
        if (uuid == null || cooldownSeconds <= 0) return 0L;
        long lastClaim = data.getLong("dailyClaims." + uuid, 0L);
        if (lastClaim <= 0L) return 0L;

        long nextClaim = lastClaim > Long.MAX_VALUE - cooldownSeconds
                ? Long.MAX_VALUE : lastClaim + cooldownSeconds;
        return nextClaim <= nowEpochSeconds ? 0L : nextClaim - nowEpochSeconds;
    }

    public boolean claimDaily(UUID uuid, double reward, long cooldownSeconds, long nowEpochSeconds) {
        if (uuid == null || !validAmount(reward) || cooldownSeconds <= 0
                || dailyCooldownRemaining(uuid, cooldownSeconds, nowEpochSeconds) > 0L) {
            return false;
        }

        BigDecimal updated = money(getBalance(uuid)).add(money(reward));
        if (updated.compareTo(BigDecimal.valueOf(Double.MAX_VALUE)) > 0) return false;

        String balanceKey = uuid.toString();
        String claimKey = "dailyClaims." + uuid;
        boolean balanceExisted = data.contains(balanceKey);
        boolean claimExisted = data.contains(claimKey);
        Object previousBalance = data.get(balanceKey);
        Object previousClaim = data.get(claimKey);

        data.set(balanceKey, updated.doubleValue());
        data.set(claimKey, nowEpochSeconds);
        if (save()) return true;

        data.set(balanceKey, balanceExisted ? previousBalance : null);
        data.set(claimKey, claimExisted ? previousClaim : null);
        return false;
    }

    public String beginPropertyPurchase(UUID buyer, String propertyId, double amount) {
        if (buyer == null || !validPropertyId(propertyId) || !validAmount(amount)) {
            return null;
        }

        BigDecimal price = money(amount);
        BigDecimal balance = money(getBalance(buyer));
        if (balance.compareTo(price) < 0) return null;

        String transactionId = UUID.randomUUID().toString();
        String balanceKey = buyer.toString();
        String transactionPath = "pendingPurchases." + transactionId;
        boolean balanceExisted = data.contains(balanceKey);
        Object previousBalance = data.get(balanceKey);

        data.set(balanceKey, balance.subtract(price).doubleValue());
        ConfigurationSection transaction = data.createSection(transactionPath);
        transaction.set("player", buyer.toString());
        transaction.set("property", propertyId);
        transaction.set("amount", price.doubleValue());

        if (save()) return transactionId;

        data.set(balanceKey, balanceExisted ? previousBalance : null);
        data.set(transactionPath, null);
        ConfigurationSection pending = data.getConfigurationSection("pendingPurchases");
        if (pending != null && pending.getKeys(false).isEmpty()) data.set("pendingPurchases", null);
        return null;
    }

    public boolean completePropertyPurchase(String transactionId) {
        if (!validTransactionId(transactionId)) return false;
        String path = "pendingPurchases." + transactionId;
        if (!data.contains(path)) return false;

        ConfigurationSection transaction = data.getConfigurationSection(path);
        if (transaction == null) return false;
        java.util.Map<String, Object> previous = transaction.getValues(true);
        data.set(path, null);
        if (save()) return true;
        data.createSection(path, previous);
        return false;
    }

    public boolean rollbackPropertyPurchase(String transactionId) {
        if (!validTransactionId(transactionId)) return false;
        String path = "pendingPurchases." + transactionId;
        ConfigurationSection transaction = data.getConfigurationSection(path);
        if (transaction == null) return false;

        UUID buyer;
        try {
            buyer = UUID.fromString(transaction.getString("player", ""));
        } catch (IllegalArgumentException exception) {
            plugin.getLogger().severe("Invalid player UUID in pending purchase " + transactionId);
            return false;
        }

        double amount = transaction.getDouble("amount", Double.NaN);
        if (!validAmount(amount)) {
            plugin.getLogger().severe("Invalid amount in pending purchase " + transactionId);
            return false;
        }

        String balanceKey = buyer.toString();
        boolean balanceExisted = data.contains(balanceKey);
        Object previousBalance = data.get(balanceKey);
        Object previousTransaction = transaction.getValues(true);
        BigDecimal updated = money(getBalance(buyer)).add(money(amount));
        if (updated.compareTo(BigDecimal.valueOf(Double.MAX_VALUE)) > 0) {
            plugin.getLogger().severe("Refund overflow for pending purchase " + transactionId);
            return false;
        }

        data.set(balanceKey, updated.doubleValue());
        data.set(path, null);
        if (save()) return true;

        data.set(balanceKey, balanceExisted ? previousBalance : null);
        data.createSection(path, (java.util.Map<String, Object>) previousTransaction);
        return false;
    }

    public void recoverPropertyPurchases(PropertyManager properties) {
        ConfigurationSection pending = data.getConfigurationSection("pendingPurchases");
        if (pending == null) return;

        for (String transactionId : new java.util.ArrayList<>(pending.getKeys(false))) {
            if (!validTransactionId(transactionId)) {
                plugin.getLogger().severe("Ignoring malformed pending purchase ID: " + transactionId);
                continue;
            }
            ConfigurationSection transaction = data.getConfigurationSection("pendingPurchases." + transactionId);
            if (transaction == null) continue;

            UUID buyer;
            try {
                buyer = UUID.fromString(transaction.getString("player", ""));
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().severe("Cannot recover purchase " + transactionId + ": invalid player UUID.");
                continue;
            }

            String propertyId = transaction.getString("property");
            if (!validPropertyId(propertyId)) {
                plugin.getLogger().severe("Cannot recover purchase " + transactionId + ": invalid property ID.");
                continue;
            }

            boolean purchaseSaved = properties.isPurchaseTransactionComplete(
                    propertyId, buyer, transactionId);
            boolean recovered = purchaseSaved
                    ? completePropertyPurchase(transactionId)
                    : rollbackPropertyPurchase(transactionId);
            if (!recovered) {
                plugin.getLogger().severe("Could not recover pending property purchase " + transactionId
                        + ". The transaction record was preserved for a later retry.");
            } else if (purchaseSaved) {
                plugin.getLogger().info("Recovered completed property purchase " + propertyId + ".");
            } else {
                plugin.getLogger().warning("Refunded an incomplete property purchase " + propertyId + ".");
            }
        }
    }

    private boolean validTransactionId(String transactionId) {
        if (transactionId == null) return false;
        try {
            UUID.fromString(transactionId);
            return true;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private boolean validPropertyId(String propertyId) {
        return propertyId != null && propertyId.matches("[a-zA-Z0-9_-]{1,32}");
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
        return AtomicYamlStorage.save(plugin, data, file, "balances.yml");
    }
}
