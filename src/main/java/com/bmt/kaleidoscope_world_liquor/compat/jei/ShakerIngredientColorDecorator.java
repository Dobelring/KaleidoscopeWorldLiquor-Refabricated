package com.bmt.kaleidoscope_world_liquor.compat.jei;

import com.bmt.kaleidoscope_world_liquor.mixin.IngredientAccessor;
import com.bmt.kaleidoscope_world_liquor.util.ModCocktailColors;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.recipe.ShakerRecipe;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.category.extensions.IRecipeCategoryDecorator;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

final class ShakerIngredientColorDecorator implements IRecipeCategoryDecorator<RecipeHolder<ShakerRecipe>> {
    @Override
    public void draw(RecipeHolder<ShakerRecipe> recipe, IRecipeCategory<RecipeHolder<ShakerRecipe>> category,
                     IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        if (slots.getSlotViews(RecipeIngredientRole.INPUT).isEmpty()) return;
        int y = 14;
        for (Ingredient ingredient : recipe.value().ingredients()) {
            if (ingredient.isEmpty()) continue;
            int rgb = ((IngredientAccessor) (Object) ingredient).kwl$getValues().unwrapKey()
                    .map(ModCocktailColors::getCustomColorByTag).orElse(ModCocktailColors.NO_COLOR);
            if (rgb == ModCocktailColors.NO_COLOR) {
                rgb = ingredient.items().mapToInt(item -> ModCocktailColors.getCustomColor(item.value()))
                        .filter(color -> color != ModCocktailColors.NO_COLOR).findFirst().orElse(ModCocktailColors.NO_COLOR);
            }
            if (rgb != ModCocktailColors.NO_COLOR) graphics.fill(69, y, 74, y + 16, 0xFF000000 | rgb);
            y += 18;
        }
    }
}
