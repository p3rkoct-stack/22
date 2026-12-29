package com.supercool.abilities;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

public class Commands implements TabExecutor {
    private final SuperAbilities plugin;

    public Commands(SuperAbilities plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("ability")) {
            // /ability 1-3 uses a power directly (handy for keybind mods).
            if (!(sender instanceof Player p) || args.length != 1) return false;
            Kit kit = plugin.kit(p);
            if (kit == null) return true;
            List<Integer> shown = plugin.formPowers(p, kit);
            try {
                int n = Integer.parseInt(args[0]) - 1;
                if (n >= 0 && n < shown.size()) plugin.cast(p, shown.get(n));
            } catch (NumberFormatException e) {
                return false;
            }
            return true;
        }

        if (args.length == 0) {
            if (sender instanceof Player p) Menu.open(plugin, p);
            return true;
        }
        if (!sender.hasPermission("superabilities.admin")) {
            sender.sendMessage("§cYou don't have permission.");
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "admin" -> {
                if (sender instanceof Player p) Menu.openAdmin(plugin, p);
            }
            case "set" -> {
                Player target = args.length == 3 ? Bukkit.getPlayerExact(args[1]) : null;
                Kit kit = args.length == 3 ? plugin.kitById(args[2]) : null;
                if (target == null || kit == null) {
                    sender.sendMessage("Usage: /abilities set <online player> <ability>");
                } else {
                    plugin.setKit(target, kit);
                    sender.sendMessage(target.getName() + " is now " + kit.name);
                }
            }
            case "setkills" -> {
                Player target = args.length == 3 ? Bukkit.getPlayerExact(args[1]) : null;
                Kit kit = target == null ? null : plugin.kit(target);
                if (kit == null) {
                    sender.sendMessage("Usage: /abilities setkills <online player> <number>");
                    return true;
                }
                try {
                    int lowest = plugin.getConfig().getInt("ban-at-score", -3) + 1;
                    int kills = Math.max(lowest, Math.min(plugin.maxScore(kit), Integer.parseInt(args[2])));
                    plugin.data(target).score = kills;
                    plugin.save();
                    sender.sendMessage(target.getName() + " now has " + kills + " kills.");
                } catch (NumberFormatException e) {
                    sender.sendMessage("That isn't a whole number.");
                }
            }
            case "resetcooldowns" -> {
                Player target = args.length == 2 ? Bukkit.getPlayerExact(args[1])
                        : args.length == 1 && sender instanceof Player self ? self : null;
                if (target == null) {
                    sender.sendMessage("Usage: /abilities resetcooldowns [online player]");
                } else {
                    plugin.resetAllCooldowns(target);
                    sender.sendMessage("Cooldowns reset for " + target.getName() + ".");
                }
            }
            case "revive" -> {
                UUID id = args.length == 2 ? plugin.findByName(args[1]) : null;
                if (id == null) {
                    sender.sendMessage("Usage: /abilities revive <player>");
                } else {
                    plugin.data(id).banned = false;
                    plugin.data(id).score = 0;
                    plugin.save();
                    sender.sendMessage(args[1] + " has been revived.");
                }
            }
            case "reload" -> {
                plugin.reloadConfig();
                sender.sendMessage("Config reloaded.");
            }
            default -> sender.sendMessage("Usage: /abilities [admin|set|setkills|resetcooldowns|revive|reload]");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("superabilities.admin")) return List.of();
        if (args.length == 1) return List.of("admin", "set", "setkills", "resetcooldowns", "revive", "reload").stream()
                .filter(s -> s.startsWith(args[0].toLowerCase())).toList();
        if (args.length == 3 && args[0].equalsIgnoreCase("set")) {
            return plugin.kits().stream().map(k -> k.id).filter(s -> s.startsWith(args[2].toLowerCase())).toList();
        }
        return null;
    }
}
