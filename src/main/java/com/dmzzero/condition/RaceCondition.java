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

public record RaceCondition(String race, String entity) implements LootItemCondition {

    public RaceCondition(String race) {
        this(race, Subject.THIS);
    }

    @Override
    public LootItemConditionType getType() {
        return ZeroRegistry.RACE_CONDITION.get();
    }

    @Override
    public Set<LootContextParam<?>> getReferencedContextParams() {
        return Subject.params(entity);
    }

    @Override
    public boolean test(LootContext context) {
        StatsData data = Subject.stats(context, entity);
        return data != null && race.equalsIgnoreCase(data.getCharacter().getRaceName());
    }

    public static final class Serializer implements net.minecraft.world.level.storage.loot.Serializer<RaceCondition> {
        @Override
        public void serialize(JsonObject json, RaceCondition condition, JsonSerializationContext context) {
            json.addProperty("race", condition.race);
            Subject.write(json, condition.entity);
        }

        @Override
        public RaceCondition deserialize(JsonObject json, JsonDeserializationContext context) {
            return new RaceCondition(GsonHelper.getAsString(json, "race"), Subject.read(json));
        }
    }
}
