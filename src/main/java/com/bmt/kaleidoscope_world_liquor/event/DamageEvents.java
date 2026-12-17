package com.bmt.kaleidoscope_world_liquor.event;

import com.bmt.kaleidoscope_world_liquor.init.ModEffects;
import net.minecraft.world.entity.LivingEntity;

public class DamageEvents {
   static float capDamage(LivingEntity entity, float damage) {
      var effect = entity.getEffect(ModEffects.TEQUILA_EFFECT);
      if (effect == null) {
         return damage;
      }
      float fraction = Math.max(0.05F, 0.4F - effect.getAmplifier() * 0.05F);
      return Math.min(damage, entity.getMaxHealth() * fraction);
   }
}
