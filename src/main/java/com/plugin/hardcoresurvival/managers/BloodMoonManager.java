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

import java.util.*;

public class BloodMoonManager {

    private final HardcoreSurvival plugin;
    private final Random random;
    private final Set<UUID> bloodMoonZombies;
    private final Set<UUID> bloodMoonSkeletons;
    private final Set<UUID> bloodMoonSpiders;
    private final Set<UUID> bloodMoonCreepers;
    private final Set<UUID> fakeCreepers;
    private final Set<UUID> bloodMoonBrutes;
    private final Map<World, BukkitTask> spawnTasks;
    private final Map<World, BukkitTask> skyMobTasks;
    private final Map<World, BukkitTask> ambientTasks;
    private final Map<World, Integer> brutesKilled;
    private final Map<World, Long> bloodMoonStartTime;

    public BloodMoonManager(HardcoreSurvival plugin) {
        this.plugin = plugin;
        this.random = new Random();
        this.bloodMoonZombies = new HashSet<>();
        this.bloodMoonSkeletons = new HashSet<>();
        this.bloodMoonSpiders = new HashSet<>();
        this.bloodMoonCreepers = new HashSet<>();
        this.fakeCreepers = new HashSet<>();
        this.bloodMoonBrutes = new HashSet<>();
        this.spawnTasks = new HashMap<>();
        this.skyMobTasks = new HashMap<>();
        this.ambientTasks = new HashMap<>();
        this.brutesKilled = new HashMap<>();
        this.bloodMoonStartTime = new HashMap<>();
    }

    public void startBloodMoon(World world) {
        brutesKilled.put(world, 0);
        bloodMoonStartTime.put(world, System.currentTimeMillis());
        startExtraSpawning(world);
        startSkyMobSpawning(world);
        startAmbientEffects(world);
        startBloodMoonMonitor(world);
    }

    public void endBloodMoon(World world) {
        stopSpawning(world);
        stopAmbientEffects(world);
        removeAllBloodMoonMobs(world);
        giveRewards(world);
        brutesKilled.remove(world);
        bloodMoonStartTime.remove(world);
        cleanup();
    }

    private void startExtraSpawning(World world) {
        if (spawnTasks.containsKey(world)) {
            return;
        }

        int spawnInterval = plugin.getConfig().getInt("nights.blood_moon.spawn_interval_ticks", 40);

        BukkitTask task = new BukkitRunnable() {
            @Override
            public void run() {
                if (!plugin.getNightManager().isBloodMoon(world)) {
                    this.cancel();
                    spawnTasks.remove(world);
                    return;
                }

                for (Player player : world.getPlayers()) {
                    if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) {
                        continue;
                    }

                    int spawnAttempts = plugin.getConfig().getInt("nights.blood_moon.spawn_attempts_per_player", 3);

                    for (int i = 0; i < spawnAttempts; i++) {
                        trySpawnNearPlayer(player);
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, spawnInterval);

        spawnTasks.put(world, task);
    }

    private void startSkyMobSpawning(World world) {
        if (skyMobTasks.containsKey(world)) {
            return;
        }

        int skySpawnInterval = plugin.getConfig().getInt("nights.blood_moon.sky_mob_interval_ticks", 200);

        BukkitTask task = new BukkitRunnable() {
            @Override
            public void run() {
                if (!plugin.getNightManager().isBloodMoon(world)) {
                    this.cancel();
                    skyMobTasks.remove(world);
                    return;
                }

                for (Player player : world.getPlayers()) {
                    if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) {
                        continue;
                    }

                    if (random.nextInt(100) < plugin.getConfig().getInt("nights.blood_moon.sky_mob_chance", 60)) {
                        spawnSkyMob(player);
                    }
                }
            }
        }.runTaskTimer(plugin, 100L, skySpawnInterval);

        skyMobTasks.put(world, task);
    }

    private void trySpawnNearPlayer(Player player) {
        int minDistance = plugin.getConfig().getInt("nights.blood_moon.min_spawn_distance", 16);
        int maxDistance = plugin.getConfig().getInt("nights.blood_moon.max_spawn_distance", 32);
        int maxLightLevel = plugin.getConfig().getInt("nights.blood_moon.max_spawn_light_level", 7);

        Location playerLoc = player.getLocation();
        double angle = random.nextDouble() * 2 * Math.PI;
        double distance = minDistance + random.nextDouble() * (maxDistance - minDistance);

        double x = playerLoc.getX() + Math.cos(angle) * distance;
        double z = playerLoc.getZ() + Math.sin(angle) * distance;
        double y = playerLoc.getY();

        Location spawnLoc = new Location(player.getWorld(), x, y, z);
        spawnLoc.setY(player.getWorld().getHighestBlockYAt(spawnLoc) + 1);

        if (spawnLoc.getBlock().getLightLevel() > maxLightLevel && random.nextInt(100) >= plugin.getConfig().getInt("nights.blood_moon.ignore_light_chance", 40)) {
            return;
        }

        spawnBloodMob(spawnLoc);
    }

    private void spawnSkyMob(Player player) {
        Location playerLoc = player.getLocation();
        int skyHeight = plugin.getConfig().getInt("nights.blood_moon.sky_spawn_height", 40);

        double offsetX = (random.nextDouble() - 0.5) * 20;
        double offsetZ = (random.nextDouble() - 0.5) * 20;

        Location spawnLoc = playerLoc.clone().add(offsetX, skyHeight, offsetZ);

        Entity mob = spawnBloodMob(spawnLoc);
        if (mob != null) {
            mob.setFallDistance(0);
            if (mob instanceof LivingEntity) {
                ((LivingEntity) mob).addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 100, 0));
            }
        }
    }

    private Entity spawnBloodMob(Location location) {
        int roll = random.nextInt(100);
        int zombieChance = plugin.getConfig().getInt("nights.blood_moon.mob_chances.zombie", 30);
        int skeletonChance = plugin.getConfig().getInt("nights.blood_moon.mob_chances.skeleton", 20);
        int spiderChance = plugin.getConfig().getInt("nights.blood_moon.mob_chances.spider", 10);
        int fakeChance = plugin.getConfig().getInt("nights.blood_moon.mob_chances.fake_creeper", 30);
        int creeperChance = plugin.getConfig().getInt("nights.blood_moon.mob_chances.creeper", 5);
        int bruteChance = plugin.getConfig().getInt("nights.blood_moon.mob_chances.brute", 5);

        if (roll < zombieChance) {
            return spawnBloodZombie(location);
        } else if (roll < zombieChance + skeletonChance) {
            return spawnBloodSkeleton(location);
        } else if (roll < zombieChance + skeletonChance + spiderChance) {
            return spawnBloodSpider(location);
        } else if (roll < zombieChance + skeletonChance + spiderChance + fakeChance) {
            return spawnFakeCreeper(location);
        } else if (roll < zombieChance + skeletonChance + spiderChance + fakeChance + creeperChance) {
            return spawnBloodCreeper(location);
        } else {
            return spawnBrute(location);
        }
    }

    private Entity spawnBloodZombie(Location location) {
        Zombie zombie = (Zombie) location.getWorld().spawnEntity(location, EntityType.ZOMBIE);

        AttributeInstance maxHealth = zombie.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        if (maxHealth != null) {
            double health = plugin.getConfig().getDouble("nights.blood_moon.blood_zombie.health", 25.0);
            maxHealth.setBaseValue(health);
            zombie.setHealth(health);
        }

        AttributeInstance movementSpeed = zombie.getAttribute(Attribute.GENERIC_MOVEMENT_SPEED);
        if (movementSpeed != null) {
            double speedMultiplier = plugin.getConfig().getDouble("nights.blood_moon.blood_zombie.speed_multiplier", 1.3);
            movementSpeed.setBaseValue(movementSpeed.getBaseValue() * speedMultiplier);
        }

        AttributeInstance attackDamage = zombie.getAttribute(Attribute.GENERIC_ATTACK_DAMAGE);
        if (attackDamage != null) {
            double damageMultiplier = plugin.getConfig().getDouble("nights.blood_moon.blood_zombie.damage_multiplier", 1.4);
            attackDamage.setBaseValue(attackDamage.getBaseValue() * damageMultiplier);
        }

        zombie.setCustomName(ChatColor.DARK_RED + "Blood Zombie");
        zombie.setCustomNameVisible(true);

        bloodMoonZombies.add(zombie.getUniqueId());
        return zombie;
    }

    private Entity spawnBloodSkeleton(Location location) {
        Skeleton skeleton = (Skeleton) location.getWorld().spawnEntity(location, EntityType.SKELETON);

        skeleton.setCustomName(ChatColor.DARK_RED + "Blood Archer");
        skeleton.setCustomNameVisible(true);

        bloodMoonSkeletons.add(skeleton.getUniqueId());
        return skeleton;
    }

    private Entity spawnBloodSpider(Location location) {
        Spider spider = (Spider) location.getWorld().spawnEntity(location, EntityType.SPIDER);

        AttributeInstance maxHealth = spider.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        if (maxHealth != null) {
            double health = plugin.getConfig().getDouble("nights.blood_moon.blood_spider.health", 20.0);
            maxHealth.setBaseValue(health);
            spider.setHealth(health);
        }

        AttributeInstance movementSpeed = spider.getAttribute(Attribute.GENERIC_MOVEMENT_SPEED);
        if (movementSpeed != null) {
            double speedMultiplier = plugin.getConfig().getDouble("nights.blood_moon.blood_spider.speed_multiplier", 1.35);
            movementSpeed.setBaseValue(movementSpeed.getBaseValue() * speedMultiplier);
        }

        spider.setCustomName(ChatColor.DARK_RED + "Blood Spider");
        spider.setCustomNameVisible(true);

        bloodMoonSpiders.add(spider.getUniqueId());
        return spider;
    }

    private Entity spawnFakeCreeper(Location location) {
        Creeper creeper = (Creeper) location.getWorld().spawnEntity(location, EntityType.CREEPER);
        creeper.setCustomNameVisible(false);
        creeper.setExplosionRadius(0);

        fakeCreepers.add(creeper.getUniqueId());

        new BukkitRunnable() {
            @Override
            public void run() {
                if (!creeper.isValid() || creeper.isDead()) {
                    fakeCreepers.remove(creeper.getUniqueId());
                    this.cancel();
                    return;
                }

                Player nearestPlayer = null;
                double nearestDistance = Double.MAX_VALUE;

                for (Entity entity : creeper.getNearbyEntities(3, 3, 3)) {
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
                    creeper.getWorld().playSound(loc, Sound.ENTITY_CREEPER_PRIMED, 1.0f, 1.0f);
                    creeper.getWorld().spawnParticle(Particle.SMOKE, loc, 30, 0.5, 0.5, 0.5, 0.05);

                    new BukkitRunnable() {
                        @Override
                        public void run() {
                            if (creeper.isValid()) {
                                creeper.getWorld().playSound(creeper.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.5f);
                                creeper.getWorld().spawnParticle(Particle.PORTAL, creeper.getLocation(), 50, 0.5, 0.5, 0.5, 0.5);
                                creeper.remove();
                            }
                            fakeCreepers.remove(creeper.getUniqueId());
                        }
                    }.runTaskLater(plugin, 30L);

                    this.cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 5L);

        return creeper;
    }

    private Entity spawnBloodCreeper(Location location) {
        Creeper creeper = (Creeper) location.getWorld().spawnEntity(location, EntityType.CREEPER);
        creeper.setCustomName(ChatColor.RED + "Blood Creeper");
        creeper.setCustomNameVisible(true);

        bloodMoonCreepers.add(creeper.getUniqueId());
        return creeper;
    }

    private Entity spawnBrute(Location location) {
        ZombieVillager brute = (ZombieVillager) location.getWorld().spawnEntity(location, EntityType.ZOMBIE_VILLAGER);

        AttributeInstance maxHealth = brute.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        if (maxHealth != null) {
            double health = plugin.getConfig().getDouble("nights.blood_moon.brute.health", 60.0);
            maxHealth.setBaseValue(health);
            brute.setHealth(health);
        }

        AttributeInstance movementSpeed = brute.getAttribute(Attribute.GENERIC_MOVEMENT_SPEED);
        if (movementSpeed != null) {
            double speedMultiplier = plugin.getConfig().getDouble("nights.blood_moon.brute.speed_multiplier", 0.7);
            movementSpeed.setBaseValue(movementSpeed.getBaseValue() * speedMultiplier);
        }

        AttributeInstance knockbackResistance = brute.getAttribute(Attribute.GENERIC_KNOCKBACK_RESISTANCE);
        if (knockbackResistance != null) {
            double resistance = plugin.getConfig().getDouble("nights.blood_moon.brute.knockback_resistance", 0.8);
            knockbackResistance.setBaseValue(resistance);
        }

        AttributeInstance attackDamage = brute.getAttribute(Attribute.GENERIC_ATTACK_DAMAGE);
        if (attackDamage != null) {
            double damageMultiplier = plugin.getConfig().getDouble("nights.blood_moon.brute.damage_multiplier", 1.5);
            attackDamage.setBaseValue(attackDamage.getBaseValue() * damageMultiplier);
        }

        brute.setCustomName(ChatColor.DARK_PURPLE + "" + ChatColor.BOLD + "Blood Brute");
        brute.setCustomNameVisible(true);

        bloodMoonBrutes.add(brute.getUniqueId());
        return brute;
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
                if (!plugin.getNightManager().isBloodMoon(world)) {
                    this.cancel();
                    ambientTasks.remove(world);
                    return;
                }

                for (Player player : world.getPlayers()) {
                    if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) {
                        continue;
                    }

                    String musicName = plugin.getConfig().getString("nights.ambient_music.blood_moon_music", "MUSIC_DISC_11");
                    float volume = (float) plugin.getConfig().getDouble("nights.ambient_music.volume", 0.3);

                    try {
                        Sound music = Sound.valueOf(musicName);
                        player.playSound(player.getLocation(), music, volume, 1.0f);
                    } catch (IllegalArgumentException e) {
                        plugin.getLogger().warning("Invalid music: " + musicName);
                    }

                    if (plugin.getConfig().getBoolean("nights.blindness_effect.enabled", true)) {
                        int intensity = plugin.getConfig().getInt("nights.blindness_effect.intensity", 15);
                        player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, intensity, 0, true, false, false));
                    }
                }
            }
        }.runTaskTimer(plugin, 0L, 60L);

        ambientTasks.put(world, task);
    }

    private void stopAmbientEffects(World world) {
        if (ambientTasks.containsKey(world)) {
            ambientTasks.get(world).cancel();
            ambientTasks.remove(world);
        }

        for (Player player : world.getPlayers()) {
            player.stopSound(Sound.MUSIC_DISC_11);
        }
    }

    private void stopSpawning(World world) {
        if (spawnTasks.containsKey(world)) {
            spawnTasks.get(world).cancel();
            spawnTasks.remove(world);
        }

        if (skyMobTasks.containsKey(world)) {
            skyMobTasks.get(world).cancel();
            skyMobTasks.remove(world);
        }
    }

    private void giveRewards(World world) {
        if (!plugin.getConfig().getBoolean("nights.blood_moon.rewards.enabled", true)) {
            return;
        }

        PotionEffectType[] positiveEffects = {
            PotionEffectType.SPEED,
            PotionEffectType.HASTE,
            PotionEffectType.STRENGTH,
            PotionEffectType.JUMP_BOOST,
            PotionEffectType.REGENERATION,
            PotionEffectType.RESISTANCE,
            PotionEffectType.FIRE_RESISTANCE,
            PotionEffectType.WATER_BREATHING,
            PotionEffectType.NIGHT_VISION,
            PotionEffectType.HEALTH_BOOST,
            PotionEffectType.ABSORPTION,
            PotionEffectType.SATURATION,
            PotionEffectType.LUCK
        };

        PotionEffectType chosenEffect = positiveEffects[random.nextInt(positiveEffects.length)];
        int duration = plugin.getConfig().getInt("nights.blood_moon.rewards.duration_seconds", 180) * 20;

        String effectName = formatEffectName(chosenEffect.getName());
        String message = ChatColor.GREEN + "" + ChatColor.BOLD + "BLOOD MOON SURVIVED!" + ChatColor.RESET + ChatColor.YELLOW + " All players receive " + effectName + "!";

        for (Player player : world.getPlayers()) {
            player.sendMessage(message);
            player.addPotionEffect(new PotionEffect(chosenEffect, duration, 0));
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
        }
    }

    private String formatEffectName(String effectName) {
        String[] words = effectName.toLowerCase().split("_");
        StringBuilder formatted = new StringBuilder();

        for (String word : words) {
            if (formatted.length() > 0) {
                formatted.append(" ");
            }
            formatted.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }

        return formatted.toString();
    }

    private void startBloodMoonMonitor(World world) {
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!plugin.getNightManager().isBloodMoon(world)) {
                    this.cancel();
                    return;
                }

                int kills = brutesKilled.getOrDefault(world, 0);
                int reductionPerKill = plugin.getConfig().getInt("nights.blood_moon.brute_time_reduction_seconds", 120);
                int maxReduction = plugin.getConfig().getInt("nights.blood_moon.max_time_reduction_seconds", 480);

                int totalReduction = Math.min(kills * reductionPerKill, maxReduction);
                long elapsedTime = (System.currentTimeMillis() - bloodMoonStartTime.getOrDefault(world, System.currentTimeMillis())) / 1000;

                long normalDuration = 600;
                long adjustedDuration = normalDuration - totalReduction;

                if (elapsedTime >= adjustedDuration) {
                    world.setTime(23000);
                    this.cancel();
                }
            }
        }.runTaskTimer(plugin, 100L, 100L);
    }

    private void removeAllBloodMoonMobs(World world) {
        for (Entity entity : world.getEntities()) {
            UUID uuid = entity.getUniqueId();
            if (bloodMoonZombies.contains(uuid) || bloodMoonSkeletons.contains(uuid) ||
                bloodMoonSpiders.contains(uuid) || bloodMoonCreepers.contains(uuid) ||
                fakeCreepers.contains(uuid) || bloodMoonBrutes.contains(uuid)) {
                entity.remove();
            }
        }
    }

    private void cleanup() {
        bloodMoonZombies.clear();
        bloodMoonSkeletons.clear();
        bloodMoonSpiders.clear();
        bloodMoonCreepers.clear();
        fakeCreepers.clear();
        bloodMoonBrutes.clear();
    }

    public boolean isBloodMoonZombie(UUID uuid) {
        return bloodMoonZombies.contains(uuid);
    }

    public boolean isBloodMoonSkeleton(UUID uuid) {
        return bloodMoonSkeletons.contains(uuid);
    }

    public boolean isBloodMoonSpider(UUID uuid) {
        return bloodMoonSpiders.contains(uuid);
    }

    public boolean isFakeCreeper(UUID uuid) {
        return fakeCreepers.contains(uuid);
    }

    public boolean isBloodMoonBrute(UUID uuid) {
        return bloodMoonBrutes.contains(uuid);
    }

    public void onBruteKilled(World world) {
        if (brutesKilled.containsKey(world)) {
            brutesKilled.put(world, brutesKilled.get(world) + 1);
            int kills = brutesKilled.get(world);

            for (Player player : world.getPlayers()) {
                player.sendMessage(ChatColor.GOLD + "Blood Brute slain! (" + kills + " killed - each reduces night duration)");
            }
        }
    }

    public void applyAmbientEffectsToPlayer(Player player) {
        if (!plugin.getNightManager().isBloodMoon(player.getWorld())) {
            return;
        }

        if (!plugin.getConfig().getBoolean("nights.ambient_music.enabled", true)) {
            return;
        }

        String musicName = plugin.getConfig().getString("nights.ambient_music.blood_moon_music", "MUSIC_DISC_11");
        float volume = (float) plugin.getConfig().getDouble("nights.ambient_music.volume", 0.3);

        try {
            Sound music = Sound.valueOf(musicName);
            player.playSound(player.getLocation(), music, volume, 1.0f);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Invalid music: " + musicName);
        }

        String soundName = plugin.getConfig().getString("nights.blood_moon.sound", "ENTITY_ENDER_DRAGON_GROWL");
        float soundVolume = (float) plugin.getConfig().getDouble("nights.blood_moon.sound_volume", 1.0);
        float pitch = (float) plugin.getConfig().getDouble("nights.blood_moon.sound_pitch", 0.5);

        try {
            Sound sound = Sound.valueOf(soundName);
            player.playSound(player.getLocation(), sound, soundVolume, pitch);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Invalid sound: " + soundName);
        }

        player.sendTitle(ChatColor.DARK_RED + "" + ChatColor.BOLD + "BLOOD MOON", ChatColor.RED + "Survive the night", 10, 70, 20);
    }

    public void shutdown() {
        for (BukkitTask task : spawnTasks.values()) {
            task.cancel();
        }
        for (BukkitTask task : skyMobTasks.values()) {
            task.cancel();
        }
        for (BukkitTask task : ambientTasks.values()) {
            task.cancel();
        }
        spawnTasks.clear();
        skyMobTasks.clear();
        ambientTasks.clear();
        cleanup();
    }
}
