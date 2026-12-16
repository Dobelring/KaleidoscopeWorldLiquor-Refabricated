package com.bmt.kaleidoscope_world_liquor.fluids;

import com.bmt.kaleidoscope_world_liquor.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.NotNull;

public final class MilkFluid extends FlowingFluid {
    public static final MilkFluid STILL = new MilkFluid();

    private MilkFluid() {
        super(Fluid.Properties.of()
                .bucketItem(Items.MILK_BUCKET.builtInRegistryHolder().key())
                .dripParticle(ParticleTypes.FALLING_DRIPSTONE_WATER)
                .soundEvent(SoundEvents.BUCKET_FILL));
    }

    @Override
    public void animateTick(@NotNull Level level, @NotNull BlockPos pos, @NotNull FluidState state, @NotNull RandomSource random) {
        if (!state.isSource() && random.nextInt(64) == 0) {
            double x = pos.getX() + random.nextDouble();
            double y = pos.getY() + random.nextDouble();
            double z = pos.getZ() + random.nextDouble();
            level.addParticle(ParticleTypes.SPLASH, x, y, z, 0.0, 0.0, 0.0);
        }
        // 与 1.20.1 一致：牛奶仅保留落水音效行为（无水下气泡粒子）
        if (random.nextInt(10) == 0 && level.getFluidState(pos.below()).is(this)) {
            SoundEvent sound = SoundEvents.WATER_AMBIENT;
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound, SoundSource.BLOCKS,
                    random.nextFloat() * 0.25F + 0.75F, random.nextFloat() + 0.5F, false);
        }
    }

    @Override
    protected boolean canConvertToSource(@NotNull net.minecraft.server.level.ServerLevel level) {
        return false;
    }

    @Override
    protected void beforeDestroyingBlock(@NotNull net.minecraft.world.level.LevelAccessor level, @NotNull BlockPos pos, @NotNull BlockState state) {
        net.minecraft.world.level.block.Block.dropResources(state, level, pos, null);
    }

    @Override
    public int getSlopeFindDistance(@NotNull LevelReader level) {
        return 4;
    }

    @Override
    public @NotNull BlockState createLegacyBlock(@NotNull FluidState state) {
        return ModBlocks.MILK_LIQUID_BLOCK.defaultBlockState()
                .setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }

    @Override
    public int getDropOff(@NotNull LevelReader level) {
        return 1;
    }

    @Override
    public int getTickDelay(@NotNull LevelReader level) {
        return 5;
    }

    @Override
    public boolean canBeReplacedWith(@NotNull FluidState state, @NotNull net.minecraft.world.level.BlockGetter level, @NotNull BlockPos pos, @NotNull FluidState fluid, @NotNull net.minecraft.core.Direction direction) {
        return false;
    }

    @Override
    protected float getExplosionResistance() {
        return 100.0F;
    }
}
