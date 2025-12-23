package com.plugin.hardcoresurvival.listeners;

import com.plugin.hardcoresurvival.HardcoreSurvival;
import com.plugin.hardcoresurvival.managers.SkeletonManager;
import org.bukkit.Material;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.entity.Skeleton;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.ItemStack;

public class ProjectileHitListener implements Listener {

    private final HardcoreSurvival plugin;

    public ProjectileHitListener(HardcoreSurvival plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onArrowHit(EntityDamageByEntityEvent event) {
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

        boolean shieldBlocked = isShieldBlocking(player);

        if (shieldBlocked) {
            return;
        }

        double baseDamage = event.getDamage();
        double newDamage = plugin.getSkeletonManager().calculateDamageWithPenetration(player, baseDamage, shieldBlocked);
        event.setDamage(newDamage);

        if (plugin.getSkeletonManager().canApplyEffect(skeleton, player)) {
            SkeletonManager.StatusEffect effect = plugin.getSkeletonManager().determineStatusEffect(skeleton);
            plugin.getSkeletonManager().applyStatusEffect(player, effect, shieldBlocked);
        }
    }

    private boolean isShieldBlocking(Player player) {
        if (!player.isBlocking()) {
            return false;
        }

        ItemStack mainHand = player.getInventory().getItemInMainHand();
        ItemStack offHand = player.getInventory().getItemInOffHand();

        return mainHand.getType() == Material.SHIELD || offHand.getType() == Material.SHIELD;
    }
}
