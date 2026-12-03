package com.bmt.kaleidoscope_world_liquor.mixins;

import com.bmt.kaleidoscope_world_liquor.event.DeathDrops;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
abstract class ServerLevelDropsMixin {
    @Inject(method = "addFreshEntity", at = @At("RETURN"))
    private void kwl$recordDeathDrop(Entity entity, CallbackInfoReturnable<Boolean> info) {
        if (info.getReturnValueZ() && entity instanceof ItemEntity item) {
            DeathDrops.add(item);
        }
    }
}
