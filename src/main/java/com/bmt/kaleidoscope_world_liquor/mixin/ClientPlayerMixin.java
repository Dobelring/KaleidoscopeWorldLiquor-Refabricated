package com.bmt.kaleidoscope_world_liquor.mixin;

import com.bmt.kaleidoscope_world_liquor.client.MultiJumpHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class ClientPlayerMixin {
    @Unique
    private final MultiJumpHandler kaleidoscope_world_liquor$multiJumpHandler = new MultiJumpHandler();

    @Inject(method = "aiStep", at = @At("HEAD"))
    private void kwl$multiJumpTick(CallbackInfo ci) {
        this.kaleidoscope_world_liquor$multiJumpHandler.tickMovement((LocalPlayer) (Object) this);
    }
}
