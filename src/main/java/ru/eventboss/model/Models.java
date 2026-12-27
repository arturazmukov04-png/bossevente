package ru.eventboss.model;

import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.util.logging.Level;

/** Безопасная обёртка: классы ModelEngine загружаются только если он установлен. */
public final class Models {
    private Models() { }

    public static ModelHandle attach(Plugin plugin, Entity entity, String modelId) {
        if (modelId == null || modelId.isBlank()
                || !Bukkit.getPluginManager().isPluginEnabled("ModelEngine")) {
            return ModelHandle.NONE;
        }
        try {
            return ModelEngineHook.attach(plugin, entity, modelId);
        } catch (Throwable t) {
            plugin.getLogger().log(Level.WARNING, "Не удалось прикрепить модель " + modelId, t);
            return ModelHandle.NONE;
        }
    }
}
