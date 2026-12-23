package com.bmt.kaleidoscope_world_liquor.mixin;

import com.bmt.kaleidoscope_world_liquor.event.DrinkingSounds;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class UseItemEventsMixin {
    @Inject(method = "updateUsingItem", at = @At("TAIL"))
    private void kwl$onTickUsingItem(@NotNull ItemStack stack, CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        DrinkingSounds.onTick(entity, stack);
    }

    @Inject(method = "completeUsingItem", at = @At("HEAD"))
    private void kwl$onCompleteUsingItem(CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        DrinkingSounds.onFinish(entity, entity.getUseItem());
    }
}
