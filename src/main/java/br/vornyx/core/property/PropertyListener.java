package br.vornyx.core.property;
import org.bukkit.ChatColor;import org.bukkit.entity.Player;import org.bukkit.event.EventHandler;import org.bukkit.event.Listener;import org.bukkit.event.block.*;import org.bukkit.event.player.PlayerInteractEvent;import org.bukkit.event.entity.EntityDamageByEntityEvent;import org.bukkit.event.player.PlayerBucketEvent;import org.bukkit.event.player.PlayerArmorStandManipulateEvent;import org.bukkit.event.hanging.HangingBreakByEntityEvent;import org.bukkit.event.hanging.HangingPlaceEvent;
public final class PropertyListener implements Listener{
 private final PropertyManager properties;public PropertyListener(PropertyManager p){properties=p;}
 private boolean protect(Player p,org.bukkit.Location l){return !p.hasPermission("vornyx.admin")&&!properties.allowed(p.getUniqueId(),l);}
 private void deny(Player p){p.sendMessage(ChatColor.RED+"Área de propriedade protegida.");}
 @EventHandler public void breakBlock(BlockBreakEvent e){if(protect(e.getPlayer(),e.getBlock().getLocation())){e.setCancelled(true);deny(e.getPlayer());}}
 @EventHandler public void place(BlockPlaceEvent e){if(protect(e.getPlayer(),e.getBlock().getLocation())){e.setCancelled(true);deny(e.getPlayer());}}
 @EventHandler public void interact(PlayerInteractEvent e){if(e.getClickedBlock()!=null&&protect(e.getPlayer(),e.getClickedBlock().getLocation())){e.setCancelled(true);deny(e.getPlayer());}}
 @EventHandler public void damage(EntityDamageByEntityEvent e){if(e.getDamager() instanceof Player p&&protect(p,e.getEntity().getLocation())){e.setCancelled(true);deny(p);}}
 @EventHandler public void bucket(PlayerBucketEvent e){if(protect(e.getPlayer(),e.getBlock().getLocation())){e.setCancelled(true);deny(e.getPlayer());}}
 @EventHandler public void armorStand(PlayerArmorStandManipulateEvent e){if(protect(e.getPlayer(),e.getRightClicked().getLocation())){e.setCancelled(true);deny(e.getPlayer());}}
 @EventHandler public void hangingBreak(HangingBreakByEntityEvent e){if(e.getRemover() instanceof Player p&&protect(p,e.getEntity().getLocation())){e.setCancelled(true);deny(p);}}
 @EventHandler public void hangingPlace(HangingPlaceEvent e){if(protect(e.getPlayer(),e.getEntity().getLocation())){e.setCancelled(true);deny(e.getPlayer());}}
 @EventHandler public void ignite(BlockIgniteEvent e){if(e.getPlayer()!=null&&protect(e.getPlayer(),e.getBlock().getLocation())){e.setCancelled(true);deny(e.getPlayer());}}
}