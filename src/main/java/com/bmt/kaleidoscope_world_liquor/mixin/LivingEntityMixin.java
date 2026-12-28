package com.bmt.kaleidoscope_world_liquor.mixin;

import com.bmt.kaleidoscope_world_liquor.util.ReverseGravityUtil;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
   @Inject(
      method = "getLocalBoundsForPose",
      at = @At("RETURN"),
      cancellable = true
   )
   private void kaleidoscope$reverseLocalBounds(Pose pose, CallbackInfoReturnable<AABB> cir) {
      LivingEntity entity = (LivingEntity) (Object) this;
      if (ReverseGravityUtil.isActive(entity)) {
         AABB box = (cir.getReturnValue()).inflate(0.0, -1.0E-6, 0.0);
         cir.setReturnValue(ReverseGravityUtil.boxToWorld(box));
      }
   }

   @WrapOperation(
      method = "wouldNotSuffocateAtTargetPose",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/EntityDimensions;makeBoundingBox(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/AABB;"
      )
   )
   private AABB kaleidoscope$reversePoseBoundingBox(EntityDimensions dimensions, Vec3 pos, Operation<AABB> original) {
      return ReverseGravityUtil.poseBox(original.call(dimensions, pos), pos, (LivingEntity) (Object) this);
   }

   @WrapOperation(
      method = "updateFallFlyingMovement",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/LivingEntity;getLookAngle()Lnet/minecraft/world/phys/Vec3;"
      )
   )
   private Vec3 kaleidoscope$localTravelDirection(LivingEntity entity, Operation<Vec3> original) {
      return ReverseGravityUtil.toLocal(original.call(entity), entity);
   }

   @WrapOperation(
      method = "travelInFluid",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/LivingEntity;getY()D"
      )
   )
   private double kaleidoscope$localTravelHeight(LivingEntity entity, Operation<Double> original) {
      double y = original.call(entity);
      return ReverseGravityUtil.isActive(entity) ? -y : y;
   }

   @Inject(
      method = "checkFallDamage",
      at = @At("HEAD"),
      cancellable = true
   )
   private void kaleidoscope$reverseGravityNoFallDamage(double fallDistance, boolean onGround, BlockState state, BlockPos pos, CallbackInfo ci) {
      LivingEntity entity = (LivingEntity) (Object) this;
      if (ReverseGravityUtil.isActive(entity)) {
         entity.resetFallDistance();
         ci.cancel();
      } else {
         if (entity instanceof Player player
            && onGround
            && entity.fallDistance > 0.0F
            && player.removeTag(ReverseGravityUtil.FALL_IMMUNITY_TAG)) {
            entity.resetFallDistance();
            ci.cancel();
         }
      }
   }

   @Inject(method = "createItemStackToDrop", at = @At("RETURN"))
   private void kwl$reverseDrop(CallbackInfoReturnable<net.minecraft.world.entity.item.ItemEntity> cir) {
      var item = cir.getReturnValue();
      if (item != null && ReverseGravityUtil.isActive((LivingEntity) (Object) this)) {
         item.setDeltaMovement(ReverseGravityUtil.toWorld(item.getDeltaMovement()));
      }
   }
}
