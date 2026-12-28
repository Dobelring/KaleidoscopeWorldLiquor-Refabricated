package com.bmt.kaleidoscope_world_liquor.mixins.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Shadow
    @Final
    private Camera mainCamera;

    @Inject(
        method = "renderLevel",
        at = @At(
            value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionf;)V",
            ordinal = 3,
            shift = At.Shift.AFTER
        )
    )
    private void kwl$applyCameraRoll(float tickDelta, long nanoTime, PoseStack poseStack, CallbackInfo ci) {
        if (com.bmt.kaleidoscope_world_liquor.util.ReverseGravityUtil.isActive(mainCamera.getEntity())) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        }
    }
}
