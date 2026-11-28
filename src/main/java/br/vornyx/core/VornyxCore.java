package br.vornyx.core;

import br.vornyx.core.economy.EconomyManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class VornyxCore extends JavaPlugin {
    private static final String PREFIX = ChatColor.DARK_RED + "[VORNYX] " + ChatColor.GRAY;
    private EconomyManager economy;

    @Override
    public void onEnable() {
        economy = new EconomyManager(this);
        getLogger().info("VORNYX-CORE enabled.");
    }

    @Override
    public void onDisable() {
        getLogger().info("VORNYX-CORE disabled.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("vornyx")) return false;

        if (args.length == 0) {
            sender.sendMessage(PREFIX + ChatColor.RED + "VORNYX-CORE " + ChatColor.WHITE + "v" + getPluginMeta().getVersion());
            sender.sendMessage(ChatColor.GRAY + "/vornyx balance - ver saldo");
            sender.sendMessage(ChatColor.GRAY + "/vornyx pay <jogador> <valor> - transferir");
            sender.sendMessage(ChatColor.GRAY + "/vornyx eco <give|take|set> <jogador> <valor> - admin");
            return true;
        }

        if (args[0].equalsIgnoreCase("balance") || args[0].equalsIgnoreCase("saldo")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(PREFIX + "Esse comando precisa ser usado por um jogador.");
                return true;
            }
            sender.sendMessage(PREFIX + "Saldo: " + ChatColor.GREEN + format(economy.getBalance(player)));
            return true;
        }

        if (args[0].equalsIgnoreCase("pay")) {
            if (!(sender instanceof Player payer)) {
                sender.sendMessage(PREFIX + "Esse comando precisa ser usado por um jogador.");
                return true;
            }
            if (args.length != 3) {
                sender.sendMessage(PREFIX + "Uso: /vornyx pay <jogador> <valor>");
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[1]);
            double amount = parseAmount(args[2]);
            if (target == null) {
                sender.sendMessage(PREFIX + "Jogador precisa estar online.");
                return true;
            }
            if (target.equals(payer)) {
                sender.sendMessage(PREFIX + "Você não pode transferir para si mesmo.");
                return true;
            }
            if (!validAmount(amount)) {
                sender.sendMessage(PREFIX + "Valor inválido.");
                return true;
            }
            if (!economy.withdraw(payer.getUniqueId(), amount)) {
                sender.sendMessage(PREFIX + "Saldo insuficiente.");
                return true;
            }
            economy.deposit(target.getUniqueId(), amount);
            payer.sendMessage(PREFIX + "Você enviou " + ChatColor.GREEN + format(amount) + ChatColor.GRAY + " para " + target.getName() + ".");
            target.sendMessage(PREFIX + ChatColor.GREEN + format(amount) + ChatColor.GRAY + " recebido de " + payer.getName() + ".");
            return true;
        }

        if (args[0].equalsIgnoreCase("eco")) {
            if (!sender.hasPermission("vornyx.admin")) {
                sender.sendMessage(PREFIX + ChatColor.RED + "Você não tem permissão.");
                return true;
            }
            if (args.length != 4) {
                sender.sendMessage(PREFIX + "Uso: /vornyx eco <give|take|set> <jogador> <valor>");
                return true;
            }
            OfflinePlayer target = Bukkit.getOfflinePlayer(args[2]);
            double amount = parseAmount(args[3]);
            if (!validAmount(amount)) {
                sender.sendMessage(PREFIX + "Valor inválido.");
                return true;
            }
            switch (args[1].toLowerCase()) {
                case "give" -> economy.deposit(target.getUniqueId(), amount);
                case "take" -> {
                    if (!economy.withdraw(target.getUniqueId(), amount)) {
                        sender.sendMessage(PREFIX + "O saldo do jogador é insuficiente.");
                        return true;
                    }
                }
                case "set" -> economy.setBalance(target.getUniqueId(), amount);
                default -> {
                    sender.sendMessage(PREFIX + "Use give, take ou set.");
                    return true;
                }
            }
            sender.sendMessage(PREFIX + "Saldo de " + target.getName() + " atualizado: " + ChatColor.GREEN + format(economy.getBalance(target)));
            return true;
        }

        sender.sendMessage(PREFIX + "Comando desconhecido. Use /vornyx.");
        return true;
    }

    private double parseAmount(String input) {
        try {
            return Double.parseDouble(input);
        } catch (NumberFormatException ignored) {
            return Double.NaN;
        }
    }

    private boolean validAmount(double amount) {
        return Double.isFinite(amount) && amount > 0;
    }

    private String format(double amount) {
        return String.format(java.util.Locale.US, "%.2f", amount);
    }
}
