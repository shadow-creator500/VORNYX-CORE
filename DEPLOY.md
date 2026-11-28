# Installing VORNYX-CORE on MCservehost

## Server requirements

- Minecraft Java server running **Paper 1.21.5**.
- **Java 21** selected in the hosting panel.
- A successful GitHub Actions build of this repository's `main` branch.

## Download the plugin on Android

1. Open the [VORNYX-CORE repository](https://github.com/shadow-creator500/VORNYX-CORE) in your browser.
2. Open the **Actions** tab.
3. Select the newest run named **Build VORNYX-CORE** that has a green success mark.
4. Scroll to **Artifacts** and download **VORNYX-CORE**.
5. Open the downloaded ZIP on Android and extract the file ending in `.jar`. Do not upload the ZIP or the source-code ZIP as the plugin.

The build produces `target/vornyx-core-0.1.0.jar`; inside the artifact ZIP, use the JAR file provided by the build.

## Install on MCservehost

1. Stop the server from the hosting panel.
2. Back up the existing `plugins/VornyxCore` folder if it already exists.
3. Open the server file manager and enter the `plugins` folder.
4. Upload the extracted VORNYX-CORE JAR into `plugins`.
5. Start the server and check the console for `VORNYX-CORE enabled.`.
6. In game, run `/plugins` and `/vx`. The plugin should appear enabled and display its command help.

If the server reports an error, stop it and check the console log before trying another JAR. Do not delete the plugin data folder when replacing the JAR.

## Configure the economy

After the first successful start, the plugin creates:

`plugins/VornyxCore/config.yml`

The default values are:

- `economy.starting-balance: 100.00` — given once when a player first joins.
- `economy.daily-reward: 25.00` — reward from `/vx daily`.
- `economy.daily-cooldown-seconds: 86400` — 24 hours between claims.
- `spawn.protection-radius: 32` — protected circular area, in blocks, around the public spawn.

Edit the values in the hosting file manager, then use `/vx reload` as an operator to validate and apply them without restarting. If the new spawn radius overlaps an existing plot or property, the reload is rejected. Use no more than two decimal places for money.

## Configure the public spawn and warps

1. Choose a safe, public spawn location outside all free plots, houses and condominium regions.
2. Stand there as an operator and run `/vx setspawn`.
3. Create public destinations such as a market or arena with `/vx warp set market` and `/vx warp set arena`.
4. Players can return with `/vx spawn`, list destinations with `/vx warp list`, and travel with `/vx warp market`.
5. Remove a destination with `/vx warp remove market` (also available from the server console).

The chunks containing public spawn/warp points cannot be claimed as free plots, and residential regions cannot be created over those points.

## Create the two housing condominiums

An operator needs to stand at the selected corners and run:

1. `/vx property pos1` and `/vx property pos2` around the popular-home area.
2. `/vx condo create popular-area popular`.
3. Select the separate mansion area with `/vx property pos1` and `/vx property pos2`.
4. Run `/vx condo create mansion-area mansion`.
5. Select and register each individual house with `/vx property create <id> <popular|mansion> <price>`.

Use a smaller selection for a popular house and a larger selection for a mansion. The plugin protects and sells the registered region; staff still need to build the actual houses in the Minecraft world. See [HOUSING.md](HOUSING.md).

## First verification

Use two test accounts before inviting players:

- Confirm the first-join starting balance is paid only once.
- Use `/vx daily` and check the cooldown.
- Create one free plot and confirm another player cannot build inside it.
- Register one test house in each condominium, buy one, and restart to confirm the owner and balance remain correct.
- Check hoppers, dispensers, pistons, buckets and dropped-item pickup at the protection boundaries.

Follow [TESTING.md](TESTING.md) before opening the server publicly. GitHub Actions checks compilation; it does not test the plugin on your hosted Minecraft world.
