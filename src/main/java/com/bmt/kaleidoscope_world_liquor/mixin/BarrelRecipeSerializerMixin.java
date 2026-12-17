package com.bmt.kaleidoscope_world_liquor.mixin;

import com.github.ysbbbbbb.kaleidoscopetavern.crafting.serializer.BarrelRecipeSerializer;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.HolderSet;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BarrelRecipeSerializer.class)
abstract class BarrelRecipeSerializerMixin {
    // 酒馆 1.2.0.15 在解码时检查空原料。标签此时尚未绑定，必须留到配方匹配时再解析。
    @WrapOperation(method = "normalizeIngredients", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/Ingredient;isEmpty()Z"))
    private static boolean kwl$keepUnboundTags(Ingredient ingredient, Operation<Boolean> original) {
        var values = ((IngredientAccessor) (Object) ingredient).kwl$getValues();
        if (values instanceof HolderSet.Named<?> tag && !tag.isBound()) {
            return false;
        }
        return original.call(ingredient);
    }
}
