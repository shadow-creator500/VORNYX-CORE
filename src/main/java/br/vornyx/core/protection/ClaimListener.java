package br.vornyx.core.protection;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.entity.Entity;

public final class ClaimListener implements Listener {
    private final ClaimManager claims;
    private static final String PREFIX = ChatColor.DARK_RED + "[VORNYX] " + ChatColor.GRAY;

    public ClaimListener(ClaimManager claims) { this.claims = claims; }

    private boolean allowed(Player player, org.bukkit.Chunk chunk) {
        var owner = claims.owner(chunk);
        return owner == null || owner.equals(player.getUniqueId()) || player.hasPermission("vornyx.admin");
    }

    @EventHandler
    public void onBreak(BlockBreakEvent event) {
        if (!allowed(event.getPlayer(), event.getBlock().getChunk())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(PREFIX + ChatColor.RED + "Terreno protegido.");
        }
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent event) {
        if (!allowed(event.getPlayer(), event.getBlock().getChunk())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(PREFIX + ChatColor.RED + "Terreno protegido.");
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getClickedBlock() != null && !allowed(event.getPlayer(), event.getClickedBlock().getChunk())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(PREFIX + ChatColor.RED + "Terreno protegido.");
        }
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        Entity damager = event.getDamager();
        if (!(damager instanceof Player player)) return;
        if (event.getEntity() instanceof Player victim && !allowed(player, victim.getLocation().getChunk())) {
            event.setCancelled(true);
            player.sendMessage(PREFIX + ChatColor.RED + "Você não pode atacar jogadores neste terreno.");
        }
    }
}
