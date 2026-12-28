package com.bmt.kaleidoscope_world_liquor.mixin;

import com.bmt.kaleidoscope_world_liquor.util.ReverseGravityUtil;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Avatar;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AvatarRenderer.class)
public abstract class EntityRendererMixin {
   @WrapOperation(
      method = "extractFlightData",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/Avatar;getViewVector(F)Lnet/minecraft/world/phys/Vec3;"
      )
   )
   private Vec3 kaleidoscope$localSetupViewVector(Avatar player, float partialTick, Operation<Vec3> original) {
      return ReverseGravityUtil.toLocal(original.call(player, partialTick), player);
   }
}
