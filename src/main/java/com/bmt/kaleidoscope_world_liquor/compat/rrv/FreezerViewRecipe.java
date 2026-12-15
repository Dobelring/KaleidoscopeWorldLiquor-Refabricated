package com.bmt.kaleidoscope_world_liquor.compat.rrv;

import cc.cassian.rrv.api.recipe.ReliableClientRecipe;
import cc.cassian.rrv.api.recipe.ReliableClientRecipeType;
import cc.cassian.rrv.common.extra.FluidStack;
import cc.cassian.rrv.common.recipe.inventory.SlotContent;
import com.bmt.kaleidoscope_world_liquor.compat.FreezerDisplayItems;
import cc.cassian.rrv.api.recipe.SlotPlacementDefinition;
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
            return bucket.isEmpty() ? SlotContent.of(new FluidStack(holder.value(), recipe.fluidAmount()))
                    : SlotContent.of(bucket);
        }).orElseGet(SlotContent::of);
        items = recipe.ingredients().stream().filter(input -> !input.isEmpty()).map(SlotContent::of).toList();
        carrier = recipe.carrier().map(SlotContent::of).orElse(null);
        output = SlotContent.of(recipe.result().create());
    }

    @Override
    public ReliableClientRecipeType getType() {
        return FreezerViewType.INSTANCE;
    }

    @Override
    public Identifier getId() {
        return id;
    }

    @Override
    public void addSlots(SlotPlacementDefinition slots) {
        slots.addItemSlot(fluid, 10, 9);
        for (int i = 0; i < items.size(); i++) {
            slots.addItemSlot(items.get(i), 30 + i * 18, 9);
        }
        if (carrier != null) {
            slots.addItemSlot(carrier, 115, 100);
        }
        slots.addItemSlot(output, 152, 86);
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
