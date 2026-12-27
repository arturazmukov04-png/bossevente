package ru.eventboss.event;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import ru.eventboss.boss.ActiveBoss;
import ru.eventboss.boss.BossType;
import ru.eventboss.reward.RewardManager;

import java.util.UUID;

public final class EventManager {
    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final Plugin plugin;
    private final RewardManager rewards;
    private BukkitTask task;
    private ActiveBoss boss;
    private Location spawn;

    public EventManager(Plugin plugin, RewardManager rewards) {
        this.plugin = plugin;
        this.rewards = rewards;
    }

    public boolean isRunning() {
        return spawn != null;
    }

    public ActiveBoss boss() {
        return boss;
    }

    public Location target() {
        if (boss != null) return boss.entity().getLocation();
        return spawn == null ? null : spawn.clone();
    }

    public void start(BossType type, Location location) {
        spawn = location.clone();
        forceChunks(true);
        int seconds = Math.max(0, plugin.getConfig().getInt("countdown-seconds", 180));
        TagResolver info = info(type);

        broadcast("<gold><bold>МИРОВОЙ БОСС!</bold></gold> <boss><reset><yellow> появится через <white>"
                + format(seconds) + "</white>.\n<gray>Мир: <white><world></white>, X: <white><x></white>, "
                + "Y: <white><y></white>, Z: <white><z></white>\n<gray>Награда: <weapon>", info);
        Title title = Title.title(MM.deserialize("<boss>", info),
                MM.deserialize("<gray><x> <y> <z> (<world>) <dark_gray>• <weapon>", info));
        Bukkit.getOnlinePlayers().forEach(p -> p.showTitle(title));

        task = new BukkitRunnable() {
            private int left = seconds;

            @Override
            public void run() {
                if (left <= 0) {
                    cancel();
                    spawnBoss(type);
                    return;
                }
                beam(type);
                if (left != seconds && (left == 120 || left == 60 || left == 30 || left == 10 || left <= 5)) {
                    broadcast("<yellow><boss><reset><yellow> появится через <white>" + format(left), info);
                }
                left--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void spawnBoss(BossType type) {
        if (spawn.getWorld().getDifficulty() == Difficulty.PEACEFUL) {
            broadcast("<red>Ивент отменён: в мире мирная сложность.", TagResolver.empty());
            stop();
            return;
        }
        boss = ActiveBoss.create(plugin, type, spawn);
        if (!boss.spawn()) {
            broadcast("<red>Ивент отменён: сервер или другой плагин запретил спавн босса.", TagResolver.empty());
            stop();
            return;
        }
        Bukkit.getOnlinePlayers().forEach(p ->
                p.playSound(p.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1f, 0.8f));
        broadcast("<red><bold>Босс явился!</bold> <boss>", info(type));

        task = new BukkitRunnable() {
            @Override
            public void run() {
                if (boss == null) {
                    cancel();
                } else if (!boss.entity().isValid() && !boss.entity().isDead()) {
                    broadcast("<red>Босс исчез, ивент отменён.", TagResolver.empty());
                    EventManager.this.stop();
                } else if (boss.entity().isValid()) {
                    boss.tick();
                }
            }
        }.runTaskTimer(plugin, 5L, 5L);
    }

    public void onBossDeath() {
        BossType type = boss.type();
        UUID winner = boss.winner();
        stop();
        if (winner == null) {
            broadcast("<gray><boss><reset><gray> пал, но победителя нет.", info(type));
            return;
        }
        OfflinePlayer player = Bukkit.getOfflinePlayer(winner);
        String name = player.getName() == null ? winner.toString() : player.getName();
        broadcast("<green><bold>ПОБЕДА!</bold> <white><player></white> одолел босса <boss><reset> "
                        + "<gray>и получает <weapon>",
                TagResolver.resolver(info(type), Placeholder.unparsed("player", name)));
        rewards.give(winner, name, type);
    }

    /** Отменяет ивент и удаляет всё, что с ним связано. */
    public void stop() {
        if (task != null) task.cancel();
        task = null;
        if (boss != null) boss.remove();
        boss = null;
        if (spawn != null) forceChunks(false);
        spawn = null;
    }

    private void forceChunks(boolean force) {
        World world = spawn.getWorld();
        int cx = spawn.getBlockX() >> 4;
        int cz = spawn.getBlockZ() >> 4;
        for (int x = cx - 3; x <= cx + 3; x++) {
            for (int z = cz - 3; z <= cz + 3; z++) {
                if (force) world.addPluginChunkTicket(x, z, plugin);
                else world.removePluginChunkTicket(x, z, plugin);
            }
        }
    }

    private void beam(BossType type) {
        Particle.DustOptions dust = new Particle.DustOptions(type.color, 2f);
        for (double y = 0; y < 40; y += 0.5) {
            spawn.getWorld().spawnParticle(Particle.DUST, spawn.getX(), spawn.getY() + y, spawn.getZ(),
                    3, 0.15, 0.2, 0.15, 0, dust, true);
        }
        Particle accent = switch (type) {
            case FROST -> Particle.SNOWFLAKE;
            case BLOOD -> Particle.FLAME;
            case SHADOW -> Particle.SQUID_INK;
            case ABYSS -> Particle.BUBBLE_POP;
        };
        spawn.getWorld().spawnParticle(accent, spawn.clone().add(0, 1, 0), 30, 1.5, 0.5, 1.5, 0.02);
    }

    private TagResolver info(BossType type) {
        String path = "bosses." + type.id() + ".";
        return TagResolver.resolver(
                Placeholder.component("boss", MM.deserialize(plugin.getConfig().getString(path + "name", type.id()))),
                Placeholder.component("weapon", MM.deserialize(plugin.getConfig().getString(path + "weapon", "?"))),
                Placeholder.unparsed("world", spawn != null ? spawn.getWorld().getName() : "-"),
                Placeholder.unparsed("x", spawn != null ? String.valueOf(spawn.getBlockX()) : "-"),
                Placeholder.unparsed("y", spawn != null ? String.valueOf(spawn.getBlockY()) : "-"),
                Placeholder.unparsed("z", spawn != null ? String.valueOf(spawn.getBlockZ()) : "-"));
    }

    private static String format(int seconds) {
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    private static void broadcast(String message, TagResolver resolver) {
        Component component = MM.deserialize(message, resolver);
        Bukkit.broadcast(component);
    }
}
