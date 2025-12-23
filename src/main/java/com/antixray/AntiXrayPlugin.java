package com.antixray;

import org.bukkit.plugin.java.JavaPlugin;
import com.antixray.config.ConfigManager;
import com.antixray.listeners.ChunkPacketListener;
import com.antixray.commands.AntiXrayCommand;

public class AntiXrayPlugin extends JavaPlugin {

    private static AntiXrayPlugin instance;
    private ConfigManager configManager;
    private ChunkPacketListener chunkPacketListener;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();

        configManager = new ConfigManager(this);
        configManager.loadConfig();

        if (getConfig().getBoolean("enabled", true)) {
            chunkPacketListener = new ChunkPacketListener(this);
            getServer().getPluginManager().registerEvents(chunkPacketListener, this);

            getLogger().info("Anti-Xray monitoring enabled!");
            getLogger().info("Protected ore types: " + configManager.getProtectedOres().size());
            getLogger().info("Note: Enable Paper's anti-xray in paper-global.yml for full protection");
        } else {
            getLogger().warning("Anti-Xray plugin is disabled in config!");
        }

        getCommand("antixray").setExecutor(new AntiXrayCommand(this));

        getLogger().info("AntiXray plugin has been loaded!");
    }

    @Override
    public void onDisable() {
        getLogger().info("AntiXray plugin has been disabled!");
    }

    public static AntiXrayPlugin getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public ChunkPacketListener getChunkPacketListener() {
        return chunkPacketListener;
    }

    public void reload() {
        reloadConfig();
        configManager.loadConfig();

        if (chunkPacketListener != null) {
            chunkPacketListener.reload();
        }

        getLogger().info("Configuration reloaded!");
    }
}
