package ru.eventboss.boss;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

import java.util.concurrent.ThreadLocalRandom;

public final class AbyssBoss extends ActiveBoss {
    AbyssBoss(Plugin plugin, Location home) {
        super(plugin, BossType.ABYSS, home);
    }

    @Override
    protected void useAbility() {
        switch (ThreadLocalRandom.current().nextInt(3)) {
            case 0 -> harpoon();
            case 1 -> tsunami();
            default -> geyser();
        }
    }

    private void harpoon() {
        var near = targets(18);
        if (near.isEmpty()) return;
        Player target = pick(near);
        Vector pull = entity.getLocation().toVector().subtract(target.getLocation().toVector());
        target.getWorld().strikeLightningEffect(target.getLocation());
        hurt(target, 8);
        if (pull.lengthSquared() > 1) {
            double power = Math.min(2.2, pull.length() * 0.15);
            target.setVelocity(pull.normalize().multiply(power).setY(0.5));
        }
    }

    private void tsunami() {
        entity.getWorld().spawnParticle(Particle.SPLASH, entity.getLocation().add(0, 1, 0),
                500, 5, 1, 5, 0.1);
        entity.getWorld().playSound(entity.getLocation(), Sound.ITEM_TRIDENT_RIPTIDE_3, 3f, 0.7f);
        for (Player player : targets(10)) {
            Vector push = player.getLocation().toVector()
                    .subtract(entity.getLocation().toVector()).setY(0);
            if (push.lengthSquared() < 0.01) push = new Vector(1, 0, 0);
            hurt(player, 4);
            player.setVelocity(push.normalize().multiply(1.6).setY(0.8));
        }
    }

    private void geyser() {
        for (Player player : targets(15)) {
            Location location = player.getLocation();
            location.getWorld().spawnParticle(Particle.BUBBLE_POP, location.add(0, 1, 0),
                    80, 0.4, 1.5, 0.4, 0.05);
            location.getWorld().playSound(location, Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_AMBIENT, 2f, 1f);
            player.setVelocity(new Vector(0, 1.3, 0));
        }
    }
}
