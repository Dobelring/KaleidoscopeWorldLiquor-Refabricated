package com.bmt.kaleidoscope_world_liquor.mixins;

import com.bmt.kaleidoscope_world_liquor.hooks.ClientPlayerEntityMixinHooks;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LocalPlayer.class})
public abstract class ClientPlayerEntityMixin {
   @Unique
   private final ClientPlayerEntityMixinHooks kaleidoscope_world_liquor$hooks = new ClientPlayerEntityMixinHooks();

   @Inject(
      method = {"aiStep"},
      at = {@At("HEAD")}
   )
   private void multiJump$tickMovement(CallbackInfo info) {
      this.kaleidoscope_world_liquor$hooks.tickMovement((LocalPlayer)(Object)this);
   }
}
