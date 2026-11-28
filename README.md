# VORNYX-CORE

Core plugin for the VORNYX Minecraft Java server, targeting Paper 1.21.5 and Java 21.

## Modules

- **Economy:** configurable starting balance, daily reward with a saved cooldown, persistent balances, player transfers and administrator balance controls. Monetary input is limited to two decimal places.
- **Homes:** personal teleport points, with 3 homes per regular player and 10 for administrators.
- **Spawn and warps:** one public spawn with configurable protection radius plus named public warp destinations managed by administrators.
- **Free plots:** one fixed 16x16 chunk per regular player. Plots cannot be expanded; players can release and claim another free chunk.
- **Paid housing:** separate protected condominium zones for popular homes and mansions. Each registered house has its own protected 3D region and owner.
- **Protection:** claims and housing zones protect block actions, pressure plates, entities, item pickup, hoppers, dispensers, fire, fluids, explosions and piston movement. Pistons and item transfers are allowed within the same owned area.

## Player commands

- `/vx balance` — show your balance.
- `/vx daily` — claim the configurable daily reward.
- `/vx spawn` — return to the configured public spawn.
- `/vx warp list` or `/vx warp <name>` — list and use public warps.
- `/vx pay <player> <amount>` — transfer money to an online player.
- `/vx home set <name>`, `/vx home go <name>`, `/vx home delete <name>`, `/vx home list`.
- `/vx claim` — claim the current free 16x16 chunk.
- `/vx unclaim` — release your free plot while standing in it.
- `/vx claiminfo` — show the owner of the current chunk.
- `/vx condo list` — list registered condominiums.
- `/vx property list` — list registered homes and availability.
- `/vx property buy <id>` — buy an available home.

## Administrator commands

All administrator commands require `vornyx.admin` (default: server operators).

- `/vx eco <give|take|set> <player> <amount>`
- `/vx setspawn` — set the public spawn at the current position.
- `/vx reload` — validate and reload `config.yml` safely.
- `/vx warp set <name>` and `/vx warp remove <name>` — manage public warps.
- Admins can use `/vx unclaim` while standing in a chunk to remove abandoned or invalid claims.
- `/vx property pos1` and `/vx property pos2` — mark selection corners.
- `/vx condo create <id> <popular|mansion>` — register the selected horizontal condominium footprint.
- `/vx condo remove <id>` — remove an empty condominium.
- `/vx property create <id> <popular|mansion> <price>` — register an individual 3D house parcel inside a matching condominium.
- `/vx property owner <id> <player|none>` — assign or clear the house owner.
- `/vx property remove <id>` — remove a house parcel.

See [HOUSING.md](HOUSING.md) for the housing setup workflow, [DEPLOY.md](DEPLOY.md) for installation on MCservehost from Android, and [TESTING.md](TESTING.md) for the live-server verification checklist.

## Persistence

The plugin stores balances, daily cooldowns and pending purchase records in `balances.yml`, homes in `homes.yml`, free plots in `claims.yml`, condominiums/paid houses in `properties.yml`, and spawn/warps in `locations.yml`, inside the plugin data folder. Starting balance, daily reward and cooldown are editable in `config.yml`.

## Build

Use Java 21 and Maven:

```sh
mvn --batch-mode package
```

GitHub Actions also builds the plugin and publishes a `VORNYX-CORE` artifact.

A successful build confirms that the code compiles. Test commands, purchases, protection boundaries, file persistence and server restarts on the actual hosted Paper server before opening VORNYX to players. The plugin cannot be considered live-tested until that in-game verification has been completed.
