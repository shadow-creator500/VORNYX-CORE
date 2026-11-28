package br.vornyx.core.protection;
import org.bukkit.ChatColor;import org.bukkit.entity.Player;import org.bukkit.event.EventHandler;import org.bukkit.event.Listener;import org.bukkit.event.block.*;import org.bukkit.event.player.PlayerInteractEvent;import org.bukkit.event.player.PlayerBucketEvent;import org.bukkit.event.player.PlayerArmorStandManipulateEvent;import org.bukkit.event.entity.EntityDamageByEntityEvent;import org.bukkit.event.hanging.HangingBreakByEntityEvent;import org.bukkit.event.hanging.HangingPlaceEvent;
public final class ClaimListener implements Listener{
 private final ClaimManager claims;private static final String PREFIX=ChatColor.DARK_RED+"[VORNYX] "+ChatColor.GRAY;public ClaimListener(ClaimManager c){claims=c;}
 private boolean allowed(Player p,org.bukkit.Chunk ch){var o=claims.owner(ch);return o==null||o.equals(p.getUniqueId())||p.hasPermission("vornyx.admin");}
 private boolean deny(Player p,org.bukkit.Location l){if(allowed(p,l.getChunk()))return false;p.sendMessage(PREFIX+ChatColor.RED+"Terreno protegido.");return true;}
 @EventHandler public void onBreak(BlockBreakEvent e){if(deny(e.getPlayer(),e.getBlock().getLocation()))e.setCancelled(true);}
 @EventHandler public void onPlace(BlockPlaceEvent e){if(deny(e.getPlayer(),e.getBlock().getLocation()))e.setCancelled(true);}
 @EventHandler public void onInteract(PlayerInteractEvent e){if(e.getClickedBlock()!=null&&deny(e.getPlayer(),e.getClickedBlock().getLocation()))e.setCancelled(true);}
 @EventHandler public void onBucket(PlayerBucketEvent e){if(deny(e.getPlayer(),e.getBlock().getLocation()))e.setCancelled(true);}
 @EventHandler public void onArmorStand(PlayerArmorStandManipulateEvent e){if(deny(e.getPlayer(),e.getRightClicked().getLocation()))e.setCancelled(true);}
 @EventHandler public void onHangingBreak(HangingBreakByEntityEvent e){if(e.getRemover() instanceof Player p&&deny(p,e.getEntity().getLocation()))e.setCancelled(true);}
 @EventHandler public void onHangingPlace(HangingPlaceEvent e){if(deny(e.getPlayer(),e.getEntity().getLocation()))e.setCancelled(true);}
 @EventHandler public void onIgnite(BlockIgniteEvent e){if(e.getPlayer()!=null&&deny(e.getPlayer(),e.getBlock().getLocation()))e.setCancelled(true);}
 @EventHandler public void onDamage(EntityDamageByEntityEvent e){if(e.getDamager() instanceof Player p&&deny(p,e.getEntity().getLocation()))e.setCancelled(true);}
}