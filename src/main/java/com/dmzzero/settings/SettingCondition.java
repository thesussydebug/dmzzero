package com.dmzzero.settings;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.common.crafting.conditions.IConditionSerializer;

public record SettingCondition(String path, ForgeConfigSpec.BooleanValue value) implements ICondition {
    public static final ResourceLocation ID = new ResourceLocation(DMZZero.MOD_ID, "setting");
    private static final Serializer SERIALIZER = new Serializer();

    public static void register() {
        CraftingHelper.register(SERIALIZER);
    }

    public static SettingCondition at(String path) {
        for (SettingsTree.Item item : SettingsTree.of(ZeroConfig.SERVER_SPEC)) {
            if (item.path().equals(path) && item.value() instanceof ForgeConfigSpec.BooleanValue value) return new SettingCondition(path, value);
        }
        throw new JsonSyntaxException("server.toml has no on/off setting called '" + path + "'");
    }

    @Override
    public ResourceLocation getID() {
        return ID;
    }

    @Override
    public boolean test(IContext context) {
        return value.get();
    }

    private static final class Serializer implements IConditionSerializer<SettingCondition> {
        @Override
        public void write(JsonObject json, SettingCondition condition) {
            json.addProperty("path", condition.path());
        }

        @Override
        public SettingCondition read(JsonObject json) {
            return at(GsonHelper.getAsString(json, "path"));
        }

        @Override
        public ResourceLocation getID() {
            return ID;
        }
    }
}
