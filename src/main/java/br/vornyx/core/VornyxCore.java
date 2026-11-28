package br.vornyx.core;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public final class VornyxCore extends JavaPlugin {
    private static final String PREFIX = ChatColor.DARK_RED + "[VORNYX] " + ChatColor.GRAY;

    @Override
    public void onEnable() {
        getLogger().info("VORNYX-CORE enabled.");
    }

    @Override
    public void onDisable() {
        getLogger().info("VORNYX-CORE disabled.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("vornyx")) return false;
        sender.sendMessage(PREFIX + ChatColor.RED + "VORNYX-CORE " + ChatColor.WHITE + "v" + getPluginMeta().getVersion());
        sender.sendMessage(ChatColor.GRAY + "Núcleo do servidor em desenvolvimento.");
        sender.sendMessage(ChatColor.DARK_GRAY + "Próximos sistemas: economia, homes e proteção.");
        return true;
    }
}
