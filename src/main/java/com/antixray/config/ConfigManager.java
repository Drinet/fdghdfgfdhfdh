package com.antixray.config;

import com.antixray.AntiXrayPlugin;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ConfigManager {

    private final AntiXrayPlugin plugin;
    private boolean enabled;
    private Set<Material> protectedOres;

    public ConfigManager(AntiXrayPlugin plugin) {
        this.plugin = plugin;
        this.protectedOres = new HashSet<>();
    }

    public void loadConfig() {
        FileConfiguration config = plugin.getConfig();

        enabled = config.getBoolean("enabled", true);

        protectedOres.clear();
        List<String> protectedOresList = config.getStringList("protected-ores");
        for (String blockName : protectedOresList) {
            try {
                Material material = Material.valueOf(blockName.toUpperCase());
                protectedOres.add(material);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Invalid material in protected-ores: " + blockName);
            }
        }

        plugin.getLogger().info("Loaded " + protectedOres.size() + " protected ore types");
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Set<Material> getProtectedOres() {
        return protectedOres;
    }

    public boolean isProtectedOre(Material material) {
        return protectedOres.contains(material);
    }
}
