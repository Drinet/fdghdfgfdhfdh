package com.antixray.listeners;

import com.antixray.AntiXrayPlugin;
import com.antixray.config.ConfigManager;
import org.bukkit.event.Listener;

public class ChunkPacketListener implements Listener {

    private final AntiXrayPlugin plugin;
    private final ConfigManager configManager;

    public ChunkPacketListener(AntiXrayPlugin plugin) {
        this.plugin = plugin;
        this.configManager = plugin.getConfigManager();
    }

    public void reload() {
    }
}
