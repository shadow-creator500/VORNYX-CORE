# VORNYX Housing

## Housing model

VORNYX has three independent protected housing areas:

- **Free plots:** every regular player may claim one fixed 16x16 chunk. It cannot be expanded. A player may release it with `/vx unclaim` and claim another free chunk.
- **Popular condominium:** a protected zone reserved for paid popular homes.
- **Mansion condominium:** a separate protected zone reserved for paid mansions.

The condominium footprint is protected as a whole: players cannot build in shared streets, paths or empty spaces. Inside each registered house parcel, only its owner can build and interact. Administrators with `vornyx.admin` can manage all zones.

Free plots cannot overlap paid houses or either condominium. Condominiums cannot overlap each other or existing properties. A paid house must be completely inside a condominium of the matching type and cannot overlap another house.

## Administrator setup

Use the same two selection points for a condominium and then for each house:

1. Stand at one ground-level corner of the popular-home residential area and run `/vx property pos1`.
2. Stand at the opposite ground-level corner and run `/vx property pos2`.
3. Create the protected popular condominium: `/vx condo create <id> popular`.
4. Repeat the two selection commands for a separate mansion area, then run `/vx condo create <id> mansion`.
5. For each house, mark its two opposite corners using `/vx property pos1` and `/vx property pos2`.
6. Register the house with `/vx property create <id> <popular|mansion> <price>`. The plugin assigns it to the matching condominium when the entire horizontal footprint is inside that zone.
7. Use `/vx condo list` and `/vx property list` to review the registered areas and houses.

Condominium limits are horizontal (X/Z), so the two condominium points can be marked at ground level. Each individual house still uses the full three-dimensional selection, including height. Existing houses from an older plugin version can be attached automatically when they are fully inside the new condominium and their saved type matches.

To set or clear a house owner, use `/vx property owner <id> <player|none>`. Remove a house with `/vx property remove <id>`. A condominium can only be removed after all houses registered inside it have been removed: `/vx condo remove <id>`. An administrator can also use `/vx unclaim` while standing in a chunk to remove abandoned or invalid protection.

IDs may contain letters, numbers, underscores and hyphens (up to 32 characters). Use different IDs for the popular and mansion condominiums.

## Player commands

- `/vx claim` — protect one fixed free 16x16 plot.
- `/vx unclaim` — release the free plot while standing in it.
- `/vx claiminfo` — show the plot owner.
- `/vx property list` — list registered homes, their condominium, prices and availability.
- `/vx property buy <id>` — purchase an available paid home.
- `/vx balance` and `/vx pay <player> <amount>` — economy commands.
- `/vx home set|go|delete|list` — personal home teleport points.

Claims, balances, homes and paid properties are stored in separate YAML files in the plugin data folder. The economy also records unfinished property purchases so startup recovery can finish a saved purchase or refund an incomplete one. Protection covers player block changes, pressure plates, interactions, item pickup, hoppers, dispensers, projectile damage, hanging entities, fire, fluids, explosions, pistons and several environmental block changes. This code still needs in-game verification on the hosted Paper server; a successful build confirms compilation, not every gameplay edge case.
