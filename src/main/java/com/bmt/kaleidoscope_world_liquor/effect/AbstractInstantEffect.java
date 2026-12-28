package com.bmt.kaleidoscope_world_liquor.effect;

import com.github.ysbbbbbb.kaleidoscopetavern.effect.BaseEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

public abstract class AbstractInstantEffect extends BaseEffect {
   protected AbstractInstantEffect(MobEffectCategory category, int color) {
      super(category, color);
   }

   public boolean isInstantenous() {
      return true;
   }

   public void applyInstantenousEffect(@Nullable Entity source, @Nullable Entity indirectSource, LivingEntity livingEntity, int amplifier, double health) {
      this.performEffect(livingEntity, amplifier);
   }

   public void applyEffectTick(LivingEntity livingEntity, int amplifier) {
      this.performEffect(livingEntity, amplifier);
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return duration == 1;
   }

   protected abstract void performEffect(LivingEntity entity, int amplifier);
}
