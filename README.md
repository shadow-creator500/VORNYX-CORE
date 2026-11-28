# VORNYX-CORE

Core plugin for the VORNYX Minecraft Java server (Paper 1.21.5 target).

## Current modules
- Economy: balance, player transfers and admin balance commands.
- Homes: set, teleport, delete and list personal homes.
- YAML persistence for balances and homes.

## Commands
- `/vornyx balance`
- `/vornyx pay <player> <amount>`
- `/vornyx eco <give|take|set> <player> <amount>` (admin)
- `/vornyx home set <name>`
- `/vornyx home go <name>`
- `/vornyx home delete <name>`
- `/vornyx home list`

Players can set up to 3 homes; admins with `vornyx.admin` can set up to 10.
Java 21 and Maven are used to build the plugin. Features still need server testing.
