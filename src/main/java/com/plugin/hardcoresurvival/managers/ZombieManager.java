package com.plugin.hardcoresurvival.managers;

import com.plugin.hardcoresurvival.HardcoreSurvival;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;

import java.util.Random;

public class ZombieManager {

    private final HardcoreSurvival plugin;
    private final Random random;

    public enum ZombieVariant {
        NORMAL,
        TANK,
        SPEED
    }

    public ZombieManager(HardcoreSurvival plugin) {
        this.plugin = plugin;
        this.random = new Random();
    }

    public ZombieVariant determineVariant(Zombie zombie) {
        int normalChance = plugin.getConfig().getInt("zombies.normal.spawn_chance", 55);
        int tankChance = plugin.getConfig().getInt("zombies.tank.spawn_chance", 25);
        int speedChance = plugin.getConfig().getInt("zombies.speed.spawn_chance", 20);

        int tankBonus = plugin.getNightManager().getTankZombieBonus(zombie.getWorld());
        int speedBonus = plugin.getNightManager().getSpeedZombieBonus(zombie.getWorld());

        tankChance += tankBonus;
        speedChance += speedBonus;

        int total = normalChance + tankChance + speedChance;
        int roll = random.nextInt(total);

        if (roll < normalChance) {
            return ZombieVariant.NORMAL;
        } else if (roll < normalChance + tankChance) {
            return ZombieVariant.TANK;
        } else {
            return ZombieVariant.SPEED;
        }
    }

    public void applyVariant(Zombie zombie, ZombieVariant variant) {
        switch (variant) {
            case TANK:
                applyTankVariant(zombie);
                break;
            case SPEED:
                applySpeedVariant(zombie);
                break;
            case NORMAL:
            default:
                break;
        }
    }

    private void applyTankVariant(Zombie zombie) {
        AttributeInstance maxHealth = zombie.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        if (maxHealth != null) {
            double health = plugin.getConfig().getDouble("zombies.tank.health", 40.0);
            maxHealth.setBaseValue(health);
            zombie.setHealth(health);
        }

        AttributeInstance movementSpeed = zombie.getAttribute(Attribute.GENERIC_MOVEMENT_SPEED);
        if (movementSpeed != null) {
            double speedMultiplier = plugin.getConfig().getDouble("zombies.tank.speed_multiplier", 0.85);
            movementSpeed.setBaseValue(movementSpeed.getBaseValue() * speedMultiplier);
        }

        AttributeInstance knockbackResistance = zombie.getAttribute(Attribute.GENERIC_KNOCKBACK_RESISTANCE);
        if (knockbackResistance != null) {
            double resistance = plugin.getConfig().getDouble("zombies.tank.knockback_resistance", 0.5);
            knockbackResistance.setBaseValue(resistance);
        }

        double armorChance = plugin.getConfig().getDouble("zombies.tank.armor_chance", 0.5);
        if (random.nextDouble() < armorChance) {
            applyRandomArmor(zombie);
        }
    }

    private void applySpeedVariant(Zombie zombie) {
        AttributeInstance maxHealth = zombie.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        if (maxHealth != null) {
            double health = plugin.getConfig().getDouble("zombies.speed.health", 18.0);
            maxHealth.setBaseValue(health);
            zombie.setHealth(health);
        }

        AttributeInstance movementSpeed = zombie.getAttribute(Attribute.GENERIC_MOVEMENT_SPEED);
        if (movementSpeed != null) {
            double speedMultiplier = plugin.getConfig().getDouble("zombies.speed.speed_multiplier", 1.45);
            movementSpeed.setBaseValue(movementSpeed.getBaseValue() * speedMultiplier);
        }

        AttributeInstance attackSpeed = zombie.getAttribute(Attribute.GENERIC_ATTACK_SPEED);
        if (attackSpeed != null) {
            double attackSpeedMultiplier = plugin.getConfig().getDouble("zombies.speed.attack_speed_multiplier", 1.15);
            attackSpeed.setBaseValue(attackSpeed.getBaseValue() * attackSpeedMultiplier);
        }
    }

    private void applyRandomArmor(Zombie zombie) {
        EntityEquipment equipment = zombie.getEquipment();
        if (equipment == null) {
            return;
        }

        String[] armorTiers = {"LEATHER", "CHAINMAIL", "IRON"};
        String tier = armorTiers[random.nextInt(armorTiers.length)];

        int pieceIndex = random.nextInt(4);
        ItemStack armorPiece = createArmorPiece(tier, pieceIndex);

        double dropChance = plugin.getConfig().getDouble("zombies.tank.armor_drop_chance", 0.03);
        float dropChanceFloat = (float) dropChance;

        switch (pieceIndex) {
            case 0:
                equipment.setHelmet(armorPiece);
                equipment.setHelmetDropChance(dropChanceFloat);
                break;
            case 1:
                equipment.setChestplate(armorPiece);
                equipment.setChestplateDropChance(dropChanceFloat);
                break;
            case 2:
                equipment.setLeggings(armorPiece);
                equipment.setLeggingsDropChance(dropChanceFloat);
                break;
            case 3:
                equipment.setBoots(armorPiece);
                equipment.setBootsDropChance(dropChanceFloat);
                break;
        }
    }

    private ItemStack createArmorPiece(String tier, int pieceIndex) {
        Material material;
        String prefix = tier + "_";

        switch (pieceIndex) {
            case 0:
                material = Material.valueOf(prefix + "HELMET");
                break;
            case 1:
                material = Material.valueOf(prefix + "CHESTPLATE");
                break;
            case 2:
                material = Material.valueOf(prefix + "LEGGINGS");
                break;
            case 3:
                material = Material.valueOf(prefix + "BOOTS");
                break;
            default:
                material = Material.valueOf(prefix + "HELMET");
        }

        return new ItemStack(material);
    }
}
