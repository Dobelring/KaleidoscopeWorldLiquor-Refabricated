package com.bmt.kaleidoscope_world_liquor.mixins;

import com.bmt.kaleidoscope_world_liquor.util.ReverseGravityUtil;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Projectile.class)
public abstract class ProjectileMixin {
   @WrapOperation(
      method = "shootFromRotation",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/projectile/Projectile;shoot(DDDFF)V"
      )
   )
   private void kaleidoscope$shootInWorldFrame(Projectile projectile, double x, double y, double z, float velocity, float inaccuracy, Operation<Void> original,
         @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) Entity shooter) {
      Vec3 direction = ReverseGravityUtil.toWorld(new Vec3(x, y, z), shooter);
      original.call(projectile, direction.x, direction.y, direction.z, velocity, inaccuracy);
   }
}
