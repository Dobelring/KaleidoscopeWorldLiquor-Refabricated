package com.bmt.kaleidoscope_world_liquor.event;

import com.bmt.kaleidoscope_world_liquor.block.FreezerBlock;
import com.bmt.kaleidoscope_world_liquor.blockentity.FreezerBlockEntity;
import com.bmt.kaleidoscope_world_liquor.init.ModBlocks;
import com.github.ysbbbbbb.kaleidoscopetavern.api.blockentity.ITapBehavior;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import com.github.ysbbbbbb.kaleidoscopetavern.init.ModParticles;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class FreezerTapBehavior implements ITapBehavior {
    public static final FreezerTapBehavior INSTANCE = new FreezerTapBehavior();

    private static boolean isWaterSource(BlockState sourceState) {
        return sourceState.is(Blocks.WATER_CAULDRON)
                || (sourceState.hasProperty(BlockStateProperties.WATERLOGGED)
                && Boolean.TRUE.equals(sourceState.getValue(BlockStateProperties.WATERLOGGED)));
    }

    private static boolean isLavaSource(BlockState sourceState) {
        return sourceState.is(Blocks.LAVA_CAULDRON);
    }

    private static boolean isOpenFreezer(BlockState state) {
        return state.is(ModBlocks.FREEZER) && state.hasProperty(FreezerBlock.OPEN)
                && Boolean.TRUE.equals(state.getValue(FreezerBlock.OPEN));
    }

    @Override
    public boolean isMatch(@NotNull Level level, @Nullable Player player, @NotNull BlockPos tapPos,
                           @NotNull BlockState tapState, @NotNull BlockState sourceState, @NotNull BlockState destinationState) {
        if (!isOpenFreezer(destinationState) || (!isWaterSource(sourceState) && !isLavaSource(sourceState))) {
            return false;
        }
        BlockPos belowPos = tapPos.below();
        FluidVariant fluid = FluidVariant.of(isLavaSource(sourceState) ? Fluids.LAVA : Fluids.WATER);
        return level.getBlockEntity(belowPos) instanceof FreezerBlockEntity be
                && !be.isWorking() && !be.hasOutput()
                && be.tank.getFluidAmountTransfer() < FluidConstants.BUCKET
                && (be.tank.isResourceBlank() || be.tank.getFluidVariant().equals(fluid));
    }

    @Override
    public @Nullable ParticleOptions onStartExtract(@NotNull Level level, @Nullable Player player, @NotNull BlockPos tapPos,
                                                    @NotNull BlockState tapState, @NotNull BlockState sourceState, @NotNull BlockState destinationState) {
        return isLavaSource(sourceState) ? ModParticles.LAVA_TAP_DRIP : ModParticles.WATER_TAP_DRIP;
    }

    @Override
    public void onEndExtract(@NotNull Level level, @NotNull BlockPos tapPos, @NotNull BlockState tapState,
                             @NotNull BlockState sourceState, @NotNull BlockState destinationState) {
        if (!isMatch(level, null, tapPos, tapState, sourceState, destinationState)) {
            return;
        }
        BlockPos belowPos = tapPos.below();
        if (level.getBlockEntity(belowPos) instanceof FreezerBlockEntity be) {
            boolean lava = isLavaSource(sourceState);
            long filled = be.tank.fill(FluidVariant.of(lava ? Fluids.LAVA : Fluids.WATER),
                    FluidConstants.BUCKET, com.github.ysbbbbbb.kaleidoscopetavern.util.fluids.CustomFluidTank.FluidAction.EXECUTE);
            if (filled == 0) {
                return;
            }
            level.playSound(null, belowPos, lava ? SoundEvents.LAVA_POP : SoundEvents.AXOLOTL_SPLASH,
                    SoundSource.BLOCKS, 1.0F, 1.0F);
            ITapBehavior.sendParticles(level, tapPos);
            be.setChanged();
            level.sendBlockUpdated(belowPos, destinationState, destinationState, 3);
        }
    }
}
