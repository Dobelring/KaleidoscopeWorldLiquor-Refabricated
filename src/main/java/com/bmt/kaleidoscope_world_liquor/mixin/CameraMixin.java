package com.bmt.kaleidoscope_world_liquor.mixin;

import com.bmt.kaleidoscope_world_liquor.util.ReverseGravityUtil;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
   @Shadow
   private Entity entity;
   @Shadow
   @Final
   private Quaternionf rotation;

   @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = "alignWithEntity",
      at = {@At(value = "FIELD", target = "Lnet/minecraft/client/Camera;eyeHeight:F"),
            @At(value = "FIELD", target = "Lnet/minecraft/client/Camera;eyeHeightOld:F")})
   private float kwl$eyeHeight(float height) {
      return ReverseGravityUtil.isActive(entity) ? -height : height;
   }

   @Inject(
      method = "setRotation(FF)V",
      at = @At(
         value = "INVOKE",
         target = "Lorg/joml/Quaternionf;rotationYXZ(FFF)Lorg/joml/Quaternionf;",
         shift = Shift.AFTER,
         remap = false
      )
   )
   private void kaleidoscope$reverseCameraRotation(CallbackInfo ci) {
      if (this.entity != null && ReverseGravityUtil.isActive(this.entity)) {
         Quaternionf reversed = Axis.ZP.rotationDegrees(180.0F);
         reversed.mul(this.rotation);
         this.rotation.set(reversed.x(), reversed.y(), reversed.z(), reversed.w());
      }
   }
}
