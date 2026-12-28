package com.bmt.kaleidoscope_world_liquor.mixin;

import com.bmt.kaleidoscope_world_liquor.util.ReverseGravityUtil;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
   @Shadow
   public ServerPlayer player;

   @ModifyArg(
      method = "handlePlayerPositionChange",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/server/level/ServerPlayer;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"
      )
   )
   private Vec3 kaleidoscope$clientMovementToLocal(Vec3 movement) {
      return ReverseGravityUtil.toLocal(movement, this.player);
   }

   @WrapOperation(
      method = "noBlocksAround",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/phys/AABB;expandTowards(DDD)Lnet/minecraft/world/phys/AABB;"
      )
   )
   private AABB kaleidoscope$reverseFloatingCheck(AABB box, double x, double y, double z, Operation<AABB> original) {
      if (!ReverseGravityUtil.isActive(this.player)) {
         return original.call(box, x, y, z);
      } else {
         Vec3 local = ReverseGravityUtil.toLocal(new Vec3(x, y, z));
         return original.call(box, local.x, local.y, local.z);
      }
   }
}
