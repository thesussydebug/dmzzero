package com.dmzzero.condition;

import com.dmzzero.ZeroRegistry;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.character.Character;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

import java.util.Set;

public record FormCondition(String group, String form, String entity) implements LootItemCondition {

    public FormCondition(String group, String form) {
        this(group, form, Subject.THIS);
    }

    @Override
    public LootItemConditionType getType() {
        return ZeroRegistry.FORM_CONDITION.get();
    }

    @Override
    public Set<LootContextParam<?>> getReferencedContextParams() {
        return Subject.params(entity);
    }

    @Override
    public boolean test(LootContext context) {
        StatsData data = Subject.stats(context, entity);
        if (data == null) return false;
        Character c = data.getCharacter();
        return matches(group, form, c.getActiveFormGroup(), c.getActiveForm()) || matches(group, form, c.getActiveStackFormGroup(), c.getActiveStackForm());
    }

    public static boolean matches(String group, String form, String activeGroup, String activeForm) {
        if (activeForm == null || activeForm.isEmpty()) return false;
        return (group.isEmpty() || group.equalsIgnoreCase(activeGroup)) && (form.isEmpty() || form.equalsIgnoreCase(activeForm));
    }

    public static final class Serializer implements net.minecraft.world.level.storage.loot.Serializer<FormCondition> {
        @Override
        public void serialize(JsonObject json, FormCondition condition, JsonSerializationContext context) {
            if (!condition.group.isEmpty()) json.addProperty("group", condition.group);
            if (!condition.form.isEmpty()) json.addProperty("form", condition.form);
            Subject.write(json, condition.entity);
        }

        @Override
        public FormCondition deserialize(JsonObject json, JsonDeserializationContext context) {
            return new FormCondition(GsonHelper.getAsString(json, "group", ""), GsonHelper.getAsString(json, "form", ""), Subject.read(json));
        }
    }
}
