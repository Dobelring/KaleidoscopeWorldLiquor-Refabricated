package com.bmt.kaleidoscope_world_liquor.compat.vinery;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

public final class VineryCompat {
    private VineryCompat() {}

    public static BlockState fixVineryBlockState(BlockState state) {
        if ("vinery".equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace())) {
            for (var property : state.getProperties()) {
                if (property instanceof BooleanProperty flag && "fake_model".equals(flag.getName())) {
                    return state.setValue(flag, false);
                }
            }
        }
        return state;
    }
}
