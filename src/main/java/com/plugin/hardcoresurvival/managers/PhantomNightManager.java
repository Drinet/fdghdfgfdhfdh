package com.plugin.hardcoresurvival.managers;

import com.plugin.hardcoresurvival.HardcoreSurvival;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.*;

public class PhantomNightManager {

    private final HardcoreSurvival plugin;
    private final Random random;
    private final Set<UUID> phantomNightPhantoms;
    private final Set<UUID> phantomNightBats;
    private final Set<UUID> phantomCreepers;
    private final Map<World, BukkitTask> phantomSpawnTasks;
    private final Map<World, BukkitTask> batSpawnTasks;
    private final Map<World, BukkitTask> phantomCreeperTasks;
    private final Map<World, BukkitTask> ambientTasks;

    public PhantomNightManager(HardcoreSurvival plugin) {
        this.plugin = plugin;
        this.random = new Random();
        this.phantomNightPhantoms = new HashSet<>();
        this.phantomNightBats = new HashSet<>();
        this.phantomCreepers = new HashSet<>();
        this.phantomSpawnTasks = new HashMap<>();
        this.batSpawnTasks = new HashMap<>();
        this.phantomCreeperTasks = new HashMap<>();
        this.ambientTasks = new HashMap<>();
    }

    public void startPhantomNight(World world) {
        startPhantomSpawning(world);
        startBatSpawning(world);
        startPhantomCreeperSpawning(world);
        startAmbientEffects(world);
    }

    public void endPhantomNight(World world) {
        stopAllSpawning(world);
        stopAmbientEffects(world);
        removeAllPhantomNightMobs(world);
        cleanup();
    }

    private void startPhantomSpawning(World world) {
        if (phantomSpawnTasks.containsKey(world)) {
            return;
        }

        int spawnInterval = plugin.getConfig().getInt("nights.phantom_night.phantom_spawn_interval_ticks", 400);

        BukkitTask task = new BukkitRunnable() {
            @Override
            public void run() {
                if (!plugin.getNightManager().isPhantomNight(world)) {
                    this.cancel();
                    phantomSpawnTasks.remove(world);
                    return;
                }

                for (Player player : world.getPlayers()) {
                    if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) {
                        continue;
                    }

                    int groupSize = plugin.getConfig().getInt("nights.phantom_night.phantom_min_group", 1) +
                                    random.nextInt(plugin.getConfig().getInt("nights.phantom_night.phantom_max_group", 2) -
                                                   plugin.getConfig().getInt("nights.phantom_night.phantom_min_group", 1) + 1);

                    for (int i = 0; i < groupSize; i++) {
                        spawnPhantom(player);
                    }
                }
            }
        }.runTaskTimer(plugin, 100L, spawnInterval);

        phantomSpawnTasks.put(world, task);
    }

    private void startBatSpawning(World world) {
        if (batSpawnTasks.containsKey(world)) {
            return;
        }

        int spawnInterval = plugin.getConfig().getInt("nights.phantom_night.bat_spawn_interval_ticks", 300);

        BukkitTask task = new BukkitRunnable() {
            @Override
            public void run() {
                if (!plugin.getNightManager().isPhantomNight(world)) {
                    this.cancel();
                    batSpawnTasks.remove(world);
                    return;
                }

                for (Player player : world.getPlayers()) {
                    if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) {
                        continue;
                    }

                    int groupSize = plugin.getConfig().getInt("nights.phantom_night.bat_min_group", 4) +
                                    random.nextInt(plugin.getConfig().getInt("nights.phantom_night.bat_max_group", 6) -
                                                   plugin.getConfig().getInt("nights.phantom_night.bat_min_group", 4) + 1);

                    spawnBatHorde(player, groupSize);
                }
            }
        }.runTaskTimer(plugin, 150L, spawnInterval);

        batSpawnTasks.put(world, task);
    }

    private void startPhantomCreeperSpawning(World world) {
        if (phantomCreeperTasks.containsKey(world)) {
            return;
        }

        int spawnInterval = plugin.getConfig().getInt("nights.phantom_night.phantom_creeper_interval_ticks", 600);

        BukkitTask task = new BukkitRunnable() {
            @Override
            public void run() {
                if (!plugin.getNightManager().isPhantomNight(world)) {
                    this.cancel();
                    phantomCreeperTasks.remove(world);
                    return;
                }

                for (Player player : world.getPlayers()) {
                    if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) {
                        continue;
                    }

                    int chance = plugin.getConfig().getInt("nights.phantom_night.phantom_creeper_chance", 40);
                    if (random.nextInt(100) < chance) {
                        boolean behindPlayer = random.nextInt(100) < plugin.getConfig().getInt("nights.phantom_night.phantom_creeper_behind_chance", 70);
                        spawnPhantomCreeper(player, behindPlayer);
                    }
                }
            }
        }.runTaskTimer(plugin, 200L, spawnInterval);

        phantomCreeperTasks.put(world, task);
    }

    private void spawnPhantom(Player player) {
        Location playerLoc = player.getLocation();
        int skyHeight = plugin.getConfig().getInt("nights.phantom_night.phantom_spawn_height", 50);

        double offsetX = (random.nextDouble() - 0.5) * 30;
        double offsetZ = (random.nextDouble() - 0.5) * 30;

        Location spawnLoc = playerLoc.clone().add(offsetX, skyHeight, offsetZ);

        Phantom phantom = (Phantom) player.getWorld().spawnEntity(spawnLoc, EntityType.PHANTOM);

        AttributeInstance maxHealth = phantom.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        if (maxHealth != null) {
            double health = plugin.getConfig().getDouble("nights.phantom_night.phantom_health", 20.0);
            maxHealth.setBaseValue(health);
            phantom.setHealth(health);
        }

        phantom.setTarget(player);
        phantomNightPhantoms.add(phantom.getUniqueId());

        player.getWorld().playSound(spawnLoc, Sound.ENTITY_PHANTOM_AMBIENT, 0.7f, 0.8f);
    }

    private void spawnBatHorde(Player player, int groupSize) {
        Location playerLoc = player.getLocation();

        double spawnDistance = 10 + random.nextDouble() * 10;
        double angle = random.nextDouble() * 2 * Math.PI;

        double x = playerLoc.getX() + Math.cos(angle) * spawnDistance;
        double z = playerLoc.getZ() + Math.sin(angle) * spawnDistance;
        double y = playerLoc.getY() + 3 + random.nextDouble() * 5;

        Location centerLoc = new Location(player.getWorld(), x, y, z);

        for (int i = 0; i < groupSize; i++) {
            double offsetX = (random.nextDouble() - 0.5) * 3;
            double offsetY = (random.nextDouble() - 0.5) * 2;
            double offsetZ = (random.nextDouble() - 0.5) * 3;

            Location batLoc = centerLoc.clone().add(offsetX, offsetY, offsetZ);

            Bat bat = (Bat) player.getWorld().spawnEntity(batLoc, EntityType.BAT);
            phantomNightBats.add(bat.getUniqueId());

            makeAggressiveBat(bat, player);
        }

        player.getWorld().playSound(centerLoc, Sound.ENTITY_BAT_AMBIENT, 1.0f, 0.9f);
        player.getWorld().playSound(centerLoc, Sound.ENTITY_BAT_LOOP, 0.8f, 1.0f);
    }

    private void makeAggressiveBat(Bat bat, Player player) {
        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (!bat.isValid() || bat.isDead() || !plugin.getNightManager().isPhantomNight(bat.getWorld())) {
                    this.cancel();
                    phantomNightBats.remove(bat.getUniqueId());
                    return;
                }

                if (ticks++ > 600) {
                    bat.remove();
                    phantomNightBats.remove(bat.getUniqueId());
                    this.cancel();
                    return;
                }

                Player nearestPlayer = null;
                double nearestDistance = Double.MAX_VALUE;

                for (Entity entity : bat.getNearbyEntities(16, 16, 16)) {
                    if (entity instanceof Player) {
                        Player p = (Player) entity;
                        if (p.getGameMode() != GameMode.CREATIVE && p.getGameMode() != GameMode.SPECTATOR) {
                            double distance = entity.getLocation().distance(bat.getLocation());
                            if (distance < nearestDistance) {
                                nearestDistance = distance;
                                nearestPlayer = p;
                            }
                        }
                    }
                }

                if (nearestPlayer != null && nearestDistance < 16) {
                    Vector direction = nearestPlayer.getEyeLocation().toVector().subtract(bat.getLocation().toVector()).normalize();
                    bat.setVelocity(direction.multiply(0.4));

                    if (nearestDistance < 1.5 && random.nextInt(100) < 30) {
                        double damage = plugin.getConfig().getDouble("nights.phantom_night.bat_damage", 2.0);
                        nearestPlayer.damage(damage);
                        bat.getWorld().playSound(bat.getLocation(), Sound.ENTITY_BAT_HURT, 1.0f, 1.2f);
                    }
                }

                if (random.nextInt(100) < 5) {
                    bat.getWorld().playSound(bat.getLocation(), Sound.ENTITY_BAT_AMBIENT, 0.6f, 0.9f + random.nextFloat() * 0.2f);
                }
            }
        }.runTaskTimer(plugin, 0L, 5L);
    }

    private void spawnPhantomCreeper(Player player, boolean behindPlayer) {
        Location playerLoc = player.getLocation();
        Location spawnLoc;

        if (behindPlayer) {
            Vector behind = playerLoc.getDirection().multiply(-2);
            spawnLoc = playerLoc.clone().add(behind);
            spawnLoc.setY(playerLoc.getY());
        } else {
            double angle = random.nextDouble() * 2 * Math.PI;
            double distance = 8 + random.nextDouble() * 8;

            double x = playerLoc.getX() + Math.cos(angle) * distance;
            double z = playerLoc.getZ() + Math.sin(angle) * distance;

            spawnLoc = new Location(player.getWorld(), x, playerLoc.getY(), z);
        }

        spawnLoc.setY(player.getWorld().getHighestBlockYAt(spawnLoc) + 1);

        Creeper creeper = (Creeper) player.getWorld().spawnEntity(spawnLoc, EntityType.CREEPER);
        creeper.setCustomNameVisible(false);
        creeper.setExplosionRadius(0);
        creeper.setPowered(false);

        phantomCreepers.add(creeper.getUniqueId());

        new BukkitRunnable() {
            int checkTicks = 0;

            @Override
            public void run() {
                if (!creeper.isValid() || creeper.isDead()) {
                    phantomCreepers.remove(creeper.getUniqueId());
                    this.cancel();
                    return;
                }

                if (checkTicks++ > 300) {
                    creeper.getWorld().playSound(creeper.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 1.5f);
                    creeper.getWorld().spawnParticle(Particle.PORTAL, creeper.getLocation(), 30, 0.5, 0.5, 0.5, 0.3);
                    creeper.remove();
                    phantomCreepers.remove(creeper.getUniqueId());
                    this.cancel();
                    return;
                }

                Player nearestPlayer = null;
                double nearestDistance = Double.MAX_VALUE;

                for (Entity entity : creeper.getNearbyEntities(4, 4, 4)) {
                    if (entity instanceof Player) {
                        double distance = entity.getLocation().distance(creeper.getLocation());
                        if (distance < nearestDistance) {
                            nearestDistance = distance;
                            nearestPlayer = (Player) entity;
                        }
                    }
                }

                if (nearestPlayer != null && nearestDistance < 2.5) {
                    Location loc = creeper.getLocation();
                    creeper.getWorld().playSound(loc, Sound.ENTITY_CREEPER_PRIMED, 1.2f, 1.0f);
                    creeper.getWorld().spawnParticle(Particle.SMOKE, loc, 40, 0.5, 0.5, 0.5, 0.05);

                    new BukkitRunnable() {
                        @Override
                        public void run() {
                            if (creeper.isValid()) {
                                creeper.getWorld().playSound(creeper.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.5f);
                                creeper.getWorld().spawnParticle(Particle.PORTAL, creeper.getLocation(), 50, 0.5, 0.5, 0.5, 0.5);
                                creeper.remove();
                            }
                            phantomCreepers.remove(creeper.getUniqueId());
                        }
                    }.runTaskLater(plugin, 30L);

                    this.cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 5L);
    }

    private void startAmbientEffects(World world) {
        if (!plugin.getConfig().getBoolean("nights.ambient_music.enabled", true)) {
            return;
        }

        if (ambientTasks.containsKey(world)) {
            return;
        }

        BukkitTask task = new BukkitRunnable() {
            @Override
            public void run() {
                if (!plugin.getNightManager().isPhantomNight(world)) {
                    this.cancel();
                    ambientTasks.remove(world);
                    return;
                }

                for (Player player : world.getPlayers()) {
                    if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) {
                        continue;
                    }

                    String musicName = plugin.getConfig().getString("nights.ambient_music.phantom_night_music", "MUSIC_DISC_13");
                    float volume = (float) plugin.getConfig().getDouble("nights.ambient_music.volume", 0.3);

                    try {
                        Sound music = Sound.valueOf(musicName);
                        player.playSound(player.getLocation(), music, volume, 0.9f);
                    } catch (IllegalArgumentException e) {
                        plugin.getLogger().warning("Invalid music: " + musicName);
                    }

                    if (random.nextInt(100) < 30) {
                        player.playSound(player.getLocation(), Sound.ENTITY_PHANTOM_SWOOP, 0.4f, 0.8f);
                    }

                    if (random.nextInt(100) < 25) {
                        player.playSound(player.getLocation(), Sound.ENTITY_BAT_LOOP, 0.3f, 0.9f);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 100L);

        ambientTasks.put(world, task);
    }

    private void stopAmbientEffects(World world) {
        if (ambientTasks.containsKey(world)) {
            ambientTasks.get(world).cancel();
            ambientTasks.remove(world);
        }

        for (Player player : world.getPlayers()) {
            player.stopSound(Sound.MUSIC_DISC_13);
        }
    }

    private void stopAllSpawning(World world) {
        if (phantomSpawnTasks.containsKey(world)) {
            phantomSpawnTasks.get(world).cancel();
            phantomSpawnTasks.remove(world);
        }

        if (batSpawnTasks.containsKey(world)) {
            batSpawnTasks.get(world).cancel();
            batSpawnTasks.remove(world);
        }

        if (phantomCreeperTasks.containsKey(world)) {
            phantomCreeperTasks.get(world).cancel();
            phantomCreeperTasks.remove(world);
        }
    }

    private void removeAllPhantomNightMobs(World world) {
        for (Entity entity : world.getEntities()) {
            UUID uuid = entity.getUniqueId();
            if (phantomNightPhantoms.contains(uuid) || phantomNightBats.contains(uuid) || phantomCreepers.contains(uuid)) {
                entity.remove();
            }
        }
    }

    private void cleanup() {
        phantomNightPhantoms.clear();
        phantomNightBats.clear();
        phantomCreepers.clear();
    }

    public boolean isPhantomCreeper(UUID uuid) {
        return phantomCreepers.contains(uuid);
    }

    public void shutdown() {
        for (BukkitTask task : phantomSpawnTasks.values()) {
            task.cancel();
        }
        for (BukkitTask task : batSpawnTasks.values()) {
            task.cancel();
        }
        for (BukkitTask task : phantomCreeperTasks.values()) {
            task.cancel();
        }
        for (BukkitTask task : ambientTasks.values()) {
            task.cancel();
        }
        phantomSpawnTasks.clear();
        batSpawnTasks.clear();
        phantomCreeperTasks.clear();
        ambientTasks.clear();
        cleanup();
    }
}
