package ru.eventboss.boss;

import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.*;

import java.util.Locale;

public enum BossType {
    FROST(Stray.class, BossBar.Color.BLUE, Color.AQUA, Material.BOW, 600, 8),
    BLOOD(PiglinBrute.class, BossBar.Color.RED, Color.RED, Material.NETHERITE_AXE, 800, 12),
    SHADOW(WitherSkeleton.class, BossBar.Color.PURPLE, Color.PURPLE, Material.NETHERITE_SWORD, 500, 10),
    ABYSS(Drowned.class, BossBar.Color.GREEN, Color.TEAL, Material.TRIDENT, 700, 11);

    public final Class<? extends Mob> entityClass;
    public final BossBar.Color barColor;
    public final Color color;
    public final Material hand;
    public final double defaultHealth;
    public final double attackDamage;

    BossType(Class<? extends Mob> entityClass, BossBar.Color barColor, Color color,
             Material hand, double defaultHealth, double attackDamage) {
        this.entityClass = entityClass;
        this.barColor = barColor;
        this.color = color;
        this.hand = hand;
        this.defaultHealth = defaultHealth;
        this.attackDamage = attackDamage;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static BossType byId(String id) {
        for (BossType type : values()) {
            if (type.id().equalsIgnoreCase(id)) return type;
        }
        return null;
    }
}
