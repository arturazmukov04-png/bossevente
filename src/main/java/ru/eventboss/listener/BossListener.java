package ru.eventboss.listener;

import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import ru.eventboss.boss.ActiveBoss;
import ru.eventboss.boss.FrostBoss;
import ru.eventboss.boss.ShadowBoss;
import ru.eventboss.event.EventManager;

public final class BossListener implements Listener {
    private final Plugin plugin;
    private final EventManager events;

    public BossListener(Plugin plugin, EventManager events) {
        this.plugin = plugin;
        this.events = events;
    }

    private boolean isEventMob(Entity entity) {
        return entity.getPersistentDataContainer().has(ActiveBoss.key(plugin), PersistentDataType.STRING);
    }

    private static Entity source(Entity damager) {
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter) {
            return shooter;
        }
        if (damager instanceof Tameable pet && pet.getOwner() instanceof Player owner) {
            return owner;
        }
        return damager;
    }

    @EventHandler(ignoreCancelled = true)
    public void onFriendlyFire(EntityDamageByEntityEvent event) {
        if (isEventMob(event.getEntity()) && isEventMob(source(event.getDamager()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        ActiveBoss boss = events.boss();
        if (boss == null) return;
        Entity attacker = source(event.getDamager());

        if (event.getEntity().equals(boss.entity()) && attacker instanceof Player player) {
            boss.recordDamage(player, event.getFinalDamage());
        }

        if (event.getEntity() instanceof Player victim && isEventMob(attacker)) {
            if (event.getDamager().getPersistentDataContainer()
                    .has(FrostBoss.arrowKey(plugin), PersistentDataType.BYTE)) {
                victim.setFreezeTicks(victim.getMaxFreezeTicks() + 160);
            } else if (attacker.equals(boss.entity()) && !boss.isDealingSkillDamage()) {
                boss.onMeleeSwing();
                boss.onBasicHit(victim);
            }
        }
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        if (!isEventMob(event.getEntity())) return;
        event.getDrops().clear();
        ActiveBoss boss = events.boss();
        if (boss == null) return;
        if (event.getEntity().equals(boss.entity())) {
            event.setDroppedExp(500);
            events.onBossDeath();
        } else if (boss instanceof ShadowBoss shadow && shadow.isClone(event.getEntity().getUniqueId())) {
            event.setDroppedExp(0);
            shadow.onCloneDeath(event.getEntity().getUniqueId());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCombust(EntityCombustEvent event) {
        if (isEventMob(event.getEntity())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onTransform(EntityTransformEvent event) {
        if (isEventMob(event.getEntity())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPortal(EntityPortalEvent event) {
        if (isEventMob(event.getEntity())) event.setCancelled(true);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        ActiveBoss boss = events.boss();
        if (boss != null) boss.showBar(event.getPlayer());
    }
}
