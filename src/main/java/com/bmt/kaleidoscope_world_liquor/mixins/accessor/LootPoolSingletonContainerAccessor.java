package com.bmt.kaleidoscope_world_liquor.mixins.accessor;

import java.util.List;
import java.util.function.BiFunction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import org.spongepowered.asm.mixin.Mutable;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LootPoolSingletonContainer.class)
public interface LootPoolSingletonContainerAccessor {
    @Accessor("functions")
    List<LootItemFunction> kwl$getFunctions();

    @Mutable
    @Accessor("functions")
    void kwl$setFunctions(List<LootItemFunction> functions);

    @Mutable
    @Accessor("compositeFunction")
    void kwl$setCompositeFunction(BiFunction<ItemStack, LootContext, ItemStack> function);
}
