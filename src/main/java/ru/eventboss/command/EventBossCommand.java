package ru.eventboss.command;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import ru.eventboss.boss.BossType;
import ru.eventboss.event.EventManager;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public final class EventBossCommand implements TabExecutor {
    private final EventManager events;

    public EventBossCommand(EventManager events) {
        this.events = events;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("eventboss.admin")) {
            send(sender, "<red>Нет прав.");
            return true;
        }
        String sub = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "";
        switch (sub) {
            case "spawn" -> {
                BossType type = args.length > 1 ? BossType.byId(args[1]) : null;
                if (type == null) send(sender, "<red>/eventboss spawn <frost|blood|shadow|abyss>");
                else start(sender, type);
            }
            case "random" -> {
                BossType[] types = BossType.values();
                start(sender, types[ThreadLocalRandom.current().nextInt(types.length)]);
            }
            case "stop" -> {
                if (!events.isRunning()) {
                    send(sender, "<red>Сейчас нет активного ивента.");
                } else {
                    events.stop();
                    send(sender, "<green>Ивент остановлен.");
                }
            }
            case "tp" -> {
                if (!(sender instanceof Player player)) send(sender, "<red>Только для игроков.");
                else if (!events.isRunning()) send(sender, "<red>Сейчас нет активного ивента.");
                else {
                    player.teleport(events.target());
                    send(sender, "<green>Телепортация выполнена.");
                }
            }
            default -> send(sender, "<yellow>/eventboss <spawn|random|stop|tp>");
        }
        return true;
    }

    private void start(CommandSender sender, BossType type) {
        if (!(sender instanceof Player player)) {
            send(sender, "<red>Спавнить босса может только игрок (нужны координаты).");
        } else if (events.isRunning()) {
            send(sender, "<red>Ивент уже идёт. Сначала /eventboss stop");
        } else {
            events.start(type, player.getLocation());
        }
    }

    private static void send(CommandSender sender, String message) {
        sender.sendMessage(MiniMessage.miniMessage().deserialize(message));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("eventboss.admin")) return List.of();
        if (args.length == 1) return filter(List.of("spawn", "random", "stop", "tp"), args[0]);
        if (args.length == 2 && args[0].equalsIgnoreCase("spawn")) {
            return filter(Arrays.stream(BossType.values()).map(BossType::id).toList(), args[1]);
        }
        return List.of();
    }

    private static List<String> filter(List<String> options, String prefix) {
        String lower = prefix.toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.startsWith(lower)).toList();
    }
}
