package br.vornyx.core.property;
import org.bukkit.ChatColor;import org.bukkit.entity.Player;import org.bukkit.event.*;import org.bukkit.event.block.*;import org.bukkit.event.player.PlayerInteractEvent;import org.bukkit.event.entity.EntityDamageByEntityEvent;import org.bukkit.event.Listener;
public final class PropertyListener implements Listener{
 private final PropertyManager properties;public PropertyListener(PropertyManager p){properties=p;}
 private boolean protect(Player p,org.bukkit.Location l){return !p.hasPermission("vornyx.admin")&&!properties.allowed(p.getUniqueId(),l);}
 @EventHandler public void breakBlock(BlockBreakEvent e){if(protect(e.getPlayer(),e.getBlock().getLocation())){e.setCancelled(true);e.getPlayer().sendMessage(ChatColor.RED+"Propriedade protegida.");}}
 @EventHandler public void place(BlockPlaceEvent e){if(protect(e.getPlayer(),e.getBlock().getLocation())){e.setCancelled(true);e.getPlayer().sendMessage(ChatColor.RED+"Propriedade protegida.");}}
 @EventHandler public void interact(PlayerInteractEvent e){if(e.getClickedBlock()!=null&&protect(e.getPlayer(),e.getClickedBlock().getLocation())){e.setCancelled(true);e.getPlayer().sendMessage(ChatColor.RED+"Propriedade protegida.");}}
 @EventHandler public void damage(EntityDamageByEntityEvent e){if(e.getDamager() instanceof Player p&&protect(p,e.getEntity().getLocation()))e.setCancelled(true);}
}
