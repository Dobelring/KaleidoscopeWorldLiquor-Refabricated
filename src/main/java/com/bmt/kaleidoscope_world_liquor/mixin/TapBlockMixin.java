package com.bmt.kaleidoscope_world_liquor.mixin;

import com.bmt.kaleidoscope_world_liquor.event.FreezerTapBehavior;
import com.bmt.kaleidoscope_world_liquor.init.ModBlocks;
import com.github.ysbbbbbb.kaleidoscopetavern.api.blockentity.ITapBehavior;
import com.github.ysbbbbbb.kaleidoscopetavern.block.brew.TapBlock;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TapBlock.class)
abstract class TapBlockMixin {
    // Tavern looks up the source first. Only replace its handler for a freezer destination.
    @ModifyExpressionValue(method = {"tryOpen", "tick"}, at = @At(value = "INVOKE",
            target = "Lcom/github/ysbbbbbb/kaleidoscopetavern/game/tap/TapBehaviorManager;get(Lnet/minecraft/world/level/block/state/BlockState;)Lcom/github/ysbbbbbb/kaleidoscopetavern/api/blockentity/ITapBehavior;"))
    private ITapBehavior kwl$freezer(ITapBehavior original, @Local(ordinal = 2) BlockState below) {
        return below.is(ModBlocks.FREEZER) ? FreezerTapBehavior.INSTANCE : original;
    }
}
