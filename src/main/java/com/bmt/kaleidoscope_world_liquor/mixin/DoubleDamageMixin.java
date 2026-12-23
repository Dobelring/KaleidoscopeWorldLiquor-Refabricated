package com.bmt.kaleidoscope_world_liquor.mixin;

import com.bmt.kaleidoscope_world_liquor.init.ModEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin({LivingEntity.class, Player.class})
public class DoubleDamageMixin {
    // Both implementations reuse the damage argument after recording absorbed damage.
    @ModifyVariable(method = "actuallyHurt", argsOnly = true, ordinal = 0,
            slice = @Slice(from = @At(value = "INVOKE", target = "Ljava/lang/Math;round(F)I", ordinal = 0)),
            at = @At(value = "LOAD", ordinal = 0))
    private float kwl$doubleDamage(float original, ServerLevel level, DamageSource source, float amount) {
        if (source.getEntity() instanceof LivingEntity attacker) {
            MobEffectInstance effectInstance = attacker.getEffect(ModEffects.DOUBLE_DAMAGE);
            if (effectInstance != null && com.bmt.kaleidoscope_world_liquor.effect.DoubleDamageHelper.rollAndBroadcast(attacker, (LivingEntity) (Object) this, effectInstance.getAmplifier())) {
                return original * 2.0F;
            }
        }
        return original;
    }
}
