package com.bmt.kaleidoscope_world_liquor.loot;

import com.github.ysbbbbbb.kaleidoscopetavern.item.BottleBlockItem;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;

public final class RandomBrewLevelFunction implements LootItemFunction {
    public static final RandomBrewLevelFunction INSTANCE = new RandomBrewLevelFunction();
    public static final LootItemFunctionType<RandomBrewLevelFunction> TYPE =
            new LootItemFunctionType<>(MapCodec.unit(INSTANCE));

    private RandomBrewLevelFunction() {
    }

    @Override
    public ItemStack apply(ItemStack stack, LootContext context) {
        BottleBlockItem.setBrewLevel(stack, 3 + context.getRandom().nextInt(4));
        return stack;
    }

    @Override
    public LootItemFunctionType<RandomBrewLevelFunction> getType() {
        return TYPE;
    }
}
