package com.plugin.hardcoresurvival.managers;

import com.plugin.hardcoresurvival.HardcoreSurvival;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class NightManager {

    public enum SpecialNightType {
        NONE,
        EXTRA_MOB,
        BLOOD_MOON,
        PHANTOM_NIGHT
    }

    private final HardcoreSurvival plugin;
    private final Random random;
    private final Map<World, Integer> nightCounters;
    private final Map<World, SpecialNightType> activeSpecialNight;
    private final Map<World, Integer> nightsUntilExtraMob;
    private final Map<World, Integer> nightsUntilBloodMoon;
    private final Map<World, Integer> nightsUntilPhantomNight;
    private BukkitTask nightCheckTask;

    public NightManager(HardcoreSurvival plugin) {
        this.plugin = plugin;
        this.random = new Random();
        this.nightCounters = new HashMap<>();
        this.activeSpecialNight = new HashMap<>();
        this.nightsUntilExtraMob = new HashMap<>();
        this.nightsUntilBloodMoon = new HashMap<>();
        this.nightsUntilPhantomNight = new HashMap<>();
        startNightTracking();
    }

    private void startNightTracking() {
        nightCheckTask = new BukkitRunnable() {
            private final Map<World, Long> lastCheckedTime = new HashMap<>();

            @Override
            public void run() {
                for (World world : Bukkit.getWorlds()) {
                    if (world.getEnvironment() != World.Environment.NORMAL) {
                        continue;
                    }

                    long currentTime = world.getTime();
                    Long lastTime = lastCheckedTime.get(world);

                    if (lastTime == null) {
                        lastCheckedTime.put(world, currentTime);
                        initializeWorldCounters(world);
                        continue;
                    }

                    if (isNightTime(currentTime) && !isNightTime(lastTime)) {
                        onNightStart(world);
                    } else if (!isNightTime(currentTime) && isNightTime(lastTime)) {
                        onNightEnd(world);
                    }

                    lastCheckedTime.put(world, currentTime);
                }
            }
        }.runTaskTimer(plugin, 0L, 100L);
    }

    private void initializeWorldCounters(World world) {
        int initialMin = plugin.getConfig().getInt("nights.initial_min_interval", 0);
        int initialMax = plugin.getConfig().getInt("nights.initial_max_interval", 7);

        int phantomInitialMin = plugin.getConfig().getInt("nights.phantom_night.initial_min_interval", 0);
        int phantomInitialMax = plugin.getConfig().getInt("nights.phantom_night.initial_max_interval", 9);

        int extraMobNights = initialMin + random.nextInt(initialMax - initialMin + 1);
        int bloodMoonNights = initialMin + random.nextInt(initialMax - initialMin + 1);
        int phantomNights = phantomInitialMin + random.nextInt(phantomInitialMax - phantomInitialMin + 1);

        while (extraMobNights == bloodMoonNights && bloodMoonNights > 0) {
            bloodMoonNights = initialMin + random.nextInt(initialMax - initialMin + 1);
        }

        while (phantomNights == extraMobNights || phantomNights == bloodMoonNights) {
            phantomNights = phantomInitialMin + random.nextInt(phantomInitialMax - phantomInitialMin + 1);
        }

        nightsUntilExtraMob.put(world, extraMobNights);
        nightsUntilBloodMoon.put(world, bloodMoonNights);
        nightsUntilPhantomNight.put(world, phantomNights);
    }

    private boolean isNightTime(long time) {
        return time >= 13000 && time < 23000;
    }

    private void onNightStart(World world) {
        if (!nightsUntilExtraMob.containsKey(world)) {
            initializeWorldCounters(world);
        }

        int nightCount = nightCounters.getOrDefault(world, 0) + 1;
        nightCounters.put(world, nightCount);

        int extraMobCounter = nightsUntilExtraMob.get(world);
        int bloodMoonCounter = nightsUntilBloodMoon.get(world);
        int phantomCounter = nightsUntilPhantomNight.get(world);

        SpecialNightType nightType = SpecialNightType.NONE;

        List<SpecialNightType> availableNights = new ArrayList<>();

        if (extraMobCounter <= 0) {
            availableNights.add(SpecialNightType.EXTRA_MOB);
        }
        if (bloodMoonCounter <= 0) {
            availableNights.add(SpecialNightType.BLOOD_MOON);
        }
        if (phantomCounter <= 0) {
            availableNights.add(SpecialNightType.PHANTOM_NIGHT);
        }

        if (!availableNights.isEmpty()) {
            nightType = availableNights.get(random.nextInt(availableNights.size()));
        }

        activeSpecialNight.put(world, nightType);

        if (nightType == SpecialNightType.EXTRA_MOB) {
            announceExtraMobNight(world);
            plugin.getExtraMobManager().startExtraMobNight(world);
            int minNights = plugin.getConfig().getInt("nights.special_night_min_interval", 4);
            int maxNights = plugin.getConfig().getInt("nights.special_night_max_interval", 7);
            nightsUntilExtraMob.put(world, minNights + random.nextInt(maxNights - minNights + 1));
            nightsUntilBloodMoon.put(world, bloodMoonCounter - 1);
            nightsUntilPhantomNight.put(world, phantomCounter - 1);
        } else if (nightType == SpecialNightType.BLOOD_MOON) {
            announceBloodMoon(world);
            plugin.getBloodMoonManager().startBloodMoon(world);
            int minNights = plugin.getConfig().getInt("nights.special_night_min_interval", 4);
            int maxNights = plugin.getConfig().getInt("nights.special_night_max_interval", 7);
            nightsUntilBloodMoon.put(world, minNights + random.nextInt(maxNights - minNights + 1));
            nightsUntilExtraMob.put(world, extraMobCounter - 1);
            nightsUntilPhantomNight.put(world, phantomCounter - 1);
        } else if (nightType == SpecialNightType.PHANTOM_NIGHT) {
            plugin.getPhantomNightManager().startPhantomNight(world);
            int minNights = plugin.getConfig().getInt("nights.phantom_night.min_interval", 7);
            int maxNights = plugin.getConfig().getInt("nights.phantom_night.max_interval", 9);
            nightsUntilPhantomNight.put(world, minNights + random.nextInt(maxNights - minNights + 1));
            nightsUntilExtraMob.put(world, extraMobCounter - 1);
            nightsUntilBloodMoon.put(world, bloodMoonCounter - 1);
        } else {
            nightsUntilExtraMob.put(world, extraMobCounter - 1);
            nightsUntilBloodMoon.put(world, bloodMoonCounter - 1);
            nightsUntilPhantomNight.put(world, phantomCounter - 1);
        }
    }

    private void onNightEnd(World world) {
        SpecialNightType nightType = activeSpecialNight.getOrDefault(world, SpecialNightType.NONE);

        if (nightType == SpecialNightType.BLOOD_MOON) {
            plugin.getBloodMoonManager().endBloodMoon(world);
        } else if (nightType == SpecialNightType.EXTRA_MOB) {
            plugin.getExtraMobManager().endExtraMobNight(world);
        } else if (nightType == SpecialNightType.PHANTOM_NIGHT) {
            plugin.getPhantomNightManager().endPhantomNight(world);
        }

        activeSpecialNight.put(world, SpecialNightType.NONE);
    }

    private void announceExtraMobNight(World world) {
        if (!plugin.getConfig().getBoolean("nights.announcements.enabled", true)) {
            return;
        }

        for (Player player : world.getPlayers()) {
            player.sendTitle(ChatColor.DARK_RED + "" + ChatColor.BOLD + "EXTRA MOB NIGHT", ChatColor.RED + "Danger approaches", 10, 60, 20);

            String soundName = plugin.getConfig().getString("nights.announcements.sound", "ENTITY_WITHER_SPAWN");
            float volume = (float) plugin.getConfig().getDouble("nights.announcements.sound_volume", 1.0);
            float pitch = (float) plugin.getConfig().getDouble("nights.announcements.sound_pitch", 1.0);

            try {
                Sound sound = Sound.valueOf(soundName);
                player.playSound(player.getLocation(), sound, volume, pitch);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Invalid sound: " + soundName);
            }
        }
    }

    private void announceBloodMoon(World world) {
        if (!plugin.getConfig().getBoolean("nights.announcements.enabled", true)) {
            return;
        }

        for (Player player : world.getPlayers()) {
            player.sendTitle(ChatColor.DARK_RED + "" + ChatColor.BOLD + "BLOOD MOON", ChatColor.RED + "Survive the night", 10, 70, 20);

            String soundName = plugin.getConfig().getString("nights.blood_moon.sound", "ENTITY_ENDER_DRAGON_GROWL");
            float volume = (float) plugin.getConfig().getDouble("nights.blood_moon.sound_volume", 1.0);
            float pitch = (float) plugin.getConfig().getDouble("nights.blood_moon.sound_pitch", 0.5);

            try {
                Sound sound = Sound.valueOf(soundName);
                player.playSound(player.getLocation(), sound, volume, pitch);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Invalid sound: " + soundName);
            }
        }
    }

    public boolean isExtraMobNight(World world) {
        return activeSpecialNight.getOrDefault(world, SpecialNightType.NONE) == SpecialNightType.EXTRA_MOB;
    }

    public boolean isBloodMoon(World world) {
        return activeSpecialNight.getOrDefault(world, SpecialNightType.NONE) == SpecialNightType.BLOOD_MOON;
    }

    public boolean isPhantomNight(World world) {
        return activeSpecialNight.getOrDefault(world, SpecialNightType.NONE) == SpecialNightType.PHANTOM_NIGHT;
    }

    public SpecialNightType getActiveSpecialNight(World world) {
        return activeSpecialNight.getOrDefault(world, SpecialNightType.NONE);
    }

    public double getSpawnRateMultiplier(World world) {
        if (isExtraMobNight(world)) {
            return plugin.getConfig().getDouble("nights.extra_mob_night.spawn_rate_multiplier", 1.75);
        } else if (isBloodMoon(world)) {
            return plugin.getConfig().getDouble("nights.blood_moon.spawn_rate_multiplier", 2.5);
        }
        return 1.0;
    }

    public double getZombieReinforcementMultiplier(World world) {
        if (isExtraMobNight(world)) {
            return plugin.getConfig().getDouble("nights.extra_mob_night.zombie_reinforcement_multiplier", 2.0);
        } else if (isBloodMoon(world)) {
            return plugin.getConfig().getDouble("nights.blood_moon.zombie_reinforcement_multiplier", 3.0);
        }
        return 1.0;
    }

    public int getTankZombieBonus(World world) {
        if (isExtraMobNight(world)) {
            return plugin.getConfig().getInt("nights.extra_mob_night.tank_zombie_bonus", 15);
        } else if (isBloodMoon(world)) {
            return plugin.getConfig().getInt("nights.blood_moon.tank_zombie_bonus", 20);
        }
        return 0;
    }

    public int getSpeedZombieBonus(World world) {
        if (isExtraMobNight(world)) {
            return plugin.getConfig().getInt("nights.extra_mob_night.speed_zombie_bonus", 5);
        } else if (isBloodMoon(world)) {
            return plugin.getConfig().getInt("nights.blood_moon.speed_zombie_bonus", 10);
        }
        return 0;
    }

    public int getSkeletonEffectBonus(World world) {
        if (isExtraMobNight(world)) {
            return plugin.getConfig().getInt("nights.extra_mob_night.skeleton_effect_bonus", 5);
        } else if (isBloodMoon(world)) {
            return plugin.getConfig().getInt("nights.blood_moon.skeleton_effect_bonus", 15);
        }
        return 0;
    }

    public double getDetectionRangeMultiplier(World world) {
        if (isExtraMobNight(world)) {
            return plugin.getConfig().getDouble("nights.extra_mob_night.detection_range_multiplier", 1.25);
        } else if (isBloodMoon(world)) {
            return plugin.getConfig().getDouble("nights.blood_moon.detection_range_multiplier", 1.5);
        }
        return 1.0;
    }

    public void shutdown() {
        if (nightCheckTask != null) {
            nightCheckTask.cancel();
        }
    }
}
