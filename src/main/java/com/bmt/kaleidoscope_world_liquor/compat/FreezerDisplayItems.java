package com.bmt.kaleidoscope_world_liquor.compat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

public final class FreezerDisplayItems {
    private FreezerDisplayItems() {
    }

    public static ItemStack findBucketFor(net.minecraft.world.level.material.Fluid fluid) {
        if (fluid == com.bmt.kaleidoscope_world_liquor.fluids.MilkFluid.STILL) {
            return new ItemStack(net.minecraft.world.item.Items.MILK_BUCKET);
        }
        if (fluid == net.minecraft.world.level.material.Fluids.WATER) {
            return new ItemStack(net.minecraft.world.item.Items.WATER_BUCKET);
        }
        if (fluid == net.minecraft.world.level.material.Fluids.LAVA) {
            return new ItemStack(net.minecraft.world.item.Items.LAVA_BUCKET);
        }
        for (var entry : BuiltInRegistries.ITEM.entrySet()) {
            if (entry.getValue() instanceof net.minecraft.world.item.BucketItem b
                    && !(entry.getValue() instanceof net.minecraft.world.item.MobBucketItem)
                    && b.getContent() == fluid) {
                return new ItemStack(entry.getValue());
            }
        }
        return ItemStack.EMPTY;
    }
}
