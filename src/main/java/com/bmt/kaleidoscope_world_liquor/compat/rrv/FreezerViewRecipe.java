package com.bmt.kaleidoscope_world_liquor.compat.rrv;

import cc.cassian.rrv.api.recipe.ReliableClientRecipe;
import cc.cassian.rrv.api.recipe.ReliableClientRecipeType;
import cc.cassian.rrv.common.extra.FluidStack;
import cc.cassian.rrv.common.recipe.inventory.SlotContent;
import com.bmt.kaleidoscope_world_liquor.compat.FreezerDisplayItems;
import cc.cassian.rrv.common.recipe.inventory.RecipeViewMenu;
import com.bmt.kaleidoscope_world_liquor.crafting.FreezerRecipe;
import net.minecraft.resources.Identifier;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;

public class FreezerViewRecipe implements ReliableClientRecipe {
    private final Identifier id;
    private final SlotContent fluid;
    private final List<SlotContent> items;
    private final SlotContent carrier;
    private final SlotContent output;

    public FreezerViewRecipe(Identifier id, FreezerRecipe recipe) {
        this.id = id;
        fluid = BuiltInRegistries.FLUID.get(recipe.fluid()).map(holder -> {
            var bucket = FreezerDisplayItems.findBucketFor(holder.value());
            return bucket.isEmpty() || recipe.fluidAmount() != 1000 ? SlotContent.of(new FluidStack(holder.value(), recipe.fluidAmount()))
                    : SlotContent.of(bucket);
        }).orElseGet(SlotContent::of);
        items = recipe.ingredients().stream().filter(input -> !input.isEmpty()).map(SlotContent::of).toList();
        carrier = recipe.extractIngredient().map(SlotContent::of).orElse(null);
        output = SlotContent.of(recipe.result());
    }

    @Override
    public Identifier getId() {
        return id;
    }

    @Override
    public ReliableClientRecipeType getType() {
        return FreezerViewType.INSTANCE;
    }

    @Override
    public void bindSlots(RecipeViewMenu.SlotFillContext slots) {
        slots.bindSlot(0, fluid);
        for (int i = 0; i < 4; i++) {
            slots.bindSlot(i + 1, i < items.size() ? items.get(i) : SlotContent.of());
        }
        slots.bindSlot(5, carrier == null ? SlotContent.of() : carrier);
        slots.bindSlot(6, output);
    }

    @Override
    public List<SlotContent> getIngredients() {
        var inputs = new ArrayList<SlotContent>();
        inputs.add(fluid);
        inputs.addAll(items);
        if (carrier != null) {
            inputs.add(carrier);
        }
        return inputs;
    }

    @Override
    public List<SlotContent> getResults() {
        return List.of(output);
    }
}
