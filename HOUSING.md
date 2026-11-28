# VORNYX Housing

## Housing model

The housing system has three separate parts:

- **Free plots:** each regular player can claim one fixed 16x16 chunk. It cannot be expanded. Releasing it with `/vx unclaim` frees the plot; a player may then claim another available chunk.
- **Popular homes:** paid properties registered with the `popular` type and intended for their own protected residential condominium.
- **Mansions:** larger paid properties registered with the `mansion` type and intended for a separate protected luxury condominium.

A free plot cannot overlap a registered paid property. A paid property also cannot be registered over an existing free plot or overlap another registered property. Admins can manage the zones with the `vornyx.admin` permission.

## Admin setup

1. Stand at the first corner and use `/vx property pos1`.
2. Stand at the opposite corner and use `/vx property pos2`.
3. Register the region with `/vx property create <id> <popular|mansion> <price>`.
4. Use different IDs for the popular-home and mansion condominiums, and register each house as its own protected region.
5. Use `/vx property owner <id> <player|none>` to assign or clear an owner, or `/vx property remove <id>` to remove a property.

Selections must be in the same world. IDs may contain letters, numbers, underscores, and hyphens (up to 32 characters). Overlapping regions and non-positive prices are rejected.

## Player commands

- `/vx claim` — protect one fixed free 16x16 plot.
- `/vx unclaim` — release the free plot while standing in it.
- `/vx claiminfo` — show the plot owner.
- `/vx property list` — list registered houses and their availability.
- `/vx property buy <id>` — purchase an available paid property.
- `/vx balance` and `/vx pay <player> <amount>` — economy commands.

Claims and paid properties are saved in `claims.yml` and `properties.yml`. The code protects player block changes, interactions, projectiles, several entity interactions, fluid movement, fire and explosion block damage. Test each protection behavior on the hosted Paper server before opening the server to players; a successful build only confirms compilation, not every in-game edge case.
