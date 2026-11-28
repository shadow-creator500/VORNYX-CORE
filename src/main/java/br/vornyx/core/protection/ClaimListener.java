package br.vornyx.core.protection;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockMultiPlaceEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityInteractEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerBucketEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerShearEntityEvent;

public final class ClaimListener implements Listener {
    private static final String PREFIX = ChatColor.DARK_RED + "[VORNYX] " + ChatColor.GRAY;
    private final ClaimManager claims;

    public ClaimListener(ClaimManager claims) {
        this.claims = claims;
    }

    private boolean protectedAt(Location location) {
        return location != null && location.getWorld() != null
                && claims.isClaimed(location.getChunk());
    }

    private boolean deny(Player player, Location location) {
        if (location == null || location.getWorld() == null
                || player.hasPermission("vornyx.admin")) return false;

        if (!claims.isClaimed(location.getChunk())) return false;
        java.util.UUID owner = claims.owner(location.getChunk());
        if (owner != null && owner.equals(player.getUniqueId())) return false;

        player.sendMessage(PREFIX + ChatColor.RED + "Terreno protegido.");
        return true;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (deny(event.getPlayer(), event.getBlock().getLocation())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (deny(event.getPlayer(), event.getBlock().getLocation())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMultiPlace(BlockMultiPlaceEvent event) {
        for (org.bukkit.block.BlockState state : event.getReplacedBlockStates()) {
            if (deny(event.getPlayer(), state.getLocation())) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getClickedBlock() != null
                && deny(event.getPlayer(), event.getClickedBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPhysicalInteract(EntityInteractEvent event) {
        if (event.getEntity() instanceof Player player
                && deny(player, event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (deny(event.getPlayer(), event.getRightClicked().getLocation())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onShear(PlayerShearEntityEvent event) {
        if (deny(event.getPlayer(), event.getEntity().getLocation())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerPickupItem(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player
                && deny(player, event.getItem().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBucket(PlayerBucketEvent event) {
        Location clicked = event.getBlock().getLocation();
        Location target = event.getBlock().getRelative(event.getBlockFace()).getLocation();
        if (deny(event.getPlayer(), clicked) || deny(event.getPlayer(), target)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent event) {
        if (deny(event.getPlayer(), event.getRightClicked().getLocation())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onHangingBreak(HangingBreakByEntityEvent event) {
        if (event.getRemover() instanceof Player player
                && deny(player, event.getEntity().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onHangingPlace(HangingPlaceEvent event) {
        if (deny(event.getPlayer(), event.getEntity().getLocation())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onIgnite(BlockIgniteEvent event) {
        Location location = event.getBlock().getLocation();
        if (event.getPlayer() != null) {
            if (deny(event.getPlayer(), location)) event.setCancelled(true);
        } else if (protectedAt(location)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        Player attacker = null;
        if (event.getDamager() instanceof Player player) {
            attacker = player;
        } else if (event.getDamager() instanceof Projectile projectile
                && projectile.getShooter() instanceof Player player) {
            attacker = player;
        }

        if (attacker != null) {
            if (deny(attacker, event.getEntity().getLocation())) event.setCancelled(true);
        } else if (protectedAt(event.getEntity().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBurn(BlockBurnEvent event) {
        if (protectedAt(event.getBlock().getLocation())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSpread(BlockSpreadEvent event) {
        Material sourceType = event.getSource().getType();
        if (sourceType != Material.FIRE && sourceType != Material.SOUL_FIRE) return;
        if (protectedAt(event.getBlock().getLocation())) event.setCancelled(true);
    }

    private boolean fluidCrossesClaim(Location from, Location to) {
        boolean fromClaimed = protectedAt(from);
        boolean toClaimed = protectedAt(to);
        if (!fromClaimed && !toClaimed) return false;
        if (!fromClaimed || !toClaimed) return true;

        java.util.UUID fromOwner = claims.owner(from.getChunk());
        java.util.UUID toOwner = claims.owner(to.getChunk());
        return fromOwner == null || !fromOwner.equals(toOwner);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFluidFlow(BlockFromToEvent event) {
        if (fluidCrossesClaim(event.getBlock().getLocation(), event.getToBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityChangeBlock(EntityChangeBlockEvent event) {
        if (protectedAt(event.getBlock().getLocation())) event.setCancelled(true);
    }

    private boolean dispenserCrossesProtection(Location source, Location target) {
        boolean sourceProtected = protectedAt(source);
        boolean targetProtected = protectedAt(target);
        if (!sourceProtected && !targetProtected) return false;
        if (sourceProtected != targetProtected) return true;

        java.util.UUID sourceOwner = claims.owner(source.getChunk());
        java.util.UUID targetOwner = claims.owner(target.getChunk());
        return sourceOwner == null || !sourceOwner.equals(targetOwner);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent event) {
        if (!(event.getBlock().getBlockData() instanceof Directional directional)) return;
        Location source = event.getBlock().getLocation();
        Location target = event.getBlock().getRelative(directional.getFacing()).getLocation();
        if (dispenserCrossesProtection(source, target)) event.setCancelled(true);
    }

    private boolean pistonTouchesProtected(Block piston, java.util.List<Block> moved, BlockFace direction) {
        java.util.List<Location> touched = new java.util.ArrayList<>();
        touched.add(piston.getLocation());
        for (Block block : moved) {
            touched.add(block.getLocation());
            touched.add(block.getRelative(direction).getLocation());
            touched.add(block.getRelative(direction.getOppositeFace()).getLocation());
        }

        Boolean expectedProtected = null;
        java.util.UUID expectedOwner = null;
        for (Location location : touched) {
            boolean claimed = protectedAt(location);
            if (expectedProtected == null) {
                expectedProtected = claimed;
            } else if (expectedProtected != claimed) {
                return true;
            }

            if (claimed) {
                java.util.UUID owner = claims.owner(location.getChunk());
                if (owner == null) return true;
                if (expectedOwner == null) {
                    expectedOwner = owner;
                } else if (!expectedOwner.equals(owner)) {
                    return true;
                }
            }
        }
        return false;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (pistonTouchesProtected(event.getBlock(), event.getBlocks(), event.getDirection())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (pistonTouchesProtected(event.getBlock(), event.getBlocks(), event.getDirection())) {
            event.setCancelled(true);
        }
    }

    private Location inventoryLocation(Inventory inventory) {
        if (inventory == null) return null;
        Location location = inventory.getLocation();
        if (location != null) return location;

        InventoryHolder holder = inventory.getHolder();
        if (holder instanceof Entity entity) return entity.getLocation();
        if (holder instanceof BlockState blockState) return blockState.getLocation();
        return null;
    }

    private boolean inventoryFlowProtected(Location source, Location destination) {
        boolean sourceKnown = source != null && source.getWorld() != null;
        boolean destinationKnown = destination != null && destination.getWorld() != null;
        boolean sourceClaimed = sourceKnown && protectedAt(source);
        boolean destinationClaimed = destinationKnown && protectedAt(destination);

        if (!sourceClaimed && !destinationClaimed) return false;
        if (!sourceKnown || !destinationKnown) return true;
        if (!sourceClaimed || !destinationClaimed) return true;

        java.util.UUID sourceOwner = claims.owner(source.getChunk());
        java.util.UUID destinationOwner = claims.owner(destination.getChunk());
        return sourceOwner == null || !sourceOwner.equals(destinationOwner);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryMove(InventoryMoveItemEvent event) {
        Location source = inventoryLocation(event.getSource());
        Location destination = inventoryLocation(event.getDestination());
        if (inventoryFlowProtected(source, destination)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryPickup(InventoryPickupItemEvent event) {
        Location source = event.getItem().getLocation();
        Location destination = inventoryLocation(event.getInventory());
        if (inventoryFlowProtected(source, destination)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockExplosion(BlockExplodeEvent event) {
        event.blockList().removeIf(block -> protectedAt(block.getLocation()));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityExplosion(EntityExplodeEvent event) {
        event.blockList().removeIf(block -> protectedAt(block.getLocation()));
    }
}
