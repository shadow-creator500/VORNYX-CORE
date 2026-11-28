# VORNYX Housing

## Zones
- Free plots: separate system, fixed size, limited, no expansion.
- Popular homes: American suburban-style homes in their own protected condominium.
- Mansions: large properties in a separate protected luxury condominium.

## Admin setup
1. Stand at first corner and use `/vx property pos1`.
2. Stand at opposite corner and use `/vx property pos2`.
3. Register: `/vx property create <id> <popular|mansion> <price>`.

## Player commands
- `/vx property list`
- `/vx property buy <id>`

Admins require `vornyx.admin`. Properties are stored in `properties.yml`. Protection covers block break/place, clicked-block interactions, and player-caused entity damage in registered regions. Test on the hosted Paper server before public use; this initial implementation does not yet cover every environmental event, container edge case, or ownership-management feature.
