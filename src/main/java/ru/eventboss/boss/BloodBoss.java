package ru.eventboss.boss;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

public final class BloodBoss extends ActiveBoss {
    private boolean enraged;

    BloodBoss(Plugin plugin, Location home) {
        super(plugin, BossType.BLOOD, home);
    }

    @Override
    public void onBasicHit(Player victim) {
        var max = entity.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
        if (max != null) entity.setHealth(Math.min(max.getValue(), entity.getHealth() + 15));
        effect(victim, PotionEffectType.WITHER, 80, 2);
    }

    @Override
    protected void useAbility() {
        Particle.DustOptions dust = new Particle.DustOptions(Color.RED, 1.6f);
        Location center = entity.getLocation().add(0, 1, 0);
        for (int i = 0; i < 120; i++) {
            double angle = i * Math.PI / 12;
            double r = 12.0 * i / 120;
            entity.getWorld().spawnParticle(Particle.DUST,
                    center.clone().add(Math.cos(angle) * r, 0, Math.sin(angle) * r), 3, 0.1, 0.3, 0.1, 0, dust);
        }
        entity.getWorld().playSound(center, Sound.ENTITY_PIGLIN_BRUTE_ANGRY, 2f, 0.6f);
        for (Player player : targets(12)) {
            hurt(player, 6);
            Vector pull = entity.getLocation().toVector().subtract(player.getLocation().toVector());
            if (pull.lengthSquared() > 1) {
                player.setVelocity(pull.normalize().multiply(1.2).setY(0.35));
            }
        }
    }

    @Override
    protected void checkPhases(double healthFraction) {
        if (enraged || healthFraction >= 0.25) return;
        enraged = true;
        effect(entity, PotionEffectType.STRENGTH, PotionEffect.INFINITE_DURATION, 2);
        effect(entity, PotionEffectType.SPEED, PotionEffect.INFINITE_DURATION, 2);
        entity.getWorld().playSound(entity.getLocation(), Sound.ENTITY_RAVAGER_ROAR, 3f, 0.7f);
        model.playAttack();
    }
}
