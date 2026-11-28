package br.vornyx.core.property;

import org.bukkit.ChatColor;

import java.util.UUID;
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

public final class PropertyListener implements Listener {
    private final PropertyManager properties;

    public PropertyListener(PropertyManager properties) {
        this.properties = properties;
    }

    private boolean protect(Player player, Location location) {
        return !player.hasPermission("vornyx.admin")
                && !properties.allowed(player.getUniqueId(), location);
    }

    private boolean protectedAt(Location location) {
        return properties.propertyAt(location) != null || properties.condominiumAt(location) != null;
    }

    private void deny(Player player) {
        player.sendMessage(ChatColor.RED + "Área de propriedade protegida.");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (protect(event.getPlayer(), event.getBlock().getLocation())) {
            event.setCancelled(true);
            deny(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (protect(event.getPlayer(), event.getBlock().getLocation())) {
            event.setCancelled(true);
            deny(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMultiPlace(BlockMultiPlaceEvent event) {
        for (org.bukkit.block.BlockState state : event.getReplacedBlockStates()) {
            if (protect(event.getPlayer(), state.getLocation())) {
                event.setCancelled(true);
                deny(event.getPlayer());
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getClickedBlock() != null
                && protect(event.getPlayer(), event.getClickedBlock().getLocation())) {
            event.setCancelled(true);
            deny(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPhysicalInteract(EntityInteractEvent event) {
        if (event.getEntity() instanceof Player player
                && protect(player, event.getBlock().getLocation())) {
            event.setCancelled(true);
            deny(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (protect(event.getPlayer(), event.getRightClicked().getLocation())) {
            event.setCancelled(true);
            deny(event.getPlayer());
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
            if (protect(attacker, event.getEntity().getLocation())) {
                event.setCancelled(true);
                deny(attacker);
            }
        } else if (protectedAt(event.getEntity().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onShear(PlayerShearEntityEvent event) {
        if (protect(event.getPlayer(), event.getEntity().getLocation())) {
            event.setCancelled(true);
            deny(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerPickupItem(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player
                && protect(player, event.getItem().getLocation())) {
            event.setCancelled(true);
            deny(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBucket(PlayerBucketEvent event) {
        Location clicked = event.getBlock().getLocation();
        Location target = event.getBlock().getRelative(event.getBlockFace()).getLocation();
        if (protect(event.getPlayer(), clicked) || protect(event.getPlayer(), target)) {
            event.setCancelled(true);
            deny(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent event) {
        if (protect(event.getPlayer(), event.getRightClicked().getLocation())) {
            event.setCancelled(true);
            deny(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onHangingBreak(HangingBreakByEntityEvent event) {
        if (event.getRemover() instanceof Player player
                && protect(player, event.getEntity().getLocation())) {
            event.setCancelled(true);
            deny(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onHangingPlace(HangingPlaceEvent event) {
        if (protect(event.getPlayer(), event.getEntity().getLocation())) {
            event.setCancelled(true);
            deny(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onIgnite(BlockIgniteEvent event) {
        Location location = event.getBlock().getLocation();
        if (event.getPlayer() != null) {
            if (protect(event.getPlayer(), location)) {
                event.setCancelled(true);
                deny(event.getPlayer());
            }
        } else if (protectedAt(location)) {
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

    private boolean fluidCrossesHousing(Location from, Location to) {
        String fromProperty = properties.propertyAt(from);
        String toProperty = properties.propertyAt(to);
        if (fromProperty != null && fromProperty.equals(toProperty)) {
            return properties.owner(fromProperty) == null;
        }

        return protectedAt(from) || protectedAt(to);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFluidFlow(BlockFromToEvent event) {
        if (fluidCrossesHousing(event.getBlock().getLocation(), event.getToBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityChangeBlock(EntityChangeBlockEvent event) {
        if (protectedAt(event.getBlock().getLocation())) event.setCancelled(true);
    }

    private boolean dispenserCrossesHousing(Location source, Location target) {
        String sourceProperty = properties.propertyAt(source);
        String targetProperty = properties.propertyAt(target);
        if (sourceProperty != null && sourceProperty.equals(targetProperty)
                && properties.owner(sourceProperty) != null) return false;
        return protectedAt(source) || protectedAt(target);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent event) {
        if (!(event.getBlock().getBlockData() instanceof Directional directional)) return;
        Location source = event.getBlock().getLocation();
        Location target = event.getBlock().getRelative(directional.getFacing()).getLocation();
        if (dispenserCrossesHousing(source, target)) event.setCancelled(true);
    }

    private boolean pistonTouchesProtected(Block piston, java.util.List<Block> moved, BlockFace direction) {
        java.util.List<Location> touched = new java.util.ArrayList<>();
        touched.add(piston.getLocation());
        for (Block block : moved) {
            touched.add(block.getLocation());
            touched.add(block.getRelative(direction).getLocation());
            touched.add(block.getRelative(direction.getOppositeFace()).getLocation());
        }

        String expectedZone = null;
        boolean first = true;
        for (Location location : touched) {
            String propertyId = properties.propertyAt(location);
            String zone;
            if (propertyId != null) {
                UUID owner = properties.owner(propertyId);
                zone = "property:" + propertyId + ":" + (owner == null ? "unowned" : owner);
            } else {
                String condominiumId = properties.condominiumAt(location);
                zone = condominiumId == null ? null : "condominium:" + condominiumId;
            }

            if (first) {
                expectedZone = zone;
                first = false;
            } else if (!java.util.Objects.equals(expectedZone, zone)) {
                return true;
            }
        }

        if (expectedZone == null) return false;
        return !expectedZone.startsWith("property:")
                || expectedZone.endsWith(":unowned");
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
        boolean sourceProtected = sourceKnown && protectedAt(source);
        boolean destinationProtected = destinationKnown && protectedAt(destination);

        if (!sourceProtected && !destinationProtected) return false;
        if (!sourceKnown || !destinationKnown) return true;

        String sourceProperty = properties.propertyAt(source);
        String destinationProperty = properties.propertyAt(destination);
        if (sourceProperty != null && sourceProperty.equals(destinationProperty)) {
            return properties.owner(sourceProperty) == null;
        }
        return true;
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
