package com.dmzzero.condition;

import com.dmzzero.ZeroRegistry;
import com.dragonminez.common.stats.StatsData;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

import java.util.Set;

public record PowerCondition(double min, double max, String entity) implements LootItemCondition {

    public PowerCondition(double min, double max) {
        this(min, max, Subject.THIS);
    }

    @Override
    public LootItemConditionType getType() {
        return ZeroRegistry.POWER_CONDITION.get();
    }

    @Override
    public Set<LootContextParam<?>> getReferencedContextParams() {
        return Subject.params(entity);
    }

    @Override
    public boolean test(LootContext context) {
        StatsData data = Subject.stats(context, entity);
        if (data == null) return false;
        double power = data.getBattlePowerExact();
        return power < Float.MAX_VALUE && power >= min && power <= max;
    }

    public static final class Serializer implements net.minecraft.world.level.storage.loot.Serializer<PowerCondition> {
        @Override
        public void serialize(JsonObject json, PowerCondition condition, JsonSerializationContext context) {
            json.addProperty("min", condition.min);
            if (condition.max != Double.MAX_VALUE) json.addProperty("max", condition.max);
            Subject.write(json, condition.entity);
        }

        @Override
        public PowerCondition deserialize(JsonObject json, JsonDeserializationContext context) {
            return new PowerCondition(GsonHelper.getAsDouble(json, "min", 0.0), GsonHelper.getAsDouble(json, "max", Double.MAX_VALUE), Subject.read(json));
        }
    }
}
