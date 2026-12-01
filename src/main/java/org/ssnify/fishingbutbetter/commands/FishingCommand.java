package org.ssnify.fishingbutbetter.commands;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.ssnify.fishingbutbetter.FishingButBetter;
import org.ssnify.fishingbutbetter.baits.BaitType;
import org.ssnify.fishingbutbetter.gui.CreaturesGUI;
import org.ssnify.fishingbutbetter.gui.FishingGUI;
import org.ssnify.fishingbutbetter.gui.FishingLevelGUI;
import org.ssnify.fishingbutbetter.managers.ConfigManager;
import org.ssnify.fishingbutbetter.rods.FishingRodType;
import org.ssnify.fishingbutbetter.seacreature.SeaCreatureDefinition;

public class FishingCommand implements CommandExecutor, TabCompleter {

    private static final List<String> PLAYER_SUBS = List.of("menu", "help", "level", "top", "creatures");
    private final FishingButBetter plugin;
    private final FishingGUI gui;

    public FishingCommand(FishingButBetter plugin) {
        this.plugin = plugin;
        this.gui = new FishingGUI(plugin);
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            this.requirePlayer(sender, p -> this.gui.open(p));
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "help" -> this.sendHelp(sender);
            case "level" -> this.requirePlayer(sender, FishingLevelGUI::open);
            case "top" -> this.handleTop(sender);
            case "creatures" -> this.requirePlayer(sender, CreaturesGUI::open);
            case "reload" -> this.handleReload(sender);
            case "setlevel" -> this.handleSetLevel(sender, args);
            case "addlevel" -> this.handleAddLevel(sender, args);
            case "removelevel" -> this.handleRemoveLevel(sender, args);
            case "addxp" -> this.handleAddXp(sender, args);
            case "removexp" -> this.handleRemoveXp(sender, args);
            case "spawncreature", "summon" -> this.handleSpawnCreature(sender, args);
            case "giverod" -> this.handleGiveRod(sender, args);
            case "givebait" -> this.handleGiveBait(sender, args);
            case "givedrop" -> this.handleGiveDrop(sender, args);
            default -> this.sendHelp(sender);
        }
        return true;
    }

    private void sendHelp(CommandSender s) {
        s.sendMessage(ConfigManager.colorize("&e&l-= FishingButBetter Help =-"));
        s.sendMessage(ConfigManager.colorize("&b/fishing &7\u00bb Open fishing menu"));
        s.sendMessage(ConfigManager.colorize("&b/fishing level &7\u00bb View level progress"));
        s.sendMessage(ConfigManager.colorize("&b/fishing top &7\u00bb Leaderboard"));
        s.sendMessage(ConfigManager.colorize("&b/fishing creatures &7\u00bb Sea creature guide"));
        if (s.hasPermission("fishingbutbetter.admin")) {
            s.sendMessage(ConfigManager.colorize("&c&lAdmin:"));
            s.sendMessage(ConfigManager.colorize("&c/fishing setlevel <player> <level>"));
            s.sendMessage(ConfigManager.colorize("&c/fishing addlevel <player> <amount>"));
            s.sendMessage(ConfigManager.colorize("&c/fishing removelevel <player> <amount>"));
            s.sendMessage(ConfigManager.colorize("&c/fishing addxp <player> <amount>"));
            s.sendMessage(ConfigManager.colorize("&c/fishing removexp <player> <amount>"));
            s.sendMessage(ConfigManager.colorize("&c/fishing spawncreature <creature> [player]"));
            s.sendMessage(ConfigManager.colorize("&c/fishing giverod <rod> [player]"));
            s.sendMessage(ConfigManager.colorize("&c/fishing givebait <bait> [player] [amount]"));
            s.sendMessage(ConfigManager.colorize("&c/fishing givedrop <creature> [player]"));
            s.sendMessage(ConfigManager.colorize("&c/fishing reload"));
        }
    }

    private void handleTop(CommandSender s) {
        s.sendMessage(ConfigManager.colorize("&e&l-= Top Fishers =-"));
        List<Map.Entry<UUID, Integer>> lb = this.plugin.getLevelManager().getLeaderboard();
        if (lb.isEmpty()) {
            s.sendMessage(ConfigManager.colorize("&7No data yet."));
            return;
        }
        for (int i = 0; i < Math.min(10, lb.size()); ++i) {
            Map.Entry<UUID, Integer> entry = lb.get(i);
            OfflinePlayer op = Bukkit.getOfflinePlayer(entry.getKey());
            String name = op.getName() != null ? op.getName() : "???";
            int lvl = this.plugin.getLevelManager().getLevel(entry.getKey());
            s.sendMessage(ConfigManager.colorize("&7#" + (i + 1) + " &b" + name + " &7| Lv &e" + lvl
                    + " &7| &a" + entry.getValue() + " XP"));
        }
    }

    private void handleGiveDrop(CommandSender s, String[] args) {
        if (!s.hasPermission("fishingbutbetter.admin")) {
            this.noPerms(s);
            return;
        }
        if (args.length < 2) {
            s.sendMessage(this.pre() + ConfigManager.colorize(" &cUsage: /fishing givedrop <creature> [player]"));
            return;
        }
        Player target = this.resolveTarget(s, args, 2);
        if (target == null) {
            s.sendMessage(this.pre() + ConfigManager.colorize(" &cSpecify a player."));
            return;
        }
        Optional<SeaCreatureDefinition> defOpt = SeaCreatureDefinition.getById(args[1]);
        if (defOpt.isEmpty()) {
            s.sendMessage(this.pre() + ConfigManager.colorize(" &cUnknown creature: &e" + args[1]));
            return;
        }
        SeaCreatureDefinition def = defOpt.get();
        ItemStack drop = def.createDrop(1);
        target.getInventory().addItem(drop);
        s.sendMessage(this.pre() + ConfigManager.colorize(" &aGave drop from " + def.getDisplayName() + " &ato &e" + target.getName() + "&a."));
        if (!target.equals(s)) {
            target.sendMessage(this.pre() + ConfigManager.colorize(" &aYou received a drop from: " + def.getDisplayName() + "&a!"));
        }
    }

    private void handleReload(CommandSender s) {
        if (!s.hasPermission("fishingbutbetter.admin")) {
            this.noPerms(s);
            return;
        }
        this.plugin.reload();
        s.sendMessage(this.pre() + ConfigManager.colorize(" &aReloaded."));
    }

    private void handleSetLevel(CommandSender s, String[] args) {
        if (!s.hasPermission("fishingbutbetter.admin")) {
            this.noPerms(s);
            return;
        }
        if (args.length < 3) {
            s.sendMessage(ConfigManager.colorize("&cUsage: /fishing setlevel <player> <level>"));
            return;
        }
        Player t = this.resolvePlayer(s, args[1]);
        if (t == null) {
            return;
        }
        int v = this.parseInt(s, args[2]);
        if (v < 0) {
            return;
        }
        this.plugin.getLevelManager().setLevel(t.getUniqueId(), v);
        s.sendMessage(this.pre() + ConfigManager.colorize(" &aSet &e" + t.getName() + "&a to level &e" + v + "&a."));
    }

    private void handleAddLevel(CommandSender s, String[] args) {
        if (!s.hasPermission("fishingbutbetter.admin")) {
            this.noPerms(s);
            return;
        }
        if (args.length < 3) {
            s.sendMessage(ConfigManager.colorize("&cUsage: /fishing addlevel <player> <amount>"));
            return;
        }
        Player t = this.resolvePlayer(s, args[1]);
        if (t == null) {
            return;
        }
        int v = this.parseInt(s, args[2]);
        if (v < 0) {
            return;
        }
        this.plugin.getLevelManager().addLevels(t.getUniqueId(), v);
        s.sendMessage(this.pre() + ConfigManager.colorize(" &aAdded &e" + v + "&a levels to &e" + t.getName() + "&a."));
    }

    private void handleRemoveLevel(CommandSender s, String[] args) {
        if (!s.hasPermission("fishingbutbetter.admin")) {
            this.noPerms(s);
            return;
        }
        if (args.length < 3) {
            s.sendMessage(ConfigManager.colorize("&cUsage: /fishing removelevel <player> <amount>"));
            return;
        }
        Player t = this.resolvePlayer(s, args[1]);
        if (t == null) {
            return;
        }
        int v = this.parseInt(s, args[2]);
        if (v < 0) {
            return;
        }
        this.plugin.getLevelManager().removeLevels(t.getUniqueId(), v);
        s.sendMessage(this.pre() + ConfigManager.colorize(" &aRemoved &e" + v + "&a levels from &e" + t.getName() + "&a."));
    }

    private void handleAddXp(CommandSender s, String[] args) {
        if (!s.hasPermission("fishingbutbetter.admin")) {
            this.noPerms(s);
            return;
        }
        if (args.length < 3) {
            s.sendMessage(ConfigManager.colorize("&cUsage: /fishing addxp <player> <amount>"));
            return;
        }
        Player t = this.resolvePlayer(s, args[1]);
        if (t == null) {
            return;
        }
        int v = this.parseInt(s, args[2]);
        if (v < 0) {
            return;
        }
        this.plugin.getLevelManager().addXp(t.getUniqueId(), v);
        s.sendMessage(this.pre() + ConfigManager.colorize(" &aAdded &e" + v + "&a XP to &e" + t.getName() + "&a."));
    }

    private void handleRemoveXp(CommandSender s, String[] args) {
        if (!s.hasPermission("fishingbutbetter.admin")) {
            this.noPerms(s);
            return;
        }
        if (args.length < 3) {
            s.sendMessage(ConfigManager.colorize("&cUsage: /fishing removexp <player> <amount>"));
            return;
        }
        Player t = this.resolvePlayer(s, args[1]);
        if (t == null) {
            return;
        }
        int v = this.parseInt(s, args[2]);
        if (v < 0) {
            return;
        }
        this.plugin.getLevelManager().removeXp(t.getUniqueId(), v);
        s.sendMessage(this.pre() + ConfigManager.colorize(" &aRemoved &e" + v + "&a XP from &e" + t.getName() + "&a."));
    }

    private void handleSpawnCreature(CommandSender s, String[] args) {
        if (!s.hasPermission("fishingbutbetter.admin")) {
            this.noPerms(s);
            return;
        }
        if (args.length < 2) {
            s.sendMessage(this.pre() + ConfigManager.colorize(" &cUsage: /fishing summon <creature> [player]"));
            return;
        }
        Player target = this.resolveTarget(s, args, 2);
        if (target == null) {
            s.sendMessage(this.pre() + ConfigManager.colorize(" &cSpecify a player."));
            return;
        }
        Optional<SeaCreatureDefinition> defOpt = SeaCreatureDefinition.getById(args[1]);
        if (defOpt.isEmpty()) {
            s.sendMessage(this.pre() + ConfigManager.colorize(" &cUnknown creature: &e" + args[1]));
            return;
        }
        SeaCreatureDefinition def = defOpt.get();
        LivingEntity entity = def.spawn(target.getLocation());
        this.plugin.getSeaCreatureSpawner().registerAdminSpawn(entity, def, target.getUniqueId());
        s.sendMessage(this.pre() + ConfigManager.colorize(" &aSpawned " + def.getDisplayName() + " &aat &e" + target.getName() + "&a."));
        if (!target.equals(s)) {
            target.sendMessage(this.pre() + ConfigManager.colorize(" &cAn admin spawned " + def.getDisplayName() + " &cat your location!"));
        }
    }

    private void handleGiveRod(CommandSender s, String[] args) {
        if (!s.hasPermission("fishingbutbetter.admin")) {
            this.noPerms(s);
            return;
        }
        if (args.length < 2) {
            s.sendMessage(this.pre() + ConfigManager.colorize(" &cUsage: /fishing giverod <rod> [player]"));
            return;
        }
        Player target = this.resolveTarget(s, args, 2);
        if (target == null) {
            s.sendMessage(this.pre() + ConfigManager.colorize(" &cSpecify a player."));
            return;
        }
        FishingRodType rod = FishingRodType.getById(args[1]).orElse(null);
        if (rod == null) {
            s.sendMessage(this.pre() + ConfigManager.colorize(" &cUnknown rod: &e" + args[1]));
            return;
        }
        target.getInventory().addItem(rod.build());
        s.sendMessage(this.pre() + ConfigManager.colorize(" &aGave " + rod.getDisplayName() + " &ato &e" + target.getName() + "&a."));
        if (!target.equals(s)) {
            target.sendMessage(this.pre() + ConfigManager.colorize(" &aYou received: " + rod.getDisplayName() + "&a!"));
        }
    }

    private void handleGiveBait(CommandSender s, String[] args) {
        if (!s.hasPermission("fishingbutbetter.admin")) {
            this.noPerms(s);
            return;
        }
        if (args.length < 2) {
            s.sendMessage(this.pre() + ConfigManager.colorize(" &cUsage: /fishing givebait <bait> [player] [amount]"));
            return;
        }
        Player target = this.resolveTarget(s, args, 2);
        if (target == null) {
            s.sendMessage(this.pre() + ConfigManager.colorize(" &cSpecify a player."));
            return;
        }
        BaitType bait = BaitType.getById(args[1]).orElse(null);
        if (bait == null) {
            s.sendMessage(this.pre() + ConfigManager.colorize(" &cUnknown bait: &e" + args[1]));
            return;
        }
        int amount = 1;
        if (args.length >= 4) {
            int parsed = parseInt(s, args[3]);
            if (parsed > 0) amount = parsed;
        }
        target.getInventory().addItem(bait.build(amount));
        s.sendMessage(this.pre() + ConfigManager.colorize(" &aGave &e" + amount + "x " + bait.getDisplayName() + " &ato &e" + target.getName() + "&a."));
        if (!target.equals(s)) {
            target.sendMessage(this.pre() + ConfigManager.colorize(" &aYou received &e" + amount + "x " + bait.getDisplayName() + "&a!"));
        }
    }

    public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] args) {
        if (args.length == 1) {
            ArrayList<String> subs = new ArrayList<>(PLAYER_SUBS);
            if (s.hasPermission("fishingbutbetter.admin")) {
                subs.addAll(List.of("reload", "setlevel", "addlevel", "removelevel", "addxp", "removexp",
                        "spawncreature", "summon", "giverod", "givebait", "givedrop"));
            }
            return subs.stream().filter(x -> x.startsWith(args[0].toLowerCase())).collect(Collectors.toList());
        }
        if (!s.hasPermission("fishingbutbetter.admin")) {
            return List.of();
        }
        if (args.length == 2) {
            String sub = args[0].toLowerCase();
            if (sub.equals("spawncreature") || sub.equals("summon") || sub.equals("givedrop")) {
                return SeaCreatureDefinition.getAll().stream().map(SeaCreatureDefinition::getId)
                        .filter(n -> n.startsWith(args[1].toLowerCase())).collect(Collectors.toList());
            }
            if (sub.equals("giverod")) {
                return FishingRodType.getAll().stream().map(FishingRodType::getId)
                        .filter(n -> n.startsWith(args[1].toLowerCase())).collect(Collectors.toList());
            }
            if (sub.equals("givebait")) {
                return BaitType.getAll().stream().map(BaitType::getId)
                        .filter(n -> n.startsWith(args[1].toLowerCase())).collect(Collectors.toList());
            }
            return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                    .filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase())).collect(Collectors.toList());
        }
        if (args.length == 3) {
            String sub = args[0].toLowerCase();
            if (sub.equals("spawncreature") || sub.equals("summon") || sub.equals("giverod")
                    || sub.equals("givebait") || sub.equals("givedrop")) {
                return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                        .filter(n -> n.toLowerCase().startsWith(args[2].toLowerCase())).collect(Collectors.toList());
            }
            return List.of("1", "5", "10", "20", "50", "100", "500", "1000");
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("givebait")) {
            return List.of("1", "4", "8", "16", "32", "64");
        }
        return List.of();
    }

    private void requirePlayer(CommandSender s, Consumer<Player> action) {
        if (!(s instanceof Player p)) {
            s.sendMessage(this.pre() + ConfigManager.colorize(" &cOnly players."));
            return;
        }
        action.accept(p);
    }

    /** Resolves the target player from args[nameIndex] if present, otherwise the sender if they're a player. */
    private Player resolveTarget(CommandSender s, String[] args, int nameIndex) {
        if (args.length > nameIndex) {
            return this.resolvePlayer(s, args[nameIndex]);
        }
        return s instanceof Player p ? p : null;
    }

    private String pre() {
        return ConfigManager.colorize("&8[&bFBB&8]");
    }

    private void noPerms(CommandSender s) {
        s.sendMessage(this.pre() + ConfigManager.colorize(" &cNo permission."));
    }

    private Player resolvePlayer(CommandSender s, String name) {
        Player p = Bukkit.getPlayer(name);
        if (p == null) {
            s.sendMessage(this.pre() + ConfigManager.colorize(" &cPlayer not found: " + name));
        }
        return p;
    }

    private int parseInt(CommandSender s, String str) {
        try {
            int v = Integer.parseInt(str);
            if (v < 0) {
                s.sendMessage(this.pre() + ConfigManager.colorize(" &cMust be positive."));
                return -1;
            }
            return v;
        } catch (NumberFormatException e) {
            s.sendMessage(this.pre() + ConfigManager.colorize(" &cNot a number: " + str));
            return -1;
        }
    }
}
