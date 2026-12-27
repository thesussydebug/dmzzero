package com.dmzzero.compat.jei;

import com.dmzzero.ZeroConfig;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.vanilla.IJeiIngredientInfoRecipe;
import mezz.jei.api.registration.IModIngredientRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;

import java.util.List;
import java.util.function.Consumer;

final class JeiCatalog {
    private static final int CHECK_TICKS = 20;
    private final MasterNpcs npcs = new MasterNpcs();
    private final MasterPages pages = new MasterPages(npcs);
    private final LiveSkills skills = new LiveSkills();
    private final LiveRecipes<MasterPage> masters = new LiveRecipes<>(MasterCategory.TYPE, pages::source, pages::all);
    private final LiveRecipes<WishRecipe> wishes = new LiveRecipes<>(WishCategory.TYPE, WishRecipes::source, WishRecipes::all);
    private final LiveRecipes<IJeiIngredientInfoRecipe> info = new LiveRecipes<>(RecipeTypes.INFORMATION, InfoPages::source, this::infoRecipes);
    private final LiveRecipes<FuelRecipe> fuels = new LiveRecipes<>(FuelCategory.TYPE, ZeroConfig.CLIENT.jeiBlocks::get, () -> FuelRecipe.all(this.runtime));
    private final Consumer<TickEvent.ClientTickEvent> listener = this::onClientTick;
    private IIngredientManager ingredients;
    private IJeiRuntime runtime;
    private boolean registered;
    private int ticks;

    void registerIngredients(IModIngredientRegistration registration) {
        skills.register(registration, pages.skills());
    }

    void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new MasterCategory(npcs, gui), new WishCategory(gui), new FuelCategory(gui));
    }

    void registerRecipes(IRecipeRegistration registration) {
        registered = false;
        ingredients = registration.getIngredientManager();
        masters.register(registration);
        wishes.register(registration);
        info.register(registration);
        fuels.register(registration);
        registered = true;
    }

    void start(IJeiRuntime available) {
        if (!registered) return;
        if (runtime == null) MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, TickEvent.ClientTickEvent.class, listener);
        runtime = available;
        ticks = 0;
        fuels.replace(runtime.getRecipeManager());
    }

    void stop() {
        MinecraftForge.EVENT_BUS.unregister(listener);
        registered = false;
        runtime = null;
        masters.forget();
        wishes.forget();
        info.forget();
        fuels.forget();
        npcs.forget();
    }

    private void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().level == null || ++ticks < CHECK_TICKS) return;
        ticks = 0;
        if (masters.changed()) {
            skills.replace(runtime.getIngredientManager(), pages.skills());
            masters.replace(runtime.getRecipeManager());
        }
        if (wishes.changed()) wishes.replace(runtime.getRecipeManager());
        if (info.changed()) info.replace(runtime.getRecipeManager());
        if (fuels.changed()) fuels.replace(runtime.getRecipeManager());
    }

    private List<IJeiIngredientInfoRecipe> infoRecipes() {
        return InfoRecipe.of(InfoPages.all(), ingredients);
    }
}
