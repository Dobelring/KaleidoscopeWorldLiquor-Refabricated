package com.bmt.kaleidoscope_world_liquor.mixin;

import com.bmt.kaleidoscope_world_liquor.init.ModEnchantments;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AnvilMenu.class)
abstract class AnvilMenuMixin {
    @ModifyExpressionValue(method = "createResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;canStoreEnchantments(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean kwl$onlyCombineBooks(boolean allowed) {
        AnvilMenu menu = (AnvilMenu) (Object) this;
        var right = menu.getSlot(1).getItem();
        if (!allowed || !right.is(Items.ENCHANTED_BOOK) || menu.getSlot(0).getItem().is(Items.ENCHANTED_BOOK)) {
            return allowed;
        }
        var stored = right.get(DataComponents.STORED_ENCHANTMENTS);
        return stored == null || stored.keySet().stream().noneMatch(key -> key.is(ModEnchantments.BREW_ACCELERATOR));
    }
}
