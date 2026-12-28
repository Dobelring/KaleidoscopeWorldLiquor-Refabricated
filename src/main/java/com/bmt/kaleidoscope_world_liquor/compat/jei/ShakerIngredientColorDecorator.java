package com.bmt.kaleidoscope_world_liquor.compat.jei;

import com.bmt.kaleidoscope_world_liquor.util.ModCocktailColors;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.recipe.ShakerRecipe;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.category.extensions.IRecipeCategoryDecorator;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.Ingredient.TagValue;
import net.minecraft.world.item.crafting.Ingredient.Value;

public class ShakerIngredientColorDecorator implements IRecipeCategoryDecorator<RecipeHolder<ShakerRecipe>> {
   public void draw(
      RecipeHolder<ShakerRecipe> recipe,
      IRecipeCategory<RecipeHolder<ShakerRecipe>> category,
      IRecipeSlotsView recipeSlotsView,
      GuiGraphics guiGraphics,
      double mouseX,
      double mouseY
   ) {
      if (!recipeSlotsView.getSlotViews(RecipeIngredientRole.INPUT).isEmpty()) {
         int y = 14;

         for (Ingredient ingredient : ((ShakerRecipe)recipe.value()).getIngredients()) {
            if (!ingredient.isEmpty()) {
               int rgb = getIngredientColor(ingredient);
               if (rgb != -1) {
                  // JEI 在槽位之后绘制装饰器，保留 x=68 的右边框。
                  guiGraphics.fill(69, y, 74, y + 16, 0xFF000000 | rgb);
               }

               y += 18;
            }
         }
      }
   }

   private static int getIngredientColor(Ingredient ingredient) {
      for (Value value : ingredient.values) {
         if (value instanceof TagValue tagValue) {
            int rgb = ModCocktailColors.getCustomColorByTag(tagValue.tag());
            if (rgb != -1) {
               return rgb;
            }
         }
      }

      for (ItemStack stack : ingredient.getItems()) {
         int rgb = ModCocktailColors.getCustomColor(stack.getItem());
         if (rgb != -1) {
            return rgb;
         }
      }

      return -1;
   }
}
