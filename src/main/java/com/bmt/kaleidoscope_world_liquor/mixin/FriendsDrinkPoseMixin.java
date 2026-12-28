package com.bmt.kaleidoscope_world_liquor.mixin;

import com.bmt.kaleidoscope_world_liquor.client.FriendsDrinkClientState;
import com.bmt.kaleidoscope_world_liquor.init.ModEffects;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
@Environment(EnvType.CLIENT)
public abstract class FriendsDrinkPoseMixin {
   @Unique
   private static final RenderStateDataKey<Boolean> KWL_REVERSED = RenderStateDataKey.create();

   @Unique
   private static final RenderStateDataKey<Double> KWL_DANCE_PROGRESS = RenderStateDataKey.create();

   // 背包预览会用 scale 换算模型高度并重置 scale 和 bodyRot，舞蹈进度单独保存。
   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
      at = @At("TAIL")
   )
   private void kaleidoscopeWorldLiquor$extractDance(LivingEntity entity, LivingEntityRenderState state, float partialTicks, CallbackInfo ci) {
      state.setData(KWL_REVERSED, com.bmt.kaleidoscope_world_liquor.util.ReverseGravityUtil.isActive(entity));
      if (ModEffects.OHH_YE_YE != null && FriendsDrinkClientState.isAffected(entity)) {
         double time = entity.level().getGameTime() + (double) partialTicks;
         state.setData(KWL_DANCE_PROGRESS, time * Math.PI / 10.0);
      } else if (state.getData(KWL_DANCE_PROGRESS) != null) {
         state.setData(KWL_DANCE_PROGRESS, null);
      }
   }

   // 在原版模型的 pushPose / popPose 内变换，保持脚底位置不变。
   @Inject(
      method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER)
   )
   private void kaleidoscopeWorldLiquor$applyDance(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                                  CameraRenderState camera, CallbackInfo ci) {
      if (Boolean.TRUE.equals(state.getData(KWL_REVERSED)) && camera != null) {
         poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
      }
      Double progress = state.getData(KWL_DANCE_PROGRESS);
      if (progress == null) {
         return;
      }

      float sin = (float) Math.sin(2.0 * (progress % Math.PI));
      float stretch = (float) (Math.tanh(2.0 * sin) / Math.tanh(2.0)) * 0.25F;
      poseStack.mulPose(Axis.YP.rotationDegrees((float) (progress * 90.0 % 360.0)));
      poseStack.scale(1.0F - stretch, 1.0F + stretch, 1.0F - stretch);
   }
}
