package com.dmzzero.compat.jei;

import com.dmzzero.DMZZero;
import com.dmzzero.saibamen.SaibamanSeeds;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IExtraIngredientRegistration;
import mezz.jei.api.registration.IModIngredientRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

@JeiPlugin
public final class ZeroJeiPlugin implements IModPlugin {
    private static final ResourceLocation ID = new ResourceLocation(DMZZero.MOD_ID, "jei");
    private static final ResourceLocation TAB_ICON = new ResourceLocation(DMZZero.MOD_ID, "tab_icon");
    private final JeiCatalog catalog = new JeiCatalog();

    @Override
    public ResourceLocation getPluginUid() {
        return ID;
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(Items.WHEAT_SEEDS, new ISubtypeInterpreter<ItemStack>() {
            @Override
            public Object getSubtypeData(ItemStack stack, UidContext context) {
                return SaibamanSeeds.isSeed(stack) ? "saibaman_seed" : null;
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                return SaibamanSeeds.isSeed(stack) ? "saibaman_seed" : IIngredientSubtypeInterpreter.NONE;
            }
        });
    }

    @Override
    public void registerExtraIngredients(IExtraIngredientRegistration registration) {
        registration.addExtraItemStacks(List.of(InfoPages.saibamanSeedStack()));
    }

    @Override
    public void registerIngredients(IModIngredientRegistration registration) {
        catalog.registerIngredients(registration);
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        catalog.registerCategories(registration);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        catalog.registerRecipes(registration);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        Item icon = ForgeRegistries.ITEMS.getValue(TAB_ICON);
        if (icon != null && icon != Items.AIR) {
            runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, List.of(new ItemStack(icon)));
        }
        catalog.start(runtime);
    }

    @Override
    public void onRuntimeUnavailable() {
        catalog.stop();
    }
}
