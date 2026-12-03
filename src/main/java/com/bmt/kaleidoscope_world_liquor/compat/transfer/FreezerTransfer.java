package com.bmt.kaleidoscope_world_liquor.compat.transfer;

import com.bmt.kaleidoscope_world_liquor.block.entity.FreezerBlockEntity;
import com.bmt.kaleidoscope_world_liquor.init.ModBlockEntities;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

public final class FreezerTransfer {
    private FreezerTransfer() {
    }

    public static void register() {
        FluidStorage.SIDED.registerForBlockEntity((freezer, side) -> freezer.getFluidStorage(), ModBlockEntities.FREEZER_BE);
        ItemStorage.SIDED.registerForBlockEntity(FreezerBlockEntity::getItemStorage, ModBlockEntities.FREEZER_BE);
    }
}
