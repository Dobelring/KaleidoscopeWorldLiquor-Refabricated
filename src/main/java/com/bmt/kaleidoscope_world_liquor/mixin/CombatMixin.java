package com.bmt.kaleidoscope_world_liquor.mixin;

import com.bmt.kaleidoscope_world_liquor.event.DeathDrops;
import com.bmt.kaleidoscope_world_liquor.event.EventHandlers;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class CombatMixin {
    @Unique private DamageSource kwl$beheadingSource;

    @WrapMethod(method = "hurtServer")
    private boolean kwl$damage(ServerLevel level, DamageSource source, float amount, Operation<Boolean> original) {
        LivingEntity target = (LivingEntity) (Object) this;
        DamageSource previous = kwl$beheadingSource;
        boolean behead = previous == null && EventHandlers.rollBeheading(target, source);
        kwl$beheadingSource = behead ? source : null;
        try {
            float adjusted = EventHandlers.adjustDamage(target, source, behead ? 10000.0F : amount);
            return original.call(level, source, adjusted);
        } finally {
            kwl$beheadingSource = previous;
        }
    }

    @WrapMethod(method = "dropAllDeathLoot")
    private void kwl$loot(ServerLevel level, DamageSource source, Operation<Void> original) {
        LivingEntity target = (LivingEntity) (Object) this;
        ItemStack head = source == kwl$beheadingSource ? EventHandlers.getEntityHead(target) : ItemStack.EMPTY;
        boolean duplicate = EventHandlers.rollTreasure(source);
        if (duplicate || !head.isEmpty()) {
            DeathDrops.collect(level, target, duplicate, head, () -> original.call(level, source));
        } else {
            original.call(level, source);
        }
    }

    @Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;", at = @At("RETURN"))
    private void kwl$equipment(ItemStack stack, boolean scatter, boolean trace, CallbackInfoReturnable<ItemEntity> cir) {
        DeathDrops.record((LivingEntity) (Object) this, cir.getReturnValue());
    }
}
