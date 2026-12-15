package com.bmt.kaleidoscope_world_liquor.compat.rrv;

import cc.cassian.rrv.api.ReliableRecipeViewerClientPlugin;
import cc.cassian.rrv.api.recipe.ItemView;
import cc.cassian.rrv.client.recipe.ClientRecipeManager;
import com.bmt.kaleidoscope_world_liquor.crafting.FreezerInput;
import com.bmt.kaleidoscope_world_liquor.crafting.FreezerRecipe;
import com.bmt.kaleidoscope_world_liquor.init.ModRecipes;

public class ModRRVPlugin implements ReliableRecipeViewerClientPlugin {
    @Override
    public void onIntegrationInitialize() {
        ItemView.addClientRecipeProvider(list -> ClientRecipeManager.INSTANCE
                .<FreezerInput, FreezerRecipe>getRecipesForType(ModRecipes.FREEZER_RECIPE_TYPE)
                .forEach(holder -> list.add(new FreezerViewRecipe(holder.id().identifier(), holder.value()))));
    }
}
