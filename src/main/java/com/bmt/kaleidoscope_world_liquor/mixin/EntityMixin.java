package com.bmt.kaleidoscope_world_liquor.mixin;

import com.bmt.kaleidoscope_world_liquor.api.IGlowingEntity;
import com.bmt.kaleidoscope_world_liquor.init.ModEffects;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 冥视发光状态追踪（IGlowingEntity）+ 反重力鼠标反转 + 反重力视线位置修正。
 */
@Mixin(Entity.class)
public abstract class EntityMixin implements IGlowingEntity {
    @Shadow public float yRotO;
    @Shadow public float xRotO;
    @Shadow public abstract void setYRot(float yRot);
    @Shadow public abstract void setXRot(float xRot);
    @Shadow public abstract float getYRot();
    @Shadow public abstract float getXRot();
    @Shadow public abstract void turn(double yaw, double pitch);

    @Unique private boolean kwl$glowing;

    @Override
    public void setGlowing(boolean glowing) {
        kwl$glowing = glowing;
    }

    @Override
    public boolean isModGlowing() {
        return kwl$glowing;
    }

    @Override
    public void setModGlowing(boolean glowing) {
        kwl$glowing = glowing;
    }

    @Inject(method = "isCurrentlyGlowing", at = @At("HEAD"), cancellable = true)
    private void kwl$glow(CallbackInfoReturnable<Boolean> cir) {
        if (kwl$glowing) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void kwl$minecartColor(CallbackInfoReturnable<Integer> cir) {
        if (kwl$glowing && (Object) this instanceof net.minecraft.world.entity.vehicle.minecart.MinecartChest) {
            cir.setReturnValue(0xFFAA00);
        }
    }

    @Inject(method = "turn(DD)V", at = @At("HEAD"), cancellable = true)
    private void kwl$invertMouseInput(double yaw, double pitch, CallbackInfo ci) {
        Entity entity = (Entity) (Object) this;
        if (entity instanceof Player player && player.hasEffect(ModEffects.REVERSE_GRAVITY)) {
            float f = (float) (-pitch * 0.15F);
            float f1 = (float) (-yaw * 0.15F);
            this.setXRot(this.getXRot() + f);
            this.setYRot(this.getYRot() + f1);
            this.setXRot(Mth.clamp(this.getXRot(), -90.0F, 90.0F));
            this.xRotO += f;
            this.yRotO += f1;
            this.xRotO = Mth.clamp(this.xRotO, -90.0F, 90.0F);
            ci.cancel();
        }
    }

    @Inject(method = "getEyePosition(F)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"), cancellable = true)
    private void kwl$adjustEyePositionForPick(float partialTick, CallbackInfoReturnable<Vec3> cir) {
        Entity entity = (Entity) (Object) this;
        if (entity instanceof Player player && player.hasEffect(ModEffects.REVERSE_GRAVITY)) {
            Vec3 original = cir.getReturnValue();
            double eyeHeight = player.getEyeHeight();
            double bbHeight = player.getBbHeight();
            double offset = bbHeight - 2.0 * eyeHeight;
            cir.setReturnValue(new Vec3(original.x, original.y + offset, original.z));
        }
    }

    @Inject(method = "spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/entity/item/ItemEntity;", at = @At("RETURN"))
    private void kwl$deathDrop(CallbackInfoReturnable<net.minecraft.world.entity.item.ItemEntity> cir) {
        com.bmt.kaleidoscope_world_liquor.event.DeathDrops.record((Entity) (Object) this, cir.getReturnValue());
    }
}
