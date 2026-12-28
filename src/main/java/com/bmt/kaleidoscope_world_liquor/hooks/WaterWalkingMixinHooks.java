package com.bmt.kaleidoscope_world_liquor.hooks;

import com.bmt.kaleidoscope_world_liquor.init.ModEffects;
import com.bmt.kaleidoscope_world_liquor.util.ReverseGravityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class WaterWalkingMixinHooks {
    private WaterWalkingMixinHooks() {}

    public static Vec3 enableWaterWalking(Entity entity, Vec3 movement) {
        if (!(entity instanceof LivingEntity living) || !living.hasEffect(ModEffects.WATER_WALKING_EFFECT)
                || living.isUnderWater() || living.isShiftKeyDown()) return movement;
        boolean inverted = ReverseGravityUtil.isActive(living);
        if (inverted ? movement.y <= 0 : movement.y > 0) return movement;

        Level level = living.level();
        BlockPos origin = living.blockPosition();
        var bounds = Shapes.create(living.getBoundingBox().inflate(0.5));
        double y = movement.y;
        for (int x = -1; x <= 1; x++) {
            for (int i = -1; i <= 2; i++) {
                // Check the surrounding layer, plus the row just beyond the player's feet.
                BlockPos pos = i == 2 ? origin.offset(x, inverted ? 1 : -1, 0) : origin.offset(x, 0, i);
                FluidState fluid = level.getFluidState(pos);
                if (fluid.isEmpty() || !fluid.is(FluidTags.WATER)) continue;
                double surface = inverted ? pos.getY() : pos.getY() + fluid.getOwnHeight();
                VoxelShape contact = Shapes.block().move(pos.getX(), inverted ? surface - 1 : surface, pos.getZ());
                if (Shapes.joinIsNotEmpty(contact, bounds, BooleanOp.AND)) {
                    double offset = surface - living.getY();
                    y = inverted ? Math.min(y, offset) : Math.max(y, offset);
                }
            }
        }
        if (y == movement.y) return movement;
        living.resetFallDistance();
        living.setOnGround(true);
        return new Vec3(movement.x, y, movement.z);
    }
}
