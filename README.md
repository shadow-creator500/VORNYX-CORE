# VORNYX-CORE

Core plugin for the VORNYX Minecraft Java server (Paper 1.21.5 target).

## Modules
- Economy: balance, player transfers and admin balance commands.
- Homes: set, teleport, delete and list personal homes.
- Chunk claims: protect a chunk, remove your claim, and inspect claim ownership.

## Commands
- `/vornyx balance`
- `/vornyx pay <player> <amount>`
- `/vornyx eco <give|take|set> <player> <amount>` (admin)
- `/vornyx home set <name>`
- `/vornyx home go <name>`
- `/vornyx home delete <name>`
- `/vornyx home list`
- `/vornyx claim` (claims the current chunk)
- `/vornyx unclaim` (releases your current chunk)
- `/vornyx claiminfo` (owner of current chunk)

## Limits
- Homes: 3 per player; 10 for admins.
- Claims: 5 chunks per player; 50 for admins.

Claims protect block breaking, block placement, interactions with clicked blocks, and entity damage by players within claimed chunks. Admin permission `vornyx.admin` bypasses claim restrictions.

Java 21 and Maven are used to build the plugin. Features require testing on a real server; claim protection does not yet cover every possible plugin or event type.
