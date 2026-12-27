package ru.eventboss.boss;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import ru.eventboss.model.ModelHandle;
import ru.eventboss.model.Models;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ShadowBoss extends ActiveBoss {
    private final Map<UUID, Clone> clones = new HashMap<>();
    private boolean firstWave;
    private boolean secondWave;
    private boolean stepNext = true;

    private record Clone(Mob mob, ModelHandle model) { }

    ShadowBoss(Plugin plugin, Location home) {
        super(plugin, BossType.SHADOW, home);
    }

    @Override
    protected void useAbility() {
        if (stepNext) shadowStep(); else veil();
        stepNext = !stepNext;
    }

    private void shadowStep() {
        Player target = pick(targets(20));
        Vector back = target.getLocation().getDirection().setY(0);
        if (back.lengthSquared() < 0.01) back = new Vector(0, 0, 1);
        Location behind = target.getLocation().subtract(back.normalize().multiply(1.5));
        boolean free = behind.getBlock().isPassable()
                && behind.clone().add(0, 1, 0).getBlock().isPassable()
                && behind.clone().add(0, 2, 0).getBlock().isPassable();
        smoke(entity.getLocation());
        entity.teleport(free ? behind : target.getLocation());
        entity.setTarget(target);
        effect(target, PotionEffectType.BLINDNESS, 60, 1);
        entity.getWorld().playSound(entity.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 2f, 0.5f);
    }

    private void veil() {
        for (Player player : targets(15)) effect(player, PotionEffectType.DARKNESS, 100, 1);
        smoke(entity.getLocation());
        entity.getWorld().playSound(entity.getLocation(), Sound.ENTITY_WARDEN_HEARTBEAT, 3f, 0.8f);
    }

    private void smoke(Location location) {
        location.getWorld().spawnParticle(Particle.SQUID_INK, location.clone().add(0, 1, 0),
                60, 0.6, 1, 0.6, 0.05);
    }

    @Override
    protected void checkPhases(double healthFraction) {
        if (!firstWave && healthFraction <= 0.6) {
            firstWave = true;
            spawnClones();
        }
        if (!secondWave && healthFraction <= 0.2) {
            secondWave = true;
            spawnClones();
        }
    }

    private void spawnClones() {
        String modelId = plugin.getConfig().getString("bosses.shadow.model-id");
        for (int i = 0; i < 3; i++) {
            double angle = i * 2 * Math.PI / 3;
            Location location = entity.getLocation().add(Math.cos(angle) * 2, 0, Math.sin(angle) * 2);
            if (!location.getBlock().isPassable()) location = entity.getLocation();
            Mob mob = spawnMob(location, 1);
            if (!mob.isValid()) continue;
            mob.customName(entity.customName());
            clones.put(mob.getUniqueId(), new Clone(mob, Models.attach(plugin, mob, modelId)));
            smoke(location);
        }
        model.playAttack();
    }

    public boolean isClone(UUID id) {
        return clones.containsKey(id);
    }

    public void onCloneDeath(UUID id) {
        Clone clone = clones.remove(id);
        if (clone == null) return;
        Location location = clone.mob().getLocation();
        clone.model().remove();
        smoke(location);
        for (Player player : location.getWorld().getPlayers()) {
            if (player.getLocation().distanceSquared(location) <= 25) {
                effect(player, PotionEffectType.BLINDNESS, 60, 1);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        double radius = plugin.getConfig().getDouble("leash-radius", 40);
        for (Clone clone : clones.values()) {
            Mob mob = clone.mob();
            if (mob.getWorld().equals(home.getWorld())
                    && mob.getLocation().distanceSquared(home) > radius * radius) {
                mob.teleport(home);
            }
        }
    }

    @Override
    public void remove() {
        for (Clone clone : clones.values()) {
            clone.model().remove();
            clone.mob().remove();
        }
        clones.clear();
        super.remove();
    }
}
