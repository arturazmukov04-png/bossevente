package ru.eventboss.boss;

import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

public final class FrostBoss extends ActiveBoss {
    private boolean shieldUsed;
    private boolean volleyNext = true;

    FrostBoss(Plugin plugin, Location home) {
        super(plugin, BossType.FROST, home);
    }

    public static NamespacedKey arrowKey(Plugin plugin) {
        return new NamespacedKey(plugin, "frost_arrow");
    }

    @Override
    protected void useAbility() {
        if (volleyNext) volley(); else aura();
        volleyNext = !volleyNext;
    }

    private void volley() {
        Player target = pick(targets(20));
        Location from = entity.getEyeLocation();
        Vector direction = target.getEyeLocation().toVector().subtract(from.toVector());
        if (direction.lengthSquared() < 0.01) direction = from.getDirection();
        direction.normalize();
        for (int i = -2; i <= 2; i++) {
            Vector shot = direction.clone().rotateAroundY(Math.toRadians(i * 10));
            Arrow arrow = entity.getWorld().spawnArrow(
                    from.clone().add(shot), shot, 1.8f, 0f);
            arrow.setShooter(entity);
            arrow.setDamage(3);
            arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
            arrow.addCustomEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 3), true);
            arrow.getPersistentDataContainer().set(arrowKey(plugin), PersistentDataType.BYTE, (byte) 1);
        }
        entity.getWorld().playSound(from, Sound.ENTITY_ARROW_SHOOT, 2f, 0.6f);
    }

    private void aura() {
        for (Player player : targets(8)) effect(player, PotionEffectType.SLOWNESS, 100, 2);
        entity.getWorld().spawnParticle(Particle.SNOWFLAKE, entity.getLocation().add(0, 1, 0),
                200, 4, 1, 4, 0.02);
        entity.getWorld().playSound(entity.getLocation(), Sound.BLOCK_GLASS_BREAK, 2f, 0.5f);
    }

    @Override
    protected void checkPhases(double healthFraction) {
        if (shieldUsed || healthFraction >= 0.5) return;
        shieldUsed = true;
        effect(entity, PotionEffectType.RESISTANCE, 160, 3);
        effect(entity, PotionEffectType.REGENERATION, 160, 2);
        entity.getWorld().spawnParticle(Particle.SNOWFLAKE, entity.getLocation().add(0, 1, 0),
                150, 0.8, 1.2, 0.8, 0.1);
        model.playAttack();
    }
}
