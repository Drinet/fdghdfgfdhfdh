package com.plugin.hardcoresurvival.managers;

import com.plugin.hardcoresurvival.HardcoreSurvival;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.entity.Skeleton;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class SkeletonManager {

    private final HardcoreSurvival plugin;
    private final Random random;
    private final Map<UUID, Map<UUID, Long>> effectCooldowns;

    public enum StatusEffect {
        NONE,
        SLOWNESS,
        POISON,
        NAUSEA
    }

    public SkeletonManager(HardcoreSurvival plugin) {
        this.plugin = plugin;
        this.random = new Random();
        this.effectCooldowns = new HashMap<>();
    }

    public void reduceAccuracy(Skeleton skeleton) {
        double reduction = plugin.getConfig().getDouble("skeletons.accuracy_reduction", 0.05);
    }

    public double getArmorPenetration() {
        return plugin.getConfig().getDouble("skeletons.armor_penetration", 0.30);
    }

    public StatusEffect determineStatusEffect(Skeleton skeleton) {
        int noneChance = plugin.getConfig().getInt("skeletons.status_effects.none", 60);
        int slownessChance = plugin.getConfig().getInt("skeletons.status_effects.slowness", 18);
        int poisonChance = plugin.getConfig().getInt("skeletons.status_effects.poison", 14);
        int nauseaChance = plugin.getConfig().getInt("skeletons.status_effects.nausea", 8);

        int bonus = plugin.getNightManager().getSkeletonEffectBonus(skeleton.getWorld());
        slownessChance += bonus;
        poisonChance += bonus;
        nauseaChance += bonus;

        int total = noneChance + slownessChance + poisonChance + nauseaChance;
        int roll = random.nextInt(total);

        if (roll < noneChance) {
            return StatusEffect.NONE;
        } else if (roll < noneChance + slownessChance) {
            return StatusEffect.SLOWNESS;
        } else if (roll < noneChance + slownessChance + poisonChance) {
            return StatusEffect.POISON;
        } else {
            return StatusEffect.NAUSEA;
        }
    }

    public boolean canApplyEffect(Skeleton skeleton, Player player) {
        UUID skeletonId = skeleton.getUniqueId();
        UUID playerId = player.getUniqueId();

        if (!effectCooldowns.containsKey(playerId)) {
            effectCooldowns.put(playerId, new HashMap<>());
        }

        Map<UUID, Long> playerCooldowns = effectCooldowns.get(playerId);
        long currentTime = System.currentTimeMillis();

        if (playerCooldowns.containsKey(skeletonId)) {
            long lastHitTime = playerCooldowns.get(skeletonId);
            double cooldownSeconds = plugin.getConfig().getDouble("skeletons.effect_cooldown_seconds", 2.5);
            long cooldownMillis = (long) (cooldownSeconds * 1000);

            if (currentTime - lastHitTime < cooldownMillis) {
                return false;
            }
        }

        playerCooldowns.put(skeletonId, currentTime);
        return true;
    }

    public void applyStatusEffect(Player player, StatusEffect effect, boolean shieldBlocked) {
        if (shieldBlocked) {
            return;
        }

        switch (effect) {
            case SLOWNESS:
                int slownessDuration = plugin.getConfig().getInt("skeletons.slowness_duration_ticks", 80);
                player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, slownessDuration, 0));
                break;
            case POISON:
                int poisonDuration = plugin.getConfig().getInt("skeletons.poison_duration_ticks", 60);
                player.addPotionEffect(new PotionEffect(PotionEffectType.POISON, poisonDuration, 0));
                break;
            case NAUSEA:
                int nauseaDuration = plugin.getConfig().getInt("skeletons.nausea_duration_ticks", 100);
                player.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, nauseaDuration, 0));
                break;
            case NONE:
            default:
                break;
        }
    }

    public double calculateDamageWithPenetration(Player player, double baseDamage, boolean shieldBlocked) {
        if (shieldBlocked) {
            return 0.0;
        }

        double armorValue = 0.0;
        double armorToughness = 0.0;

        for (ItemStack armor : player.getInventory().getArmorContents()) {
            if (armor != null && armor.getType() != Material.AIR) {
                armorValue += getArmorValue(armor.getType());
                armorToughness += getArmorToughness(armor.getType());
            }
        }

        double penetration = getArmorPenetration();
        double effectiveArmor = armorValue * (1.0 - penetration);

        double damageReduction = Math.min(20.0, Math.max(effectiveArmor / 5.0, effectiveArmor - baseDamage / (2.0 + armorToughness / 4.0)));
        double finalDamage = baseDamage * (1.0 - damageReduction / 25.0);

        return Math.max(0.0, finalDamage);
    }

    private double getArmorValue(Material material) {
        switch (material) {
            case LEATHER_HELMET: return 1.0;
            case LEATHER_CHESTPLATE: return 3.0;
            case LEATHER_LEGGINGS: return 2.0;
            case LEATHER_BOOTS: return 1.0;
            case CHAINMAIL_HELMET: return 2.0;
            case CHAINMAIL_CHESTPLATE: return 5.0;
            case CHAINMAIL_LEGGINGS: return 4.0;
            case CHAINMAIL_BOOTS: return 1.0;
            case IRON_HELMET: return 2.0;
            case IRON_CHESTPLATE: return 6.0;
            case IRON_LEGGINGS: return 5.0;
            case IRON_BOOTS: return 2.0;
            case GOLDEN_HELMET: return 2.0;
            case GOLDEN_CHESTPLATE: return 5.0;
            case GOLDEN_LEGGINGS: return 3.0;
            case GOLDEN_BOOTS: return 1.0;
            case DIAMOND_HELMET: return 3.0;
            case DIAMOND_CHESTPLATE: return 8.0;
            case DIAMOND_LEGGINGS: return 6.0;
            case DIAMOND_BOOTS: return 3.0;
            case NETHERITE_HELMET: return 3.0;
            case NETHERITE_CHESTPLATE: return 8.0;
            case NETHERITE_LEGGINGS: return 6.0;
            case NETHERITE_BOOTS: return 3.0;
            default: return 0.0;
        }
    }

    private double getArmorToughness(Material material) {
        switch (material) {
            case DIAMOND_HELMET:
            case DIAMOND_CHESTPLATE:
            case DIAMOND_LEGGINGS:
            case DIAMOND_BOOTS:
                return 2.0;
            case NETHERITE_HELMET:
            case NETHERITE_CHESTPLATE:
            case NETHERITE_LEGGINGS:
            case NETHERITE_BOOTS:
                return 3.0;
            default:
                return 0.0;
        }
    }
}
