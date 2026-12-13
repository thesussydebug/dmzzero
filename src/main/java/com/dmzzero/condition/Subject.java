package com.dmzzero.condition;

import com.dmzzero.ZeroConfig;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.google.gson.JsonObject;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;

import java.util.Set;

final class Subject {
    static final String THIS = "this";

    private Subject() {
    }

    static LootContext.EntityTarget target(String entity) {
        return LootContext.EntityTarget.getByName(entity);
    }

    static Set<LootContextParam<?>> params(String entity) {
        return Set.of(target(entity).getParam());
    }

    static String read(JsonObject json) {
        String entity = GsonHelper.getAsString(json, "entity", THIS);
        target(entity);
        return entity;
    }

    static void write(JsonObject json, String entity) {
        if (!THIS.equals(entity)) json.addProperty("entity", entity);
    }

    static ServerPlayer player(LootContext context, String entity) {
        if (!ZeroConfig.SERVER.conditions.get()) return null;
        return context.getParamOrNull(target(entity).getParam()) instanceof ServerPlayer p ? p : null;
    }

    static StatsData stats(LootContext context, String entity) {
        ServerPlayer p = player(context, entity);
        StatsData data = p == null ? null : StatsProvider.get(StatsCapability.INSTANCE, p).orElse(null);
        return data != null && data.getStatus().isHasCreatedCharacter() ? data : null;
    }
}
