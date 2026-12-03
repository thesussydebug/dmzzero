package com.dmzzero.compat.jei;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.util.ArrayList;
import java.util.List;

final class WishJson {
    private WishJson() {
    }

    record Item(String id, int count) {
    }

    static List<Item> single(JsonObject wish) {
        JsonElement id = wish.get("itemId"), count = wish.get("count");
        return id == null || id.isJsonNull() ? List.of() : List.of(new Item(id.getAsString(), count == null ? 1 : count.getAsInt()));
    }

    static List<Item> pairs(JsonObject wish) {
        List<Item> items = new ArrayList<>();
        for (JsonObject pair : list(wish)) {
            String id = null;
            int count = 1;
            for (String key : pair.keySet()) {
                if (!(pair.get(key) instanceof JsonPrimitive value)) continue;
                if (value.isNumber()) count = value.getAsInt();
                else id = value.getAsString();
            }
            if (id != null) items.add(new Item(id, count));
        }
        return items;
    }

    static List<JsonObject> list(JsonObject wish) {
        List<JsonObject> items = new ArrayList<>();
        JsonElement array = wish.get("items");
        if (array == null || !array.isJsonArray()) return items;
        for (JsonElement item : array.getAsJsonArray()) {
            if (item.isJsonObject()) items.add(item.getAsJsonObject());
        }
        return items;
    }
}
