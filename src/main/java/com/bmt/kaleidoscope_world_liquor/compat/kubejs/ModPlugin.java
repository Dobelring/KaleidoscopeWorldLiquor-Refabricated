package com.bmt.kaleidoscope_world_liquor.compat.kubejs;

import com.bmt.kaleidoscope_world_liquor.KaleidoscopeWorldLiquor;
import dev.latvian.mods.kubejs.KubeJSPlugin;
import dev.latvian.mods.kubejs.item.InputItem;
import dev.latvian.mods.kubejs.recipe.component.ItemComponents;
import dev.latvian.mods.kubejs.recipe.component.NumberComponent;
import dev.latvian.mods.kubejs.recipe.component.StringComponent;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchema;
import dev.latvian.mods.kubejs.recipe.schema.RegisterRecipeSchemasEvent;

public final class ModPlugin extends KubeJSPlugin {
    @Override
    public void registerRecipeSchemas(RegisterRecipeSchemasEvent event) {
        event.register(KaleidoscopeWorldLiquor.id("freezer"), new RecipeSchema(
                ItemComponents.INPUT_ARRAY.key("ingredients"),
                ItemComponents.OUTPUT.key("result"),
                StringComponent.NON_EMPTY.key("fluid"),
                StringComponent.NON_EMPTY.key("texture").optional("minecraft:block/snow"),
                NumberComponent.INT.key("fluid_amount").optional(1000),
                NumberComponent.INT.key("craft_time").optional(200),
                ItemComponents.INPUT.key("carrier").optional(InputItem.EMPTY)));
    }
}
