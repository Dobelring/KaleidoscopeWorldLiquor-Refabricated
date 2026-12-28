package com.bmt.kaleidoscope_world_liquor.mixins;

import com.bmt.kaleidoscope_world_liquor.util.ReverseGravityUtil;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Item.class)
public abstract class ItemMixin {
   @WrapOperation(
      method = "getPlayerPOVHitResult",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/player/Player;getYRot()F"
      )
   )
   private static float kaleidoscope$worldYaw(Player player, Operation<Float> original) {
      float yaw = original.call(player);
      return ReverseGravityUtil.isActive(player) ? -yaw : yaw;
   }

   @WrapOperation(
      method = "getPlayerPOVHitResult",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/player/Player;getXRot()F"
      )
   )
   private static float kaleidoscope$worldPitch(Player player, Operation<Float> original) {
      float pitch = original.call(player);
      return ReverseGravityUtil.isActive(player) ? -pitch : pitch;
   }
}
