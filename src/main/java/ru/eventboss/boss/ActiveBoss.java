package ru.eventboss.boss;

import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.*;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import ru.eventboss.model.ModelHandle;
import ru.eventboss.model.Models;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public abstract class ActiveBoss {
    protected final Plugin plugin;
    protected final BossType type;
    protected final Location home;
    private final Map<UUID, Double> damage = new HashMap<>();
    private UUID lastHitter;
    protected Mob entity;
    protected ModelHandle model = ModelHandle.NONE;
    private BossBar bar;
    private double maxHealth;
    private int cooldownTicks;
    private boolean dealingSkillDamage;

    protected ActiveBoss(Plugin plugin, BossType type, Location home) {
        this.plugin = plugin;
        this.type = type;
        this.home = home.clone();
    }

    public static ActiveBoss create(Plugin plugin, BossType type, Location home) {
        return switch (type) {
            case FROST -> new FrostBoss(plugin, home);
            case BLOOD -> new BloodBoss(plugin, home);
            case SHADOW -> new ShadowBoss(plugin, home);
            case ABYSS -> new AbyssBoss(plugin, home);
        };
    }

    /** @return false, если спавн отменён другим плагином или сервером */
    public boolean spawn() {
        String path = "bosses." + type.id() + ".";
        maxHealth = Math.max(1, plugin.getConfig().getDouble(path + "health", type.defaultHealth));
        Component name = MiniMessage.miniMessage()
                .deserialize(plugin.getConfig().getString(path + "name", type.id()));

        entity = spawnMob(home, maxHealth);
        if (!entity.isValid()) return false;
        entity.customName(name);
        entity.setCustomNameVisible(true);
        maxHealth = attribute(entity, Attribute.MAX_HEALTH, maxHealth);
        model = Models.attach(plugin, entity, plugin.getConfig().getString(path + "model-id"));
        bar = BossBar.bossBar(name, 1f, type.barColor, BossBar.Overlay.NOTCHED_10);
        Bukkit.getOnlinePlayers().forEach(this::showBar);
        resetCooldown();
        return true;
    }

    protected Mob spawnMob(Location location, double health) {
        return location.getWorld().spawn(location, type.entityClass, mob -> {
            mob.setPersistent(false);
            mob.setRemoveWhenFarAway(false);
            mob.setCanPickupItems(false);
            attribute(mob, Attribute.MAX_HEALTH, health);
            mob.setHealth(Math.min(health, mob.getAttribute(Attribute.MAX_HEALTH).getValue()));
            attribute(mob, Attribute.ATTACK_DAMAGE, type.attackDamage);
            attribute(mob, Attribute.FOLLOW_RANGE, 40);
            attribute(mob, Attribute.KNOCKBACK_RESISTANCE, 0.8);
            if (mob instanceof PiglinAbstract piglin) piglin.setImmuneToZombification(true);
            if (mob instanceof Zombie zombie) zombie.setAdult();
            EntityEquipment equipment = mob.getEquipment();
            equipment.setItemInMainHand(new ItemStack(type.hand));
            equipment.setItemInMainHandDropChance(0f);
            mob.getPersistentDataContainer().set(key(plugin), PersistentDataType.STRING, type.id());
        });
    }

    public static NamespacedKey key(Plugin plugin) {
        return new NamespacedKey(plugin, "boss");
    }

    private static double attribute(LivingEntity target, Attribute attribute, double value) {
        AttributeInstance instance = target.getAttribute(attribute);
        if (instance == null) return value;
        instance.setBaseValue(value);
        return instance.getValue();
    }

    /** Вызывается каждые 5 тиков. */
    public void tick() {
        double radius = plugin.getConfig().getDouble("leash-radius", 40);
        if (!entity.getWorld().equals(home.getWorld())
                || entity.getLocation().distanceSquared(home) > radius * radius) {
            entity.teleport(home);
            entity.setVelocity(new org.bukkit.util.Vector());
        }
        updateBar();
        checkPhases(entity.getHealth() / maxHealth);

        cooldownTicks -= 5;
        if (cooldownTicks <= 0) {
            if (!targets(20).isEmpty()) {
                useAbility();
                model.playAttack();
            }
            resetCooldown();
        }
    }

    private void resetCooldown() {
        int min = Math.max(1, plugin.getConfig().getInt("ability-min-seconds", 8));
        int max = Math.max(min, plugin.getConfig().getInt("ability-max-seconds", 15));
        cooldownTicks = ThreadLocalRandom.current().nextInt(min, max + 1) * 20;
    }

    protected abstract void useAbility();

    protected void checkPhases(double healthFraction) { }

    /** Обычное (не от способности) попадание босса по игроку. */
    public void onBasicHit(Player victim) { }

    public void onMeleeSwing() {
        model.playAttack();
    }

    public boolean isDealingSkillDamage() {
        return dealingSkillDamage;
    }

    protected void hurt(Player player, double amount) {
        dealingSkillDamage = true;
        try {
            player.damage(amount, entity);
        } finally {
            dealingSkillDamage = false;
        }
    }

    protected List<Player> targets(double radius) {
        List<Player> result = new ArrayList<>();
        Location location = entity.getLocation();
        for (Player player : entity.getWorld().getPlayers()) {
            boolean survival = player.getGameMode() == GameMode.SURVIVAL
                    || player.getGameMode() == GameMode.ADVENTURE;
            if (survival && !player.isDead()
                    && player.getLocation().distanceSquared(location) <= radius * radius) {
                result.add(player);
            }
        }
        return result;
    }

    protected static <T> T pick(List<T> list) {
        return list.get(ThreadLocalRandom.current().nextInt(list.size()));
    }

    protected static void effect(LivingEntity target, PotionEffectType type, int ticks, int level) {
        target.addPotionEffect(new PotionEffect(type, ticks, level - 1));
    }

    public void recordDamage(Player player, double amount) {
        double real = Math.min(amount, entity.getHealth());
        damage.merge(player.getUniqueId(), real, Double::sum);
        lastHitter = player.getUniqueId();
    }

    public UUID winner() {
        if ("last-hit".equalsIgnoreCase(plugin.getConfig().getString("winner")) && lastHitter != null) {
            return lastHitter;
        }
        return damage.entrySet().stream().max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey).orElse(null);
    }

    private void updateBar() {
        float progress = (float) Math.max(0, Math.min(1, entity.getHealth() / maxHealth));
        bar.progress(progress);
        bar.name(entity.customName().append(Component.text(
                " | " + (int) Math.ceil(entity.getHealth()) + " / " + (int) maxHealth + " HP")));
    }

    public void showBar(Player player) {
        if (bar != null) player.showBossBar(bar);
    }

    /** Убирает BossBar, модель, клонов и самого моба (если он ещё жив). */
    public void remove() {
        if (bar != null) Bukkit.getOnlinePlayers().forEach(p -> p.hideBossBar(bar));
        model.remove();
        if (entity != null && !entity.isDead()) entity.remove();
    }

    public Mob entity() {
        return entity;
    }

    public BossType type() {
        return type;
    }
}
