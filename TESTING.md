# VORNYX-CORE live test checklist

Run these checks on a private test server before opening VORNYX to players. Use two test accounts where indicated.

## Before installing

- Confirm the server software is Paper 1.21.5 and the server runs Java 21.
- Stop the server and back up the existing `plugins/VornyxCore` folder before replacing a JAR.
- Upload the JAR produced by the GitHub Actions artifact named `VORNYX-CORE` into `plugins/`.
- Start the server and confirm the console contains `VORNYX-CORE enabled.` without a red plugin error.

## Economy

- Join for the first time with PlayerA and confirm the configured starting balance is added exactly once. Rejoin and confirm it is not added again.
- Run `/vx daily` and confirm the configured reward is added. Run it again immediately and confirm the cooldown message appears.
- For faster cooldown testing, temporarily set `economy.daily-cooldown-seconds` to `60` in `config.yml`, restart, and confirm the reward becomes available again only after the cooldown; restore `86400` afterwards.
- Run `/vx eco set PlayerA 100.00` as an operator, then `/vx balance` on PlayerA.
- Run `/vx eco set PlayerA 0` and confirm the zero balance is accepted.
- Give PlayerA 100.00 again and transfer 12.35 to PlayerB with `/vx pay PlayerB 12.35`.
- Confirm PlayerA and PlayerB show 87.65 and 12.35.
- Try a transfer with insufficient funds and a value with more than two decimal places; both should be rejected.
- Restart the server and confirm both balances are unchanged.

## Configuration reload

- Put an invalid daily reward, cooldown or spawn radius in `config.yml`, restart the server, and confirm the startup validator restores safe defaults and logs a warning.
- Change `economy.daily-reward` to a valid value and run `/vx reload`; confirm the new amount is used by `/vx daily`.
- Set the spawn radius to a negative number or above 256, reload, and confirm the invalid configuration is rejected.
- Increase the spawn radius so it would overlap a claim/property, reload, and confirm the reload is rejected without changing the active radius.
- Set a valid radius that does not overlap existing land, reload, and confirm the new radius is active.

## Spawn and public warps

- As an operator, stand in an unprotected public area and run `/vx setspawn`. Confirm the command rejects any location whose configured protection radius overlaps an existing claim, property or condominium.
- Confirm non-admin players cannot break/place blocks, interact with containers, use buckets, damage entities or move items across the configured spawn protection radius; operators should still be able to build there.
- Test fall, fire, lava and drowning damage inside the spawn radius; players should be protected there and take normal damage outside it.
- Try to act on a block just outside the radius while standing inside it, and on a block inside the radius while standing outside; both attempts should be blocked for non-admins.
- As PlayerA, run `/vx spawn` and confirm the player arrives at the configured spawn.
- As an operator, create a public warp with `/vx warp set market`, then confirm `/vx warp list` includes it and `/vx warp market` works for PlayerA.
- Restart the server and confirm spawn and warps remain saved in `locations.yml`.
- Try to set a spawn/warp while standing in a free plot, paid house or condominium; the command should reject the protected location.
- Change a saved warp destination into a protected area and confirm players cannot teleport into another player's property.
- Try to create a condominium or house over an existing spawn/warp point; the region should be rejected.
- Stand in the same chunk as the public spawn or a warp and try `/vx claim`; the claim should be rejected.
- Remove a warp with `/vx warp remove market` and confirm it no longer appears in the list.

## Homes

- On PlayerA, run `/vx home set base`, `/vx home list`, and `/vx home go base`.
- Create up to three homes as a regular player and confirm a fourth is rejected.
- Restart and confirm the saved homes still appear.
- Try setting or teleporting to a home inside another player's claim or paid house; it should be rejected.
- Confirm an administrator can create up to ten homes.

## Free plots

- On PlayerA, stand in an unclaimed chunk and run `/vx claim`.
- Confirm PlayerA can build and use containers inside the plot.
- On PlayerB, try breaking blocks, placing blocks, placing a bed/door across the border, opening containers, using buckets and interacting with entities inside PlayerA's plot; each action should be blocked.
- Confirm a player can claim only one free chunk at a time and can release it with `/vx unclaim`.
- Confirm an administrator can remove an abandoned claim with `/vx unclaim` while standing in that chunk.
- Restart and confirm the claim remains protected.

## Popular and mansion condominiums

- As an operator, select a rectangle using `/vx property pos1` and `/vx property pos2`, then run `/vx condo create popular-area popular`.
- Select a separate rectangle and run `/vx condo create mansion-area mansion`.
- Confirm the two condominium regions cannot overlap.
- In the popular zone, select one house's full 3D bounds and run `/vx property create popular-house-1 popular 500.00`.
- Repeat for a mansion inside the mansion zone, using `mansion` as its type.
- Try registering a popular house outside the popular condominium or a mansion inside the popular condominium; both should fail.
- Confirm free plots cannot be claimed anywhere inside either condominium, including shared roads and empty spaces.
- Confirm only the owner can build/interact in a purchased house; other players cannot build in the house or shared condominium area.
- Buy a test property with `/vx property buy <id>`, restart, and confirm the owner and purchase remain saved exactly once.
- Inspect `balances.yml` and confirm there are no leftover entries in `pendingPurchases` after a fully completed purchase; pending purchases are reconciled on startup if the server stops during a purchase.
- Confirm a condominium cannot be removed while it still contains registered houses.

## Protection boundaries

- Test bucket placement both inside a protected area and from the adjacent outside block toward the protected area.
- Test pressure plates and tripwires inside a protected area with both the owner and another player.
- Test dispensers/dropper outputs at the boundary and confirm they cannot send items or liquids across a protected boundary.
- Test leashing and shearing animals inside a protected claim/house as the owner and as another player.
- Test hoppers moving items from inside to outside a claim/house, from outside to inside, and between two protected areas with different owners; cross-boundary movement should be blocked.
- Repeat hopper checks with a storage minecart or other entity inventory near a protected boundary.
- Drop an item inside a protected plot and confirm only its owner can pick it up.
- Keep an animal and an item frame/armor stand inside a protected area; confirm non-player damage and explosions do not hurt them, while the owner can still interact with permitted entities.
- Test pistons pushing or pulling blocks across a claim or housing boundary; crossing should be blocked.
- Test a piston wholly inside one owned claim or one owned house; normal internal movement should still work.
- Confirm the owner can light a campfire inside their own protected area, while natural fire spread and block burning stay blocked.
- Test flowing liquids, mob block changes and explosions near protected regions. Natural plant spreading should still work inside the area; only fire spread should be blocked.
- Confirm normal liquid, hopper movement and piston movement work inside one owned house or claim.
- Test each case on the actual Paper server; a successful GitHub Actions build proves compilation only, not runtime behavior.

## Before launch

Do not open the server until the test list passes. Keep a copy of the plugin data folder and the previous JAR so the server can be rolled back if a live test exposes a problem.
