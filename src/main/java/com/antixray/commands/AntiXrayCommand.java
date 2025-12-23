package com.antixray.commands;

import com.antixray.AntiXrayPlugin;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class AntiXrayCommand implements CommandExecutor {

    private final AntiXrayPlugin plugin;

    public AntiXrayCommand(AntiXrayPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("antixray.admin")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to use this command!");
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload":
                plugin.reload();
                sender.sendMessage(ChatColor.GREEN + "AntiXray configuration reloaded!");
                break;

            case "status":
                sendStatus(sender);
                break;

            default:
                sendHelp(sender);
                break;
        }

        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "=== AntiXray Commands ===");
        sender.sendMessage(ChatColor.YELLOW + "/antixray reload" + ChatColor.WHITE + " - Reload configuration");
        sender.sendMessage(ChatColor.YELLOW + "/antixray status" + ChatColor.WHITE + " - View plugin status");
    }

    private void sendStatus(CommandSender sender) {
        boolean enabled = plugin.getConfig().getBoolean("enabled", true);
        int protectedOres = plugin.getConfigManager().getProtectedOres().size();

        sender.sendMessage(ChatColor.GOLD + "=== AntiXray Status ===");
        sender.sendMessage(ChatColor.YELLOW + "Plugin Status: " + ChatColor.WHITE + (enabled ? ChatColor.GREEN + "Enabled" : ChatColor.RED + "Disabled"));
        sender.sendMessage(ChatColor.YELLOW + "Protected Ore Types: " + ChatColor.WHITE + protectedOres);
        sender.sendMessage("");
        sender.sendMessage(ChatColor.YELLOW + "Note: " + ChatColor.WHITE + "Enable Paper's anti-xray in paper-global.yml for full protection:");
        sender.sendMessage(ChatColor.GRAY + "  anticheat.anti-xray.enabled: true");
    }
}
