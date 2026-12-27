package ru.eventboss;

import org.bukkit.plugin.java.JavaPlugin;
import ru.eventboss.command.EventBossCommand;
import ru.eventboss.event.EventManager;
import ru.eventboss.listener.BossListener;
import ru.eventboss.reward.RewardManager;

import java.util.Objects;

public final class EventBossPlugin extends JavaPlugin {
    private EventManager events;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        RewardManager rewards = new RewardManager(this);
        events = new EventManager(this, rewards);

        EventBossCommand command = new EventBossCommand(events);
        var pluginCommand = Objects.requireNonNull(getCommand("eventboss"));
        pluginCommand.setExecutor(command);
        pluginCommand.setTabCompleter(command);

        getServer().getPluginManager().registerEvents(new BossListener(this, events), this);
        getServer().getPluginManager().registerEvents(rewards, this);
    }

    @Override
    public void onDisable() {
        if (events != null) events.stop();
    }
}
