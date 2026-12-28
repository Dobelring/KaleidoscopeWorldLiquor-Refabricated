package com.bmt.kaleidoscope_world_liquor.mixins;

import com.bmt.kaleidoscope_world_liquor.util.ReverseGravityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityCollisionContext.class)
public abstract class EntityCollisionContextMixin {
   @Shadow
   @Final
   private Entity entity;

   @Inject(
      method = "isAbove",
      at = @At("HEAD"),
      cancellable = true
   )
   private void kaleidoscope$reverseIsAbove(VoxelShape shape, BlockPos pos, boolean defaultValue, CallbackInfoReturnable<Boolean> cir) {
      if (ReverseGravityUtil.isActive(entity) && !shape.isEmpty()) {
         // The feet of an inverted player are at the top of the bounding box.
         cir.setReturnValue(entity.getBoundingBox().maxY < pos.getY() + shape.bounds().minY + 1.0E-5);
      }
   }
}
