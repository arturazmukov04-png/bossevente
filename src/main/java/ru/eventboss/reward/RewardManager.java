package ru.eventboss.reward;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;
import ru.eventboss.boss.BossType;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Выдаёт награды; если победитель вышел, сохраняет их до следующего входа. */
public final class RewardManager implements Listener {
    private final Plugin plugin;
    private final File file;
    private final YamlConfiguration pending;

    public RewardManager(Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "pending.yml");
        this.pending = YamlConfiguration.loadConfiguration(file);
    }

    public void give(UUID id, String name, BossType type) {
        List<String> commands = plugin.getConfig().getStringList("bosses." + type.id() + ".reward-commands");
        if (Bukkit.getPlayer(id) != null) {
            run(name, commands);
            return;
        }
        List<String> queued = new ArrayList<>(pending.getStringList(id.toString()));
        queued.addAll(commands);
        pending.set(id.toString(), queued);
        save();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        String key = event.getPlayer().getUniqueId().toString();
        if (!pending.contains(key)) return;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!event.getPlayer().isOnline() || !pending.contains(key)) return;
            List<String> commands = pending.getStringList(key);
            pending.set(key, null);
            save();
            run(event.getPlayer().getName(), commands);
        }, 40L);
    }

    private void run(String name, List<String> commands) {
        for (String command : commands) {
            String line = command.replace("%player%", name);
            if (!Bukkit.dispatchCommand(Bukkit.getConsoleSender(), line)) {
                plugin.getLogger().warning("Команда награды не выполнена: " + line);
            }
        }
    }

    private void save() {
        try {
            pending.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Не удалось сохранить pending.yml: " + e.getMessage());
        }
    }
}
