# VORNYX Housing System

## Separate residential zones

### Free plots
- One fixed-size free plot per player (proposed 16x16).
- No expansion system.
- Protection is handled by the free-claim module.

### Popular home condominium
- Separate neighborhood with American-suburban style prefab houses (garages, front yards, sidewalks; 1-2 floors).
- Properties are individually protected and sold through the server economy.
- No free-claim overlap.

### Mansion condominium
- Separate luxury neighborhood with larger homes, yards and optional pools/garages.
- Individually protected properties sold through the server economy.
- No free-claim overlap.

## Implementation sequence
1. Admin property setup: mark two corners of a property region and register an ID, category and price.
2. Listings and purchase command, with balance check and atomic payment.
3. Persist ownership and property regions.
4. Protection listeners for blocks, containers, interactions, entities and common environmental events.
5. Optional admin reclaim/resale and player transfer policies, defined by server rules.

## Proposed command interface
- `/vx property pos1` and `/vx property pos2`: select corners.
- `/vx property create <id> <popular|mansion> <price>`: register selected region.
- `/vx property list`: list available properties.
- `/vx property buy <id>`: purchase available property.

These are a proposed interface and not yet implemented in the plugin. The protection and payment integration must be tested on the hosted server before opening the system to players.
