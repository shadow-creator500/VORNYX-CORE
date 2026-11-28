package br.vornyx.core;

import br.vornyx.core.economy.EconomyManager;
import br.vornyx.core.homes.HomeManager;
import br.vornyx.core.protection.ClaimManager;
import br.vornyx.core.protection.ClaimListener;
import br.vornyx.core.property.PropertyManager;
import br.vornyx.core.property.PropertyListener;
import br.vornyx.core.warps.WarpManager;
import br.vornyx.core.warps.SpawnProtectionListener;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public final class VornyxCore extends JavaPlugin implements TabCompleter, Listener {
    private static final String PREFIX = ChatColor.DARK_RED + "[VORNYX] " + ChatColor.GRAY;
    private static final int FREE_PLOT_LIMIT = 1;

    private EconomyManager economy;
    private HomeManager homes;
    private ClaimManager claims;
    private PropertyManager properties;
    private WarpManager warps;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        validateStartupConfig();
        economy = new EconomyManager(this);
        homes = new HomeManager(this);
        claims = new ClaimManager(this);
        properties = new PropertyManager(this);
        warps = new WarpManager(this);
        economy.recoverPropertyPurchases(properties);
        Bukkit.getPluginManager().registerEvents(new PropertyListener(properties), this);
        Bukkit.getPluginManager().registerEvents(new ClaimListener(claims), this);
        Bukkit.getPluginManager().registerEvents(new SpawnProtectionListener(warps), this);
        Bukkit.getPluginManager().registerEvents(this, this);
        if (getCommand("vornyx") != null) getCommand("vornyx").setTabCompleter(this);
        getLogger().info("VORNYX-CORE enabled.");
    }

    private void validateStartupConfig() {
        boolean changed = false;

        double startingBalance = getConfig().getDouble("economy.starting-balance", 100.0);
        if (!validNonNegativeAmount(startingBalance)) {
            getLogger().warning("Invalid economy.starting-balance. Using 100.00.");
            getConfig().set("economy.starting-balance", 100.00);
            changed = true;
        }

        double dailyReward = getConfig().getDouble("economy.daily-reward", 25.0);
        if (!validAmount(dailyReward)) {
            getLogger().warning("Invalid economy.daily-reward. Using 25.00.");
            getConfig().set("economy.daily-reward", 25.00);
            changed = true;
        }

        long cooldown = getConfig().getLong("economy.daily-cooldown-seconds", 86400L);
        if (cooldown <= 0L) {
            getLogger().warning("Invalid economy.daily-cooldown-seconds. Using 86400.");
            getConfig().set("economy.daily-cooldown-seconds", 86400L);
            changed = true;
        }

        int radius = getConfig().getInt("spawn.protection-radius", 32);
        if (radius < 0 || radius > 256) {
            getLogger().warning("Invalid spawn.protection-radius. Using 32.");
            getConfig().set("spawn.protection-radius", 32);
            changed = true;
        }

        if (changed) saveConfig();
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        if (economy.hasAccount(playerId)) return;

        double startingBalance = getConfig().getDouble("economy.starting-balance", 100.0);
        if (!economy.setBalance(playerId, startingBalance)) {
            getLogger().severe("Invalid economy.starting-balance setting. Creating the player's account with 0.00 instead.");
            if (!economy.setBalance(playerId, 0.0)) {
                getLogger().severe("Could not create an economy account for " + playerId + ".");
            }
            return;
        }

        if (startingBalance > 0) {
            event.getPlayer().sendMessage(PREFIX + ChatColor.GREEN
                    + "Saldo inicial recebido: " + format(startingBalance));
        }
    }

    @Override
    public void onDisable() {
        getLogger().info("VORNYX-CORE disabled.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("vornyx")) return false;

        if (args.length == 0) {
            sender.sendMessage(PREFIX + ChatColor.RED + "VORNYX-CORE " + ChatColor.WHITE + "v" + getPluginMeta().getVersion());
            sender.sendMessage(ChatColor.GRAY + "/vornyx balance - ver saldo");
            sender.sendMessage(ChatColor.GRAY + "/vornyx daily - receber recompensa diária");
            sender.sendMessage(ChatColor.GRAY + "/vornyx spawn - voltar ao ponto inicial");
            sender.sendMessage(ChatColor.GRAY + "/vornyx warp <nome|list> - viajar para locais públicos");
            sender.sendMessage(ChatColor.GRAY + "/vornyx setspawn - definir o ponto inicial (admin)");
            sender.sendMessage(ChatColor.GRAY + "/vornyx pay <jogador> <valor> - transferir");
            sender.sendMessage(ChatColor.GRAY + "/vornyx eco <give|take|set> <jogador> <valor> - admin");
            sender.sendMessage(ChatColor.GRAY + "/vornyx home <set|go|delete|list> - casas");
            sender.sendMessage(ChatColor.GRAY + "/vornyx claim - garantir 1 lote gratuito fixo");
            sender.sendMessage(ChatColor.GRAY + "/vornyx unclaim - liberar lote gratuito");
            sender.sendMessage(ChatColor.GRAY + "/vornyx claiminfo - ver dono do lote");
            sender.sendMessage(ChatColor.GRAY + "/vornyx condo <create|list|remove> - condomínios");
            sender.sendMessage(ChatColor.GRAY + "/vornyx property <list|buy> - casas populares e mansões");
            return true;
        }

        if (args[0].equalsIgnoreCase("claim")
                || args[0].equalsIgnoreCase("unclaim")
                || args[0].equalsIgnoreCase("claiminfo")) {
            return handleClaim(sender, args);
        }

        if (args[0].equalsIgnoreCase("daily")) return handleDaily(sender, args);
        if (args[0].equalsIgnoreCase("spawn")) return handleSpawn(sender, args);
        if (args[0].equalsIgnoreCase("setspawn")) return handleSetSpawn(sender, args);
        if (args[0].equalsIgnoreCase("reload")) return handleReload(sender, args);
        if (args[0].equalsIgnoreCase("warp")) return handleWarp(sender, args);
        if (args[0].equalsIgnoreCase("home")) return handleHome(sender, args);
        if (args[0].equalsIgnoreCase("condo")) return handleCondo(sender, args);
        if (args[0].equalsIgnoreCase("property")) return handleProperty(sender, args);

        if (args[0].equalsIgnoreCase("balance") || args[0].equalsIgnoreCase("saldo")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(PREFIX + "Esse comando precisa ser usado por um jogador.");
                return true;
            }
            sender.sendMessage(PREFIX + "Saldo: " + ChatColor.GREEN + format(economy.getBalance(player)));
            return true;
        }

        if (args[0].equalsIgnoreCase("pay")) {
            if (!(sender instanceof Player payer)) {
                sender.sendMessage(PREFIX + "Esse comando precisa ser usado por um jogador.");
                return true;
            }
            if (args.length != 3) {
                sender.sendMessage(PREFIX + "Uso: /vornyx pay <jogador> <valor>");
                return true;
            }
            Player target = Bukkit.getPlayerExact(args[1]);
            double amount = parseAmount(args[2]);
            if (target == null) {
                sender.sendMessage(PREFIX + "Jogador precisa estar online.");
                return true;
            }
            if (target.equals(payer)) {
                sender.sendMessage(PREFIX + "Você não pode transferir para si mesmo.");
                return true;
            }
            if (!validAmount(amount)) {
                sender.sendMessage(PREFIX + "Valor inválido.");
                return true;
            }
            if (!economy.transfer(payer.getUniqueId(), target.getUniqueId(), amount)) {
                sender.sendMessage(PREFIX + "Transferência não concluída: saldo insuficiente ou falha ao salvar.");
                return true;
            }
            payer.sendMessage(PREFIX + "Você enviou " + ChatColor.GREEN + format(amount) + ChatColor.GRAY + " para " + target.getName() + ".");
            target.sendMessage(PREFIX + ChatColor.GREEN + format(amount) + ChatColor.GRAY + " recebido de " + payer.getName() + ".");
            return true;
        }

        if (args[0].equalsIgnoreCase("eco")) {
            if (!sender.hasPermission("vornyx.admin")) {
                sender.sendMessage(PREFIX + ChatColor.RED + "Você não tem permissão.");
                return true;
            }
            if (args.length != 4) {
                sender.sendMessage(PREFIX + "Uso: /vornyx eco <give|take|set> <jogador> <valor>");
                return true;
            }
            OfflinePlayer target = Bukkit.getOfflinePlayer(args[2]);
            double amount = parseAmount(args[3]);
            String operation = args[1].toLowerCase();
            boolean amountValid = operation.equals("set")
                    ? validNonNegativeAmount(amount) : validAmount(amount);
            if (!amountValid) {
                sender.sendMessage(PREFIX + "Valor inválido.");
                return true;
            }
            boolean updated;
            switch (operation) {
                case "give" -> updated = economy.deposit(target.getUniqueId(), amount);
                case "take" -> updated = economy.withdraw(target.getUniqueId(), amount);
                case "set" -> updated = economy.setBalance(target.getUniqueId(), amount);
                default -> {
                    sender.sendMessage(PREFIX + "Use give, take ou set.");
                    return true;
                }
            }
            if (!updated) {
                sender.sendMessage(PREFIX + "Operação não concluída: saldo insuficiente ou falha ao salvar.");
                return true;
            }
            sender.sendMessage(PREFIX + "Saldo de " + target.getName() + " atualizado: " + ChatColor.GREEN + format(economy.getBalance(target)));
            return true;
        }

        sender.sendMessage(PREFIX + "Comando desconhecido. Use /vornyx.");
        return true;
    }

    private boolean handleSpawn(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(PREFIX + "O teleporte para o spawn precisa ser usado por um jogador.");
            return true;
        }
        if (args.length != 1) {
            sender.sendMessage(PREFIX + "Uso: /vx spawn");
            return true;
        }

        Location spawn = warps.getSpawn();
        if (spawn == null || spawn.getWorld() == null) {
            sender.sendMessage(PREFIX + "O spawn ainda não foi configurado pela administração.");
            return true;
        }
        if (!canUseLocation(player, spawn)) {
            sender.sendMessage(PREFIX + ChatColor.RED + "O ponto de spawn está em uma área protegida. Avise a administração.");
            return true;
        }
        if (!player.teleport(spawn)) {
            sender.sendMessage(PREFIX + "Não foi possível teleportar para o spawn.");
            return true;
        }
        sender.sendMessage(PREFIX + ChatColor.GREEN + "Você voltou ao spawn do VORNYX.");
        return true;
    }

    private boolean handleSetSpawn(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player) || !sender.hasPermission("vornyx.admin")) {
            sender.sendMessage(PREFIX + ChatColor.RED + "Somente administradores jogadores podem definir o spawn.");
            return true;
        }
        if (args.length != 1) {
            sender.sendMessage(PREFIX + "Uso: /vx setspawn");
            return true;
        }
        Location spawnLocation = player.getLocation();
        int radius = warps.spawnProtectionRadius();
        Location areaCorner1 = spawnLocation.clone().subtract(radius, 0, radius);
        Location areaCorner2 = spawnLocation.clone().add(radius, 0, radius);
        if (claims.intersects(areaCorner1, areaCorner2)
                || properties.intersectsArea(areaCorner1, areaCorner2)) {
            sender.sendMessage(PREFIX + ChatColor.RED
                    + "O raio de proteção do spawn cruza um terreno, casa ou condomínio já existente.");
            return true;
        }
        if (isProtectedLocation(spawnLocation)) {
            sender.sendMessage(PREFIX + ChatColor.RED + "Defina o spawn em uma área pública, fora de terrenos protegidos.");
            return true;
        }
        if (!warps.setSpawn(spawnLocation)) {
            sender.sendMessage(PREFIX + ChatColor.RED + "Não foi possível salvar o spawn.");
            return true;
        }
        sender.sendMessage(PREFIX + ChatColor.GREEN + "Spawn do VORNYX definido nesta posição.");
        return true;
    }

    private boolean handleWarp(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(PREFIX + "Uso: /vx warp <nome|list|set|remove>");
            return true;
        }

        String action = args[1].toLowerCase(Locale.ROOT);
        if (action.equals("list")) {
            if (args.length != 2) {
                sender.sendMessage(PREFIX + "Uso: /vx warp list");
                return true;
            }
            Set<String> available = warps.listWarps();
            sender.sendMessage(PREFIX + (available.isEmpty()
                    ? "Nenhum warp público cadastrado."
                    : "Warps: " + String.join(", ", available)));
            return true;
        }

        if (action.equals("remove")) {
            if (!sender.hasPermission("vornyx.admin") || args.length != 3) {
                sender.sendMessage(PREFIX + "Uso: /vx warp remove <nome> (admin)");
                return true;
            }
            if (!warps.removeWarp(args[2])) {
                sender.sendMessage(PREFIX + "Warp inexistente ou falha ao salvar.");
                return true;
            }
            sender.sendMessage(PREFIX + ChatColor.GREEN + "Warp removido.");
            return true;
        }

        if (action.equals("set")) {
            if (!sender.hasPermission("vornyx.admin") || args.length != 3) {
                sender.sendMessage(PREFIX + "Uso: /vx warp set <nome> (admin)");
                return true;
            }
            if (!(sender instanceof Player player)) {
                sender.sendMessage(PREFIX + "Um jogador administrador precisa estar na posição do novo warp.");
                return true;
            }
            if (isProtectedLocation(player.getLocation())) {
                sender.sendMessage(PREFIX + ChatColor.RED + "Crie warps em uma área pública, fora de terrenos protegidos.");
                return true;
            }
            if (!warps.setWarp(args[2], player.getLocation())) {
                sender.sendMessage(PREFIX + ChatColor.RED + "Nome inválido/reservado ou falha ao salvar o warp.");
                return true;
            }
            sender.sendMessage(PREFIX + ChatColor.GREEN + "Warp '" + args[2].toLowerCase(Locale.ROOT) + "' salvo.");
            return true;
        }

        if (args.length != 2) {
            sender.sendMessage(PREFIX + "Uso: /vx warp <nome>");
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(PREFIX + "O teleporte para um warp precisa ser usado por um jogador.");
            return true;
        }

        Location destination = warps.getWarp(args[1]);
        if (destination == null || destination.getWorld() == null) {
            sender.sendMessage(PREFIX + "Warp não encontrado ou mundo indisponível.");
            return true;
        }
        if (!canUseLocation(player, destination)) {
            sender.sendMessage(PREFIX + ChatColor.RED + "Esse warp está dentro de uma área protegida.");
            return true;
        }
        if (!player.teleport(destination)) {
            sender.sendMessage(PREFIX + "Não foi possível completar o teleporte.");
            return true;
        }
        sender.sendMessage(PREFIX + ChatColor.GREEN + "Teleportado para '" + args[1] + "'.");
        return true;
    }

    private boolean isProtectedLocation(Location location) {
        return location == null || location.getWorld() == null
                || claims.isClaimed(location.getChunk())
                || properties.propertyAt(location) != null
                || properties.condominiumAt(location) != null;
    }

    private boolean handleReload(CommandSender sender, String[] args) {
        if (!sender.hasPermission("vornyx.admin")) {
            sender.sendMessage(PREFIX + ChatColor.RED + "Você não tem permissão.");
            return true;
        }
        if (args.length != 1) {
            sender.sendMessage(PREFIX + "Uso: /vx reload");
            return true;
        }

        File configFile = new File(getDataFolder(), "config.yml");
        YamlConfiguration candidate = YamlConfiguration.loadConfiguration(configFile);
        double startingBalance = candidate.getDouble("economy.starting-balance", 100.0);
        double dailyReward = candidate.getDouble("economy.daily-reward", 25.0);
        long dailyCooldown = candidate.getLong("economy.daily-cooldown-seconds", 86400L);
        int radius = candidate.getInt("spawn.protection-radius", 32);

        if (!validNonNegativeAmount(startingBalance) || !validAmount(dailyReward)
                || dailyCooldown <= 0L || radius < 0 || radius > 256) {
            sender.sendMessage(PREFIX + ChatColor.RED
                    + "Configuração inválida. Verifique saldo inicial, recompensa, cooldown e raio (0–256).");
            return true;
        }

        Location spawn = warps.getSpawn();
        if (spawn != null && spawn.getWorld() != null && radius > warps.spawnProtectionRadius()) {
            Location corner1 = spawn.clone().subtract(radius, 0, radius);
            Location corner2 = spawn.clone().add(radius, 0, radius);
            if (claims.intersects(corner1, corner2)
                    || properties.intersectsArea(corner1, corner2)) {
                sender.sendMessage(PREFIX + ChatColor.RED
                        + "O novo raio do spawn alcançaria um terreno ou uma propriedade existente. Configuração não recarregada.");
                return true;
            }
        }

        reloadConfig();
        sender.sendMessage(PREFIX + ChatColor.GREEN
                + "Configuração recarregada com segurança. Raio do spawn: "
                + warps.spawnProtectionRadius() + " blocos.");
        return true;
    }

    private boolean handleDaily(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(PREFIX + "A recompensa diária precisa ser resgatada por um jogador.");
            return true;
        }
        if (args.length != 1) {
            sender.sendMessage(PREFIX + "Uso: /vx daily");
            return true;
        }

        double reward = getConfig().getDouble("economy.daily-reward", 25.0);
        long cooldown = getConfig().getLong("economy.daily-cooldown-seconds", 86400L);
        if (!validAmount(reward) || cooldown <= 0) {
            sender.sendMessage(PREFIX + ChatColor.RED
                    + "A recompensa diária está desativada por configuração. Avise a administração.");
            return true;
        }

        long now = System.currentTimeMillis() / 1000L;
        long remaining = economy.dailyCooldownRemaining(player.getUniqueId(), cooldown, now);
        if (remaining > 0L) {
            sender.sendMessage(PREFIX + "Você já resgatou sua recompensa. Volte em "
                    + ChatColor.YELLOW + formatDuration(remaining) + ChatColor.GRAY + ".");
            return true;
        }

        if (!economy.claimDaily(player.getUniqueId(), reward, cooldown, now)) {
            sender.sendMessage(PREFIX + ChatColor.RED
                    + "Não foi possível salvar a recompensa. Tente novamente mais tarde.");
            return true;
        }

        sender.sendMessage(PREFIX + ChatColor.GREEN + "Recompensa diária recebida: "
                + format(reward) + ChatColor.GRAY + " | Saldo: "
                + ChatColor.GREEN + format(economy.getBalance(player)));
        return true;
    }

    private String formatDuration(long seconds) {
        long days = seconds / 86400L;
        long hours = (seconds % 86400L) / 3600L;
        long minutes = (seconds % 3600L + 59L) / 60L;
        if (days > 0) return days + "d " + hours + "h";
        if (hours > 0) return hours + "h " + minutes + "min";
        return Math.max(1L, minutes) + "min";
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!command.getName().equalsIgnoreCase("vornyx")) return List.of();

        boolean admin = sender.hasPermission("vornyx.admin");
        if (args.length == 1) {
            List<String> options = new ArrayList<>(List.of(
                    "balance", "daily", "spawn", "warp", "pay", "home", "claim", "unclaim", "claiminfo",
                    "condo", "property"
            ));
            if (admin) options.addAll(List.of("eco", "setspawn", "reload"));
            return matching(options, args[0]);
        }

        String root = args[0].toLowerCase(Locale.ROOT);
        if (root.equals("pay") && args.length == 2) {
            return matching(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), args[1]);
        }

        if (root.equals("eco") && admin) {
            if (args.length == 2) return matching(List.of("give", "take", "set"), args[1]);
            if (args.length == 3) {
                return matching(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), args[2]);
            }
        }

        if (root.equals("warp")) {
            if (args.length == 2) {
                List<String> options = new ArrayList<>(warps.listWarps());
                options.add("list");
                if (admin) options.addAll(List.of("set", "remove"));
                return matching(options, args[1]);
            }
            if (admin && args.length == 3 && args[1].equalsIgnoreCase("remove")) {
                return matching(new ArrayList<>(warps.listWarps()), args[2]);
            }
        }

        if (root.equals("home") && args.length == 2) {
            return matching(List.of("set", "go", "delete", "list"), args[1]);
        }
        if (root.equals("home") && args.length == 3
                && (args[1].equalsIgnoreCase("go") || args[1].equalsIgnoreCase("delete"))
                && sender instanceof Player player) {
            return matching(homes.list(player.getUniqueId()), args[2]);
        }

        if (root.equals("condo")) {
            if (args.length == 2) {
                List<String> options = new ArrayList<>(List.of("list"));
                if (admin) {
                    options.add("create");
                    options.add("remove");
                }
                return matching(options, args[1]);
            }
            if (admin && args.length == 4 && args[1].equalsIgnoreCase("create")) {
                return matching(List.of("popular", "mansion"), args[3]);
            }
            if (admin && args.length == 3 && args[1].equalsIgnoreCase("remove")) {
                return matching(new ArrayList<>(properties.condominiumIds()), args[2]);
            }
        }

        if (root.equals("property")) {
            if (args.length == 2) {
                List<String> options = new ArrayList<>(List.of("list", "buy"));
                if (admin) options.addAll(List.of("pos1", "pos2", "create", "owner", "remove"));
                return matching(options, args[1]);
            }
            if (args.length == 3 && args[1].equalsIgnoreCase("buy")) {
                return matching(new ArrayList<>(properties.ids()), args[2]);
            }
            if (admin && args.length == 3 && args[1].equalsIgnoreCase("remove")) {
                return matching(new ArrayList<>(properties.ids()), args[2]);
            }
            if (admin && args.length == 4 && args[1].equalsIgnoreCase("create")) {
                return matching(List.of("popular", "mansion"), args[3]);
            }
            if (admin && args.length == 3 && args[1].equalsIgnoreCase("owner")) {
                return matching(new ArrayList<>(properties.ids()), args[2]);
            }
            if (admin && args.length == 4 && args[1].equalsIgnoreCase("owner")) {
                List<String> options = new ArrayList<>(List.of("none"));
                options.addAll(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList());
                return matching(options, args[3]);
            }
        }

        return List.of();
    }

    private List<String> matching(List<String> options, String input) {
        String prefix = input == null ? "" : input.toLowerCase(Locale.ROOT);
        return options.stream()
                .filter(option -> option.toLowerCase(Locale.ROOT).startsWith(prefix))
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    private boolean handleCondo(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(PREFIX + "/vx condo <create|list|remove>");
            return true;
        }

        if (args[1].equalsIgnoreCase("list")) {
            if (properties.condominiumIds().isEmpty()) {
                sender.sendMessage(PREFIX + "Nenhum condomínio cadastrado.");
                return true;
            }
            for (String id : properties.condominiumIds()) {
                sender.sendMessage(ChatColor.YELLOW + id + ChatColor.GRAY + " (" + properties.condominiumType(id) + ")");
            }
            return true;
        }

        if (!sender.hasPermission("vornyx.admin")) {
            sender.sendMessage(PREFIX + ChatColor.RED + "Você não tem permissão.");
            return true;
        }

        if (args[1].equalsIgnoreCase("remove")) {
            if (args.length != 3) {
                sender.sendMessage(PREFIX + "Uso: /vx condo remove <id>");
                return true;
            }
            if (!properties.removeCondominium(args[2])) {
                sender.sendMessage(PREFIX + "Condomínio não encontrado ou ainda possui casas cadastradas.");
            } else {
                sender.sendMessage(PREFIX + ChatColor.GREEN + "Condomínio removido.");
            }
            return true;
        }

        if (!args[1].equalsIgnoreCase("create") || args.length != 4
                || !(sender instanceof Player player)) {
            sender.sendMessage(PREFIX + "Uso: /vx condo create <id> <popular|mansion> (admin)");
            return true;
        }

        String type = args[3].toLowerCase();
        Location[] selection = properties.selection(player.getUniqueId());
        if ((!type.equals("popular") && !type.equals("mansion"))
                || selection == null || selection[0] == null || selection[1] == null) {
            sender.sendMessage(PREFIX + ChatColor.RED + "Marque pos1 e pos2 e escolha popular ou mansion.");
            return true;
        }
        if (claims.intersects(selection[0], selection[1])) {
            sender.sendMessage(PREFIX + ChatColor.RED + "A área do condomínio cruza um lote gratuito protegido.");
            return true;
        }
        if (warps.intersectsArea(selection[0], selection[1])) {
            sender.sendMessage(PREFIX + ChatColor.RED + "A área do condomínio cruza o spawn ou um warp público.");
            return true;
        }
        if (!properties.createCondominium(args[2], type, selection[0], selection[1])) {
            sender.sendMessage(PREFIX + ChatColor.RED + "ID inválido, área sobreposta ou falha ao salvar.");
            return true;
        }
        sender.sendMessage(PREFIX + ChatColor.GREEN + "Condomínio " + args[2] + " criado. Agora cadastre as casas dentro dele.");
        return true;
    }

    private boolean handleProperty(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(PREFIX + "/vx property <pos1|pos2|create|list|buy|owner|remove>");
            return true;
        }

        if (args[1].equalsIgnoreCase("remove")) {
            if (!sender.hasPermission("vornyx.admin") || args.length != 3) {
                sender.sendMessage(PREFIX + "Uso: /vx property remove <id> (admin)");
                return true;
            }
            if (!properties.remove(args[2])) {
                sender.sendMessage(PREFIX + "Propriedade não encontrada ou não foi possível salvar.");
            } else {
                sender.sendMessage(PREFIX + ChatColor.GREEN + "Propriedade removida.");
            }
            return true;
        }

        if (args[1].equalsIgnoreCase("owner")) {
            if (!sender.hasPermission("vornyx.admin") || args.length != 4) {
                sender.sendMessage(PREFIX + "Uso: /vx property owner <id> <jogador|none>");
                return true;
            }
            OfflinePlayer target = args[3].equalsIgnoreCase("none") ? null : Bukkit.getOfflinePlayer(args[3]);
            UUID owner = target == null ? null : target.getUniqueId();
            if (!properties.setOwner(args[2], owner)) {
                sender.sendMessage(PREFIX + "Propriedade não encontrada ou não foi possível salvar.");
            } else {
                sender.sendMessage(PREFIX + ChatColor.GREEN + "Proprietário atualizado.");
            }
            return true;
        }

        if (args[1].equalsIgnoreCase("list")) {
            if (properties.ids().isEmpty()) {
                sender.sendMessage(PREFIX + "Nenhuma propriedade cadastrada.");
                return true;
            }
            for (String id : properties.ids()) {
                UUID owner = properties.owner(id);
                String status = !properties.hasOwnerRecord(id) ? "disponível"
                        : owner == null ? "registro de proprietário inválido (administração)"
                        : "vendida";
                sender.sendMessage(ChatColor.YELLOW + id + ChatColor.GRAY + " (" + properties.type(id)
                        + " / " + properties.condominium(id) + ") " + format(properties.price(id))
                        + " - " + status);
            }
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(PREFIX + "Comando para jogadores.");
            return true;
        }

        if (args[1].equalsIgnoreCase("pos1") || args[1].equalsIgnoreCase("pos2")) {
            if (!player.hasPermission("vornyx.admin")) {
                sender.sendMessage(PREFIX + ChatColor.RED + "Sem permissão.");
                return true;
            }
            properties.setPos(player.getUniqueId(), args[1].equalsIgnoreCase("pos1") ? 0 : 1, player.getLocation());
            sender.sendMessage(PREFIX + ChatColor.GREEN + args[1] + " marcado.");
            return true;
        }

        if (args[1].equalsIgnoreCase("create")) {
            if (!player.hasPermission("vornyx.admin") || args.length != 5) {
                sender.sendMessage(PREFIX + "Uso: /vx property create <id> <popular|mansion> <preço>");
                return true;
            }
            String type = args[3].toLowerCase();
            double price = parseAmount(args[4]);
            Location[] selection = properties.selection(player.getUniqueId());
            if (!type.equals("popular") && !type.equals("mansion")
                    || !validAmount(price) || selection == null
                    || selection[0] == null || selection[1] == null) {
                sender.sendMessage(PREFIX + ChatColor.RED + "Seleção, tipo ou preço inválido.");
                return true;
            }
            if (claims.intersects(selection[0], selection[1])) {
                sender.sendMessage(PREFIX + ChatColor.RED + "A região cruza um lote gratuito já protegido.");
                return true;
            }
            if (warps.intersectsArea(selection[0], selection[1])) {
                sender.sendMessage(PREFIX + ChatColor.RED + "A região cruza o spawn ou um warp público.");
                return true;
            }
            if (!properties.create(args[2], type, price, selection[0], selection[1])) {
                sender.sendMessage(PREFIX + ChatColor.RED + "ID inválido, região sobreposta, condomínio do mesmo tipo ausente ou falha ao salvar.");
                return true;
            }
            sender.sendMessage(PREFIX + ChatColor.GREEN + "Propriedade cadastrada: " + args[2]);
            return true;
        }

        if (args[1].equalsIgnoreCase("buy")) {
            if (args.length != 3) {
                sender.sendMessage(PREFIX + "Uso: /vx property buy <id>");
                return true;
            }
            String id = args[2];
            if (!properties.ids().contains(id)) {
                sender.sendMessage(PREFIX + "Propriedade inexistente.");
                return true;
            }
            if (properties.hasOwnerRecord(id)) {
                sender.sendMessage(PREFIX + "Propriedade já vendida ou com registro de proprietário inválido. Avise a administração.");
                return true;
            }
            double price = properties.price(id);
            if (!validAmount(price)) {
                sender.sendMessage(PREFIX + "Preço da propriedade inválido. Avise a administração.");
                return true;
            }
            String transactionId = economy.beginPropertyPurchase(player.getUniqueId(), id, price);
            if (transactionId == null) {
                sender.sendMessage(PREFIX + "Saldo insuficiente ou não foi possível registrar o pagamento.");
                return true;
            }
            if (!properties.buy(id, player.getUniqueId(), transactionId)) {
                if (economy.rollbackPropertyPurchase(transactionId)) {
                    sender.sendMessage(PREFIX + "Compra falhou; pagamento devolvido.");
                } else {
                    getLogger().severe("FALHA CRITICA: não foi possível concluir o estorno da compra "
                            + id + " do jogador " + player.getUniqueId()
                            + ". O registro ficou salvo para recuperação na próxima inicialização.");
                    sender.sendMessage(PREFIX + ChatColor.RED
                            + "A compra falhou. O estorno está pendente e será tentado novamente ao reiniciar. Avise a administração.");
                }
                return true;
            }
            if (!economy.completePropertyPurchase(transactionId)) {
                getLogger().severe("A compra de " + id + " foi salva, mas o registro de transação "
                        + transactionId + " não pôde ser finalizado. A recuperação será feita na próxima inicialização.");
            }
            sender.sendMessage(PREFIX + ChatColor.GREEN + "Você comprou " + id + "!");
            return true;
        }

        sender.sendMessage(PREFIX + "Subcomando inválido.");
        return true;
    }

    private boolean handleClaim(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(PREFIX + "Este comando precisa ser usado por um jogador.");
            return true;
        }

        if (args.length != 1) {
            sender.sendMessage(PREFIX + "Use /vx claim, /vx unclaim ou /vx claiminfo sem argumentos extras.");
            return true;
        }

        var chunk = player.getLocation().getChunk();
        if (args[0].equalsIgnoreCase("claim")
                && (properties.intersectsChunk(chunk) || warps.intersectsChunk(chunk))) {
            sender.sendMessage(PREFIX + "Este chunk pertence a uma área de moradia ou a um ponto público do servidor.");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "claim" -> {
                int limit = player.hasPermission("vornyx.admin") ? 50 : FREE_PLOT_LIMIT;
                if (!claims.claim(chunk, player.getUniqueId(), limit)) {
                    sender.sendMessage(PREFIX + "Lote ocupado ou limite atingido. Seu limite atual é "
                            + limit + " lote(s) gratuito(s) fixo(s).");
                    return true;
                }
                sender.sendMessage(PREFIX + ChatColor.GREEN + "Seu lote gratuito de 16x16 foi protegido. Não é possível expandi-lo.");
            }
            case "unclaim" -> {
                boolean removed = player.hasPermission("vornyx.admin")
                        ? claims.unclaim(chunk)
                        : claims.unclaim(chunk, player.getUniqueId());
                if (!removed) {
                    sender.sendMessage(PREFIX + "Você não é dono deste lote ou não existe proteção neste chunk.");
                    return true;
                }
                sender.sendMessage(PREFIX + ChatColor.GREEN + "Proteção removida.");
            }
            case "claiminfo" -> {
                if (claims.isClaimed(chunk)) {
                    UUID owner = claims.owner(chunk);
                    if (owner == null) {
                        sender.sendMessage(PREFIX + ChatColor.RED
                                + "A proteção deste lote está com dados inválidos. Avise a administração.");
                    } else {
                        OfflinePlayer offline = Bukkit.getOfflinePlayer(owner);
                        sender.sendMessage(PREFIX + "Dono do lote gratuito: " + ChatColor.YELLOW
                                + (offline.getName() == null ? owner : offline.getName()));
                    }
                } else {
                    String propertyId = properties.propertyAt(player.getLocation());
                    if (propertyId != null) {
                        UUID owner = properties.owner(propertyId);
                        boolean ownerRecord = properties.hasOwnerRecord(propertyId);
                        String status = !ownerRecord ? "disponível para compra"
                                : owner == null ? "registro de proprietário inválido; avise a administração"
                                : "vendida";
                        sender.sendMessage(PREFIX + "Casa " + ChatColor.YELLOW + propertyId
                                + ChatColor.GRAY + " (" + properties.type(propertyId) + ") - " + status);
                        if (owner != null) {
                            OfflinePlayer offline = Bukkit.getOfflinePlayer(owner);
                            sender.sendMessage(PREFIX + "Proprietário: " + ChatColor.YELLOW
                                    + (offline.getName() == null ? owner : offline.getName()));
                        }
                    } else {
                        String condominiumId = properties.condominiumAt(player.getLocation());
                        if (condominiumId != null) {
                            sender.sendMessage(PREFIX + "Área comum protegida do condomínio "
                                    + ChatColor.YELLOW + condominiumId + ChatColor.GRAY
                                    + " (" + properties.condominiumType(condominiumId) + ").");
                        } else {
                            sender.sendMessage(PREFIX + "Este chunk não possui proteção registrada.");
                        }
                    }
                }
            }
            default -> sender.sendMessage(PREFIX + "Comando inválido.");
        }
        return true;
    }

    private boolean canUseLocation(Player player, Location location) {
        if (player == null || location == null || location.getWorld() == null) return false;
        if (player.hasPermission("vornyx.admin")) return true;

        if (claims.isClaimed(location.getChunk())) {
            UUID claimOwner = claims.owner(location.getChunk());
            if (claimOwner == null || !claimOwner.equals(player.getUniqueId())) return false;
        }
        return properties.allowed(player.getUniqueId(), location);
    }

    private boolean handleHome(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(PREFIX + "Esse sistema precisa ser usado por um jogador.");
            return true;
        }
        if (args.length < 2) {
            sender.sendMessage(PREFIX + "Uso: /vornyx home <set|go|delete|list> [nome]");
            return true;
        }

        String action = args[1].toLowerCase();
        int limit = player.hasPermission("vornyx.admin") ? 10 : 3;
        switch (action) {
            case "set" -> {
                if (args.length != 3) {
                    sender.sendMessage(PREFIX + "Uso: /vornyx home set <nome>");
                    return true;
                }
                if (!canUseLocation(player, player.getLocation())) {
                    sender.sendMessage(PREFIX + ChatColor.RED + "Você não pode marcar uma casa dentro de uma área protegida por outra pessoa.");
                    return true;
                }
                if (!homes.set(player.getUniqueId(), args[2].toLowerCase(), player.getLocation(), limit)) {
                    sender.sendMessage(PREFIX + "Nome inválido ou limite de casas atingido (" + limit + ").");
                    return true;
                }
                sender.sendMessage(PREFIX + ChatColor.GREEN + "Casa '" + args[2] + "' salva!");
            }
            case "go" -> {
                if (args.length != 3) {
                    sender.sendMessage(PREFIX + "Uso: /vornyx home go <nome>");
                    return true;
                }
                var location = homes.get(player.getUniqueId(), args[2].toLowerCase());
                if (location == null || location.getWorld() == null) {
                    sender.sendMessage(PREFIX + "Casa não encontrada ou mundo indisponível.");
                    return true;
                }
                if (!canUseLocation(player, location)) {
                    sender.sendMessage(PREFIX + ChatColor.RED + "Você não tem acesso a essa área protegida.");
                    return true;
                }
                if (!player.teleport(location)) {
                    sender.sendMessage(PREFIX + "O teleporte não pôde ser concluído.");
                    return true;
                }
                sender.sendMessage(PREFIX + ChatColor.GREEN + "Você foi teleportado para '" + args[2] + "'.");
            }
            case "delete" -> {
                if (args.length != 3) {
                    sender.sendMessage(PREFIX + "Uso: /vornyx home delete <nome>");
                    return true;
                }
                if (!homes.delete(player.getUniqueId(), args[2].toLowerCase())) {
                    sender.sendMessage(PREFIX + "Casa não encontrada.");
                    return true;
                }
                sender.sendMessage(PREFIX + "Casa removida.");
            }
            case "list" -> {
                var list = homes.list(player.getUniqueId());
                sender.sendMessage(PREFIX + (list.isEmpty() ? "Você não possui casas." : "Casas: " + String.join(", ", list)));
            }
            default -> sender.sendMessage(PREFIX + "Use set, go, delete ou list.");
        }
        return true;
    }

    private double parseAmount(String input) {
        if (input == null || !input.matches("[0-9]+(?:\\.[0-9]{1,2})?")) {
            return Double.NaN;
        }
        try {
            return Double.parseDouble(input);
        } catch (NumberFormatException ignored) {
            return Double.NaN;
        }
    }

    private boolean validAmount(double amount) {
        return Double.isFinite(amount) && amount > 0;
    }

    private boolean validNonNegativeAmount(double amount) {
        return Double.isFinite(amount) && amount >= 0;
    }

    private String format(double amount) {
        return String.format(java.util.Locale.US, "%.2f", amount);
    }
}
