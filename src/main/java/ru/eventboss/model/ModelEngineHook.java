package ru.eventboss.model;

import com.ticxo.modelengine.api.ModelEngineAPI;
import com.ticxo.modelengine.api.model.ActiveModel;
import com.ticxo.modelengine.api.model.ModeledEntity;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

final class ModelEngineHook {
    private ModelEngineHook() { }

    static ModelHandle attach(Plugin plugin, Entity entity, String modelId) {
        if (ModelEngineAPI.getBlueprint(modelId) == null) {
            plugin.getLogger().warning("Модель '" + modelId + "' не найдена, используется ванильный моб.");
            return ModelHandle.NONE;
        }
        ActiveModel model = ModelEngineAPI.createActiveModel(modelId);
        ModeledEntity modeled = ModelEngineAPI.createModeledEntity(entity);
        modeled.addModel(model, true);
        modeled.setBaseEntityVisible(false);

        return new ModelHandle() {
            @Override
            public void playAttack() {
                model.getAnimationHandler().playAnimation("attack", 0.1, 0.1, 1.0, true);
            }

            @Override
            public void remove() {
                modeled.destroy();
            }
        };
    }
}
