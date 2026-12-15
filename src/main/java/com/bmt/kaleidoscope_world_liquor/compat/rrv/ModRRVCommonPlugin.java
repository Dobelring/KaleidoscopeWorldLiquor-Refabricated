package com.bmt.kaleidoscope_world_liquor.compat.rrv;

import cc.cassian.rrv.api.ReliableRecipeViewerPlugin;
import cc.cassian.rrv.common.recipe.ServerRecipeManager;
import com.bmt.kaleidoscope_world_liquor.init.ModRecipes;

public class ModRRVCommonPlugin implements ReliableRecipeViewerPlugin {
    @Override
    public void onIntegrationInitialize() {
        ServerRecipeManager.INSTANCE.synchronizeRecipeType(ModRecipes.FREEZER_SERIALIZER, ModRecipes.FREEZER_RECIPE_TYPE);
    }
}
