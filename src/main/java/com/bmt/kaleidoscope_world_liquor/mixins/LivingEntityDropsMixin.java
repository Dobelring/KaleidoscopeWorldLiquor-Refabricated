package com.bmt.kaleidoscope_world_liquor.mixins;

import com.bmt.kaleidoscope_world_liquor.event.DeathDrops;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LivingEntity.class)
abstract class LivingEntityDropsMixin {
    @WrapMethod(method = "dropAllDeathLoot")
    private void kwl$collectDeathDrops(ServerLevel level, DamageSource source, Operation<Void> original) {
        DeathDrops.collect((LivingEntity) (Object) this, source, () -> original.call(level, source));
    }
}
