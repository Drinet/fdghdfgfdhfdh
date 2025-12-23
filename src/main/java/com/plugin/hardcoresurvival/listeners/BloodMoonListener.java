package com.plugin.hardcoresurvival.listeners;

import com.plugin.hardcoresurvival.HardcoreSurvival;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class BloodMoonListener implements Listener {

    private final HardcoreSurvival plugin;

    public BloodMoonListener(HardcoreSurvival plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onSkeletonArrowHit(EntityDamageByEntityEvent event) {
        if (event.isCancelled()) {
            return;
        }

        if (!(event.getDamager() instanceof Arrow)) {
            return;
        }

        if (!(event.getEntity() instanceof Player)) {
            return;
        }

        Arrow arrow = (Arrow) event.getDamager();
        Player player = (Player) event.getEntity();

        if (!(arrow.getShooter() instanceof Skeleton)) {
            return;
        }

        Skeleton skeleton = (Skeleton) arrow.getShooter();

        if (!plugin.getBloodMoonManager().isBloodMoonSkeleton(skeleton.getUniqueId())) {
            return;
        }

        int bleedingDuration = plugin.getConfig().getInt("nights.blood_moon.blood_skeleton.bleeding_duration_ticks", 60);
        player.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, bleedingDuration, 0));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onSpiderAttack(EntityDamageByEntityEvent event) {
        if (event.isCancelled()) {
            return;
        }

        if (!(event.getDamager() instanceof Spider)) {
            return;
        }

        if (!(event.getEntity() instanceof Player)) {
            return;
        }

        Spider spider = (Spider) event.getDamager();
        Player player = (Player) event.getEntity();

        if (!plugin.getBloodMoonManager().isBloodMoonSpider(spider.getUniqueId())) {
            return;
        }

        if (Math.random() < plugin.getConfig().getDouble("nights.blood_moon.blood_spider.leap_chance", 0.3)) {
            spider.setVelocity(player.getLocation().subtract(spider.getLocation()).toVector().normalize().multiply(1.5).setY(0.8));
        }

        int slowDuration = plugin.getConfig().getInt("nights.blood_moon.blood_spider.slow_duration_ticks", 40);
        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, slowDuration, 0));
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCreeperExplode(EntityExplodeEvent event) {
        if (!(event.getEntity() instanceof Creeper)) {
            return;
        }

        Creeper creeper = (Creeper) event.getEntity();

        if (plugin.getBloodMoonManager().isFakeCreeper(creeper.getUniqueId()) ||
            plugin.getPhantomNightManager().isPhantomCreeper(creeper.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBruteDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof ZombieVillager)) {
            return;
        }

        ZombieVillager brute = (ZombieVillager) event.getEntity();

        if (plugin.getBloodMoonManager().isBloodMoonBrute(brute.getUniqueId())) {
            plugin.getBloodMoonManager().onBruteKilled(brute.getWorld());
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerJoin(PlayerJoinEvent event) {
        plugin.getBloodMoonManager().applyAmbientEffectsToPlayer(event.getPlayer());
    }
}
