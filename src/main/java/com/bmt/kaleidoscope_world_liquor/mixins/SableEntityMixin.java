package com.bmt.kaleidoscope_world_liquor.mixins;

import com.bmt.kaleidoscope_world_liquor.util.ReverseGravityUtil;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class SableEntityMixin {
   @Unique
   private static final boolean KWL_HAS_SABLE = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("sable");

   @Unique
   private boolean kaleidoscope$sable$collisionCaptured;
   @Unique
   private double kaleidoscope$sable$requestedY;
   @Unique
   private Vec3 kaleidoscope$sable$actualMovement;

   @Inject(
      method = "move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V",
      at = @At("HEAD")
   )
   private void kaleidoscope$sable$resetCapture(MoverType moverType, Vec3 movement, CallbackInfo ci) {
      this.kaleidoscope$sable$collisionCaptured = false;
   }

   @Inject(
      method = "move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/Entity;setOnGroundWithMovement(ZLnet/minecraft/world/phys/Vec3;)V",
         shift = Shift.BEFORE
      )
   )
   private void kaleidoscope$sable$captureCollision(MoverType moverType, Vec3 requestedMovement, CallbackInfo ci, @Local(ordinal = 1) Vec3 actualMovement) {
      if (!KWL_HAS_SABLE || !ReverseGravityUtil.isActive((Entity) (Object) this)) return;
      this.kaleidoscope$sable$collisionCaptured = true;
      this.kaleidoscope$sable$requestedY = requestedMovement.y;
      this.kaleidoscope$sable$actualMovement = actualMovement;
   }

   @Inject(
      method = "move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V",
      at = @At("TAIL")
   )
   private void kaleidoscope$sable$restoreReverseGround(MoverType moverType, Vec3 movement, CallbackInfo ci) {
      if (this.kaleidoscope$sable$collisionCaptured) {
         Entity entity = (Entity) (Object) this;
         if (entity instanceof Player player && ReverseGravityUtil.isActive(player)) {
            boolean onGround = this.kaleidoscope$sable$requestedY != this.kaleidoscope$sable$actualMovement.y && this.kaleidoscope$sable$requestedY < 0.0;
            entity.verticalCollisionBelow = onGround;
            entity.setOnGroundWithMovement(onGround, this.kaleidoscope$sable$actualMovement);
         }
      }
   }
}
