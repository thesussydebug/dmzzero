package com.dmzzero.condition;

import com.dmzzero.ZeroRegistry;
import com.dmzzero.potential.Potential;
import com.dmzzero.potential.PotentialService;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

import java.util.Set;

public record PotentialCondition(int min, int max, String entity) implements LootItemCondition {

    public PotentialCondition(int min, int max) {
        this(min, max, Subject.THIS);
    }

    @Override
    public LootItemConditionType getType() {
        return ZeroRegistry.POTENTIAL_CONDITION.get();
    }

    @Override
    public Set<LootContextParam<?>> getReferencedContextParams() {
        return Subject.params(entity);
    }

    @Override
    public boolean test(LootContext context) {
        ServerPlayer p = Subject.stats(context, entity) == null ? null : Subject.player(context, entity);
        int potential = p == null ? 0 : PotentialService.effective(p);
        return Potential.isValid(potential) && potential >= min && potential <= max;
    }

    public static final class Serializer implements net.minecraft.world.level.storage.loot.Serializer<PotentialCondition> {
        @Override
        public void serialize(JsonObject json, PotentialCondition condition, JsonSerializationContext context) {
            json.addProperty("min", condition.min);
            json.addProperty("max", condition.max);
            Subject.write(json, condition.entity);
        }

        @Override
        public PotentialCondition deserialize(JsonObject json, JsonDeserializationContext context) {
            return new PotentialCondition(GsonHelper.getAsInt(json, "min", Potential.MIN), GsonHelper.getAsInt(json, "max", Potential.MAX), Subject.read(json));
        }
    }
}
