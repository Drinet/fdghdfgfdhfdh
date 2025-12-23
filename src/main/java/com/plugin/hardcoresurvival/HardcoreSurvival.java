package com.plugin.hardcoresurvival;

import com.plugin.hardcoresurvival.listeners.BloodMoonListener;
import com.plugin.hardcoresurvival.listeners.MobSpawnListener;
import com.plugin.hardcoresurvival.listeners.ProjectileHitListener;
import com.plugin.hardcoresurvival.listeners.SleepListener;
import com.plugin.hardcoresurvival.managers.BloodMoonManager;
import com.plugin.hardcoresurvival.managers.ExtraMobManager;
import com.plugin.hardcoresurvival.managers.NightManager;
import com.plugin.hardcoresurvival.managers.PhantomNightManager;
import com.plugin.hardcoresurvival.managers.SkeletonManager;
import com.plugin.hardcoresurvival.managers.ZombieManager;
import org.bukkit.plugin.java.JavaPlugin;

public class HardcoreSurvival extends JavaPlugin {

    private static HardcoreSurvival instance;
    private NightManager nightManager;
    private ZombieManager zombieManager;
    private SkeletonManager skeletonManager;
    private BloodMoonManager bloodMoonManager;
    private ExtraMobManager extraMobManager;
    private PhantomNightManager phantomNightManager;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();

        nightManager = new NightManager(this);
        zombieManager = new ZombieManager(this);
        skeletonManager = new SkeletonManager(this);
        bloodMoonManager = new BloodMoonManager(this);
        extraMobManager = new ExtraMobManager(this);
        phantomNightManager = new PhantomNightManager(this);

        getServer().getPluginManager().registerEvents(new MobSpawnListener(this), this);
        getServer().getPluginManager().registerEvents(new ProjectileHitListener(this), this);
        getServer().getPluginManager().registerEvents(new SleepListener(this), this);
        getServer().getPluginManager().registerEvents(new BloodMoonListener(this), this);

        getLogger().info("HardcoreSurvival has been enabled!");
    }

    @Override
    public void onDisable() {
        if (nightManager != null) {
            nightManager.shutdown();
        }
        if (bloodMoonManager != null) {
            bloodMoonManager.shutdown();
        }
        if (extraMobManager != null) {
            extraMobManager.shutdown();
        }
        if (phantomNightManager != null) {
            phantomNightManager.shutdown();
        }
        getLogger().info("HardcoreSurvival has been disabled!");
    }

    public static HardcoreSurvival getInstance() {
        return instance;
    }

    public NightManager getNightManager() {
        return nightManager;
    }

    public ZombieManager getZombieManager() {
        return zombieManager;
    }

    public SkeletonManager getSkeletonManager() {
        return skeletonManager;
    }

    public BloodMoonManager getBloodMoonManager() {
        return bloodMoonManager;
    }

    public ExtraMobManager getExtraMobManager() {
        return extraMobManager;
    }

    public PhantomNightManager getPhantomNightManager() {
        return phantomNightManager;
    }
}
