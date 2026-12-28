package com.bmt.kaleidoscope_world_liquor.mixins;

import com.bmt.kaleidoscope_world_liquor.util.ReverseGravityUtil;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FishingHook.class)
public abstract class FishingHookMixin {
   @Inject(
      method = "<init>(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;II)V",
      at = @At("TAIL")
   )
   private void kaleidoscope$reverseCast(Player player, Level level, int luck, int lureSpeed, CallbackInfo ci) {
      if (ReverseGravityUtil.isActive(player)) {
         FishingHook hook = (FishingHook) (Object) this;
         double eyeX = player.getX();
         double eyeY = player.getEyeY();
         double eyeZ = player.getZ();
         Vec3 offset = ReverseGravityUtil.toWorld(hook.position().subtract(eyeX, eyeY, eyeZ));
         hook.setPos(eyeX + offset.x, eyeY + offset.y, eyeZ + offset.z);
         hook.setDeltaMovement(ReverseGravityUtil.toWorld(hook.getDeltaMovement()));
      }
   }
}
