package com.bmt.kaleidoscope_world_liquor.mixins;

import com.bmt.kaleidoscope_world_liquor.util.ReverseGravityUtil;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class GravityPlayerMixin extends LivingEntity {
   protected GravityPlayerMixin(EntityType<? extends LivingEntity> entityType, Level level) {
      super(entityType, level);
   }

   @Shadow
   protected abstract boolean isStayingOnGroundSurface();

   @Shadow
   private boolean isAboveGround(float maxUpStep) {
      throw new AssertionError();
   }

   @Inject(
      method = "maybeBackOffFromEdge",
      at = @At("HEAD"),
      cancellable = true
   )
   private void kaleidoscope$reverseSneaking(Vec3 movement, MoverType moverType, CallbackInfoReturnable<Vec3> cir) {
      Player player = (Player) (Object) this;
      if (ReverseGravityUtil.isActive(player)) {
         Vec3 localMovement = ReverseGravityUtil.toLocal(movement);
         if (!player.getAbilities().flying
            && (moverType == MoverType.SELF || moverType == MoverType.PLAYER)
            && this.isStayingOnGroundSurface()
            && this.isAboveGround(this.maxUpStep())) {
            double x = localMovement.x;
            double z = localMovement.z;
            double stepDown = -this.maxUpStep();

            while (x != 0.0 && this.level().noCollision(this, this.getBoundingBox().move(ReverseGravityUtil.toWorld(new Vec3(x, stepDown, 0.0))))) {
               x = reduceSneakMovement(x);
            }

            while (z != 0.0 && this.level().noCollision(this, this.getBoundingBox().move(ReverseGravityUtil.toWorld(new Vec3(0.0, stepDown, z))))) {
               z = reduceSneakMovement(z);
            }

            while (x != 0.0 && z != 0.0 && this.level().noCollision(this, this.getBoundingBox().move(ReverseGravityUtil.toWorld(new Vec3(x, stepDown, z))))) {
               x = reduceSneakMovement(x);
               z = reduceSneakMovement(z);
            }

            cir.setReturnValue(ReverseGravityUtil.toWorld(new Vec3(x, localMovement.y, z)));
         } else {
            cir.setReturnValue(movement);
         }
      }
   }

   @Inject(
      method = "canFallAtLeast",
      at = @At("HEAD"),
      cancellable = true
   )
   private void kaleidoscope$reverseFallCheck(double x, double z, float distance, CallbackInfoReturnable<Boolean> cir) {
      Player player = (Player) (Object) this;
      if (ReverseGravityUtil.isActive(player)) {
         AABB box = player.getBoundingBox();
         double margin = 1.0E-7;
         Vec3 offset = ReverseGravityUtil.toWorld(new Vec3(x, -(distance + margin * 2.0), z));
         AABB collisionBox = new AABB(
            box.minX + offset.x + margin,
            box.minY + offset.y + margin,
            box.minZ + offset.z + margin,
            box.maxX + offset.x - margin,
            box.maxY + offset.y - margin,
            box.maxZ + offset.z - margin
         );
         cir.setReturnValue(player.level().noCollision(player, collisionBox));
      }
   }

   private static double reduceSneakMovement(double movement) {
      if (movement < 0.05 && movement >= -0.05) {
         return 0.0;
      } else {
         return movement > 0.0 ? movement - 0.05 : movement + 0.05;
      }
   }

   @WrapOperation(
      method = "canPlayerFitWithinBlocksAndEntitiesWhen",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/EntityDimensions;makeBoundingBox(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/AABB;"
      )
   )
   private AABB kaleidoscope$reversePoseBoundingBox(EntityDimensions dimensions, Vec3 pos, Operation<AABB> original) {
      return ReverseGravityUtil.poseBox(original.call(dimensions, pos), pos, (Entity) (Object) this);
   }

   @WrapOperation(
      method = "travel",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/player/Player;getLookAngle()Lnet/minecraft/world/phys/Vec3;"
      )
   )
   private Vec3 kaleidoscope$localSwimmingDirection(Player player, Operation<Vec3> original) {
      Vec3 direction = original.call(player);
      return ReverseGravityUtil.isActive(player) ? ReverseGravityUtil.toLocal(direction) : direction;
   }

   @Inject(
      method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;",
      at = @At("RETURN")
   )
   private void kaleidoscope$reverseDroppedItem(ItemStack stack, boolean dropAround, boolean traceItem, CallbackInfoReturnable<ItemEntity> cir) {
      Player player = (Player) (Object) this;
      if (ReverseGravityUtil.isActive(player)) {
         ItemEntity item = (ItemEntity)cir.getReturnValue();
         if (item != null) {
            item.setDeltaMovement(ReverseGravityUtil.toWorld(item.getDeltaMovement()));
         }
      }
   }
}
