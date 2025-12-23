package com.plugin.hardcoresurvival.listeners;

import com.plugin.hardcoresurvival.HardcoreSurvival;
import com.plugin.hardcoresurvival.managers.ZombieManager;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Skeleton;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;

public class MobSpawnListener implements Listener {

    private final HardcoreSurvival plugin;

    public MobSpawnListener(HardcoreSurvival plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onMobSpawn(CreatureSpawnEvent event) {
        if (event.isCancelled()) {
            return;
        }

        if (!event.getLocation().getChunk().isLoaded()) {
            return;
        }

        if (event.getEntityType() == EntityType.ZOMBIE) {
            handleZombieSpawn(event);
        } else if (event.getEntityType() == EntityType.SKELETON) {
            handleSkeletonSpawn(event);
        }
    }

    private void handleZombieSpawn(CreatureSpawnEvent event) {
        Zombie zombie = (Zombie) event.getEntity();

        if (zombie.isBaby()) {
            return;
        }

        ZombieManager.ZombieVariant variant = plugin.getZombieManager().determineVariant(zombie);
        plugin.getZombieManager().applyVariant(zombie, variant);

        if (variant == ZombieManager.ZombieVariant.SPEED) {
            limitSpeedZombieGroup(zombie);
        }

        double detectionMultiplier = plugin.getNightManager().getDetectionRangeMultiplier(zombie.getWorld());
        if (detectionMultiplier > 1.0) {
            AttributeInstance followRange = zombie.getAttribute(Attribute.GENERIC_FOLLOW_RANGE);
            if (followRange != null) {
                followRange.setBaseValue(followRange.getBaseValue() * detectionMultiplier);
            }
        }
    }

    private void handleSkeletonSpawn(CreatureSpawnEvent event) {
        Skeleton skeleton = (Skeleton) event.getEntity();

        plugin.getSkeletonManager().reduceAccuracy(skeleton);

        double detectionMultiplier = plugin.getNightManager().getDetectionRangeMultiplier(skeleton.getWorld());
        if (detectionMultiplier > 1.0) {
            AttributeInstance followRange = skeleton.getAttribute(Attribute.GENERIC_FOLLOW_RANGE);
            if (followRange != null) {
                followRange.setBaseValue(followRange.getBaseValue() * detectionMultiplier);
            }
        }
    }

    private void limitSpeedZombieGroup(Zombie zombie) {
        int maxGroupSize = plugin.getConfig().getInt("zombies.speed.max_group_size", 3);
        long speedZombieCount = zombie.getNearbyEntities(16, 16, 16).stream()
                .filter(entity -> entity instanceof Zombie)
                .map(entity -> (Zombie) entity)
                .filter(z -> {
                    AttributeInstance speed = z.getAttribute(Attribute.GENERIC_MOVEMENT_SPEED);
                    double baseSpeed = 0.23;
                    return speed != null && speed.getBaseValue() > baseSpeed * 1.2;
                })
                .count();

        if (speedZombieCount >= maxGroupSize) {
            zombie.remove();
        }
    }
}
