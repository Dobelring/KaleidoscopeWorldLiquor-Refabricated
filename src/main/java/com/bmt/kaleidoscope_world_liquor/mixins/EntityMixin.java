package com.bmt.kaleidoscope_world_liquor.mixins;

import com.bmt.kaleidoscope_world_liquor.api.IGlowingEntity;
import com.bmt.kaleidoscope_world_liquor.init.ModEffects;
import com.bmt.kaleidoscope_world_liquor.util.ReverseGravityUtil;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import com.bmt.kaleidoscope_world_liquor.hooks.WaterWalkingMixinHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin implements IGlowingEntity {
   @Unique
   private boolean kaleidoscope$gravityInitialized;
   @Unique
   private boolean kaleidoscope$wasReverseGravity;
   @Unique
   private boolean kaleidoscope_world_liquor$modGlowing = false;

   public void setGlowing(boolean glowing) {
      this.kaleidoscope_world_liquor$modGlowing = glowing;
   }

   public boolean isModGlowing() {
      return this.kaleidoscope_world_liquor$modGlowing;
   }

   public void setModGlowing(boolean modGlowing) {
      this.kaleidoscope_world_liquor$modGlowing = modGlowing;
   }

   @Inject(
      method = "isCurrentlyGlowing",
      at = @At("RETURN"),
      cancellable = true
   )
   private void kaleidoscope$augmentGlowing(CallbackInfoReturnable<Boolean> cir) {
      if (this.kaleidoscope_world_liquor$modGlowing) {
         cir.setReturnValue(true);
      }
   }

   @Inject(
      method = "tick",
      at = @At("HEAD")
   )
   private void kaleidoscope$updateGravityState(CallbackInfo ci) {
      if ((Object) this instanceof Player player) {
         boolean active = ReverseGravityUtil.isActive(player);
         if (!this.kaleidoscope$gravityInitialized) {
            this.kaleidoscope$gravityInitialized = true;
            this.kaleidoscope$wasReverseGravity = active;
            if (active) {
               player.setPos(player.position());
            }
         } else if (active != this.kaleidoscope$wasReverseGravity) {
            Vec3 velocity = player.getDeltaMovement();
            Vec3 worldVelocity = this.kaleidoscope$wasReverseGravity ? ReverseGravityUtil.toWorld(velocity) : velocity;
            double offset = active ? player.getBbHeight() : -player.getBbHeight();
            this.kaleidoscope$wasReverseGravity = active;
            player.setPos(player.getX(), player.getY() + offset, player.getZ());
            player.yo += offset;
            player.yOld += offset;
            player.setDeltaMovement(active ? ReverseGravityUtil.toLocal(worldVelocity) : worldVelocity);
            player.fallDistance = 0.0F;
            if (!active && !player.hasEffect(ModEffects.REVERSE_GRAVITY)) {
               player.addTag(ReverseGravityUtil.FALL_IMMUNITY_TAG);
            }
         }
      }
   }

   @Inject(
      method = "makeBoundingBox",
      at = @At("RETURN"),
      cancellable = true
   )
   private void kaleidoscope$reverseBoundingBox(CallbackInfoReturnable<AABB> cir) {
      Entity entity = (Entity) (Object) this;
      if (ReverseGravityUtil.isActive(entity)) {
         AABB box = (cir.getReturnValue()).move(entity.position().reverse()).inflate(0.0, -1.0E-6, 0.0);
         cir.setReturnValue(ReverseGravityUtil.boxToWorld(box).move(entity.position()));
      }
   }

   @Inject(method = "getBoundingBoxForPose", at = @At("RETURN"), cancellable = true)
   private void kwl$reversePoseBox(CallbackInfoReturnable<AABB> cir) {
      Entity entity = (Entity) (Object) this;
      cir.setReturnValue(ReverseGravityUtil.poseBox(cir.getReturnValue(), entity.position(), entity));
   }

   @Inject(
      method = "calculateViewVector",
      at = @At("RETURN"),
      cancellable = true
   )
   private void kaleidoscope$reverseViewVector(float pitch, float yaw, CallbackInfoReturnable<Vec3> cir) {
      Entity entity = (Entity) (Object) this;
      if (ReverseGravityUtil.isActive(entity)) {
         cir.setReturnValue(ReverseGravityUtil.toWorld(cir.getReturnValue()));
      }
   }

   @WrapOperation(
      method = "getDirection",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/Entity;getYRot()F"
      )
   )
   private float kaleidoscope$worldDirection(Entity entity, Operation<Float> original) {
      float yaw = original.call(entity);
      return ReverseGravityUtil.isActive(entity) ? -yaw : yaw;
   }

   @Inject(
      method = "getEyeY",
      at = @At("HEAD"),
      cancellable = true
   )
   private void kaleidoscope$reverseEyeY(CallbackInfoReturnable<Double> cir) {
      Entity entity = (Entity) (Object) this;
      if (ReverseGravityUtil.isActive(entity)) {
         cir.setReturnValue(entity.getY() - entity.getEyeHeight());
      }
   }

   @Inject(
      method = "getEyePosition()Lnet/minecraft/world/phys/Vec3;",
      at = @At("HEAD"),
      cancellable = true
   )
   private void kaleidoscope$reverseEyePosition(CallbackInfoReturnable<Vec3> cir) {
      Entity entity = (Entity) (Object) this;
      if (ReverseGravityUtil.isActive(entity)) {
         cir.setReturnValue(new Vec3(entity.getX(), entity.getY() - entity.getEyeHeight(), entity.getZ()));
      }
   }

   @Inject(
      method = "getEyePosition(F)Lnet/minecraft/world/phys/Vec3;",
      at = @At("HEAD"),
      cancellable = true
   )
   private void kaleidoscope$reverseEyePosition(float partialTick, CallbackInfoReturnable<Vec3> cir) {
      Entity entity = (Entity) (Object) this;
      if (ReverseGravityUtil.isActive(entity)) {
         cir.setReturnValue(
            new Vec3(
               Mth.lerp(partialTick, entity.xo, entity.getX()),
               Mth.lerp(partialTick, entity.yo, entity.getY()) - entity.getEyeHeight(),
               Mth.lerp(partialTick, entity.zo, entity.getZ())
            )
         );
      }
   }

   @Inject(
      method = "getBlockPosBelowThatAffectsMyMovement",
      at = @At("HEAD"),
      cancellable = true
   )
   private void kaleidoscope$reverseVelocityAffectingPos(CallbackInfoReturnable<BlockPos> cir) {
      Entity entity = (Entity) (Object) this;
      if (ReverseGravityUtil.isActive(entity)) {
         cir.setReturnValue(BlockPos.containing(entity.position().add(0.0, 0.500001, 0.0)));
      }
   }

   @Inject(
      method = "getOnPosLegacy",
      at = @At("HEAD"),
      cancellable = true
   )
   private void kaleidoscope$reverseLandingPos(CallbackInfoReturnable<BlockPos> cir) {
      Entity entity = (Entity) (Object) this;
      if (ReverseGravityUtil.isActive(entity)) {
         cir.setReturnValue(BlockPos.containing(entity.position().add(0.0, 0.2, 0.0)));
      }
   }

   @ModifyVariable(
      method = "move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V",
      at = @At("HEAD"),
      ordinal = 0,
      argsOnly = true
   )
   private Vec3 kaleidoscope$moveToWorld(Vec3 movement) {
      return ReverseGravityUtil.toWorld(movement, (Entity) (Object) this);
   }

   @ModifyVariable(
      method = "move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/util/profiling/ProfilerFiller;pop()V",
         ordinal = 0
      ),
      ordinal = 0,
      argsOnly = true
   )
   private Vec3 kaleidoscope$requestedMovementToLocal(Vec3 movement) {
      return ReverseGravityUtil.toLocal(movement, (Entity) (Object) this);
   }

   @ModifyVariable(
      method = "move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/util/profiling/ProfilerFiller;pop()V",
         ordinal = 0
      ),
      ordinal = 1
   )
   private Vec3 kaleidoscope$actualMovementToLocal(Vec3 movement) {
      return ReverseGravityUtil.toLocal(movement, (Entity) (Object) this);
   }

   // Travel and velocity use player-local coordinates. Collision queries and setPos use world coordinates.
   @WrapOperation(method = "move", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/world/entity/Entity;collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"))
   private Vec3 kwl$collide(Entity entity, Vec3 movement, Operation<Vec3> original) {
      Vec3 result;
      if (ReverseGravityUtil.isActive(entity)) {
         AABB box = entity.getBoundingBox();
         Level level = entity.level();
         List<VoxelShape> shapes = level.getEntityCollisions(entity, box.expandTowards(movement));
         result = Entity.collideBoundingBox(entity, movement, box, level, shapes);
         float step = entity.maxUpStep();
         boolean blocked = movement.x != result.x || movement.z != result.z;
         if (step > 0 && blocked && (entity.onGround() || (movement.y > 0 && movement.y != result.y))) {
            // Step down in world Y, slide along the ceiling, then settle back up.
            Vec3 horizontal = new Vec3(movement.x, 0, movement.z);
            Vec3 stepped = Entity.collideBoundingBox(entity, horizontal.add(0, -step, 0), box, level, shapes);
            Vec3 lift = Entity.collideBoundingBox(entity, new Vec3(0, -step, 0), box.expandTowards(horizontal), level, shapes);
            if (lift.y > -step) {
               Vec3 slide = Entity.collideBoundingBox(entity, horizontal, box.move(lift), level, shapes).add(lift);
               if (slide.horizontalDistanceSqr() > stepped.horizontalDistanceSqr()) stepped = slide;
            }
            if (stepped.horizontalDistanceSqr() > result.horizontalDistanceSqr()) {
               Vec3 settle = Entity.collideBoundingBox(entity, new Vec3(0, movement.y - stepped.y, 0), box.move(stepped), level, shapes);
               result = stepped.add(settle);
            }
         }
      } else {
         result = original.call(entity, movement);
      }
      return WaterWalkingMixinHooks.enableWaterWalking(entity, result);
   }

   @WrapOperation(
      method = "isFree(DDD)Z",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/phys/AABB;move(DDD)Lnet/minecraft/world/phys/AABB;",
         ordinal = 0
      )
   )
   private AABB kaleidoscope$reverseFreeMovement(AABB box, double x, double y, double z, Operation<AABB> original) {
      if (!ReverseGravityUtil.isActive((Entity) (Object) this)) {
         return original.call(box, x, y, z);
      } else {
         Vec3 world = ReverseGravityUtil.toWorld(new Vec3(x, y, z));
         return original.call(box, world.x, world.y, world.z);
      }
   }
}
