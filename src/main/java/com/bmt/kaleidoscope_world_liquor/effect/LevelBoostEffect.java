package com.bmt.kaleidoscope_world_liquor.effect;

import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class LevelBoostEffect extends AbstractInstantEffect {
    private static final int BASE_LEVELS = 3;
    private static final int LEVELS_PER_AMPLIFIER = 3;

    public LevelBoostEffect(int color) {
        super(MobEffectCategory.BENEFICIAL, color);
    }

    @Override
    protected void performEffect(LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide()) {
            if (entity instanceof Player player) {
                int totalLevels = 3 + amplifier * 3;
                player.giveExperienceLevels(totalLevels);
            }
        }
    }
}
