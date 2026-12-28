package com.bmt.kaleidoscope_world_liquor.compat.jei;

import com.github.ysbbbbbb.kaleidoscopetavern.compat.jei.category.ShakerRecipeCategory;
import mezz.jei.api.registration.IAdvancedRegistration;
import com.bmt.kaleidoscope_world_liquor.KaleidoscopeWorldLiquor;
import com.bmt.kaleidoscope_world_liquor.init.ModItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

@JeiPlugin
public class ModJeiPlugin implements IModPlugin {
    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        registration.addRecipeCategoryDecorator(ShakerRecipeCategory.TYPE, new ShakerIngredientColorDecorator());
    }

    private static final Identifier UID = Identifier.fromNamespaceAndPath(KaleidoscopeWorldLiquor.MOD_ID, "jei");

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new FreezerCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(FreezerCategory.TYPE, FreezerCategory.getRecipes());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(FreezerCategory.TYPE, ModItems.FREEZER);
    }

    @Override
    public @NotNull Identifier getPluginUid() {
        return UID;
    }
}
