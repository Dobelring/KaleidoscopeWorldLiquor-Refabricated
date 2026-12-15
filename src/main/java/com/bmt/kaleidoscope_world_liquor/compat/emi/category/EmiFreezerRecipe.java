package com.bmt.kaleidoscope_world_liquor.compat.emi.category;

import com.bmt.kaleidoscope_world_liquor.crafting.FreezerRecipe;
import com.bmt.kaleidoscope_world_liquor.init.ModBlocks;
import com.bmt.kaleidoscope_world_liquor.init.ModRecipes;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

public class EmiFreezerRecipe extends BasicEmiRecipe {
   public static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(
      new ResourceLocation("kaleidoscope_world_liquor", "freezer"),
      EmiStack.of(ModBlocks.FREEZER)
   ) {
      @Override
      public Component getName() {
         return Component.translatable("block.kaleidoscope_world_liquor.freezer");
      }
   };

   private static final ResourceLocation BG = new ResourceLocation("kaleidoscope_world_liquor", "textures/gui/jei/freezer.png");
   private static final int WIDTH = 180;
   private static final int HEIGHT = 150;

   private final Component freezeTimeTooltip;

   public EmiFreezerRecipe(ResourceLocation id, List<EmiIngredient> inputs, List<EmiIngredient> catalysts, List<EmiStack> outputs, Component freezeTimeTooltip) {
      super(CATEGORY, id, WIDTH, HEIGHT);
      this.inputs = inputs;
      this.catalysts = catalysts;
      this.outputs = outputs;
      this.freezeTimeTooltip = freezeTimeTooltip;
   }

   public static void register(EmiRegistry registry) {
      registry.addCategory(CATEGORY);
      registry.addWorkstation(CATEGORY, EmiStack.of(ModBlocks.FREEZER));

      registry.getRecipeManager().getAllRecipesFor(ModRecipes.FREEZER_TYPE).forEach(recipe -> {
         List<EmiIngredient> inputs = new java.util.ArrayList<>();

         Fluid inputFluid = recipe.getInputFluid().getFluid();
         int fluidAmount = recipe.getFluidAmount();
         Item bucketItem = inputFluid.getBucket();
         if (bucketItem != null && bucketItem != Items.AIR) {
            inputs.add(EmiStack.of(bucketItem, Math.max(1, fluidAmount / 1000)));
         } else {
            inputs.add(EmiStack.of(inputFluid, fluidAmount * 81L));
         }

         for (Ingredient ingredient : recipe.getIngredients()) {
            if (!ingredient.isEmpty()) {
               inputs.add(EmiIngredient.of(ingredient));
            }
         }

         List<EmiStack> outputs = List.of(EmiStack.of(recipe.getResultItem()));

         List<EmiIngredient> catalysts = new java.util.ArrayList<>();
         Ingredient carrier = recipe.getExtractIngredient();
         if (!carrier.isEmpty()) {
            catalysts.add(EmiIngredient.of(carrier));
         }

         int seconds = recipe.getCraftTime() / 20;
         Component freezeTimeTooltip = Component.translatable("jei.kaleidoscope_world_liquor.freezer.freeze_time", seconds)
            .withStyle(ChatFormatting.GRAY);

         registry.addRecipe(new EmiFreezerRecipe(recipe.getId(), inputs, catalysts, outputs, freezeTimeTooltip));
      });
   }

   @Override
   public void addWidgets(WidgetHolder widgets) {
      widgets.addTexture(BG, 1, 1, WIDTH, HEIGHT, 0, 0);

      for (int i = 0; i < inputs.size(); i++) {
         widgets.addSlot(inputs.get(i), i == 0 ? 10 : 30 + (i - 1) * 18, 9);
      }

      if (!outputs.isEmpty()) {
         widgets.addSlot(outputs.get(0), 148, 82)
            .recipeContext(this)
            .large(true)
            .appendTooltip(freezeTimeTooltip);
      }

      if (!catalysts.isEmpty()) {
         widgets.addSlot(catalysts.get(0), 115, 100);
      }
   }
}
